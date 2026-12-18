package flightreservation.presentation;

import flightreservation.business.control.LoginController;
import flightreservation.business.entity.Role;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/** Start screen: choose the role (customer, flight agent, system administrator) and log in. */
class LoginForm extends View {
    private JTextField usernameField;
    private JPasswordField passwordField;
    private final JToggleButton customerButton = new JToggleButton("Customer", true);
    private final JToggleButton agentButton = new JToggleButton("Flight Agent");
    private final JToggleButton adminButton = new JToggleButton("System Administrator");
    private JButton registerButton;
    private final LoginController loginController = new LoginController();

    LoginForm() {
        super("Login", 520, 420);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        build();
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout());
        JLabel title = heading("Flight Reservation System");
        root.add(title, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridBagLayout());
        center.setBorder(BorderFactory.createEmptyBorder(6, 20, 6, 20));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 5, 5, 5);
        g.fill = GridBagConstraints.HORIZONTAL;

        JPanel roles = new JPanel(new GridLayout(1, 3, 6, 0));
        roles.setBorder(BorderFactory.createTitledBorder("Run the program as"));
        ButtonGroup group = new ButtonGroup();
        for (JToggleButton b : new JToggleButton[] {customerButton, agentButton, adminButton}) {
            group.add(b);
            roles.add(b);
            b.addActionListener(e -> registerButton.setEnabled(customerButton.isSelected()));
        }
        g.gridx = 0;
        g.gridy = 0;
        g.gridwidth = 2;
        center.add(roles, g);

        g.gridwidth = 1;
        g.gridy = 1;
        center.add(new JLabel("Username"), g);
        usernameField = new JTextField(18);
        g.gridx = 1;
        center.add(usernameField, g);
        g.gridx = 0;
        g.gridy = 2;
        center.add(new JLabel("Password"), g);
        passwordField = new JPasswordField(18);
        g.gridx = 1;
        center.add(passwordField, g);

        JLabel hint = new JLabel("<html><small>Demo accounts: customer sarah.k / sarah123, agent tom.w / tom123,"
                + " administrator lisa.a / admin123</small></html>");
        g.gridx = 0;
        g.gridy = 3;
        g.gridwidth = 2;
        center.add(hint, g);
        root.add(center, BorderLayout.CENTER);

        JButton loginButton = button("Log in", e -> login());
        registerButton = button("Register as new customer", e -> new RegistrationForm(this).display());
        root.add(buttonBar(registerButton, loginButton), BorderLayout.SOUTH);
        frame.getRootPane().setDefaultButton(loginButton);
        frame.setContentPane(root);
    }

    @Override
    public void display() {
        passwordField.setText("");
        super.display();
        usernameField.requestFocusInWindow();
    }

    private Role selectedRole() {
        if (agentButton.isSelected()) {
            return Role.AGENT;
        }
        return adminButton.isSelected() ? Role.ADMIN : Role.CUSTOMER;
    }

    private void login() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());
        if (!loginController.validateCredentials(username, password)) {
            showError("Wrong username or password. Please try again.");
            passwordField.setText("");
            return;
        }
        if (loginController.determineRole() != selectedRole()) {
            showError("This account is not a " + label(selectedRole()) + " account.");
            loginController.logout();
            return;
        }
        loginController.setDashboardOpener(user -> new Dashboard(user, loginController, this).display(user.getRole()));
        loginController.openDashboard();
        frame.setVisible(false);
    }

    void setUsername(String username) {
        usernameField.setText(username);
    }

    static String label(Role role) {
        switch (role) {
            case AGENT:
                return "flight agent";
            case ADMIN:
                return "system administrator";
            default:
                return "customer";
        }
    }
}
