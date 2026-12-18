package flightreservation.data;

import flightreservation.TestDatabaseSupport;
import flightreservation.business.entity.Aircraft;
import flightreservation.business.entity.Airport;
import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Flight;
import flightreservation.business.entity.Promotion;
import flightreservation.business.entity.Route;
import flightreservation.business.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Core DAO CRUD, Constraints & Exception Handling Tests")
class CoreDaoCrudTest extends TestDatabaseSupport {

    @Test
    @DisplayName("DatabaseManager enforces Singleton identity and shares one active SQLite connection")
    void databaseManager_isSingletonAndReturnsSameConnection() {
        DatabaseManager first = DatabaseManager.getInstance();
        DatabaseManager second = DatabaseManager.getInstance();

        assertSame(first, second);
        assertSame(first.getConnection(), second.getConnection());
    }

    @Test
    @DisplayName("UserDAO supports full CRUD and throws DataAccessException on duplicate username")
    void userDao_crudLifecycle_andDuplicateUsernameThrowsDataAccessException() {
        UserDAO userDAO = new UserDAO();

        Customer created = new Customer(0, "leo.zheng", "pass1234", "Leo Zheng",
                "leo.zheng@example.com", "403-555-0188", true);
        userDAO.save(created);
        assertTrue(created.getUserId() > 0);

        User fetched = userDAO.findByUsername("leo.zheng");
        assertNotNull(fetched);
        assertEquals("Leo Zheng", fetched.getName());
        assertTrue(fetched.checkPassword("pass1234"));
        assertFalse(fetched.checkPassword("wrongpass"));

        fetched.setName("Leo Z.");
        userDAO.update(fetched);
        assertEquals("Leo Z.", userDAO.findByUsername("leo.zheng").getName());

        // Duplicate username violates UNIQUE constraint -> wrapped as DataAccessException
        Customer duplicate = new Customer(0, "leo.zheng", "other123", "Duplicate",
                "dup@example.com", "403-555-0199", false);
        assertThrows(DataAccessException.class, () -> userDAO.save(duplicate));

        userDAO.delete(fetched);
        assertNull(userDAO.findByUsername("leo.zheng"));
    }

    @Test
    @DisplayName("AircraftDAO supports CRUD, checks assignment status, and wraps duplicate PK as DataAccessException")
    void aircraftDao_crudLifecycle_andDuplicateRegistrationThrowsDataAccessException() {
        AircraftDAO aircraftDAO = new AircraftDAO();

        Aircraft fresh = new Aircraft("C-FLEO", "Airbus A220-300", 24, 5);
        aircraftDAO.save(fresh);
        assertFalse(aircraftDAO.isAssigned(fresh));
        assertTrue(aircraftDAO.findAll().stream().anyMatch(a -> "C-FLEO".equals(a.getRegistrationNumber())));

        fresh.setModel("Airbus A220-300 Updated");
        aircraftDAO.update(fresh);
        assertEquals("Airbus A220-300 Updated",
                aircraftDAO.findByRegistration("C-FLEO").getModel());

        // Duplicate primary key must throw DataAccessException
        Aircraft duplicate = new Aircraft("C-FLEO", "Duplicate", 10, 4);
        assertThrows(DataAccessException.class, () -> aircraftDAO.save(duplicate));

        aircraftDAO.delete(fresh);
        assertNull(aircraftDAO.findByRegistration("C-FLEO"));
    }

    @Test
    @DisplayName("RouteDAO supports CRUD and enforces SQLite foreign keys via DataAccessException")
    void routeDao_crudLifecycle_andInvalidAirportForeignKeyThrowsDataAccessException() {
        RouteDAO routeDAO = new RouteDAO();

        Airport yvr = new Airport("YVR", "Vancouver International", "Vancouver");
        Airport yhz = new Airport("YHZ", "Halifax Stanfield", "Halifax");
        Route newRoute = new Route(0, yvr, yhz, 4430);
        routeDAO.save(newRoute);
        assertTrue(newRoute.getRouteId() > 0);

        newRoute.setDistanceKm(4450);
        routeDAO.update(newRoute);
        assertEquals(4450, routeDAO.findById(newRoute.getRouteId()).getDistanceKm());

        // Non-existent airport code triggers SQLite FOREIGN KEY constraint -> DataAccessException
        Airport unknown = new Airport("ZZZ", "Unknown Airport", "Nowhere");
        Route invalidRoute = new Route(0, unknown, yhz, 500);
        assertThrows(DataAccessException.class, () -> routeDAO.save(invalidRoute));

        routeDAO.delete(newRoute);
        assertNull(routeDAO.findById(newRoute.getRouteId()));
    }

    @Test
    @DisplayName("FlightDAO atomically saves flight with seats, supports multi-criteria search, and deletes cleanly")
    void flightDao_saveSearchUpdateDelete() {
        FlightDAO flightDAO = new FlightDAO();
        RouteDAO routeDAO = new RouteDAO();
        AircraftDAO aircraftDAO = new AircraftDAO();

        Route route = routeDAO.findAll().get(0);
        Aircraft aircraft = aircraftDAO.findByRegistration("C-FDHC"); // 19 rows x 4 seats = 76 seats
        LocalDateTime dep = LocalDate.now().plusDays(15).atTime(9, 30);
        LocalDateTime arr = dep.plusMinutes(110);

        Flight flight = new Flight("LZ901", "Maple Air", route, aircraft, dep, arr, 249.0);
        flight.createSeats();
        flightDAO.save(flight);

        Flight loaded = flightDAO.findByNumber("LZ901");
        assertNotNull(loaded);
        assertEquals(76, loaded.getSeats().size());
        assertFalse(flightDAO.hasActiveReservations(loaded));

        List<Flight> searchResults = flightDAO.findFlights(
                route.getOrigin().getCode(), route.getDestination().getCode(), dep.toLocalDate(), "Maple");
        assertEquals(1, searchResults.size());
        assertEquals("LZ901", searchResults.get(0).getFlightNumber());

        loaded.setBasePrice(279.0);
        flightDAO.update(loaded);
        assertEquals(279.0, flightDAO.findByNumber("LZ901").getBasePrice(), 0.001);

        flightDAO.delete(loaded);
        assertNull(flightDAO.findByNumber("LZ901"));
    }

    @Test
    @DisplayName("PromotionDAO supports CRUD and filters unpublished due promotions by date")
    void promotionDao_crudAndFindDueByDate() {
        PromotionDAO promotionDAO = new PromotionDAO();

        Promotion summer = new Promotion(0, "Summer Flash", "12% off summer flights.", 12.0,
                YearMonth.of(2028, 7));
        promotionDAO.save(summer);
        assertTrue(summer.getPromotionId() > 0);

        List<Promotion> dueBefore = promotionDAO.findDue(LocalDate.of(2028, 6, 30));
        assertTrue(dueBefore.stream().noneMatch(p -> p.getPromotionId() == summer.getPromotionId()));

        List<Promotion> dueOnRelease = promotionDAO.findDue(LocalDate.of(2028, 7, 1));
        assertTrue(dueOnRelease.stream().anyMatch(p -> p.getPromotionId() == summer.getPromotionId()));

        summer.setTitle("Summer Flash Updated");
        summer.setPublished(true);
        promotionDAO.update(summer);

        List<Promotion> dueAfterPublished = promotionDAO.findDue(LocalDate.of(2028, 7, 1));
        assertTrue(dueAfterPublished.stream().noneMatch(p -> p.getPromotionId() == summer.getPromotionId()));

        promotionDAO.delete(summer);
        assertTrue(promotionDAO.findAll().stream().noneMatch(p -> p.getPromotionId() == summer.getPromotionId()));
    }
}
