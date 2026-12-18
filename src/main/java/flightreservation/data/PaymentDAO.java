package flightreservation.data;

import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Payment;
import flightreservation.business.entity.PaymentStatus;
import flightreservation.business.entity.PaymentType;
import flightreservation.business.entity.Reservation;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Data access for payment and refund records. */
public class PaymentDAO {
    private final DatabaseManager db = DatabaseManager.getInstance();
    private final ReservationDAO reservationDAO = new ReservationDAO();

    public List<Payment> findByCustomer(Customer c) {
        Map<Integer, Reservation> reservations = new HashMap<>();
        for (Reservation r : reservationDAO.findByCustomer(c)) {
            reservations.put(r.getReservationId(), r);
        }
        List<Payment> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement("SELECT p.id, p.reservation_id, p.amount,"
                + " p.type, p.card_holder, p.card_last_four, p.timestamp, p.status FROM payments p"
                + " JOIN reservations r ON p.reservation_id = r.id WHERE r.customer_id = ? ORDER BY p.timestamp DESC")) {
            ps.setInt(1, c.getUserId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Payment p = new Payment(rs.getInt(1), reservations.get(rs.getInt(2)), rs.getDouble(3),
                            PaymentType.valueOf(rs.getString(4)), rs.getString(5), rs.getString(6),
                            LocalDateTime.parse(rs.getString(7)));
                    p.setStatus(PaymentStatus.valueOf(rs.getString(8)));
                    list.add(p);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load payments", e);
        }
        return list;
    }

    public void save(Payment p) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("INSERT INTO payments(reservation_id, amount,"
                + " type, card_holder, card_last_four, timestamp, status) VALUES (?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getReservation().getReservationId());
            ps.setDouble(2, p.getAmount());
            ps.setString(3, p.getType().name());
            ps.setString(4, p.getCardHolder());
            ps.setString(5, p.getCardLastFour());
            ps.setString(6, p.getTimestamp().toString());
            ps.setString(7, p.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    p.setPaymentId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save payment", e);
        }
    }

    public void update(Payment p) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("UPDATE payments SET status = ? WHERE id = ?")) {
            ps.setString(1, p.getStatus().name());
            ps.setInt(2, p.getPaymentId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update payment", e);
        }
    }

    public void delete(Payment p) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("DELETE FROM payments WHERE id = ?")) {
            ps.setInt(1, p.getPaymentId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete payment", e);
        }
    }
}
