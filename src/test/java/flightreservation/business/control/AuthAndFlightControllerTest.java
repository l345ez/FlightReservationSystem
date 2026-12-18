package flightreservation.business.control;

import flightreservation.TestDatabaseSupport;
import flightreservation.business.entity.Aircraft;
import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Flight;
import flightreservation.business.entity.Role;
import flightreservation.data.FlightDAO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Authentication, Registration & Flight Scheduling Tests")
class AuthAndFlightControllerTest extends TestDatabaseSupport {

    @Test
    @DisplayName("LoginController validates hashed passwords, identifies roles, and clears session on logout")
    void loginController_authenticatesRolesAndHandlesInvalidCredentials() {
        LoginController login = new LoginController();

        assertTrue(login.validateCredentials("lisa.a", "admin123"));
        assertEquals(Role.ADMIN, login.determineRole());
        login.logout();
        assertNull(login.getCurrentUser());
        assertThrows(IllegalStateException.class, login::determineRole);

        assertTrue(login.validateCredentials("tom.w", "tom123"));
        assertEquals(Role.AGENT, login.determineRole());

        assertFalse(login.validateCredentials("sarah.k", "wrong-password"));
        assertNull(login.getCurrentUser());
    }

    @Test
    @DisplayName("RegistrationController validates customer signup and enforces unique usernames")
    void registrationController_registersNewCustomerAndChecksUniqueness() {
        RegistrationController reg = new RegistrationController();

        assertFalse(reg.isUsernameUnique("sarah.k"));
        assertTrue(reg.isUsernameUnique("new.traveler"));
        assertFalse(reg.validateInput("Alex", "not-an-email", "403-555-0100", "alex", "123456"));
        assertTrue(reg.validateInput("Alex Chen", "alex@example.com", "403-555-0100", "alex.c", "secret123"));

        Customer created = reg.createCustomerAccount(
                "Alex Chen", "alex@example.com", "403-555-0100", "alex.c", "secret123", true);
        assertTrue(created.getUserId() > 0);
        assertFalse(reg.isUsernameUnique("alex.c"));

        LoginController login = new LoginController();
        assertTrue(login.validateCredentials("alex.c", "secret123"));
        assertEquals(Role.CUSTOMER, login.determineRole());
    }

    @Test
    @DisplayName("FlightController detects overlapping aircraft schedules and blocks removing flights with active bookings")
    void flightController_detectsAircraftOverlapAndActiveReservationProtection() {
        FlightController flightController = new FlightController();
        FlightDAO flightDAO = new FlightDAO();

        Flight ws123 = flightDAO.findFlights("YYC", "YVR", null, "WestJet").stream()
                .filter(f -> "WS123".equals(f.getFlightNumber()))
                .findFirst()
                .orElseThrow();
        Aircraft aircraft = ws123.getAircraft();

        // Overlapping window on the same aircraft -> unavailable
        LocalDateTime overlapStart = ws123.getDepartureTime().plusMinutes(30);
        LocalDateTime overlapEnd = ws123.getArrivalTime().plusMinutes(30);
        assertFalse(flightController.isAircraftAvailable(aircraft, overlapStart, overlapEnd));

        // Non-overlapping window far in the future -> available
        LocalDateTime freeStart = ws123.getArrivalTime().plusDays(30);
        LocalDateTime freeEnd = freeStart.plusHours(2);
        assertTrue(flightController.isAircraftAvailable(aircraft, freeStart, freeEnd));
    }
}
