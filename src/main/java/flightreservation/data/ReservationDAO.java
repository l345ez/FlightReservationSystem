package flightreservation.data;

import flightreservation.business.entity.BookingConfirmation;
import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Flight;
import flightreservation.business.entity.Reservation;
import flightreservation.business.entity.ReservationStatus;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Data access for reservations and their booking confirmations. */
public class ReservationDAO {
    private final DatabaseManager db = DatabaseManager.getInstance();
    private final FlightDAO flightDAO = new FlightDAO();

    /** All reservations of a customer, newest first, each with its flight, seat and confirmation. */
    public List<Reservation> findByCustomer(Customer c) {
        List<Reservation> list = new ArrayList<>();
        Map<String, Flight> flights = new HashMap<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement("SELECT r.id, r.flight_number, r.seat_number,"
                + " r.passenger_name, r.total_price, r.status, r.created_at, b.confirmation_number, b.issued_at"
                + " FROM reservations r LEFT JOIN confirmations b ON b.reservation_id = r.id"
                + " AND b.issued_at = (SELECT MAX(issued_at) FROM confirmations WHERE reservation_id = r.id)"
                + " WHERE r.customer_id = ? ORDER BY r.created_at DESC")) {
            ps.setInt(1, c.getUserId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String number = rs.getString(2);
                    Flight f = flights.computeIfAbsent(number, flightDAO::findByNumber);
                    Reservation r = new Reservation(rs.getInt(1), c, f, f.findSeat(rs.getString(3)), rs.getString(4),
                            rs.getDouble(5), LocalDateTime.parse(rs.getString(7)));
                    r.setStatus(ReservationStatus.valueOf(rs.getString(6)));
                    if (rs.getString(8) != null) {
                        r.setConfirmation(new BookingConfirmation(rs.getString(8), r,
                                LocalDateTime.parse(rs.getString(9))));
                    }
                    list.add(r);
                    c.addReservation(r);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load reservations", e);
        }
        return list;
    }

    public void saveConfirmation(BookingConfirmation bc) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT INTO confirmations(confirmation_number, reservation_id, issued_at) VALUES (?,?,?)")) {
            ps.setString(1, bc.getConfirmationNumber());
            ps.setInt(2, bc.getReservation().getReservationId());
            ps.setString(3, bc.getIssuedAt().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save booking confirmation", e);
        }
    }

    public void save(Reservation r) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("INSERT INTO reservations(customer_id,"
                + " flight_number, seat_number, passenger_name, total_price, status, created_at) VALUES (?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getCustomer().getUserId());
            ps.setString(2, r.getFlight().getFlightNumber());
            ps.setString(3, r.getSeat().getSeatNumber());
            ps.setString(4, r.getPassengerName());
            ps.setDouble(5, r.getTotalPrice());
            ps.setString(6, r.getStatus().name());
            ps.setString(7, r.getCreatedAt().toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    r.setReservationId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save reservation", e);
        }
    }

    public void update(Reservation r) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("UPDATE reservations SET seat_number = ?,"
                + " passenger_name = ?, total_price = ?, status = ? WHERE id = ?")) {
            ps.setString(1, r.getSeat().getSeatNumber());
            ps.setString(2, r.getPassengerName());
            ps.setDouble(3, r.getTotalPrice());
            ps.setString(4, r.getStatus().name());
            ps.setInt(5, r.getReservationId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update reservation", e);
        }
    }

    public void delete(Reservation r) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("DELETE FROM reservations WHERE id = ?")) {
            ps.setInt(1, r.getReservationId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete reservation", e);
        }
    }
}
