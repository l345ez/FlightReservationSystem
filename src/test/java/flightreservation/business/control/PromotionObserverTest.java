package flightreservation.business.control;

import flightreservation.TestDatabaseSupport;
import flightreservation.business.entity.Customer;
import flightreservation.business.entity.Promotion;
import flightreservation.business.entity.PromotionSubscriber;
import flightreservation.data.PromotionDAO;
import flightreservation.data.UserDAO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Promotion Observer Pattern & Scheduled Release Tests")
class PromotionObserverTest extends TestDatabaseSupport {

    @Test
    @DisplayName("Promotion subject notifies attached observers, prevents duplicate attach, and honors detach")
    void promotionSubject_notifiesAttachedObserversAndRespectsDetach() {
        Promotion promo = new Promotion(1, "Spring Escape", "Save 20% on domestic flights.", 20.0,
                YearMonth.of(2027, 4));

        List<Promotion> receivedByCustomObserver = new ArrayList<>();
        PromotionSubscriber customObserver = receivedByCustomObserver::add;
        Customer customer = new Customer(10, "leo.z", "secret123", "Leo Zheng", "leo@example.com",
                "403-555-0199", true);

        promo.attach(customObserver);
        promo.attach(customObserver); // duplicate attach must be ignored
        promo.attach(customer);
        promo.detach(customObserver);

        promo.notifySubscribers();

        assertTrue(promo.isPublished());
        assertTrue(receivedByCustomObserver.isEmpty(), "Detached observer must not be notified");
        assertEquals(1, customer.getInbox().size(), "Attached customer observer must receive the promotion");
        assertEquals("Spring Escape", customer.getInbox().get(0).getTitle());
    }

    @Test
    @DisplayName("publishDuePromotions delivers due promotions only to subscribed customers using injected Clock")
    void publishDuePromotions_notifiesSubscribedCustomersOnly_atFixedClockDate() {
        YearMonth currentMonth = YearMonth.now();
        LocalDate releaseDay = currentMonth.atDay(1);
        Clock fixedClock = Clock.fixed(
                releaseDay.atStartOfDay(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault());

        PromotionController controller = new PromotionController(fixedClock);
        controller.publishDuePromotions();

        UserDAO userDAO = new UserDAO();
        Customer subscribed = (Customer) userDAO.findByUsername("sarah.k");
        Customer unsubscribed = (Customer) userDAO.findByUsername("mark.b");

        assertTrue(subscribed.isSubscribed());
        assertFalse(unsubscribed.isSubscribed());
        assertEquals(1, subscribed.getInbox().size(),
                "Subscribed customer must receive the current month's due promotion");
        assertEquals("Welcome Deals", subscribed.getInbox().get(0).getTitle());
        assertTrue(unsubscribed.getInbox().isEmpty(),
                "Unsubscribed customer must not receive promotion notifications");

        // Next month's promotion ("Winter Sale") must remain unpublished until its release date
        PromotionDAO promotionDAO = new PromotionDAO();
        Promotion nextMonthPromo = promotionDAO.findAll().stream()
                .filter(p -> "Winter Sale".equals(p.getTitle()))
                .findFirst()
                .orElseThrow();
        assertFalse(nextMonthPromo.isPublished());
    }

    @Test
    @DisplayName("Repeated publishDuePromotions calls are idempotent and do not duplicate inbox entries")
    void publishDuePromotions_isIdempotentOnRepeatedRuns() {
        LocalDate futureDate = YearMonth.now().plusMonths(1).atDay(1);
        Clock fixedClock = Clock.fixed(
                futureDate.atStartOfDay(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault());

        PromotionController controller = new PromotionController(fixedClock);
        controller.publishDuePromotions();
        controller.publishDuePromotions();

        UserDAO userDAO = new UserDAO();
        Customer subscribed = (Customer) userDAO.findByUsername("sarah.k");
        assertEquals(2, subscribed.getInbox().size(),
                "Both due promotions should appear exactly once in subscriber inbox");
    }

    @Test
    @DisplayName("Promotion validation enforces non-empty title/body and 0 < discount < 100")
    void validatePromotion_rejectsInvalidFields() {
        PromotionController controller = new PromotionController();

        assertFalse(controller.validatePromotion(new Promotion(0, "", "Body", 10, YearMonth.now())));
        assertFalse(controller.validatePromotion(new Promotion(0, "Title", "Body", 0, YearMonth.now())));
        assertFalse(controller.validatePromotion(new Promotion(0, "Title", "Body", 100, YearMonth.now())));
        assertTrue(controller.validatePromotion(new Promotion(0, "Valid Deal", "Save 15%", 15, YearMonth.now())));
    }
}
