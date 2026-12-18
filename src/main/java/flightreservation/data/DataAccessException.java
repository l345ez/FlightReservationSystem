package flightreservation.data;

/** Unchecked wrapper for SQL errors, so that controllers do not depend on java.sql. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message + ": " + cause.getMessage(), cause);
    }
}
