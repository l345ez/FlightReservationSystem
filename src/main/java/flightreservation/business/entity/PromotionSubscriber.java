package flightreservation.business.entity;

/** Observer interface of the Observer pattern (Promotion is the subject). */
public interface PromotionSubscriber {
    void update(Promotion p);
}
