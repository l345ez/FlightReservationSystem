package flightreservation.business.control;

import java.time.YearMonth;

/** Concrete strategy: simulates a card payment. No money is transferred. */
class SimulatedCardProcessor implements PaymentProcessor {

    /** Card numbers ending in this suffix are declined so that a declined payment can be demonstrated. */
    private static final String DECLINED_SUFFIX = "0000";

    /** Approves every card that has passed the format check of the payment controller, except the test decline card. */
    @Override
    public boolean process(double amount, String number, YearMonth expiry) {
        if (amount <= 0 || number == null || number.length() != 16 || expiry == null) {
            return false;
        }
        return !number.endsWith(DECLINED_SUFFIX);
    }
}
