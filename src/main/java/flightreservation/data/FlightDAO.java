package flightreservation.data;

import flightreservation.business.entity.Aircraft;
import flightreservation.business.entity.Flight;
import flightreservation.business.entity.FlightStatus;
import flightreservation.business.entity.Route;
import flightreservation.business.entity.Seat;
import flightreservation.business.entity.SeatClass;
import flightreservation.business.entity.SeatStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Data access for flights and their seats. */
public class FlightDAO {
    private final DatabaseManager db = DatabaseManager.getInstance();
    private final RouteDAO routeDAO = new RouteDAO();
    private final AircraftDAO aircraftDAO = new AircraftDAO();

    private static final String SELECT = "SELECT f.flight_number, f.airline, f.route_id, f.aircraft, f.departure,"
            + " f.arrival, f.base_price, f.status FROM flights f JOIN routes r ON f.route_id = r.id"
            + " JOIN airports o ON r.origin = o.code JOIN airports d ON r.destination = d.code";

    /**
     * Searches flights. Empty criteria are ignored. Origin and destination match the airport code or city.
     */
    public List<Flight> findFlights(String origin, String destination, LocalDate date, String airline) {
        StringBuilder sql = new StringBuilder(SELECT + " WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if (origin != null && !origin.isBlank()) {
            sql.append(" AND (o.code LIKE ? OR o.city LIKE ?)");
            args.add(origin.trim() + "%");
            args.add(origin.trim() + "%");
        }
        if (destination != null && !destination.isBlank()) {
            sql.append(" AND (d.code LIKE ? OR d.city LIKE ?)");
            args.add(destination.trim() + "%");
            args.add(destination.trim() + "%");
        }
        if (date != null) {
            sql.append(" AND substr(f.departure, 1, 10) = ?");
            args.add(date.toString());
        }
        if (airline != null && !airline.isBlank()) {
            sql.append(" AND f.airline LIKE ?");
            args.add("%" + airline.trim() + "%");
        }
        sql.append(" ORDER BY f.departure");
        return query(sql.toString(), args.toArray());
    }

    public List<Flight> findAll() {
        return query(SELECT + " ORDER BY f.departure");
    }

    /** Loads one flight with its seats. */
    Flight findByNumber(String flightNumber) {
        List<Flight> list = query(SELECT + " WHERE f.flight_number = ?", flightNumber);
        return list.isEmpty() ? null : list.get(0);
    }

    public void updateSeat(Seat s) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("UPDATE seats SET status = ? WHERE id = ?")) {
            ps.setString(1, s.getStatus().name());
            ps.setInt(2, s.getSeatId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update seat", e);
        }
    }

    /** True if the flight has pending or confirmed reservations. */
    public boolean hasActiveReservations(Flight f) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT COUNT(*) FROM reservations WHERE flight_number = ? AND status IN ('PENDING','CONFIRMED')")) {
            ps.setString(1, f.getFlightNumber());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot check reservations of flight", e);
        }
    }

    /** Inserts the flight and all of its seats in one transaction. */
    public void save(Flight f) {
        Connection c = db.getConnection();
        try {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO flights VALUES (?,?,?,?,?,?,?,?)")) {
                bindFlight(ps, f);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO seats(flight_number, seat_number, seat_class, surcharge, status) VALUES (?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                for (Seat s : f.getSeats()) {
                    ps.setString(1, f.getFlightNumber());
                    ps.setString(2, s.getSeatNumber());
                    ps.setString(3, s.getSeatClass().name());
                    ps.setDouble(4, s.getSurcharge());
                    ps.setString(5, s.getStatus().name());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            s.setSeatId(keys.getInt(1));
                        }
                    }
                }
            }
            c.commit();
        } catch (SQLException e) {
            rollback(c);
            throw new DataAccessException("Cannot save flight", e);
        } finally {
            autoCommit(c);
        }
    }

    public void update(Flight f) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("UPDATE flights SET flight_number = ?,"
                + " airline = ?, route_id = ?, aircraft = ?, departure = ?, arrival = ?, base_price = ?, status = ?"
                + " WHERE flight_number = ?")) {
            bindFlight(ps, f);
            ps.setString(9, f.getFlightNumber());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update flight", e);
        }
    }

    public void delete(Flight f) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("DELETE FROM flights WHERE flight_number = ?")) {
            ps.setString(1, f.getFlightNumber());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete flight", e);
        }
    }

    // ------------------------------------------------------------------ helpers

    private void bindFlight(PreparedStatement ps, Flight f) throws SQLException {
        ps.setString(1, f.getFlightNumber());
        ps.setString(2, f.getAirline());
        ps.setInt(3, f.getRoute().getRouteId());
        ps.setString(4, f.getAircraft().getRegistrationNumber());
        ps.setString(5, f.getDepartureTime().toString());
        ps.setString(6, f.getArrivalTime().toString());
        ps.setDouble(7, f.getBasePrice());
        ps.setString(8, f.getStatus().name());
    }

    private List<Flight> query(String sql, Object... args) {
        List<Flight> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Route route = routeDAO.findById(rs.getInt(3));
                    Aircraft aircraft = aircraftDAO.findByRegistration(rs.getString(4));
                    Flight f = new Flight(rs.getString(1), rs.getString(2), route, aircraft,
                            LocalDateTime.parse(rs.getString(5)), LocalDateTime.parse(rs.getString(6)), rs.getDouble(7));
                    f.setStatus(FlightStatus.valueOf(rs.getString(8)));
                    list.add(f);
                }
            }
            for (Flight f : list) {
                loadSeats(f);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load flights", e);
        }
        return list;
    }

    private void loadSeats(Flight f) throws SQLException {
        try (PreparedStatement ps = db.getConnection().prepareStatement("SELECT id, seat_number, seat_class,"
                + " surcharge, status FROM seats WHERE flight_number = ? ORDER BY id")) {
            ps.setString(1, f.getFlightNumber());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    f.getSeats().add(new Seat(rs.getInt(1), rs.getString(2), SeatClass.valueOf(rs.getString(3)),
                            rs.getDouble(4), SeatStatus.valueOf(rs.getString(5))));
                }
            }
        }
    }

    private static void rollback(Connection c) {
        try {
            c.rollback();
        } catch (SQLException ignored) {
            // nothing more to do
        }
    }

    private static void autoCommit(Connection c) {
        try {
            c.setAutoCommit(true);
        } catch (SQLException ignored) {
            // nothing more to do
        }
    }
}
