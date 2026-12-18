package flightreservation.business.control;

import flightreservation.business.entity.Admin;
import flightreservation.business.entity.Agent;
import flightreservation.business.entity.Role;
import flightreservation.business.entity.User;
import flightreservation.data.UserDAO;

import java.util.List;

/** Control class of the use case Manage employee accounts. */
public class EmployeeController {
    private final UserDAO userDAO = new UserDAO();

    public List<User> listEmployees() {
        return userDAO.findEmployees();
    }

    public boolean validateInput(String name, String username, String password) {
        return name != null && !name.isBlank() && username != null && !username.isBlank() && !username.contains(" ")
                && password != null && password.length() >= 6 && userDAO.findByUsername(username.trim()) == null;
    }

    public User createEmployee(String name, String username, String password, Role role) {
        int employeeId = 1000 + listEmployees().size() + 1;
        User u = role == Role.ADMIN
                ? new Admin(0, username.trim(), password, name.trim(), "", "", employeeId)
                : new Agent(0, username.trim(), password, name.trim(), "", "", employeeId);
        userDAO.save(u);
        if (u instanceof Admin) {
            ((Admin) u).setEmployeeId(1000 + u.getUserId());
        } else {
            ((Agent) u).setEmployeeId(1000 + u.getUserId());
        }
        userDAO.update(u);
        return u;
    }

    public void updateEmployee(User u) {
        userDAO.update(u);
    }

    /** Refuses to delete the logged-in administrator, so that at least one administrator always exists. */
    public boolean deleteEmployee(User u, User current) {
        if (u == null || (current != null && u.getUserId() == current.getUserId())) {
            return false;
        }
        if (u.getRole() == Role.ADMIN) {
            long admins = listEmployees().stream().filter(e -> e.getRole() == Role.ADMIN).count();
            if (admins <= 1) {
                return false;
            }
        }
        userDAO.delete(u);
        return true;
    }
}
