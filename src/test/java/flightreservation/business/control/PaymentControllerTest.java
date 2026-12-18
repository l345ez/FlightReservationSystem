package flightreservation.business.control;

import flightreservation.TestDatabaseSupport;
import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Flight;
import flightreservation.business.entity.Payment;
import flightreservation.business.entity.PaymentStatus;
import flightreservation.business.entity.PaymentType;
import flightreservation.business.entity.Reservation;
import flightreservation.business.entity.ReservationStatus;
import flightreservation.business.entity.Seat;
import flightreservation.business.entity.SeatStatus;
import flightreservation.data.FlightDAO;
import flightreservation.data.UserDAO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Payment Strategy, 0000-Card Decline Rollback & Refund Tests")
class PaymentControllerTest extends TestDatabaseSupport {

    private Flight loadWs123(FlightDAO flightDAO) {
        return flightDAO.findFlights("YYC", "YVR", null, "WestJet").stream()
                .filter(f -> "WS123".equals(f.getFlightNumber()))
                .findFirst()
                .orElseThrow();
    }

    @Test
    @DisplayName("Card ending in 0000 is declined by SimulatedCardProcessor and rollback releases the held seat")
    void processPayment_declinesCardEndingIn0000_andRollsBackOnCancel() {
        UserDAO userDAO = new UserDAO();
        FlightDAO flightDAO = new FlightDAO();
        ReservationController reservationController = new ReservationController();
        PaymentController paymentController = new PaymentController();

        Customer mark = (Customer) userDAO.findByUsername("mark.b");
        Flight ws123 = loadWs123(flightDAO);
        Seat seat = ws123.findSeat("6A");

        reservationController.holdSeat(seat);
        Reservation reservation = reservationController.createReservation(mark, ws123, seat, "Mark Brown");

        YearMonth futureExpiry = YearMonth.now().plusYears(2);
        Payment attempt = paymentController.processPayment(
                reservation, reservation.getTotalPrice(), "Mark Brown", "4111 1111 1111 0000", futureExpiry);

        assertNotNull(attempt);
        assertEquals(PaymentStatus.DECLINED, attempt.getStatus());
        assertFalse(paymentController.getLastError().isBlank());
        assertEquals(ReservationStatus.PENDING, reservation.getStatus(),
                "Declined payment must not confirm the reservation");
        assertNull(reservation.getConfirmation(),
                "Declined payment must not generate a booking confirmation");
        assertTrue(paymentController.retrievePaymentRecords(mark).isEmpty(),
                "Declined payment must not be recorded as an approved payment");

        // Rollback when customer abandons/cancels unpaid checkout
        reservationController.cancelReservation(reservation);
        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
        assertEquals(SeatStatus.AVAILABLE, seat.getStatus());

        // Confirm seat availability is restored in SQLite
        Flight reloaded = loadWs123(flightDAO);
        assertEquals(SeatStatus.AVAILABLE, reloaded.findSeat("6A").getStatus());
    }

    @Test
    @DisplayName("Valid 16-digit card approves payment, confirms reservation, and persists confirmation")
    void processPayment_approvesValidCard_confirmsReservationAndIssuesConfirmation() {
        UserDAO userDAO = new UserDAO();
        FlightDAO flightDAO = new FlightDAO();
        ReservationController reservationController = new ReservationController();
        PaymentController paymentController = new PaymentController();

        Customer mark = (Customer) userDAO.findByUsername("mark.b");
        Flight ws123 = loadWs123(flightDAO);
        Seat seat = ws123.findSeat("6B");

        reservationController.holdSeat(seat);
        Reservation reservation = reservationController.createReservation(mark, ws123, seat, "Mark Brown");

        Payment payment = paymentController.processPayment(
                reservation, reservation.getTotalPrice(), "Mark Brown", "4242-4242-4242-4242",
                YearMonth.now().plusYears(1));

        assertNotNull(payment);
        assertEquals(PaymentStatus.APPROVED, payment.getStatus());
        assertEquals("4242", payment.getCardLastFour());
        assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());
        assertEquals(SeatStatus.BOOKED, seat.getStatus());
        assertNotNull(reservation.getConfirmation());

        List<Payment> records = paymentController.retrievePaymentRecords(mark);
        assertEquals(1, records.size());
        assertEquals(reservation.getTotalPrice(), records.get(0).getAmount(), 0.001);
    }

    @Test
    @DisplayName("Payment validation rejects blank cardholder, invalid card length, and expired cards")
    void validatePaymentDetails_rejectsInvalidInputs() {
        PaymentController controller = new PaymentController();
        YearMonth future = YearMonth.now().plusMonths(6);
        YearMonth past = YearMonth.now().minusMonths(1);

        assertFalse(controller.validatePaymentDetails("   ", "4242424242424242", future));
        assertTrue(controller.getLastError().contains("card holder"));

        assertFalse(controller.validatePaymentDetails("Leo Zheng", "42421234", future));
        assertTrue(controller.getLastError().contains("16 digits"));

        assertFalse(controller.validatePaymentDetails("Leo Zheng", "4242424242424242", past));
        assertTrue(controller.getLastError().contains("expired"));

        assertTrue(controller.validatePaymentDetails("Leo Zheng", "4242 4242 4242 4242", future));
        assertEquals("", controller.getLastError());
    }

    @Test
    @DisplayName("Strategy pattern allows swapping PaymentProcessor implementation cleanly")
    void processPayment_supportsCustomPaymentProcessorStrategy() {
        UserDAO userDAO = new UserDAO();
        FlightDAO flightDAO = new FlightDAO();
        ReservationController reservationController = new ReservationController();
        PaymentProcessor alwaysDeclineStrategy = (amount, number, expiry) -> false;
        PaymentController paymentController = new PaymentController(alwaysDeclineStrategy, reservationController);

        Customer mark = (Customer) userDAO.findByUsername("mark.b");
        Flight ws123 = loadWs123(flightDAO);
        Seat seat = ws123.findSeat("6C");

        reservationController.holdSeat(seat);
        Reservation reservation = reservationController.createReservation(mark, ws123, seat, "Mark Brown");

        Payment result = paymentController.processPayment(
                reservation, reservation.getTotalPrice(), "Mark Brown", "4242424242424242",
                YearMonth.now().plusYears(1));

        assertNotNull(result);
        assertEquals(PaymentStatus.DECLINED, result.getStatus());
        assertEquals(ReservationStatus.PENDING, reservation.getStatus());
    }

    @Test
    @DisplayName("Cancelling a paid reservation records an approved refund matching total paid amount")
    void recordRefund_recordsApprovedRefundForPaidReservation() {
        UserDAO userDAO = new UserDAO();
        FlightDAO flightDAO = new FlightDAO();
        ReservationController reservationController = new ReservationController();
        PaymentController paymentController = new PaymentController();

        Customer mark = (Customer) userDAO.findByUsername("mark.b");
        Flight ws123 = loadWs123(flightDAO);
        Seat seat = ws123.findSeat("6D");

        reservationController.holdSeat(seat);
        Reservation reservation = reservationController.createReservation(mark, ws123, seat, "Mark Brown");
        paymentController.processPayment(
                reservation, reservation.getTotalPrice(), "Mark Brown", "4242424242424242",
                YearMonth.now().plusYears(1));

        reservationController.cancelReservation(reservation);
        Payment refund = paymentController.recordRefund(reservation);

        assertEquals(PaymentType.REFUND, refund.getType());
        assertEquals(PaymentStatus.APPROVED, refund.getStatus());
        assertEquals(reservation.getTotalPrice(), refund.getAmount(), 0.001);

        List<Payment> records = paymentController.retrievePaymentRecords(mark);
        assertEquals(2, records.size());
        assertTrue(records.stream().anyMatch(p -> p.getType() == PaymentType.REFUND));
    }
}
