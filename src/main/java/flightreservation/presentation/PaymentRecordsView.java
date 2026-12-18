package flightreservation.presentation;

import flightreservation.business.control.PaymentController;
import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Payment;
import flightreservation.business.entity.Reservation;

import javax.swing.JScrollPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.util.List;

/** Payment and refund records of one customer (use case View payment records). */
class PaymentRecordsView extends View {
    private JTable paymentTable;
    private final PaymentController paymentController = new PaymentController();
    private final Customer customer;

    PaymentRecordsView(Customer customer) {
        super("Payment records", 820, 380);
        this.customer = customer;
        paymentTable = table("Date", "Type", "Amount", "Flight", "Seat", "Card", "Status");
        frame.add(heading("Payment records of " + customer.getName()), BorderLayout.NORTH);
        frame.add(new JScrollPane(paymentTable), BorderLayout.CENTER);
        frame.add(buttonBar(button("Close", e -> frame.dispose())), BorderLayout.SOUTH);
        displayPaymentRecords(paymentController.retrievePaymentRecords(customer));
    }

    public void displayPaymentRecords(List<Payment> list) {
        model(paymentTable).setRowCount(0);
        for (Payment p : list) {
            Reservation r = p.getReservation();
            model(paymentTable).addRow(new Object[] {fmt(p.getTimestamp()), p.getType(), money(p.getAmount()),
                r == null ? "" : r.getFlight().getFlightNumber(), r == null ? "" : r.getSeat().getSeatNumber(),
                p.getCardLastFour() == null || p.getCardLastFour().isEmpty() ? "" : "**** " + p.getCardLastFour(),
                p.getStatus()});
        }
    }
}
