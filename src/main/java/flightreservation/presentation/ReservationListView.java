package flightreservation.presentation;

import flightreservation.business.control.PaymentController;
import flightreservation.business.control.ReservationController;
import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Reservation;
import flightreservation.business.entity.ReservationStatus;
import flightreservation.business.entity.Seat;

import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Reservations view for a customer, showing active bookings and complete booking history.
 * Tab 1 shows the active reservations, tab 2 the complete history.
 */
class ReservationListView extends View {
    private JTabbedPane tabs;
    private final JTable activeTable = table("Flight", "Route", "Departure", "Seat", "Passenger", "Price", "Status",
            "Confirmation");
    private final JTable historyTable = table("Flight", "Route", "Departure", "Seat", "Passenger", "Price", "Status",
            "Confirmation");
    private final ReservationController reservationController = new ReservationController();
    private final PaymentController paymentController = new PaymentController();
    private final Customer customer;
    private List<Reservation> active = new ArrayList<>();
    private List<Reservation> history = new ArrayList<>();
    private boolean refundAccepted;

    ReservationListView(Customer customer) {
        super("Reservations", 980, 460);
        this.customer = customer;
        tabs = new JTabbedPane();
        tabs.addTab("My reservations", new JScrollPane(activeTable));
        tabs.addTab("History", new JScrollPane(historyTable));
        frame.add(heading("Reservations of " + customer.getName()), BorderLayout.NORTH);
        frame.add(tabs, BorderLayout.CENTER);
        frame.add(buttonBar(button("View confirmation", e -> viewConfirmation()),
                button("Change seat", e -> changeSeat()), button("Cancel reservation", e -> cancel()),
                button("Close", e -> frame.dispose())), BorderLayout.SOUTH);
        reload();
    }

    private void reload() {
        List<Reservation> all = reservationController.retrieveBookingHistory(customer);
        displayReservations(all);
    }

    /** Splits the list into active reservations and the full history and shows both. */
    public void displayReservations(List<Reservation> list) {
        active = new ArrayList<>();
        history = new ArrayList<>(list);
        for (Reservation r : list) {
            if (r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.PENDING) {
                active.add(r);
            }
        }
        fill(activeTable, active);
        fill(historyTable, history);
    }

    /** Shows the refund amount and asks the customer to confirm the cancellation. */
    public void displayRefundAmount(double amount) {
        int answer = JOptionPane.showConfirmDialog(frame, "Cancelling this reservation refunds " + money(amount)
                + ".\nDo you want to cancel it?", "Cancel reservation", JOptionPane.YES_NO_OPTION);
        refundAccepted = answer == JOptionPane.YES_OPTION;
    }

    private void fill(JTable t, List<Reservation> list) {
        model(t).setRowCount(0);
        for (Reservation r : list) {
            model(t).addRow(new Object[] {r.getFlight().getFlightNumber(), r.getFlight().getRoute().toString(),
                fmt(r.getFlight().getDepartureTime()), r.getSeat().toString(), r.getPassengerName(),
                money(r.getTotalPrice()), r.getStatus(),
                r.getConfirmation() == null ? "" : r.getConfirmation().getConfirmationNumber()});
        }
    }

    private Reservation selected() {
        boolean historyTab = tabs.getSelectedIndex() == 1;
        JTable t = historyTab ? historyTable : activeTable;
        int i = selectedIndex(t);
        if (i < 0) {
            showError("Please select a reservation first.");
            return null;
        }
        return (historyTab ? history : active).get(i);
    }

    private void viewConfirmation() {
        Reservation r = selected();
        if (r == null) {
            return;
        }
        if (r.getConfirmation() == null) {
            showError("This reservation has no booking confirmation because it was never paid.");
            return;
        }
        new ConfirmationView().displayBookingConfirmation(r.getConfirmation());
    }

    /** Moves a confirmed reservation to another available seat; upgrades charge the price difference. */
    private void changeSeat() {
        Reservation r = selected();
        if (r == null) {
            return;
        }
        if (!r.isChangeable()) {
            showError("Only confirmed reservations of flights that have not departed can be changed.");
            return;
        }
        List<Seat> free = r.getFlight().getAvailableSeats();
        if (free.isEmpty()) {
            showError("There are no free seats on this flight.");
            return;
        }
        JComboBox<String> box = new JComboBox<>();
        for (Seat s : free) {
            double diff = reservationController.calculatePriceDifference(r, s);
            box.addItem(s + (diff > 0 ? "   +" + money(diff) : ""));
        }
        int ok = JOptionPane.showConfirmDialog(frame, box, "Choose the new seat (current: " + r.getSeat() + ")",
                JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        Seat newSeat = free.get(box.getSelectedIndex());
        double diff = reservationController.calculatePriceDifference(r, newSeat);
        if (diff > 0) {
            reservationController.holdSeat(newSeat);
            new PaymentForm(r, newSeat, this::reload).displayPaymentForm(diff);
        } else {
            reservationController.updateReservation(r, newSeat);
            reservationController.saveBookingConfirmation(reservationController.generateBookingConfirmation(r));
            showConfirmation("Your seat has been changed to " + newSeat.getSeatNumber() + ".");
            new ConfirmationView().displayBookingConfirmation(r.getConfirmation());
            reload();
        }
    }

    /** Cancellation before departure. A confirmed reservation is refunded. */
    private void cancel() {
        Reservation r = selected();
        if (r == null) {
            return;
        }
        if (r.getStatus() == ReservationStatus.CANCELLED || r.getStatus() == ReservationStatus.COMPLETED
                || r.getFlight().isDeparted()) {
            showError("This reservation can no longer be cancelled.");
            return;
        }
        double refund = r.getStatus() == ReservationStatus.CONFIRMED ? r.getTotalPrice() : 0;
        displayRefundAmount(refund);
        if (!refundAccepted) {
            return;
        }
        boolean wasConfirmed = r.getStatus() == ReservationStatus.CONFIRMED;
        reservationController.cancelReservation(r);
        if (wasConfirmed) {
            paymentController.recordRefund(r);
        }
        showConfirmation("The reservation has been cancelled and the seat released."
                + (wasConfirmed ? " The refund has been recorded." : ""));
        reload();
    }
}
