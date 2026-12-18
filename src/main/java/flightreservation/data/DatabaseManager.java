package flightreservation.data;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

/**
 * Singleton that owns the single SQLite connection of the application.
 * All DAOs obtain the connection through {@link #getInstance()}.
 */
public class DatabaseManager {
    private static DatabaseManager instance;
    private Connection connection;

    private DatabaseManager() {
        try {
            String file = System.getProperty("frs.db", "flightreservation.db");
            connection = DriverManager.getConnection("jdbc:sqlite:" + file);
            try (Statement st = connection.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot open the SQLite database: " + e.getMessage(), e);
        }
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    public Connection getConnection() {
        return connection;
    }

    /**
     * Closes the active SQLite connection and resets the Singleton instance.
     * Primarily used by automated tests to isolate each test run against a fresh database file.
     */
    public static synchronized void reset() {
        if (instance != null) {
            try {
                if (instance.connection != null && !instance.connection.isClosed()) {
                    instance.connection.close();
                }
            } catch (SQLException ignored) {
                // best-effort cleanup during reset
            }
            instance = null;
        }
    }

    /** Creates the tables if they do not exist and loads demo data into an empty database. */
    public void initSchema() {
        String[] ddl = {
            "CREATE TABLE IF NOT EXISTS users (id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT NOT NULL UNIQUE,"
                + " password TEXT NOT NULL, name TEXT NOT NULL, email TEXT, phone TEXT, role TEXT NOT NULL,"
                + " subscribed INTEGER NOT NULL DEFAULT 0, employee_id INTEGER)",
            "CREATE TABLE IF NOT EXISTS airports (code TEXT PRIMARY KEY, name TEXT NOT NULL, city TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS routes (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " origin TEXT NOT NULL REFERENCES airports(code), destination TEXT NOT NULL REFERENCES airports(code),"
                + " distance_km INTEGER NOT NULL, UNIQUE(origin, destination))",
            "CREATE TABLE IF NOT EXISTS aircraft (registration TEXT PRIMARY KEY, model TEXT NOT NULL,"
                + " rows INTEGER NOT NULL, seats_per_row INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS flights (flight_number TEXT PRIMARY KEY, airline TEXT NOT NULL,"
                + " route_id INTEGER NOT NULL REFERENCES routes(id), aircraft TEXT NOT NULL REFERENCES aircraft(registration),"
                + " departure TEXT NOT NULL, arrival TEXT NOT NULL, base_price REAL NOT NULL, status TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS seats (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " flight_number TEXT NOT NULL REFERENCES flights(flight_number) ON DELETE CASCADE ON UPDATE CASCADE,"
                + " seat_number TEXT NOT NULL, seat_class TEXT NOT NULL, surcharge REAL NOT NULL, status TEXT NOT NULL,"
                + " UNIQUE(flight_number, seat_number))",
            "CREATE TABLE IF NOT EXISTS reservations (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " customer_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,"
                + " flight_number TEXT NOT NULL REFERENCES flights(flight_number) ON DELETE CASCADE ON UPDATE CASCADE,"
                + " seat_number TEXT NOT NULL, passenger_name TEXT NOT NULL, total_price REAL NOT NULL,"
                + " status TEXT NOT NULL, created_at TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS confirmations (confirmation_number TEXT PRIMARY KEY,"
                + " reservation_id INTEGER NOT NULL REFERENCES reservations(id) ON DELETE CASCADE, issued_at TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS payments (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " reservation_id INTEGER NOT NULL REFERENCES reservations(id) ON DELETE CASCADE, amount REAL NOT NULL,"
                + " type TEXT NOT NULL, card_holder TEXT, card_last_four TEXT, timestamp TEXT NOT NULL, status TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS promotions (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL,"
                + " text TEXT NOT NULL, discount REAL NOT NULL, month TEXT NOT NULL, release_date TEXT NOT NULL,"
                + " published INTEGER NOT NULL DEFAULT 0)",
            "CREATE TABLE IF NOT EXISTS inbox (customer_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,"
                + " promotion_id INTEGER NOT NULL REFERENCES promotions(id) ON DELETE CASCADE,"
                + " PRIMARY KEY(customer_id, promotion_id))",
        };
        try (Statement st = connection.createStatement()) {
            for (String sql : ddl) {
                st.execute(sql);
            }
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    seedDemoData();
                }
            }
            // a payment that was interrupted by closing the program leaves a pending reservation and a held seat
            st.executeUpdate("UPDATE seats SET status = 'AVAILABLE' WHERE status = 'HELD'");
            st.executeUpdate("UPDATE reservations SET status = 'CANCELLED' WHERE status = 'PENDING'");
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot create the database schema: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ demo data

    private void seedDemoData() throws SQLException {
        connection.setAutoCommit(false);
        try {
            insertUser("lisa.a", "admin123", "Lisa Admin", "lisa@frs.ca", "403-555-0100", "ADMIN", false, 1001);
            insertUser("tom.w", "tom123", "Tom Weber", "tom@frs.ca", "403-555-0110", "AGENT", false, 1002);
            insertUser("sarah.k", "sarah123", "Sarah Klein", "sarah.klein@mail.ca", "403-555-0123", "CUSTOMER", true, null);
            insertUser("mark.b", "mark123", "Mark Brown", "mark.brown@mail.ca", "587-555-0142", "CUSTOMER", false, null);

            String[][] airports = {
                {"YYC", "Calgary International", "Calgary"}, {"YVR", "Vancouver International", "Vancouver"},
                {"YYZ", "Toronto Pearson", "Toronto"}, {"YUL", "Montreal Trudeau", "Montreal"},
                {"YEG", "Edmonton International", "Edmonton"}, {"YWG", "Winnipeg Richardson", "Winnipeg"},
                {"YOW", "Ottawa Macdonald-Cartier", "Ottawa"}, {"YHZ", "Halifax Stanfield", "Halifax"},
            };
            for (String[] a : airports) {
                exec("INSERT INTO airports(code, name, city) VALUES (?,?,?)", a[0], a[1], a[2]);
            }
            Object[][] routes = {
                {"YYC", "YVR", 690}, {"YVR", "YYC", 690}, {"YYC", "YYZ", 2700}, {"YYZ", "YYC", 2700},
                {"YYC", "YUL", 3000}, {"YEG", "YVR", 820}, {"YYZ", "YHZ", 1290}, {"YYC", "YWG", 1190},
            };
            for (Object[] r : routes) {
                exec("INSERT INTO routes(origin, destination, distance_km) VALUES (?,?,?)", r[0], r[1], r[2]);
            }
            exec("INSERT INTO aircraft VALUES (?,?,?,?)", "C-FWSA", "Boeing 737-800", 30, 6);
            exec("INSERT INTO aircraft VALUES (?,?,?,?)", "C-GACA", "Airbus A320", 25, 6);
            exec("INSERT INTO aircraft VALUES (?,?,?,?)", "C-FDHC", "De Havilland Dash 8-400", 19, 4);

            LocalDate d = LocalDate.now();
            // flight number, airline, route id, aircraft, day offset, hh, mm, duration min, price
            Object[][] flights = {
                {"WS123", "WestJet", 1, "C-FWSA", 3, 8, 0, 95, 189.0},
                {"AC215", "Air Canada", 1, "C-GACA", 3, 13, 30, 95, 205.0},
                {"WS124", "WestJet", 2, "C-FWSA", 5, 17, 0, 95, 179.0},
                {"WS651", "WestJet", 3, "C-FWSA", 4, 7, 15, 240, 329.0},
                {"AC132", "Air Canada", 4, "C-GACA", 8, 9, 0, 255, 349.0},
                {"AC871", "Air Canada", 5, "C-GACA", 6, 6, 45, 265, 389.0},
                {"WS3115", "WestJet", 6, "C-FDHC", 2, 11, 0, 90, 159.0},
                {"AC604", "Air Canada", 7, "C-GACA", 10, 16, 20, 125, 219.0},
                {"WS3301", "WestJet", 8, "C-FDHC", 7, 12, 0, 120, 199.0},
                {"WS100", "WestJet", 1, "C-FWSA", -12, 8, 0, 95, 189.0},
            };
            for (Object[] f : flights) {
                LocalDateTime dep = d.plusDays((Integer) f[4]).atTime((Integer) f[5], (Integer) f[6]);
                LocalDateTime arr = dep.plusMinutes((Integer) f[7]);
                String status = dep.isBefore(LocalDateTime.now()) ? "ARRIVED" : "SCHEDULED";
                exec("INSERT INTO flights VALUES (?,?,?,?,?,?,?,?)", f[0], f[1], f[2], f[3], dep.toString(),
                        arr.toString(), f[8], status);
                int rows;
                int perRow;
                try (PreparedStatement ps = connection.prepareStatement(
                        "SELECT rows, seats_per_row FROM aircraft WHERE registration = ?")) {
                    ps.setString(1, (String) f[3]);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        rows = rs.getInt(1);
                        perRow = rs.getInt(2);
                    }
                }
                for (int row = 1; row <= rows; row++) {
                    for (int c = 0; c < perRow; c++) {
                        boolean business = row <= 4;
                        exec("INSERT INTO seats(flight_number, seat_number, seat_class, surcharge, status) VALUES (?,?,?,?,?)",
                                f[0], row + String.valueOf((char) ('A' + c)), business ? "BUSINESS" : "ECONOMY",
                                business ? 40.0 : 0.0, "AVAILABLE");
                    }
                }
            }
            // a few seats already taken by other passengers
            for (String s : new String[] {"1A", "1B", "7C", "7D", "12A", "15F", "20B"}) {
                exec("UPDATE seats SET status = 'BOOKED' WHERE flight_number = 'WS123' AND seat_number = ?", s);
            }
            // a completed trip in Sarah's booking history
            LocalDateTime past = d.minusDays(20).atTime(10, 0);
            exec("UPDATE seats SET status = 'BOOKED' WHERE flight_number = 'WS100' AND seat_number = '14C'");
            exec("INSERT INTO reservations(customer_id, flight_number, seat_number, passenger_name, total_price, status,"
                    + " created_at) VALUES (3, 'WS100', '14C', 'Sarah Klein', 189.0, 'COMPLETED', ?)", past.toString());
            exec("INSERT INTO confirmations VALUES ('FR-" + past.getYear() + "-00001', 1, ?)", past.toString());
            exec("INSERT INTO payments(reservation_id, amount, type, card_holder, card_last_four, timestamp, status)"
                    + " VALUES (1, 189.0, 'PAYMENT', 'Sarah Klein', '4242', ?, 'APPROVED')", past.toString());

            YearMonth now = YearMonth.now();
            insertPromotion("Welcome Deals", "Book any domestic flight this month and save on your fare.", 10,
                    now, false);
            insertPromotion("Winter Sale", "Escape the cold: discounted fares on all routes to Vancouver.", 15,
                    now.plusMonths(1), false);
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private void insertUser(String username, String plainPassword, String name, String email, String phone,
                            String role, boolean subscribed, Integer employeeId) throws SQLException {
        String hash = new flightreservation.business.entity.Customer(0, username, plainPassword, name, email, phone,
                false).getPasswordHash();
        exec("INSERT INTO users(username, password, name, email, phone, role, subscribed, employee_id)"
                + " VALUES (?,?,?,?,?,?,?,?)", username, hash, name, email, phone, role, subscribed ? 1 : 0, employeeId);
    }

    private void insertPromotion(String title, String text, double discount, YearMonth month, boolean published)
            throws SQLException {
        exec("INSERT INTO promotions(title, text, discount, month, release_date, published) VALUES (?,?,?,?,?,?)",
                title, text, discount, month.toString(), month.atDay(1).toString(), published ? 1 : 0);
    }

    private void exec(String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            ps.executeUpdate();
        }
    }
}
