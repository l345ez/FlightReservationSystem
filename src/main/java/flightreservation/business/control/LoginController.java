package flightreservation.business.control;

import flightreservation.business.entity.Role;
import flightreservation.business.entity.User;
import flightreservation.data.UserDAO;

import java.util.function.Consumer;

/** Control class for user authentication and session management. */
public class LoginController {
    private final UserDAO userDAO = new UserDAO();
    private User currentUser;
    private Consumer<User> dashboardOpener = u -> { };

    /** Loads the account and lets the User object check the password. */
    public boolean validateCredentials(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            return false;
        }
        User u = userDAO.findByUsername(username.trim());
        if (u != null && u.checkPassword(password)) {
            currentUser = u;
            return true;
        }
        currentUser = null;
        return false;
    }

    public Role determineRole() {
        if (currentUser == null) {
            throw new IllegalStateException("No user is logged in");
        }
        return currentUser.getRole();
    }

    /** Opens the dashboard of the logged-in user through the callback registered by the login form. */
    public void openDashboard() {
        if (currentUser == null) {
            throw new IllegalStateException("No user is logged in");
        }
        dashboardOpener.accept(currentUser);
    }

    public void logout() {
        currentUser = null;
    }

    public User getCurrentUser() { return currentUser; }

    /** The presentation layer registers how a dashboard is opened, so this class needs no view import. */
    public void setDashboardOpener(Consumer<User> dashboardOpener) { this.dashboardOpener = dashboardOpener; }
}
