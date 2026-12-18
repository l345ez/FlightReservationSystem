package flightreservation.presentation;

import flightreservation.business.control.PaymentController;
import flightreservation.business.control.ReservationController;
import flightreservation.business.entity.Payment;
import flightreservation.business.entity.PaymentStatus;
import flightreservation.business.entity.Reservation;
import flightreservation.business.entity.Seat;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Payment dialog for new bookings and seat-upgrade price differences. A failed payment attempt
 * keeps the form open so the customer can retry; only "Cancel payment" rolls back the hold.
 */
class PaymentForm extends View {
    private Reservation reservation;
    private final Seat newSeat;
    private final Runnable onFinished;
    private final PaymentController paymentController = new PaymentController();
    private final ReservationController reservationController = new ReservationController();
    private final JTextField holderField = new JTextField(20);
    private final JTextField numberField = new JTextField(20);
    private final JTextField expiryField = new JTextField(6);
    private double amount;
    private boolean finished;

    /**
     * @param reservation the reservation to pay for
     * @param newSeat     null for a new booking, otherwise the new seat of a seat change (price difference)
     * @param onFinished  called after the process has ended, paid or not
     */
    PaymentForm(Reservation reservation, Seat newSeat, Runnable onFinished) {
        super("Payment", 460, 330);
        this.reservation = reservation;
        this.newSeat = newSeat;
        this.onFinished = onFinished;
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cancelPayment();
            }
        });
    }

    public void displayPaymentForm(double amount) {
        this.amount = amount;
        JPanel root = new JPanel(new BorderLayout());
        root.add(heading("Payment of " + money(amount)), BorderLayout.NORTH);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(4, 16, 4, 16));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        String what = newSeat == null ? "Flight " + reservation.getFlight().getFlightNumber() + ", seat "
                + reservation.getSeat().getSeatNumber() : "Seat change to " + newSeat.getSeatNumber()
                + " (price difference)";
        g.gridx = 0;
        g.gridy = 0;
        g.gridwidth = 2;
        form.add(new JLabel(what), g);
        g.gridwidth = 1;
        addRow(form, g, 1, "Card holder", holderField);
        addRow(form, g, 2, "Card number (16 digits)", numberField);
        addRow(form, g, 3, "Expiry (MM/YY)", expiryField);
        g.gridx = 0;
        g.gridy = 4;
        g.gridwidth = 2;
        form.add(new JLabel("<html><small>Simulated payment: no money is transferred.</small></html>"), g);
        holderField.setText(reservation.getCustomer().getName());
        root.add(form, BorderLayout.CENTER);
        root.add(buttonBar(button("Cancel payment", e -> cancelPayment()), button("Pay", e -> pay())),
                BorderLayout.SOUTH);
        frame.setContentPane(root);
        display();
    }

    private void pay() {
        YearMonth expiry;
        try {
            expiry = YearMonth.parse(expiryField.getText().trim(), DateTimeFormatter.ofPattern("MM/yy"));
        } catch (DateTimeParseException ex) {
            showError("Please enter the expiry date as MM/YY, for example 08/28.");
            return;
        }
        Payment p = paymentController.processPayment(reservation, amount, holderField.getText(),
                numberField.getText(), expiry);
        if (p == null || p.getStatus() != PaymentStatus.APPROVED) {
            // failed attempt: the reservation stays pending and the form stays open
            showError(paymentController.getLastError());
            return;
        }
        finished = true;
        frame.dispose();
        if (newSeat != null) {
            reservationController.updateReservation(reservation, newSeat);
            reservationController.saveBookingConfirmation(reservationController.generateBookingConfirmation(reservation));
        }
        new ConfirmationView().displayBookingConfirmation(reservation.getConfirmation());
        onFinished.run();
    }

    /** Ends the payment unpaid, cancelling a new booking and releasing its held seat. */
    private void cancelPayment() {
        if (finished) {
            return;
        }
        finished = true;
        if (newSeat == null) {
            reservationController.cancelReservation(reservation);
            showConfirmation("Booking cancelled. The payment was not completed, so the reservation was cancelled and the seat released.");
        } else {
            reservationController.releaseSeat(newSeat);
            showConfirmation("The payment was cancelled. Your reservation keeps the previous seat.");
        }
        frame.dispose();
        onFinished.run();
    }

    private static void addRow(JPanel p, GridBagConstraints g, int row, String label, JTextField field) {
        g.gridx = 0;
        g.gridy = row;
        p.add(new JLabel(label), g);
        g.gridx = 1;
        p.add(field, g);
    }
}
