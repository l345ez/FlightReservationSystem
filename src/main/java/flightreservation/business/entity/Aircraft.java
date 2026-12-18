package flightreservation.business.entity;

/** An aircraft with a simple rows x seatsPerRow layout. */
public class Aircraft {
    private String registrationNumber;
    private String model;
    private int rows;
    private int seatsPerRow;

    public Aircraft(String registrationNumber, String model, int rows, int seatsPerRow) {
        this.registrationNumber = registrationNumber;
        this.model = model;
        this.rows = rows;
        this.seatsPerRow = seatsPerRow;
    }

    public int getSeatCapacity() {
        return rows * seatsPerRow;
    }

    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public int getRows() { return rows; }
    public void setRows(int rows) { this.rows = rows; }
    public int getSeatsPerRow() { return seatsPerRow; }
    public void setSeatsPerRow(int seatsPerRow) { this.seatsPerRow = seatsPerRow; }

    @Override
    public String toString() {
        return registrationNumber + " (" + model + ", " + getSeatCapacity() + " seats)";
    }
}
