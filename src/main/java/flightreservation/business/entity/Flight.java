package flightreservation.business.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** A scheduled flight. Owns its seats (composition) and refers to a Route and an Aircraft (aggregation). */
public class Flight {
    /** Number of rows at the front of the cabin that are business class. */
    private static final int BUSINESS_ROWS = 4;
    private static final double BUSINESS_SURCHARGE = 40.0;

    private String flightNumber;
    private String airline;
    private Route route;
    private Aircraft aircraft;
    private LocalDateTime departureTime;
    private LocalDateTime arrivalTime;
    private double basePrice;
    private FlightStatus status = FlightStatus.SCHEDULED;
    private List<Seat> seats = new ArrayList<>();

    public Flight(String flightNumber, String airline, Route route, Aircraft aircraft, LocalDateTime departureTime,
                  LocalDateTime arrivalTime, double basePrice) {
        this.flightNumber = flightNumber;
        this.airline = airline;
        this.route = route;
        this.aircraft = aircraft;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
        this.basePrice = basePrice;
    }

    /** Creates the seats from the seat layout of the aircraft (rows 1-4 are business class). */
    public void createSeats() {
        seats.clear();
        for (int row = 1; row <= aircraft.getRows(); row++) {
            for (int col = 0; col < aircraft.getSeatsPerRow(); col++) {
                String number = row + String.valueOf((char) ('A' + col));
                boolean business = row <= BUSINESS_ROWS;
                seats.add(new Seat(0, number, business ? SeatClass.BUSINESS : SeatClass.ECONOMY,
                        business ? BUSINESS_SURCHARGE : 0.0, SeatStatus.AVAILABLE));
            }
        }
    }

    public Seat findSeat(String seatNumber) {
        for (Seat s : seats) {
            if (s.getSeatNumber().equalsIgnoreCase(seatNumber)) {
                return s;
            }
        }
        return null;
    }

    public List<Seat> getAvailableSeats() {
        List<Seat> free = new ArrayList<>();
        for (Seat s : seats) {
            if (s.isAvailable()) {
                free.add(s);
            }
        }
        return free;
    }

    public void updateSchedule(LocalDateTime dep, LocalDateTime arr) {
        if (arr.isBefore(dep)) {
            throw new IllegalArgumentException("Arrival must be after departure");
        }
        this.departureTime = dep;
        this.arrivalTime = arr;
    }

    public void markDeparted() {
        status = FlightStatus.DEPARTED;
    }

    public void markArrived() {
        status = FlightStatus.ARRIVED;
    }

    /** A flight counts as departed when it is marked so or when its departure time has passed. */
    public boolean isDeparted() {
        return status != FlightStatus.SCHEDULED || LocalDateTime.now().isAfter(departureTime);
    }

    public String getFlightNumber() { return flightNumber; }
    public void setFlightNumber(String flightNumber) { this.flightNumber = flightNumber; }
    public String getAirline() { return airline; }
    public void setAirline(String airline) { this.airline = airline; }
    public Route getRoute() { return route; }
    public void setRoute(Route route) { this.route = route; }
    public Aircraft getAircraft() { return aircraft; }
    public void setAircraft(Aircraft aircraft) { this.aircraft = aircraft; }
    public LocalDateTime getDepartureTime() { return departureTime; }
    public LocalDateTime getArrivalTime() { return arrivalTime; }
    public double getBasePrice() { return basePrice; }
    public void setBasePrice(double basePrice) { this.basePrice = basePrice; }
    public FlightStatus getStatus() { return status; }
    public void setStatus(FlightStatus status) { this.status = status; }
    public List<Seat> getSeats() { return seats; }

    @Override
    public String toString() {
        return flightNumber + " " + route;
    }
}
