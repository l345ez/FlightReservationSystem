package flightreservation.business.entity;

import java.time.LocalDateTime;

/** A reservation of one seat on one flight. */
public class Reservation {
    private int reservationId;
    private Customer customer;
    private Flight flight;
    private Seat seat;
    private String passengerName;
    private double totalPrice;
    private ReservationStatus status = ReservationStatus.PENDING;
    private LocalDateTime createdAt;
    private BookingConfirmation confirmation;

    public Reservation(int reservationId, Customer customer, Flight flight, Seat seat, String passengerName,
                       double totalPrice, LocalDateTime createdAt) {
        this.reservationId = reservationId;
        this.customer = customer;
        this.flight = flight;
        this.seat = seat;
        this.passengerName = passengerName;
        this.totalPrice = totalPrice;
        this.createdAt = createdAt;
    }

    /** Pending -> Confirmed after an approved payment. The seat becomes booked. */
    public void confirm() {
        if (status != ReservationStatus.PENDING) {
            throw new IllegalStateException("Only a pending reservation can be confirmed");
        }
        status = ReservationStatus.CONFIRMED;
        seat.book();
    }

    /** Pending or Confirmed -> Cancelled. Releasing the seat is done by the controller. */
    public void cancel() {
        if (status == ReservationStatus.CANCELLED || status == ReservationStatus.COMPLETED) {
            throw new IllegalStateException("Reservation can no longer be cancelled");
        }
        status = ReservationStatus.CANCELLED;
    }

    /** Moves a confirmed reservation to another seat. The old seat is released, the new one booked. */
    public void changeSeat(Seat newSeat) {
        if (!isChangeable()) {
            throw new IllegalStateException("Reservation can no longer be changed");
        }
        seat.release();
        newSeat.book();
        seat = newSeat;
    }

    /** Confirmed -> Completed once the flight has departed. */
    public void complete() {
        if (status == ReservationStatus.CONFIRMED) {
            status = ReservationStatus.COMPLETED;
        }
    }

    public boolean isChangeable() {
        return status == ReservationStatus.CONFIRMED && !flight.isDeparted();
    }

    public int getReservationId() { return reservationId; }
    public void setReservationId(int reservationId) { this.reservationId = reservationId; }
    public Customer getCustomer() { return customer; }
    public Flight getFlight() { return flight; }
    public Seat getSeat() { return seat; }
    public String getPassengerName() { return passengerName; }
    public double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(double totalPrice) { this.totalPrice = totalPrice; }
    public ReservationStatus getStatus() { return status; }
    public void setStatus(ReservationStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public BookingConfirmation getConfirmation() { return confirmation; }
    public void setConfirmation(BookingConfirmation confirmation) { this.confirmation = confirmation; }
}
