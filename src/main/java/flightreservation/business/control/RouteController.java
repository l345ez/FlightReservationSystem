package flightreservation.business.control;

import flightreservation.business.entity.Airport;
import flightreservation.business.entity.Route;
import flightreservation.data.RouteDAO;

import java.util.List;

/** Control class of the use case Manage routes. */
public class RouteController {
    private final RouteDAO routeDAO = new RouteDAO();
    private String lastError = "";

    public List<Route> listRoutes() {
        return routeDAO.findAll();
    }

    public List<Airport> listAirports() {
        return routeDAO.findAirports();
    }

    /** Origin and destination must differ, the distance must be positive and the route must be new. */
    public boolean validateRoute(Route r) {
        if (r.getOrigin() == null || r.getDestination() == null || r.getOrigin().equals(r.getDestination())) {
            return fail("Origin and destination must be two different airports.");
        }
        if (r.getDistanceKm() <= 0) {
            return fail("The distance must be greater than zero.");
        }
        for (Route other : routeDAO.findAll()) {
            if (other.getRouteId() != r.getRouteId() && other.isSameRoute(r)) {
                return fail("This route already exists.");
            }
        }
        lastError = "";
        return true;
    }

    public void addRoute(Route r) {
        routeDAO.save(r);
    }

    public void updateRoute(Route r) {
        routeDAO.update(r);
    }

    public boolean removeRoute(Route r) {
        if (routeDAO.isUsedByFlight(r)) {
            return fail("The route is still used by a flight and cannot be removed.");
        }
        routeDAO.delete(r);
        return true;
    }

    public String getLastError() { return lastError; }

    private boolean fail(String message) {
        lastError = message;
        return false;
    }
}
