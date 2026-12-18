package flightreservation.data;

import flightreservation.business.entity.Aircraft;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Data access for aircraft. */
public class AircraftDAO {
    private final DatabaseManager db = DatabaseManager.getInstance();

    public List<Aircraft> findAll() {
        List<Aircraft> list = new ArrayList<>();
        try (Statement st = db.getConnection().createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT registration, model, rows, seats_per_row FROM aircraft ORDER BY registration")) {
            while (rs.next()) {
                list.add(new Aircraft(rs.getString(1), rs.getString(2), rs.getInt(3), rs.getInt(4)));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load aircraft", e);
        }
        return list;
    }

    /** Loads one aircraft by its registration number. */
    Aircraft findByRegistration(String registration) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT registration, model, rows, seats_per_row FROM aircraft WHERE registration = ?")) {
            ps.setString(1, registration);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Aircraft(rs.getString(1), rs.getString(2), rs.getInt(3), rs.getInt(4)) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load aircraft", e);
        }
    }

    /** True if the aircraft is assigned to a flight that has not yet arrived. */
    public boolean isAssigned(Aircraft a) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT COUNT(*) FROM flights WHERE aircraft = ? AND status <> 'ARRIVED'")) {
            ps.setString(1, a.getRegistrationNumber());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot check aircraft assignment", e);
        }
    }

    public void save(Aircraft a) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("INSERT INTO aircraft VALUES (?,?,?,?)")) {
            ps.setString(1, a.getRegistrationNumber());
            ps.setString(2, a.getModel());
            ps.setInt(3, a.getRows());
            ps.setInt(4, a.getSeatsPerRow());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save aircraft", e);
        }
    }

    public void update(Aircraft a) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "UPDATE aircraft SET model = ?, rows = ?, seats_per_row = ? WHERE registration = ?")) {
            ps.setString(1, a.getModel());
            ps.setInt(2, a.getRows());
            ps.setInt(3, a.getSeatsPerRow());
            ps.setString(4, a.getRegistrationNumber());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update aircraft", e);
        }
    }

    public void delete(Aircraft a) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "DELETE FROM aircraft WHERE registration = ?")) {
            ps.setString(1, a.getRegistrationNumber());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete aircraft", e);
        }
    }
}
