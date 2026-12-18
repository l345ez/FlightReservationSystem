package flightreservation.business.control;

import java.time.YearMonth;

/** Strategy interface for payment processing. A real provider could replace the simulated one. */
public interface PaymentProcessor {
    boolean process(double amount, String number, YearMonth expiry);
}
