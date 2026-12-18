package flightreservation.presentation;

import flightreservation.business.control.RegistrationController;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Registration of a new customer account (use case Register). */
class RegistrationForm extends View {
    private JCheckBox subscribeBox;
    private final JTextField nameField = new JTextField(20);
    private final JTextField emailField = new JTextField(20);
    private final JTextField phoneField = new JTextField(20);
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final RegistrationController registrationController = new RegistrationController();
    private final LoginForm loginForm;

    RegistrationForm(LoginForm loginForm) {
        super("Register", 460, 400);
        this.loginForm = loginForm;
        build();
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout());
        root.add(heading("Create a customer account"), BorderLayout.NORTH);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        String[] labels = {"Name", "Email", "Phone number", "Username", "Password (min. 6 characters)"};
        javax.swing.JComponent[] fields = {nameField, emailField, phoneField, usernameField, passwordField};
        for (int i = 0; i < labels.length; i++) {
            g.gridx = 0;
            g.gridy = i;
            form.add(new JLabel(labels[i]), g);
            g.gridx = 1;
            form.add(fields[i], g);
        }
        subscribeBox = new JCheckBox("Send me the monthly promotion news", true);
        g.gridx = 1;
        g.gridy = labels.length;
        form.add(subscribeBox, g);
        root.add(form, BorderLayout.CENTER);
        root.add(buttonBar(button("Cancel", e -> frame.dispose()), button("Register", e -> register())),
                BorderLayout.SOUTH);
        frame.setContentPane(root);
    }

    private void register() {
        String name = nameField.getText();
        String email = emailField.getText();
        String phone = phoneField.getText();
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());
        if (!registrationController.validateInput(name, email, phone, username, password)) {
            showError(registrationController.getLastError());
            return;
        }
        if (!registrationController.isUsernameUnique(username)) {
            showError("The username \"" + username.trim() + "\" is already taken. Please choose another one.");
            return;
        }
        registrationController.createCustomerAccount(name, email, phone, username, password, subscribeBox.isSelected());
        showConfirmation("Your account has been created. You can now log in as " + username.trim() + ".");
        loginForm.setUsername(username.trim());
        frame.dispose();
    }
}
