package flightreservation.business.control;

import flightreservation.TestDatabaseSupport;
import flightreservation.business.entity.BookingConfirmation;
import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Flight;
import flightreservation.business.entity.Reservation;
import flightreservation.business.entity.ReservationStatus;
import flightreservation.business.entity.Seat;
import flightreservation.business.entity.SeatStatus;
import flightreservation.data.DatabaseManager;
import flightreservation.data.FlightDAO;
import flightreservation.data.UserDAO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Reservation & Seat Anti-Double-Booking Tests")
class ReservationControllerTest extends TestDatabaseSupport {

    private Flight loadWs123(FlightDAO flightDAO) {
        return flightDAO.findFlights("YYC", "YVR", null, "WestJet").stream()
                .filter(f -> "WS123".equals(f.getFlightNumber()))
                .findFirst()
                .orElseThrow();
    }

    @Test
    @DisplayName("Holding a seat marks it HELD in SQLite and blocks duplicate booking attempts")
    void holdSeat_preventsDoubleBooking_whenSeatAlreadyHeldOrBooked() {
        FlightDAO flightDAO = new FlightDAO();
        ReservationController controller = new ReservationController();

        Flight ws123 = loadWs123(flightDAO);

        // Seat 1A is already BOOKED in seeded data
        assertFalse(controller.checkSeatAvailability(ws123, "1A"),
                "Pre-booked seat 1A must not be available");
        Seat bookedSeat = ws123.findSeat("1A");
        assertThrows(IllegalStateException.class, () -> controller.holdSeat(bookedSeat),
                "Holding an already booked seat must throw IllegalStateException");

        // Seat 2A is initially AVAILABLE
        assertTrue(controller.checkSeatAvailability(ws123, "2A"));
        Seat seat2A = ws123.findSeat("2A");
        controller.holdSeat(seat2A);

        assertEquals(SeatStatus.HELD, seat2A.getStatus());
        assertFalse(controller.checkSeatAvailability(ws123, "2A"),
                "Held seat must not appear available for a second reservation");
        assertThrows(IllegalStateException.class, () -> controller.holdSeat(seat2A),
                "Attempting to hold an already held seat must throw IllegalStateException");

        // Reload from database to verify persistence
        Flight reloaded = loadWs123(flightDAO);
        assertEquals(SeatStatus.HELD, reloaded.findSeat("2A").getStatus());
    }

    @Test
    @DisplayName("Seats on departed/arrived flights are rejected for booking")
    void checkSeatAvailability_returnsFalse_forDepartedFlight() {
        FlightDAO flightDAO = new FlightDAO();
        ReservationController controller = new ReservationController();

        Flight departedFlight = flightDAO.findAll().stream()
                .filter(f -> "WS100".equals(f.getFlightNumber()))
                .findFirst()
                .orElseThrow();

        assertTrue(departedFlight.isDeparted());
        assertFalse(controller.checkSeatAvailability(departedFlight, "2A"),
                "Available seat on a departed flight cannot be reserved");
    }

    @Test
    @DisplayName("Total price calculation applies business class surcharge (+40 CAD) accurately")
    void calculateTotalPrice_addsBusinessClassSurcharge() {
        FlightDAO flightDAO = new FlightDAO();
        ReservationController controller = new ReservationController();

        Flight ws123 = loadWs123(flightDAO);
        Seat businessSeat = ws123.findSeat("2A"); // row 2 -> BUSINESS (+40.0)
        Seat economySeat = ws123.findSeat("10A"); // row 10 -> ECONOMY (+0.0)

        assertEquals(ws123.getBasePrice() + 40.0, controller.calculateTotalPrice(ws123, businessSeat), 0.001);
        assertEquals(ws123.getBasePrice(), controller.calculateTotalPrice(ws123, economySeat), 0.001);
    }

    @Test
    @DisplayName("Confirming and cancelling a reservation transitions seat and reservation states cleanly")
    void confirmAndCancelReservation_transitionsStateAndPersists() {
        UserDAO userDAO = new UserDAO();
        FlightDAO flightDAO = new FlightDAO();
        ReservationController controller = new ReservationController();

        Customer sarah = (Customer) userDAO.findByUsername("sarah.k");
        Flight ws123 = loadWs123(flightDAO);
        Seat seat = ws123.findSeat("5A");

        controller.holdSeat(seat);
        Reservation reservation = controller.createReservation(sarah, ws123, seat, "Sarah Klein");
        assertTrue(reservation.getReservationId() > 0);
        assertEquals(ReservationStatus.PENDING, reservation.getStatus());

        controller.confirmReservation(reservation);
        assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());
        assertEquals(SeatStatus.BOOKED, seat.getStatus());

        controller.cancelReservation(reservation);
        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
        assertEquals(SeatStatus.AVAILABLE, seat.getStatus());

        Flight reloaded = loadWs123(flightDAO);
        assertEquals(SeatStatus.AVAILABLE, reloaded.findSeat("5A").getStatus());
    }

    @Test
    @DisplayName("Changing seat releases old seat, books new seat, updates price, and versions confirmation number")
    void updateReservation_changesSeatAndVersionsConfirmationNumber() {
        UserDAO userDAO = new UserDAO();
        FlightDAO flightDAO = new FlightDAO();
        ReservationController controller = new ReservationController();

        Customer sarah = (Customer) userDAO.findByUsername("sarah.k");
        Flight ws123 = loadWs123(flightDAO);
        Seat economySeat = ws123.findSeat("10C");
        Seat businessSeat = ws123.findSeat("2C");

        controller.holdSeat(economySeat);
        Reservation reservation = controller.createReservation(sarah, ws123, economySeat, "Sarah Klein");
        controller.confirmReservation(reservation);

        BookingConfirmation first = controller.generateBookingConfirmation(reservation);
        controller.saveBookingConfirmation(first);
        assertTrue(first.getConfirmationNumber().matches("FR-\\d{4}-\\d{5}"));

        double diff = controller.calculatePriceDifference(reservation, businessSeat);
        assertEquals(40.0, diff, 0.001);

        controller.updateReservation(reservation, businessSeat);
        BookingConfirmation revised = controller.generateBookingConfirmation(reservation);
        controller.saveBookingConfirmation(revised);

        assertEquals(SeatStatus.AVAILABLE, economySeat.getStatus());
        assertEquals(SeatStatus.BOOKED, businessSeat.getStatus());
        assertEquals(ws123.getBasePrice() + 40.0, reservation.getTotalPrice(), 0.001);
        assertEquals(first.getConfirmationNumber() + "-2", revised.getConfirmationNumber());
    }

    @Test
    @DisplayName("Schema recovery cleans up stale HELD seats and PENDING reservations after interrupted payment")
    void initSchema_recoversInterruptedPendingReservationsAndHeldSeats() {
        UserDAO userDAO = new UserDAO();
        FlightDAO flightDAO = new FlightDAO();
        ReservationController controller = new ReservationController();

        Customer mark = (Customer) userDAO.findByUsername("mark.b");
        Flight ws123 = loadWs123(flightDAO);
        Seat seat = ws123.findSeat("8B");

        controller.holdSeat(seat);
        Reservation pending = controller.createReservation(mark, ws123, seat, "Mark Brown");
        assertEquals(ReservationStatus.PENDING, pending.getStatus());

        // Simulate app restart recovery
        DatabaseManager.getInstance().initSchema();

        Flight reloadedFlight = loadWs123(flightDAO);
        assertEquals(SeatStatus.AVAILABLE, reloadedFlight.findSeat("8B").getStatus());

        List<Reservation> reloadedReservations = controller.listReservations(mark);
        Reservation recovered = reloadedReservations.stream()
                .filter(r -> r.getReservationId() == pending.getReservationId())
                .findFirst()
                .orElseThrow();
        assertEquals(ReservationStatus.CANCELLED, recovered.getStatus());
    }
}
