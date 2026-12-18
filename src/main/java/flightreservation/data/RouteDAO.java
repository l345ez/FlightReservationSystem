package flightreservation.data;

import flightreservation.business.entity.Airport;
import flightreservation.business.entity.Route;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Data access for routes and the airports they connect. */
public class RouteDAO {
    private final DatabaseManager db = DatabaseManager.getInstance();

    private static final String SELECT = "SELECT r.id, r.distance_km, o.code, o.name, o.city, d.code, d.name, d.city"
            + " FROM routes r JOIN airports o ON r.origin = o.code JOIN airports d ON r.destination = d.code";

    public List<Route> findAll() {
        List<Route> list = new ArrayList<>();
        try (Statement st = db.getConnection().createStatement();
             ResultSet rs = st.executeQuery(SELECT + " ORDER BY o.city, d.city")) {
            while (rs.next()) {
                list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load routes", e);
        }
        return list;
    }

    /** Loads one route by its id. */
    Route findById(int id) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(SELECT + " WHERE r.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load route", e);
        }
    }

    public List<Airport> findAirports() {
        List<Airport> list = new ArrayList<>();
        try (Statement st = db.getConnection().createStatement();
             ResultSet rs = st.executeQuery("SELECT code, name, city FROM airports ORDER BY city")) {
            while (rs.next()) {
                list.add(new Airport(rs.getString(1), rs.getString(2), rs.getString(3)));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load airports", e);
        }
        return list;
    }

    public boolean isUsedByFlight(Route r) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT COUNT(*) FROM flights WHERE route_id = ?")) {
            ps.setInt(1, r.getRouteId());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot check route usage", e);
        }
    }

    public void save(Route r) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT INTO routes(origin, destination, distance_km) VALUES (?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, r.getOrigin().getCode());
            ps.setString(2, r.getDestination().getCode());
            ps.setInt(3, r.getDistanceKm());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    r.setRouteId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save route", e);
        }
    }

    public void update(Route r) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "UPDATE routes SET origin = ?, destination = ?, distance_km = ? WHERE id = ?")) {
            ps.setString(1, r.getOrigin().getCode());
            ps.setString(2, r.getDestination().getCode());
            ps.setInt(3, r.getDistanceKm());
            ps.setInt(4, r.getRouteId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update route", e);
        }
    }

    public void delete(Route r) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("DELETE FROM routes WHERE id = ?")) {
            ps.setInt(1, r.getRouteId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete route", e);
        }
    }

    private Route map(ResultSet rs) throws SQLException {
        Airport o = new Airport(rs.getString(3), rs.getString(4), rs.getString(5));
        Airport d = new Airport(rs.getString(6), rs.getString(7), rs.getString(8));
        return new Route(rs.getInt(1), o, d, rs.getInt(2));
    }
}
