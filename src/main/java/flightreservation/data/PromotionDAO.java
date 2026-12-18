package flightreservation.data;

import flightreservation.business.entity.Promotion;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** Data access for monthly promotions. */
public class PromotionDAO {
    private final DatabaseManager db = DatabaseManager.getInstance();

    private static final String SELECT = "SELECT id, title, text, discount, month, published FROM promotions";

    public List<Promotion> findAll() {
        return query(SELECT + " ORDER BY release_date");
    }

    /** Unpublished promotions whose release date is on or before the given day. */
    public List<Promotion> findDue(LocalDate today) {
        return query(SELECT + " WHERE published = 0 AND release_date <= ? ORDER BY release_date", today.toString());
    }

    public void save(Promotion p) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("INSERT INTO promotions(title, text,"
                + " discount, month, release_date, published) VALUES (?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, p);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    p.setPromotionId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save promotion", e);
        }
    }

    public void update(Promotion p) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("UPDATE promotions SET title = ?, text = ?,"
                + " discount = ?, month = ?, release_date = ?, published = ? WHERE id = ?")) {
            bind(ps, p);
            ps.setInt(7, p.getPromotionId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update promotion", e);
        }
    }

    public void delete(Promotion p) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("DELETE FROM promotions WHERE id = ?")) {
            ps.setInt(1, p.getPromotionId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete promotion", e);
        }
    }

    private void bind(PreparedStatement ps, Promotion p) throws SQLException {
        ps.setString(1, p.getTitle());
        ps.setString(2, p.getText());
        ps.setDouble(3, p.getDiscountPercent());
        ps.setString(4, p.getMonth().toString());
        ps.setString(5, p.getReleaseDate().toString());
        ps.setInt(6, p.isPublished() ? 1 : 0);
    }

    private List<Promotion> query(String sql, Object... args) {
        List<Promotion> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Promotion p = new Promotion(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getDouble(4),
                            YearMonth.parse(rs.getString(5)));
                    p.setPublished(rs.getInt(6) == 1);
                    list.add(p);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load promotions", e);
        }
        return list;
    }
}
