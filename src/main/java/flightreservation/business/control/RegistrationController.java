package flightreservation.business.control;

import flightreservation.business.entity.Customer;
import flightreservation.data.UserDAO;

import java.util.regex.Pattern;

/** Control class of the use case Register. */
public class RegistrationController {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE = Pattern.compile("^[0-9 +()-]{7,20}$");

    private final UserDAO userDAO = new UserDAO();
    private String lastError = "";

    public boolean validateInput(String name, String email, String phone, String username, String password) {
        if (name == null || name.isBlank()) {
            return fail("Please enter your name.");
        }
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            return fail("Please enter a valid email address.");
        }
        if (phone == null || !PHONE.matcher(phone.trim()).matches()) {
            return fail("Please enter a valid phone number.");
        }
        if (username == null || username.isBlank() || username.contains(" ")) {
            return fail("The username must not be empty or contain spaces.");
        }
        if (password == null || password.length() < 6) {
            return fail("The password must have at least 6 characters.");
        }
        lastError = "";
        return true;
    }

    public boolean isUsernameUnique(String username) {
        return userDAO.findByUsername(username.trim()) == null;
    }

    public Customer createCustomerAccount(String name, String email, String phone, String username, String password,
                                          boolean subscribed) {
        Customer c = new Customer(0, username.trim(), password, name.trim(), email.trim(), phone.trim(), subscribed);
        userDAO.save(c);
        return c;
    }

    public String getLastError() { return lastError; }

    private boolean fail(String message) {
        lastError = message;
        return false;
    }
}
