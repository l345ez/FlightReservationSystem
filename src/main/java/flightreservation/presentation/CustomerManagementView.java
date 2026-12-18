package flightreservation.presentation;

import flightreservation.business.control.CustomerController;
import flightreservation.business.entity.Customer;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.List;

/**
 * Customer management for agents and administrators (use case Manage customers). After selecting a
 * customer, the agent can book, manage reservations and see payment records on the customer's behalf.
 */
class CustomerManagementView extends View {
    private JTextField searchField = new JTextField(16);
    private final DefaultListModel<Customer> listModel = new DefaultListModel<>();
    private final JList<Customer> customerList = new JList<>(listModel);
    private final JLabel usernameLabel = new JLabel("-");
    private final JTextField nameField = new JTextField(18);
    private final JTextField emailField = new JTextField(18);
    private final JTextField phoneField = new JTextField(18);
    private final JCheckBox subscribedBox = new JCheckBox("Receives the monthly promotion news");
    private final CustomerController customerController = new CustomerController();

    CustomerManagementView() {
        super("Manage customers", 900, 480);
        build();
        displayCustomerList(customerController.searchCustomers(""));
    }

    private void build() {
        JPanel left = new JPanel(new BorderLayout());
        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT));
        search.add(searchField);
        search.add(button("Search", e -> displayCustomerList(customerController.searchCustomers(searchField.getText()))));
        left.add(search, BorderLayout.NORTH);
        left.add(new JScrollPane(customerList), BorderLayout.CENTER);
        left.add(buttonBar(button("New customer", e -> newCustomer())), BorderLayout.SOUTH);
        customerList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && customerList.getSelectedValue() != null) {
                customerController.selectCustomer(customerList.getSelectedValue());
                displayCustomerProfile(customerList.getSelectedValue());
            }
        });

        JPanel profile = new JPanel(new GridBagLayout());
        profile.setBorder(BorderFactory.createTitledBorder("Customer profile"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.fill = GridBagConstraints.HORIZONTAL;
        String[] labels = {"Username", "Name", "Email", "Phone number"};
        javax.swing.JComponent[] fields = {usernameLabel, nameField, emailField, phoneField};
        for (int i = 0; i < labels.length; i++) {
            g.gridx = 0;
            g.gridy = i;
            profile.add(new JLabel(labels[i]), g);
            g.gridx = 1;
            profile.add(fields[i], g);
        }
        g.gridx = 1;
        g.gridy = labels.length;
        profile.add(subscribedBox, g);
        g.gridy++;
        profile.add(buttonBar(button("Delete customer", e -> delete()), button("Save changes", e -> save())), g);

        JPanel actions = new JPanel(new GridLayout(1, 3, 6, 0));
        actions.setBorder(BorderFactory.createTitledBorder("On behalf of the selected customer"));
        actions.add(button("Book a flight", e -> withSelected(c -> new FlightSearchForm(c).display())));
        actions.add(button("Reservations", e -> withSelected(c -> new ReservationListView(c).display())));
        actions.add(button("Payment records", e -> withSelected(c -> new PaymentRecordsView(c).display())));
        JPanel right = new JPanel(new BorderLayout());
        right.add(profile, BorderLayout.CENTER);
        right.add(actions, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setDividerLocation(300);
        frame.add(heading("Customers"), BorderLayout.NORTH);
        frame.add(split, BorderLayout.CENTER);
        frame.add(buttonBar(button("Close", e -> frame.dispose())), BorderLayout.SOUTH);
    }

    public void displayCustomerList(List<Customer> list) {
        listModel.clear();
        for (Customer c : list) {
            listModel.addElement(c);
        }
        if (list.isEmpty()) {
            displayCustomerProfile(null);
        }
    }

    public void displayCustomerProfile(Customer c) {
        usernameLabel.setText(c == null ? "-" : c.getUsername());
        nameField.setText(c == null ? "" : c.getName());
        emailField.setText(c == null ? "" : c.getEmail());
        phoneField.setText(c == null ? "" : c.getPhone());
        subscribedBox.setSelected(c != null && c.isSubscribed());
    }

    private void withSelected(java.util.function.Consumer<Customer> action) {
        Customer c = customerController.getSelectedCustomer();
        if (c == null) {
            showError("Please select a customer first.");
            return;
        }
        action.accept(c);
    }

    private void save() {
        withSelected(c -> {
            if (nameField.getText().isBlank()) {
                showError("The name must not be empty.");
                return;
            }
            c.setName(nameField.getText().trim());
            c.setEmail(emailField.getText().trim());
            c.setPhone(phoneField.getText().trim());
            c.setSubscribed(subscribedBox.isSelected());
            customerController.updateCustomerProfile(c);
            customerList.repaint();
            showConfirmation("The customer profile has been updated.");
        });
    }

    private void newCustomer() {
        JTextField name = new JTextField();
        JTextField email = new JTextField();
        JTextField phone = new JTextField();
        Object[] form = {"Name", name, "Email", email, "Phone number", phone};
        if (JOptionPane.showConfirmDialog(frame, form, "New customer profile", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Customer c = customerController.createCustomerProfile(name.getText(), email.getText(), phone.getText());
            displayCustomerList(customerController.searchCustomers(""));
            customerList.setSelectedValue(findInList(c), true);
            showConfirmation("Customer profile created.\nUsername: " + c.getUsername() + "\nTemporary password: "
                    + CustomerController.TEMPORARY_PASSWORD);
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private Customer findInList(Customer c) {
        for (int i = 0; i < listModel.size(); i++) {
            if (listModel.get(i).getUserId() == c.getUserId()) {
                return listModel.get(i);
            }
        }
        return null;
    }

    private void delete() {
        withSelected(c -> {
            if (JOptionPane.showConfirmDialog(frame, "Delete the profile of " + c.getName() + "?", "Delete customer",
                    JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                return;
            }
            if (!customerController.deleteCustomerProfile(c)) {
                showError(c.getName() + " still has upcoming reservations. The profile cannot be deleted.");
                return;
            }
            displayCustomerList(customerController.searchCustomers(searchField.getText()));
            displayCustomerProfile(null);
            showConfirmation("The customer profile has been deleted.");
        });
    }
}
