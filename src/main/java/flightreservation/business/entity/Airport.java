package flightreservation.business.entity;

/** An airport, identified by its IATA code. */
public class Airport {
    private String code;
    private String name;
    private String city;

    public Airport(String code, String name, String city) {
        this.code = code;
        this.name = name;
        this.city = city;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getCity() { return city; }

    @Override
    public String toString() {
        return code + " " + city;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Airport && ((Airport) o).code.equals(code);
    }

    @Override
    public int hashCode() {
        return code.hashCode();
    }
}
