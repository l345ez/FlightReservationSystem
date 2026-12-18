package flightreservation.business.entity;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Booking confirmation of a confirmed reservation (owned by Reservation). */
public class BookingConfirmation {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm");

    private String confirmationNumber;
    private Reservation reservation;
    private LocalDateTime issuedAt;

    public BookingConfirmation(String confirmationNumber, Reservation reservation, LocalDateTime issuedAt) {
        this.confirmationNumber = confirmationNumber;
        this.reservation = reservation;
        this.issuedAt = issuedAt;
    }

    /** Text shown in the confirmation view. */
    public String buildSummary() {
        Flight f = reservation.getFlight();
        StringBuilder sb = new StringBuilder();
        sb.append("BOOKING CONFIRMATION\n");
        sb.append("====================\n\n");
        sb.append("Confirmation number: ").append(confirmationNumber).append('\n');
        sb.append("Issued:              ").append(issuedAt.format(FMT)).append("\n\n");
        sb.append("Passenger:           ").append(reservation.getPassengerName()).append('\n');
        sb.append("Booked by:           ").append(reservation.getCustomer().getName()).append('\n');
        sb.append("Flight:              ").append(f.getFlightNumber()).append(" (").append(f.getAirline()).append(")\n");
        sb.append("Route:               ").append(f.getRoute()).append('\n');
        sb.append("Departure:           ").append(f.getDepartureTime().format(FMT)).append('\n');
        sb.append("Arrival:             ").append(f.getArrivalTime().format(FMT)).append('\n');
        sb.append("Seat:                ").append(reservation.getSeat()).append('\n');
        sb.append(String.format("Amount paid:         %.2f CAD%n", reservation.getTotalPrice()));
        return sb.toString();
    }

    public String getConfirmationNumber() { return confirmationNumber; }
    public Reservation getReservation() { return reservation; }
    public LocalDateTime getIssuedAt() { return issuedAt; }
}
