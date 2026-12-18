package flightreservation.business.entity;

import java.time.LocalDateTime;

/** A payment or refund record. Only the last four card digits are stored. */
public class Payment {
    private int paymentId;
    private Reservation reservation;
    private double amount;
    private PaymentType type;
    private String cardHolder;
    private String cardLastFour;
    private LocalDateTime timestamp;
    private PaymentStatus status = PaymentStatus.PENDING;

    public Payment(int paymentId, Reservation reservation, double amount, PaymentType type, String cardHolder,
                   String cardLastFour, LocalDateTime timestamp) {
        this.paymentId = paymentId;
        this.reservation = reservation;
        this.amount = amount;
        this.type = type;
        this.cardHolder = cardHolder;
        this.cardLastFour = cardLastFour;
        this.timestamp = timestamp;
    }

    public void approve() {
        status = PaymentStatus.APPROVED;
    }

    public void decline() {
        status = PaymentStatus.DECLINED;
    }

    public int getPaymentId() { return paymentId; }
    public void setPaymentId(int paymentId) { this.paymentId = paymentId; }
    public Reservation getReservation() { return reservation; }
    public double getAmount() { return amount; }
    public PaymentType getType() { return type; }
    public String getCardHolder() { return cardHolder; }
    public String getCardLastFour() { return cardLastFour; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }
}
