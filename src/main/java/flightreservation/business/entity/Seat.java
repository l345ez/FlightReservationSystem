package flightreservation.business.entity;

/** A seat on one flight. Owned by Flight (composition). */
public class Seat {
    private int seatId;
    private String seatNumber;
    private SeatClass seatClass;
    private double surcharge;
    private SeatStatus status;

    public Seat(int seatId, String seatNumber, SeatClass seatClass, double surcharge, SeatStatus status) {
        this.seatId = seatId;
        this.seatNumber = seatNumber;
        this.seatClass = seatClass;
        this.surcharge = surcharge;
        this.status = status;
    }

    public boolean isAvailable() {
        return status == SeatStatus.AVAILABLE;
    }

    public void hold() {
        if (status != SeatStatus.AVAILABLE) {
            throw new IllegalStateException("Seat " + seatNumber + " is not available");
        }
        status = SeatStatus.HELD;
    }

    public void book() {
        status = SeatStatus.BOOKED;
    }

    public void release() {
        status = SeatStatus.AVAILABLE;
    }

    public int getSeatId() { return seatId; }
    public void setSeatId(int seatId) { this.seatId = seatId; }
    public String getSeatNumber() { return seatNumber; }
    public SeatClass getSeatClass() { return seatClass; }
    public double getSurcharge() { return surcharge; }
    public SeatStatus getStatus() { return status; }
    public void setStatus(SeatStatus status) { this.status = status; }

    @Override
    public String toString() {
        return seatNumber + (seatClass == SeatClass.BUSINESS ? " (Business)" : "");
    }
}
