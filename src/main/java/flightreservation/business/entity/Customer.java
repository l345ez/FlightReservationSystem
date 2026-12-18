package flightreservation.business.entity;

import java.util.ArrayList;
import java.util.List;

/** A customer. Observer of promotions when subscribed. */
public class Customer extends User implements PromotionSubscriber {
    private boolean subscribed;
    private List<Reservation> reservations = new ArrayList<>();
    private List<Promotion> inbox = new ArrayList<>();

    public Customer(int userId, String username, String plainPassword, String name, String email, String phone,
                    boolean subscribed) {
        super(userId, username, plainPassword, name, email, phone);
        this.subscribed = subscribed;
    }

    @Override
    public Role getRole() {
        return Role.CUSTOMER;
    }

    /** Observer callback: a published promotion arrives in the news inbox. */
    @Override
    public void update(Promotion p) {
        for (Promotion existing : inbox) {
            if (existing.getPromotionId() == p.getPromotionId()) {
                return;
            }
        }
        inbox.add(p);
    }

    public void addReservation(Reservation r) {
        if (!reservations.contains(r)) {
            reservations.add(r);
        }
    }

    public boolean isSubscribed() { return subscribed; }
    public void setSubscribed(boolean subscribed) { this.subscribed = subscribed; }
    public List<Reservation> getReservations() { return reservations; }
    public List<Promotion> getInbox() { return inbox; }
}
