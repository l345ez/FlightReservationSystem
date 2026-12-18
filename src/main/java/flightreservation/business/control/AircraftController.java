package flightreservation.business.control;

import flightreservation.business.entity.Aircraft;
import flightreservation.data.AircraftDAO;

import java.util.List;

/** Control class of the use case Manage aircraft. */
public class AircraftController {
    private final AircraftDAO aircraftDAO = new AircraftDAO();
    private String lastError = "";

    public List<Aircraft> listAircraft() {
        return aircraftDAO.findAll();
    }

    public boolean validateInput(Aircraft a) {
        if (a.getRegistrationNumber() == null || !a.getRegistrationNumber().trim().matches("[A-Z0-9-]{3,10}")) {
            return fail("Please enter a registration number such as C-FWSA.");
        }
        if (a.getModel() == null || a.getModel().isBlank()) {
            return fail("Please enter the aircraft model.");
        }
        if (a.getRows() < 1 || a.getRows() > 60 || a.getSeatsPerRow() < 1 || a.getSeatsPerRow() > 10) {
            return fail("The layout must have 1 to 60 rows and 1 to 10 seats per row.");
        }
        lastError = "";
        return true;
    }

    public void addAircraft(Aircraft a) {
        for (Aircraft other : aircraftDAO.findAll()) {
            if (other.getRegistrationNumber().equalsIgnoreCase(a.getRegistrationNumber())) {
                throw new IllegalArgumentException("Aircraft " + a.getRegistrationNumber() + " already exists.");
            }
        }
        aircraftDAO.save(a);
    }

    public void updateAircraft(Aircraft a) {
        aircraftDAO.update(a);
    }

    public boolean removeAircraft(Aircraft a) {
        if (aircraftDAO.isAssigned(a)) {
            return fail("The aircraft is assigned to a flight and cannot be removed.");
        }
        aircraftDAO.delete(a);
        return true;
    }

    public String getLastError() { return lastError; }

    private boolean fail(String message) {
        lastError = message;
        return false;
    }
}
