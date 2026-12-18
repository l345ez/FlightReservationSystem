package flightreservation.presentation;

import flightreservation.business.control.EmployeeController;
import flightreservation.business.entity.Admin;
import flightreservation.business.entity.Agent;
import flightreservation.business.entity.Role;
import flightreservation.business.entity.User;

import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/** Employee accounts of agents and administrators (use case Manage employee accounts). */
class EmployeeManagementView extends View {
    private JTable employeeTable;
    private final EmployeeController employeeController = new EmployeeController();
    private final User currentUser;
    private List<User> employees = new ArrayList<>();

    EmployeeManagementView(User currentUser) {
        super("Employee accounts", 820, 420);
        this.currentUser = currentUser;
        employeeTable = table("Employee ID", "Name", "Username", "Role", "Email", "Phone");
        frame.add(heading("Employee accounts"), BorderLayout.NORTH);
        frame.add(new JScrollPane(employeeTable), BorderLayout.CENTER);
        frame.add(buttonBar(button("Add employee", e -> add()), button("Edit", e -> edit()),
                button("Delete", e -> delete()), button("Close", e -> frame.dispose())), BorderLayout.SOUTH);
        reload();
    }

    private void reload() {
        employees = employeeController.listEmployees();
        model(employeeTable).setRowCount(0);
        for (User u : employees) {
            int id = u instanceof Agent ? ((Agent) u).getEmployeeId() : ((Admin) u).getEmployeeId();
            model(employeeTable).addRow(new Object[] {id, u.getName(), u.getUsername(), u.getRole(), u.getEmail(),
                u.getPhone()});
        }
    }

    private void add() {
        JTextField name = new JTextField();
        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField();
        JComboBox<Role> role = new JComboBox<>(new Role[] {Role.AGENT, Role.ADMIN});
        JTextField email = new JTextField();
        JTextField phone = new JTextField();
        Object[] form = {"Name", name, "Username", username, "Initial password (min. 6 characters)", password, "Role",
            role, "Email", email, "Phone number", phone};
        if (JOptionPane.showConfirmDialog(frame, form, "New employee", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
            return;
        }
        String pw = new String(password.getPassword());
        if (!employeeController.validateInput(name.getText(), username.getText(), pw)) {
            showError("Please enter a name, an unused username without spaces and a password of at least 6 characters.");
            return;
        }
        User u = employeeController.createEmployee(name.getText(), username.getText(), pw,
                (Role) role.getSelectedItem());
        u.setEmail(email.getText().trim());
        u.setPhone(phone.getText().trim());
        employeeController.updateEmployee(u);
        reload();
        showConfirmation("The employee account has been created.");
    }

    private void edit() {
        int i = selectedIndex(employeeTable);
        if (i < 0) {
            showError("Please select an employee first.");
            return;
        }
        User u = employees.get(i);
        JTextField name = new JTextField(u.getName());
        JTextField email = new JTextField(u.getEmail());
        JTextField phone = new JTextField(u.getPhone());
        Object[] form = {"Name", name, "Email", email, "Phone number", phone};
        if (JOptionPane.showConfirmDialog(frame, form, "Edit " + u.getUsername(), JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
            return;
        }
        if (name.getText().isBlank()) {
            showError("The name must not be empty.");
            return;
        }
        u.setName(name.getText().trim());
        u.setEmail(email.getText().trim());
        u.setPhone(phone.getText().trim());
        employeeController.updateEmployee(u);
        reload();
    }

    private void delete() {
        int i = selectedIndex(employeeTable);
        if (i < 0) {
            showError("Please select an employee first.");
            return;
        }
        User u = employees.get(i);
        if (JOptionPane.showConfirmDialog(frame, "Delete the account of " + u.getName() + "?", "Delete employee",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        if (!employeeController.deleteEmployee(u, currentUser)) {
            showError("You cannot delete your own account or the last administrator account.");
            return;
        }
        reload();
    }
}
