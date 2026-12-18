package flightreservation.business.control;

import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Payment;
import flightreservation.business.entity.PaymentStatus;
import flightreservation.business.entity.PaymentType;
import flightreservation.business.entity.Reservation;
import flightreservation.business.entity.ReservationStatus;
import flightreservation.data.PaymentDAO;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

/**
 * Control class for payment processing, refunds, and payment history lookup.
 * Depends only on the {@link PaymentProcessor} interface (Strategy pattern).
 */
public class PaymentController {
    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final PaymentProcessor processor;
    private final ReservationController reservationController;
    private String lastError = "";

    public PaymentController() {
        this(new SimulatedCardProcessor(), new ReservationController());
    }

    public PaymentController(PaymentProcessor processor, ReservationController reservationController) {
        this.processor = processor;
        this.reservationController = reservationController;
    }

    /** Card holder present, 16 digits and an expiry date that is not in the past. */
    public boolean validatePaymentDetails(String holder, String number, YearMonth expiry) {
        if (holder == null || holder.isBlank()) {
            return failFalse("Check card data: please enter the card holder.");
        }
        String digits = number == null ? "" : number.replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{16}")) {
            return failFalse("Check card data: the card number must have 16 digits.");
        }
        if (expiry == null || expiry.isBefore(YearMonth.now())) {
            return failFalse("Check card data: the card has expired.");
        }
        lastError = "";
        return true;
    }

    /**
     * Validates and processes one payment attempt. An approved payment is recorded. For a new booking
     * the reservation controller then confirms the reservation and generates the booking confirmation.
     * Returns null if the card data is invalid, otherwise the approved or declined payment.
     */
    public Payment processPayment(Reservation r, double amount, String holder, String number, YearMonth expiry) {
        if (!validatePaymentDetails(holder, number, expiry)) {
            return null;
        }
        String digits = number.replaceAll("[\\s-]", "");
        Payment p = new Payment(0, r, amount, PaymentType.PAYMENT, holder.trim(), digits.substring(12),
                LocalDateTime.now());
        if (processor.process(amount, digits, expiry)) {
            p.approve();
            recordPayment(p);
            if (r.getStatus() == ReservationStatus.PENDING) {
                reservationController.confirmReservation(r);
                reservationController.saveBookingConfirmation(reservationController.generateBookingConfirmation(r));
            }
        } else {
            p.decline();
            fail("Payment declined. Please check the data or use another card.");
        }
        return p;
    }

    public void recordPayment(Payment p) {
        paymentDAO.save(p);
    }

    /** Records a refund of everything that was paid for the reservation. */
    public Payment recordRefund(Reservation r) {
        double paid = 0;
        for (Payment p : paymentDAO.findByCustomer(r.getCustomer())) {
            if (p.getReservation() != null && p.getReservation().getReservationId() == r.getReservationId()
                    && p.getStatus() == PaymentStatus.APPROVED) {
                paid += p.getType() == PaymentType.PAYMENT ? p.getAmount() : -p.getAmount();
            }
        }
        Payment refund = new Payment(0, r, paid, PaymentType.REFUND, r.getCustomer().getName(), "", LocalDateTime.now());
        refund.approve();
        if (paid > 0) {
            paymentDAO.save(refund);
        }
        return refund;
    }

    public List<Payment> retrievePaymentRecords(Customer c) {
        return paymentDAO.findByCustomer(c);
    }

    public String getLastError() { return lastError; }

    private void fail(String message) {
        lastError = message;
    }

    private boolean failFalse(String message) {
        lastError = message;
        return false;
    }
}
