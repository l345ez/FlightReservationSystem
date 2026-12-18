package flightreservation.business.control;

import flightreservation.business.entity.Customer;
import flightreservation.data.UserDAO;

import java.util.List;

/** Control class of the use case Manage customers (used by agents and administrators). */
public class CustomerController {
    /** Temporary password given to profiles that an agent creates for callers. */
    public static final String TEMPORARY_PASSWORD = "welcome1";

    private final UserDAO userDAO = new UserDAO();
    private final ReservationController reservationController = new ReservationController();
    private Customer selectedCustomer;

    public List<Customer> searchCustomers(String text) {
        return userDAO.findCustomers(text);
    }

    public void selectCustomer(Customer c) {
        selectedCustomer = c;
    }

    /** Creates a profile with a generated username and the temporary password. */
    public Customer createCustomerProfile(String name, String email, String phone) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Please enter a name.");
        }
        String base = name.trim().toLowerCase().replaceAll("[^a-z ]", "").replaceAll("\\s+", ".");
        String username = base.isEmpty() ? "customer" : base;
        int n = 1;
        while (userDAO.findByUsername(username) != null) {
            username = base + (++n);
        }
        Customer c = new Customer(0, username, TEMPORARY_PASSWORD, name.trim(), email == null ? "" : email.trim(),
                phone == null ? "" : phone.trim(), false);
        userDAO.save(c);
        selectedCustomer = c;
        return c;
    }

    public void updateCustomerProfile(Customer c) {
        userDAO.update(c);
    }

    /** Refuses to delete a customer who still has upcoming reservations. */
    public boolean deleteCustomerProfile(Customer c) {
        boolean upcoming = reservationController.listReservations(c).stream()
                .anyMatch(r -> r.getStatus().name().equals("CONFIRMED") || r.getStatus().name().equals("PENDING"));
        if (upcoming) {
            return false;
        }
        userDAO.delete(c);
        if (selectedCustomer != null && selectedCustomer.getUserId() == c.getUserId()) {
            selectedCustomer = null;
        }
        return true;
    }

    public Customer getSelectedCustomer() { return selectedCustomer; }
}
