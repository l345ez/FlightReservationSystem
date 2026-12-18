package flightreservation.presentation;

import flightreservation.business.control.AircraftController;
import flightreservation.business.control.FlightController;
import flightreservation.business.control.RouteController;
import flightreservation.business.entity.Aircraft;
import flightreservation.business.entity.Airport;
import flightreservation.business.entity.Flight;
import flightreservation.business.entity.Route;

import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** Administration of flights, routes and aircraft (use cases Manage flights, routes and aircraft). */
class FlightManagementView extends View {
    private JTabbedPane tabs;
    private final FlightController flightController = new FlightController();
    private final RouteController routeController = new RouteController();
    private final AircraftController aircraftController = new AircraftController();
    private final JTable flightTable = table("Flight", "Airline", "Route", "Aircraft", "Departure", "Arrival", "Price",
            "Status", "Free seats");
    private final JTable routeTable = table("Origin", "Destination", "Distance (km)");
    private final JTable aircraftTable = table("Registration", "Model", "Rows", "Seats per row", "Capacity");
    private List<Flight> flights = new ArrayList<>();
    private List<Route> routes = new ArrayList<>();
    private List<Aircraft> aircraft = new ArrayList<>();

    FlightManagementView() {
        super("Flights, routes & aircraft", 1050, 500);
        tabs = new JTabbedPane();
        tabs.addTab("Flights", tab(flightTable, button("Add flight", e -> addFlight()),
                button("Edit flight", e -> editFlight()), button("Remove flight", e -> removeFlight())));
        tabs.addTab("Routes", tab(routeTable, button("Add route", e -> editRoute(null)),
                button("Edit route", e -> editSelectedRoute()), button("Remove route", e -> removeRoute())));
        tabs.addTab("Aircraft", tab(aircraftTable, button("Add aircraft", e -> editAircraft(null)),
                button("Edit aircraft", e -> editSelectedAircraft()), button("Remove aircraft", e -> removeAircraft())));
        frame.add(heading("Flight management"), BorderLayout.NORTH);
        frame.add(tabs, BorderLayout.CENTER);
        frame.add(buttonBar(button("Close", e -> frame.dispose())), BorderLayout.SOUTH);
        reload();
    }

    private static JPanel tab(JTable table, javax.swing.JButton... buttons) {
        JPanel p = new JPanel(new BorderLayout());
        p.add(new JScrollPane(table), BorderLayout.CENTER);
        p.add(buttonBar(buttons), BorderLayout.SOUTH);
        return p;
    }

    private void reload() {
        flights = flightController.listFlights();
        model(flightTable).setRowCount(0);
        for (Flight f : flights) {
            model(flightTable).addRow(new Object[] {f.getFlightNumber(), f.getAirline(), f.getRoute().toString(),
                f.getAircraft().getRegistrationNumber(), fmt(f.getDepartureTime()), fmt(f.getArrivalTime()),
                money(f.getBasePrice()), f.getStatus(), f.getAvailableSeats().size()});
        }
        routes = routeController.listRoutes();
        model(routeTable).setRowCount(0);
        for (Route r : routes) {
            model(routeTable).addRow(new Object[] {r.getOrigin(), r.getDestination(), r.getDistanceKm()});
        }
        aircraft = aircraftController.listAircraft();
        model(aircraftTable).setRowCount(0);
        for (Aircraft a : aircraft) {
            model(aircraftTable).addRow(new Object[] {a.getRegistrationNumber(), a.getModel(), a.getRows(),
                a.getSeatsPerRow(), a.getSeatCapacity()});
        }
    }

    // ------------------------------------------------------------------ flights

    private void addFlight() {
        flightDialog(null);
    }

    private void editFlight() {
        int i = selectedIndex(flightTable);
        if (i < 0) {
            showError("Please select a flight first.");
            return;
        }
        Flight f = flights.get(i);
        if (f.isDeparted()) {
            showError("A flight that has already departed cannot be edited.");
            return;
        }
        flightDialog(f);
    }

    private void flightDialog(Flight existing) {
        JTextField number = new JTextField(existing == null ? "" : existing.getFlightNumber());
        number.setEditable(existing == null);
        JTextField airline = new JTextField(existing == null ? "WestJet" : existing.getAirline());
        JComboBox<Route> route = new JComboBox<>(routes.toArray(new Route[0]));
        JComboBox<Aircraft> plane = new JComboBox<>(aircraft.toArray(new Aircraft[0]));
        plane.setEnabled(existing == null);
        LocalDateTime defDep = LocalDateTime.now().plusDays(14).withHour(8).withMinute(0).withSecond(0).withNano(0);
        JTextField dep = new JTextField(fmt(existing == null ? defDep : existing.getDepartureTime()));
        JTextField arr = new JTextField(fmt(existing == null ? defDep.plusMinutes(95) : existing.getArrivalTime()));
        JTextField price = new JTextField(existing == null ? "189" : String.valueOf(existing.getBasePrice()));
        if (existing != null) {
            selectRoute(route, existing.getRoute());
            selectAircraft(plane, existing.getAircraft());
        }
        Object[] form = {"Flight number", number, "Airline", airline, "Route", route, "Aircraft", plane,
            "Departure (yyyy-mm-dd hh:mm)", dep, "Arrival (yyyy-mm-dd hh:mm)", arr, "Base price (CAD)", price};
        if (JOptionPane.showConfirmDialog(frame, form, existing == null ? "Add flight" : "Edit flight",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        LocalDateTime d;
        LocalDateTime a;
        double p;
        try {
            d = LocalDateTime.parse(dep.getText().trim(), DATE_TIME);
            a = LocalDateTime.parse(arr.getText().trim(), DATE_TIME);
            p = Double.parseDouble(price.getText().trim());
        } catch (DateTimeParseException | NumberFormatException ex) {
            showError("Please enter the times as yyyy-mm-dd hh:mm and the price as a number.");
            return;
        }
        try {
            if (existing == null) {
                Flight f = new Flight(number.getText().trim().toUpperCase(), airline.getText().trim(),
                        (Route) route.getSelectedItem(), (Aircraft) plane.getSelectedItem(), d, a, p);
                if (!flightController.validateFlight(f)) {
                    showError(flightController.getLastError());
                    return;
                }
                if (!flightController.isAircraftAvailable(f.getAircraft(), d, a)) {
                    showError("The aircraft is already used by another flight at that time.");
                    return;
                }
                flightController.addFlight(f);
                showConfirmation("Flight " + f.getFlightNumber() + " has been added with "
                        + f.getSeats().size() + " seats.");
            } else {
                existing.setAirline(airline.getText().trim());
                existing.setRoute((Route) route.getSelectedItem());
                existing.setBasePrice(p);
                existing.updateSchedule(d, a);
                if (!flightController.validateFlight(existing)) {
                    showError(flightController.getLastError());
                    return;
                }
                flightController.updateFlight(existing);
                showConfirmation("Flight " + existing.getFlightNumber() + " has been updated.");
            }
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
        reload();
    }

    private void removeFlight() {
        int i = selectedIndex(flightTable);
        if (i < 0) {
            showError("Please select a flight first.");
            return;
        }
        Flight f = flights.get(i);
        if (JOptionPane.showConfirmDialog(frame, "Remove flight " + f.getFlightNumber() + "?", "Remove flight",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        if (!flightController.removeFlight(f)) {
            showError(flightController.getLastError());
        }
        reload();
    }

    // ------------------------------------------------------------------ routes

    private void editSelectedRoute() {
        int i = selectedIndex(routeTable);
        if (i < 0) {
            showError("Please select a route first.");
            return;
        }
        editRoute(routes.get(i));
    }

    private void editRoute(Route existing) {
        List<Airport> airports = routeController.listAirports();
        JComboBox<Airport> origin = new JComboBox<>(airports.toArray(new Airport[0]));
        JComboBox<Airport> destination = new JComboBox<>(airports.toArray(new Airport[0]));
        JTextField distance = new JTextField(existing == null ? "" : String.valueOf(existing.getDistanceKm()));
        if (existing != null) {
            origin.setSelectedItem(existing.getOrigin());
            destination.setSelectedItem(existing.getDestination());
        }
        Object[] form = {"Origin airport", origin, "Destination airport", destination, "Distance (km)", distance};
        if (JOptionPane.showConfirmDialog(frame, form, existing == null ? "Add route" : "Edit route",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        int km;
        try {
            km = Integer.parseInt(distance.getText().trim());
        } catch (NumberFormatException ex) {
            showError("Please enter the distance as a whole number of kilometres.");
            return;
        }
        Route r = new Route(existing == null ? 0 : existing.getRouteId(), (Airport) origin.getSelectedItem(),
                (Airport) destination.getSelectedItem(), km);
        if (!routeController.validateRoute(r)) {
            showError(routeController.getLastError());
            return;
        }
        if (existing == null) {
            routeController.addRoute(r);
        } else {
            routeController.updateRoute(r);
        }
        reload();
    }

    private void removeRoute() {
        int i = selectedIndex(routeTable);
        if (i < 0) {
            showError("Please select a route first.");
            return;
        }
        if (!routeController.removeRoute(routes.get(i))) {
            showError(routeController.getLastError());
        }
        reload();
    }

    // ------------------------------------------------------------------ aircraft

    private void editSelectedAircraft() {
        int i = selectedIndex(aircraftTable);
        if (i < 0) {
            showError("Please select an aircraft first.");
            return;
        }
        editAircraft(aircraft.get(i));
    }

    private void editAircraft(Aircraft existing) {
        JTextField reg = new JTextField(existing == null ? "" : existing.getRegistrationNumber());
        reg.setEditable(existing == null);
        JTextField model = new JTextField(existing == null ? "" : existing.getModel());
        JTextField rows = new JTextField(existing == null ? "30" : String.valueOf(existing.getRows()));
        JTextField perRow = new JTextField(existing == null ? "6" : String.valueOf(existing.getSeatsPerRow()));
        Object[] form = {"Registration number", reg, "Model", model, "Rows", rows, "Seats per row", perRow,
            "Note: the layout applies to flights created after the change."};
        if (JOptionPane.showConfirmDialog(frame, form, existing == null ? "Add aircraft" : "Edit aircraft",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        Aircraft a;
        try {
            a = new Aircraft(reg.getText().trim().toUpperCase(), model.getText().trim(),
                    Integer.parseInt(rows.getText().trim()), Integer.parseInt(perRow.getText().trim()));
        } catch (NumberFormatException ex) {
            showError("Please enter rows and seats per row as whole numbers.");
            return;
        }
        if (!aircraftController.validateInput(a)) {
            showError(aircraftController.getLastError());
            return;
        }
        try {
            if (existing == null) {
                aircraftController.addAircraft(a);
            } else {
                aircraftController.updateAircraft(a);
            }
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
        reload();
    }

    private void removeAircraft() {
        int i = selectedIndex(aircraftTable);
        if (i < 0) {
            showError("Please select an aircraft first.");
            return;
        }
        if (!aircraftController.removeAircraft(aircraft.get(i))) {
            showError(aircraftController.getLastError());
        }
        reload();
    }

    private static void selectRoute(JComboBox<Route> box, Route r) {
        for (int i = 0; i < box.getItemCount(); i++) {
            if (box.getItemAt(i).getRouteId() == r.getRouteId()) {
                box.setSelectedIndex(i);
            }
        }
    }

    private static void selectAircraft(JComboBox<Aircraft> box, Aircraft a) {
        for (int i = 0; i < box.getItemCount(); i++) {
            if (box.getItemAt(i).getRegistrationNumber().equals(a.getRegistrationNumber())) {
                box.setSelectedIndex(i);
            }
        }
    }
}
