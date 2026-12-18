package flightreservation.presentation;

import flightreservation.business.control.FlightController;
import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Flight;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** Flight search (use case Search &amp; view flights). With a customer the user can continue to the booking. */
class FlightSearchForm extends View {
    private JTable resultTable;
    private final JTextField originField = new JTextField("Calgary", 10);
    private final JTextField destinationField = new JTextField("Vancouver", 10);
    private final JTextField dateField = new JTextField(9);
    private final JTextField airlineField = new JTextField(8);
    private final FlightController flightController = new FlightController();
    private final Customer customer;
    private List<Flight> flights = new ArrayList<>();

    /** @param customer the customer to book for, or null to only view the schedule */
    FlightSearchForm(Customer customer) {
        super(customer == null ? "Flight schedule" : "Search flights", 980, 500);
        this.customer = customer;
    }

    @Override
    public void display() {
        JPanel root = new JPanel(new BorderLayout());
        JPanel north = new JPanel(new BorderLayout());
        north.add(heading(customer == null ? "Flight schedule"
                : "Search flights" + " – booking for " + customer.getName()), BorderLayout.NORTH);
        JPanel criteria = new JPanel(new FlowLayout(FlowLayout.LEFT));
        criteria.add(new JLabel("From (city or code)"));
        criteria.add(originField);
        criteria.add(new JLabel("To"));
        criteria.add(destinationField);
        criteria.add(new JLabel("Date (yyyy-mm-dd)"));
        criteria.add(dateField);
        criteria.add(new JLabel("Airline (optional)"));
        criteria.add(airlineField);
        criteria.add(button("Search", e -> search()));
        criteria.add(button("All upcoming", e -> {
            originField.setText("");
            destinationField.setText("");
            dateField.setText("");
            airlineField.setText("");
            search();
        }));
        north.add(criteria, BorderLayout.CENTER);
        root.add(north, BorderLayout.NORTH);

        resultTable = table("Flight", "Airline", "From", "To", "Departure", "Arrival", "Price", "Free seats");
        resultTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openDetails();
                }
            }
        });
        root.add(new JScrollPane(resultTable), BorderLayout.CENTER);
        root.add(buttonBar(button("Close", e -> frame.dispose()),
                button(customer == null ? "View flight details" : "View details & book", e -> openDetails())),
                BorderLayout.SOUTH);
        frame.setContentPane(root);
        frame.getRootPane().setDefaultButton(null);
        super.display();
        search();
    }

    private void search() {
        LocalDate date = null;
        if (!dateField.getText().isBlank()) {
            try {
                date = LocalDate.parse(dateField.getText().trim());
            } catch (DateTimeParseException ex) {
                showError("Please enter the date as yyyy-mm-dd, for example " + LocalDate.now().plusDays(3) + ".");
                return;
            }
        }
        flights = flightController.searchFlights(originField.getText(), destinationField.getText(), date,
                airlineField.getText());
        displayFlightList(flights);
        if (flights.isEmpty()) {
            showError("No flights found. Please change the search criteria.");
        }
    }

    public void displayFlightList(List<Flight> flights) {
        model(resultTable).setRowCount(0);
        for (Flight f : flights) {
            model(resultTable).addRow(new Object[] {f.getFlightNumber(), f.getAirline(),
                f.getRoute().getOrigin().toString(), f.getRoute().getDestination().toString(),
                fmt(f.getDepartureTime()), fmt(f.getArrivalTime()), money(f.getBasePrice()),
                f.getAvailableSeats().size()});
        }
    }

    private void openDetails() {
        int i = selectedIndex(resultTable);
        if (i < 0) {
            showError("Please select a flight first.");
            return;
        }
        FlightDetailsView details = new FlightDetailsView(customer, () -> search());
        details.displayFlightDetails(flights.get(i));
    }
}
