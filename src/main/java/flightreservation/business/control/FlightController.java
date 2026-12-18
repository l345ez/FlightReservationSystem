package flightreservation.business.control;

import flightreservation.business.entity.Aircraft;
import flightreservation.business.entity.Flight;
import flightreservation.business.entity.FlightStatus;
import flightreservation.data.FlightDAO;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Control class for searching, viewing, and managing flights. */
public class FlightController {
    private final FlightDAO flightDAO = new FlightDAO();
    private String lastError = "";

    public List<Flight> listFlights() {
        List<Flight> flights = flightDAO.findAll();
        refreshStatus(flights);
        return flights;
    }

    public boolean validateFlight(Flight f) {
        if (f.getFlightNumber() == null || !f.getFlightNumber().trim().matches("[A-Z0-9]{2,8}")) {
            return fail("The flight number must have 2 to 8 capital letters or digits.");
        }
        if (f.getAirline() == null || f.getAirline().isBlank()) {
            return fail("Please enter the airline.");
        }
        if (f.getRoute() == null || f.getAircraft() == null) {
            return fail("Please select a route and an aircraft.");
        }
        if (f.getDepartureTime() == null || f.getArrivalTime() == null
                || !f.getArrivalTime().isAfter(f.getDepartureTime())) {
            return fail("The arrival time must be after the departure time.");
        }
        if (f.getBasePrice() <= 0) {
            return fail("The price must be greater than zero.");
        }
        lastError = "";
        return true;
    }

    /** True if the aircraft has no other flight that overlaps the given time window. */
    public boolean isAircraftAvailable(Aircraft a, LocalDateTime dep, LocalDateTime arr) {
        return isAircraftAvailable(a, dep, arr, null);
    }

    public void addFlight(Flight f) {
        for (Flight other : flightDAO.findAll()) {
            if (other.getFlightNumber().equals(f.getFlightNumber())) {
                throw new IllegalArgumentException("Flight " + f.getFlightNumber() + " already exists.");
            }
        }
        f.createSeats();
        flightDAO.save(f);
    }

    public void updateFlight(Flight f) {
        if (!isAircraftAvailable(f.getAircraft(), f.getDepartureTime(), f.getArrivalTime(), f)) {
            throw new IllegalArgumentException("The aircraft is already used by another flight at that time.");
        }
        flightDAO.update(f);
    }

    /** A flight with pending or confirmed reservations can only be removed after it has arrived. */
    public boolean removeFlight(Flight f) {
        boolean arrived = f.getStatus() == FlightStatus.ARRIVED || LocalDateTime.now().isAfter(f.getArrivalTime());
        if (!arrived && flightDAO.hasActiveReservations(f)) {
            return fail("Flight " + f.getFlightNumber() + " still has active reservations and cannot be removed.");
        }
        flightDAO.delete(f);
        return true;
    }

    /** Upcoming flights that match the criteria. Empty criteria are ignored. */
    public List<Flight> searchFlights(String origin, String destination, LocalDate date, String airline) {
        List<Flight> result = new ArrayList<>();
        for (Flight f : flightDAO.findFlights(origin, destination, date, airline)) {
            if (!f.isDeparted()) {
                result.add(f);
            }
        }
        return result;
    }

    /** Same check as above but ignores the flight that is being edited. */
    private boolean isAircraftAvailable(Aircraft a, LocalDateTime dep, LocalDateTime arr, Flight ignore) {
        for (Flight other : flightDAO.findAll()) {
            if (ignore != null && other.getFlightNumber().equals(ignore.getFlightNumber())) {
                continue;
            }
            boolean sameAircraft = other.getAircraft().getRegistrationNumber().equals(a.getRegistrationNumber());
            boolean overlaps = dep.isBefore(other.getArrivalTime()) && arr.isAfter(other.getDepartureTime());
            if (sameAircraft && overlaps) {
                return false;
            }
        }
        return true;
    }

    public String getLastError() { return lastError; }

    /** Marks flights whose departure or arrival time has passed. */
    private void refreshStatus(List<Flight> flights) {
        LocalDateTime now = LocalDateTime.now();
        for (Flight f : flights) {
            FlightStatus before = f.getStatus();
            if (now.isAfter(f.getArrivalTime())) {
                f.markArrived();
            } else if (now.isAfter(f.getDepartureTime())) {
                f.markDeparted();
            }
            if (f.getStatus() != before) {
                flightDAO.update(f);
            }
        }
    }

    private boolean fail(String message) {
        lastError = message;
        return false;
    }
}
