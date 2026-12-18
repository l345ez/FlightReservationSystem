package flightreservation.business.control;

import flightreservation.business.entity.BookingConfirmation;
import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Flight;
import flightreservation.business.entity.Reservation;
import flightreservation.business.entity.ReservationStatus;
import flightreservation.business.entity.Seat;
import flightreservation.data.FlightDAO;
import flightreservation.data.ReservationDAO;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Control class for reservation creation, seat changes, cancellations, booking confirmations,
 * and booking history queries.
 */
public class ReservationController {
    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final FlightDAO flightDAO = new FlightDAO();

    public boolean checkSeatAvailability(Flight f, String seatNumber) {
        Seat s = f.findSeat(seatNumber);
        return s != null && s.isAvailable() && !f.isDeparted();
    }

    /** Puts the seat on hold so that it cannot be taken while the customer is paying. */
    public void holdSeat(Seat s) {
        s.hold();
        flightDAO.updateSeat(s);
    }

    public double calculateTotalPrice(Flight f, Seat s) {
        return f.getBasePrice() + s.getSurcharge();
    }

    /** Creates a pending reservation for a seat that is already on hold. */
    public Reservation createReservation(Customer c, Flight f, Seat s, String passengerName) {
        Reservation r = new Reservation(0, c, f, s, passengerName.trim(), calculateTotalPrice(f, s),
                LocalDateTime.now());
        reservationDAO.save(r);
        c.addReservation(r);
        return r;
    }

    /** Pending -> Confirmed after an approved payment. The seat becomes booked. */
    public void confirmReservation(Reservation r) {
        r.confirm();
        flightDAO.updateSeat(r.getSeat());
        reservationDAO.update(r);
    }

    /** Cancels a pending or confirmed reservation and releases its seat. */
    public void cancelReservation(Reservation r) {
        r.cancel();
        releaseSeat(r.getSeat());
        reservationDAO.update(r);
    }

    public void releaseSeat(Seat s) {
        s.release();
        flightDAO.updateSeat(s);
    }

    /**
     * Returns all reservations for the customer, automatically completing confirmed reservations
     * whose flights have already departed.
     */
    public List<Reservation> listReservations(Customer c) {
        List<Reservation> list = reservationDAO.findByCustomer(c);
        for (Reservation r : list) {
            if (r.getStatus() == ReservationStatus.CONFIRMED && r.getFlight().isDeparted()) {
                r.complete();
                reservationDAO.update(r);
            }
        }
        return list;
    }

    /** Moves a confirmed reservation to a new seat. The price is updated to the new seat. */
    public void updateReservation(Reservation r, Seat newSeat) {
        Seat old = r.getSeat();
        double newPrice = calculateTotalPrice(r.getFlight(), newSeat);
        r.changeSeat(newSeat);
        r.setTotalPrice(Math.max(newPrice, r.getTotalPrice()));
        flightDAO.updateSeat(old);
        flightDAO.updateSeat(newSeat);
        reservationDAO.update(r);
    }

    /** Positive when the new seat costs more than the current one. */
    public double calculatePriceDifference(Reservation r, Seat newSeat) {
        return calculateTotalPrice(r.getFlight(), newSeat) - calculateTotalPrice(r.getFlight(), r.getSeat());
    }

    /** Creates a confirmation with a unique number, e.g. FR-2026-00042 (a seat change adds -2, -3, ...). */
    public BookingConfirmation generateBookingConfirmation(Reservation r) {
        String number = String.format("FR-%d-%05d", LocalDateTime.now().getYear(), r.getReservationId());
        if (r.getConfirmation() != null) {
            String previous = r.getConfirmation().getConfirmationNumber();
            int version = 2;
            int dash = previous.lastIndexOf('-');
            if (previous.split("-").length == 4) {
                version = Integer.parseInt(previous.substring(dash + 1)) + 1;
                number = previous.substring(0, dash);
            } else {
                number = previous;
            }
            number = number + "-" + version;
        }
        BookingConfirmation bc = new BookingConfirmation(number, r, LocalDateTime.now());
        r.setConfirmation(bc);
        return bc;
    }

    public void saveBookingConfirmation(BookingConfirmation bc) {
        reservationDAO.saveConfirmation(bc);
    }

    /** Past and upcoming reservations, newest first. */
    public List<Reservation> retrieveBookingHistory(Customer c) {
        return new ArrayList<>(listReservations(c));
    }
}
