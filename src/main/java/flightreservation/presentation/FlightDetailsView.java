package flightreservation.presentation;

import flightreservation.business.control.ReservationController;
import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Flight;
import flightreservation.business.entity.Reservation;
import flightreservation.business.entity.Seat;
import flightreservation.business.entity.SeatClass;
import flightreservation.business.entity.SeatStatus;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/** Flight details and interactive seat map. Selecting an available seat starts a reservation. */
class FlightDetailsView extends View {
    static final Color FREE = new Color(0xC8E6C9);
    static final Color HELD = new Color(0xFFE0B2);
    static final Color BOOKED = new Color(0xE0E0E0);

    private Flight flight;
    private final Customer customer;
    private final Runnable onChange;
    private final ReservationController reservationController = new ReservationController();
    private final JPanel seatPanel = new JPanel();

    FlightDetailsView(Customer customer, Runnable onChange) {
        super("Flight details", 760, 700);
        this.customer = customer;
        this.onChange = onChange;
    }

    public void displayFlightDetails(Flight f) {
        this.flight = f;
        JPanel root = new JPanel(new BorderLayout());
        JPanel info = new JPanel(new GridLayout(0, 2, 8, 2));
        info.setBorder(BorderFactory.createEmptyBorder(0, 14, 6, 14));
        addInfo(info, "Flight", f.getFlightNumber() + " (" + f.getAirline() + ")");
        addInfo(info, "Route", f.getRoute().toString());
        addInfo(info, "Departure", fmt(f.getDepartureTime()));
        addInfo(info, "Arrival", fmt(f.getArrivalTime()));
        addInfo(info, "Aircraft", f.getAircraft().toString());
        addInfo(info, "Price", money(f.getBasePrice()) + " (business class +40.00 CAD)");
        JPanel north = new JPanel(new BorderLayout());
        north.add(heading("Flight " + f.getFlightNumber()), BorderLayout.NORTH);
        north.add(info, BorderLayout.CENTER);
        north.add(legend(), BorderLayout.SOUTH);
        root.add(north, BorderLayout.NORTH);
        root.add(new JScrollPane(seatPanel), BorderLayout.CENTER);
        root.add(buttonBar(button("Close", e -> frame.dispose())), BorderLayout.SOUTH);
        frame.setContentPane(root);
        displaySeatMap(f);
        display();
    }

    /** Draws the seat map. Free seats are green, held seats orange, booked seats grey, business seats marked B. */
    public void displaySeatMap(Flight f) {
        seatPanel.removeAll();
        int perRow = f.getAircraft().getSeatsPerRow();
        int aisleAfter = perRow / 2;
        seatPanel.setLayout(new GridLayout(0, perRow + 2, 4, 4));
        seatPanel.setBorder(BorderFactory.createEmptyBorder(8, 40, 8, 40));
        int i = 0;
        for (Seat s : f.getSeats()) {
            if (i % perRow == 0) {
                seatPanel.add(new JLabel("Row " + (i / perRow + 1), JLabel.RIGHT));
            }
            if (i % perRow == aisleAfter) {
                seatPanel.add(new JLabel(""));
            }
            seatPanel.add(seatButton(s));
            i++;
        }
        seatPanel.revalidate();
        seatPanel.repaint();
    }

    private JButton seatButton(Seat s) {
        String text = s.getSeatNumber() + (s.getSeatClass() == SeatClass.BUSINESS ? " B" : "");
        JButton b = new JButton(text);
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI()); // keeps the status colour in every look and feel
        b.setBorder(BorderFactory.createLineBorder(s.getSeatClass() == SeatClass.BUSINESS ? ACCENT : Color.GRAY));
        b.setMargin(new Insets(2, 2, 2, 2));
        b.setPreferredSize(new Dimension(60, 28));
        b.setBackground(s.getStatus() == SeatStatus.AVAILABLE ? FREE
                : s.getStatus() == SeatStatus.HELD ? HELD : BOOKED);
        b.setOpaque(true);
        b.setEnabled(s.isAvailable() && customer != null);
        b.setToolTipText(s + " – " + s.getStatus() + " – "
                + money(reservationController.calculateTotalPrice(flight, s)));
        b.addActionListener(e -> book(s));
        return b;
    }

    /** Holds the seat, creates a pending reservation, and opens the payment form. */
    private void book(Seat s) {
        String passenger = (String) JOptionPane.showInputDialog(frame,
                "Seat " + s + " – total price " + money(reservationController.calculateTotalPrice(flight, s))
                        + "\nPassenger name:", "Book seat", JOptionPane.QUESTION_MESSAGE, null, null,
                customer.getName());
        if (passenger == null) {
            return;
        }
        if (passenger.isBlank()) {
            showError("Please enter the passenger name.");
            return;
        }
        if (!reservationController.checkSeatAvailability(flight, s.getSeatNumber())) {
            showError("Seat " + s.getSeatNumber() + " is already taken. Please choose another seat.");
            displaySeatMap(flight);
            return;
        }
        reservationController.holdSeat(s);
        Reservation r = reservationController.createReservation(customer, flight, s, passenger);
        displaySeatMap(flight);
        PaymentForm payment = new PaymentForm(r, null, () -> {
            displaySeatMap(flight);
            onChange.run();
        });
        payment.displayPaymentForm(r.getTotalPrice());
    }

    private static void addInfo(JPanel p, String label, String value) {
        JLabel l = new JLabel(label + ":");
        l.setFont(l.getFont().deriveFont(java.awt.Font.BOLD));
        p.add(l);
        p.add(new JLabel(value));
    }

    private static JPanel legend() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT));
        p.add(swatch(FREE, "available"));
        p.add(swatch(HELD, "held"));
        p.add(swatch(BOOKED, "booked"));
        p.add(new JLabel("   B = business class"));
        return p;
    }

    private static JLabel swatch(Color c, String text) {
        JLabel l = new JLabel("  " + text + "  ");
        l.setOpaque(true);
        l.setBackground(c);
        return l;
    }
}
