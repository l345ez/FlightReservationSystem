package flightreservation.business.entity;

/** A route between two airports (aggregation of Airport). */
public class Route {
    private int routeId;
    private Airport origin;
    private Airport destination;
    private int distanceKm;

    public Route(int routeId, Airport origin, Airport destination, int distanceKm) {
        this.routeId = routeId;
        this.origin = origin;
        this.destination = destination;
        this.distanceKm = distanceKm;
    }

    /** True if both routes connect the same origin and destination. */
    public boolean isSameRoute(Route other) {
        return other != null && origin.equals(other.origin) && destination.equals(other.destination);
    }

    public int getRouteId() { return routeId; }
    public void setRouteId(int routeId) { this.routeId = routeId; }
    public Airport getOrigin() { return origin; }
    public void setOrigin(Airport origin) { this.origin = origin; }
    public Airport getDestination() { return destination; }
    public void setDestination(Airport destination) { this.destination = destination; }
    public int getDistanceKm() { return distanceKm; }
    public void setDistanceKm(int distanceKm) { this.distanceKm = distanceKm; }

    @Override
    public String toString() {
        return origin.getCity() + " (" + origin.getCode() + ") → " + destination.getCity() + " ("
                + destination.getCode() + ")";
    }
}
