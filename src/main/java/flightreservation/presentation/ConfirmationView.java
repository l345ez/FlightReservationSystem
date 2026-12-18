package flightreservation.presentation;

import flightreservation.business.entity.BookingConfirmation;

import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Font;

/** Shows a booking confirmation. */
class ConfirmationView extends View {

    ConfirmationView() {
        super("Booking confirmation", 520, 420);
    }

    public void displayBookingConfirmation(BookingConfirmation bc) {
        JTextArea text = new JTextArea(bc.buildSummary());
        text.setEditable(false);
        text.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        frame.getContentPane().removeAll();
        frame.getContentPane().setLayout(new BorderLayout());
        frame.add(heading("Your booking is confirmed"), BorderLayout.NORTH);
        frame.add(new JScrollPane(text), BorderLayout.CENTER);
        frame.add(buttonBar(button("Close", e -> frame.dispose())), BorderLayout.SOUTH);
        display();
    }
}
