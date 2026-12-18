package flightreservation.data;

import flightreservation.business.entity.Admin;
import flightreservation.business.entity.Agent;
import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Promotion;
import flightreservation.business.entity.User;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** Data access for all user accounts (customers, agents, administrators). */
public class UserDAO {
    private final DatabaseManager db = DatabaseManager.getInstance();

    private static final String SELECT =
            "SELECT id, username, password, name, email, phone, role, subscribed, employee_id FROM users";

    public User findByUsername(String username) {
        List<User> list = query(SELECT + " WHERE username = ?", username);
        return list.isEmpty() ? null : list.get(0);
    }

    /** Customers whose name, username or email contains the text (all customers for an empty text). */
    public List<Customer> findCustomers(String text) {
        String like = "%" + (text == null ? "" : text.trim()) + "%";
        List<Customer> list = new ArrayList<>();
        for (User u : query(SELECT + " WHERE role = 'CUSTOMER' AND (name LIKE ? OR username LIKE ? OR email LIKE ?)"
                + " ORDER BY name", like, like, like)) {
            list.add((Customer) u);
        }
        return list;
    }

    public List<User> findEmployees() {
        return query(SELECT + " WHERE role IN ('AGENT','ADMIN') ORDER BY role, name");
    }

    public List<Customer> findSubscribers() {
        List<Customer> list = new ArrayList<>();
        for (User u : query(SELECT + " WHERE role = 'CUSTOMER' AND subscribed = 1")) {
            list.add((Customer) u);
        }
        return list;
    }

    public void save(User u) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("INSERT INTO users(username, password, name,"
                + " email, phone, role, subscribed, employee_id) VALUES (?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, u);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    u.setUserId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save user", e);
        }
    }

    /** Updates the account. For customers the news inbox is stored as well. */
    public void update(User u) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("UPDATE users SET username = ?, password = ?,"
                + " name = ?, email = ?, phone = ?, role = ?, subscribed = ?, employee_id = ? WHERE id = ?")) {
            bind(ps, u);
            ps.setInt(9, u.getUserId());
            ps.executeUpdate();
            if (u instanceof Customer) {
                try (PreparedStatement in = db.getConnection().prepareStatement(
                        "INSERT OR IGNORE INTO inbox(customer_id, promotion_id) VALUES (?,?)")) {
                    for (Promotion p : ((Customer) u).getInbox()) {
                        in.setInt(1, u.getUserId());
                        in.setInt(2, p.getPromotionId());
                        in.executeUpdate();
                    }
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update user", e);
        }
    }

    public void delete(User u) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("DELETE FROM users WHERE id = ?")) {
            ps.setInt(1, u.getUserId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete user", e);
        }
    }

    // ------------------------------------------------------------------ helpers

    private void bind(PreparedStatement ps, User u) throws SQLException {
        ps.setString(1, u.getUsername());
        ps.setString(2, u.getPasswordHash());
        ps.setString(3, u.getName());
        ps.setString(4, u.getEmail());
        ps.setString(5, u.getPhone());
        ps.setString(6, u.getRole().name());
        ps.setInt(7, u instanceof Customer && ((Customer) u).isSubscribed() ? 1 : 0);
        if (u instanceof Agent) {
            ps.setInt(8, ((Agent) u).getEmployeeId());
        } else if (u instanceof Admin) {
            ps.setInt(8, ((Admin) u).getEmployeeId());
        } else {
            ps.setNull(8, java.sql.Types.INTEGER);
        }
    }

    private List<User> query(String sql, Object... args) {
        List<User> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
            for (User u : list) {
                if (u instanceof Customer) {
                    loadInbox((Customer) u);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load users", e);
        }
        return list;
    }

    private User map(ResultSet rs) throws SQLException {
        int id = rs.getInt(1);
        String username = rs.getString(2);
        String name = rs.getString(4);
        String email = rs.getString(5);
        String phone = rs.getString(6);
        User u;
        switch (rs.getString(7)) {
            case "ADMIN":
                u = new Admin(id, username, null, name, email, phone, rs.getInt(9));
                break;
            case "AGENT":
                u = new Agent(id, username, null, name, email, phone, rs.getInt(9));
                break;
            default:
                u = new Customer(id, username, null, name, email, phone, rs.getInt(8) == 1);
        }
        u.setPasswordHash(rs.getString(3));
        return u;
    }

    private void loadInbox(Customer c) throws SQLException {
        try (PreparedStatement ps = db.getConnection().prepareStatement("SELECT p.id, p.title, p.text, p.discount,"
                + " p.month, p.published FROM inbox i JOIN promotions p ON i.promotion_id = p.id"
                + " WHERE i.customer_id = ? ORDER BY p.release_date DESC")) {
            ps.setInt(1, c.getUserId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Promotion p = new Promotion(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getDouble(4),
                            YearMonth.parse(rs.getString(5)));
                    p.setPublished(rs.getInt(6) == 1);
                    c.getInbox().add(p);
                }
            }
        }
    }
}
