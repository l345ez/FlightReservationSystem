package flightreservation.business.entity;

/** A flight agent (employee). */
public class Agent extends User {
    private int employeeId;

    public Agent(int userId, String username, String plainPassword, String name, String email, String phone,
                 int employeeId) {
        super(userId, username, plainPassword, name, email, phone);
        this.employeeId = employeeId;
    }

    @Override
    public Role getRole() {
        return Role.AGENT;
    }

    public int getEmployeeId() { return employeeId; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }
}
