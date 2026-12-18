package flightreservation.business.control;

import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Promotion;
import flightreservation.data.PromotionDAO;
import flightreservation.data.UserDAO;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Control class of the use cases Manage monthly news and Publish monthly news.
 * The clock is injected so that tests and the demonstration can use any date.
 */
public class PromotionController {
    private final PromotionDAO promotionDAO = new PromotionDAO();
    private final UserDAO userDAO = new UserDAO();
    private final Clock clock;
    private String lastError = "";

    public PromotionController() {
        this(Clock.systemDefaultZone());
    }

    public PromotionController(Clock clock) {
        this.clock = clock;
    }

    public List<Promotion> listPromotions() {
        return promotionDAO.findAll();
    }

    public boolean validatePromotion(Promotion p) {
        if (p.getTitle() == null || p.getTitle().isBlank() || p.getText() == null || p.getText().isBlank()) {
            return fail("Please enter a title and a text.");
        }
        if (p.getDiscountPercent() <= 0 || p.getDiscountPercent() >= 100) {
            return fail("The discount must be between 0 and 100 percent.");
        }
        if (p.getMonth() == null) {
            return fail("Please enter the month.");
        }
        lastError = "";
        return true;
    }

    public void savePromotion(Promotion p) {
        promotionDAO.save(p);
    }

    public void editPromotion(Promotion p) {
        promotionDAO.update(p);
    }

    public void deletePromotion(Promotion p) {
        promotionDAO.delete(p);
    }

    /** Observer pattern: attaches all subscribed customers, notifies them and stores their inboxes. */
    public void publishPromotion(Promotion p) {
        List<Customer> subscribers = userDAO.findSubscribers();
        for (Customer c : subscribers) {
            p.attach(c);
        }
        p.notifySubscribers();
        for (Customer c : subscribers) {
            userDAO.update(c);
            p.detach(c);
        }
        promotionDAO.update(p);
    }

    /** Publishes every promotion whose release date has been reached. Runs at start-up and every hour. */
    public void publishDuePromotions() {
        LocalDate today = LocalDate.now(clock);
        for (Promotion p : promotionDAO.findDue(today)) {
            if (p.isDue(today)) {
                publishPromotion(p);
            }
        }
    }

    public String getLastError() { return lastError; }

    private boolean fail(String message) {
        lastError = message;
        return false;
    }
}
