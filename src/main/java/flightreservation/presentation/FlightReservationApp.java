package flightreservation.presentation;

import flightreservation.business.control.PromotionController;
import flightreservation.data.DatabaseManager;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Entry point. Prepares the database, publishes due promotions, starts the hourly promotion check
 * and shows the login form, where the user chooses to run the program as a customer, flight agent
 * or system administrator.
 */
public class FlightReservationApp {

    /** Hourly interval for checking and publishing scheduled monthly promotions. */
    private static final int ONE_HOUR_MS = 60 * 60 * 1000;

    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                }
            }
        } catch (Exception ignored) {
            // the default look and feel is fine as well
        }
        DatabaseManager.getInstance().initSchema();

        // -Dfrs.today=2026-12-01 simulates another date for the monthly promotion check
        String today = System.getProperty("frs.today");
        Clock clock = today == null ? Clock.systemDefaultZone()
                : Clock.fixed(LocalDate.parse(today).atStartOfDay(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault());
        PromotionController promotionController = new PromotionController(clock);
        promotionController.publishDuePromotions();
        Timer timer = new Timer(ONE_HOUR_MS, e -> promotionController.publishDuePromotions());
        timer.start();

        SwingUtilities.invokeLater(() -> new LoginForm().display());
    }
}
