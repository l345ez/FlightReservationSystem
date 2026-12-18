package flightreservation.presentation;

import flightreservation.business.control.LoginController;
import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Role;
import flightreservation.business.entity.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** Main menu of a logged-in user. The available functions depend on the role. */
class Dashboard extends View {
    private Role role;
    private final User user;
    private final LoginController loginController;
    private final LoginForm loginForm;

    Dashboard(User user, LoginController loginController, LoginForm loginForm) {
        super("Dashboard", 460, 470);
        this.user = user;
        this.loginController = loginController;
        this.loginForm = loginForm;
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                logout();
            }
        });
    }

    /** Builds the menu for the given role and shows the window. */
    public void display(Role role) {
        this.role = role;
        JPanel root = new JPanel(new BorderLayout());
        root.add(heading(title() + " – " + user.getName()), BorderLayout.NORTH);
        JPanel menu = new JPanel(new GridLayout(0, 1, 0, 8));
        menu.setBorder(BorderFactory.createEmptyBorder(10, 40, 10, 40));
        switch (role) {
            case CUSTOMER:
                Customer c = (Customer) user;
                menu.add(item("Search & book flights", () -> showView(new FlightSearchForm(c))));
                menu.add(item("My reservations & booking history", () -> showView(new ReservationListView(c))));
                menu.add(item("My payment records", () -> showView(new PaymentRecordsView(c))));
                menu.add(item("News inbox (" + c.getInbox().size() + ")", () -> {
                    NewsInbox inbox = new NewsInbox();
                    inbox.displayPromotionNews(c.getInbox());
                    showView(inbox);
                }));
                break;
            case AGENT:
                menu.add(item("Manage customers & their bookings", () -> showView(new CustomerManagementView())));
                menu.add(item("View flight schedule", () -> showView(new FlightSearchForm(null))));
                break;
            default:
                menu.add(item("Manage flights, routes & aircraft", () -> showView(new FlightManagementView())));
                menu.add(item("Manage employee accounts", () -> showView(new EmployeeManagementView(user))));
                menu.add(item("Manage monthly promotion news", () -> showView(new PromotionEditor())));
                menu.add(item("Manage customers", () -> showView(new CustomerManagementView())));
                menu.add(item("View flight schedule", () -> showView(new FlightSearchForm(null))));
        }
        root.add(menu, BorderLayout.CENTER);
        JLabel info = new JLabel("  Logged in as " + user.getUsername() + " (" + LoginForm.label(role) + ")");
        JPanel south = new JPanel(new BorderLayout());
        south.add(info, BorderLayout.WEST);
        south.add(buttonBar(button("Log out", e -> logout())), BorderLayout.EAST);
        root.add(south, BorderLayout.SOUTH);
        frame.setContentPane(root);
        display();
    }

    public void showView(View v) {
        v.display();
    }

    private JButton item(String text, Runnable action) {
        JButton b = button(text, e -> action.run());
        b.setPreferredSize(new Dimension(300, 44));
        return b;
    }

    private String title() {
        switch (role) {
            case AGENT:
                return "Agent";
            case ADMIN:
                return "Administrator";
            default:
                return "Customer";
        }
    }

    private void logout() {
        loginController.logout();
        for (java.awt.Window w : java.awt.Window.getWindows()) {
            if (w != loginFormWindow() && w.isDisplayable() && w instanceof javax.swing.JFrame) {
                w.dispose();
            }
        }
        loginForm.display();
    }

    private java.awt.Window loginFormWindow() {
        return loginForm.frame;
    }
}
