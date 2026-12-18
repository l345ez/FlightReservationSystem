package flightreservation.business.entity;

/** A system administrator (employee). */
public class Admin extends User {
    private int employeeId;

    public Admin(int userId, String username, String plainPassword, String name, String email, String phone,
                 int employeeId) {
        super(userId, username, plainPassword, name, email, phone);
        this.employeeId = employeeId;
    }

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    public int getEmployeeId() { return employeeId; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }
}
