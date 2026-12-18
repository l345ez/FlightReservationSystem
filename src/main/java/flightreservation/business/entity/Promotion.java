package flightreservation.business.entity;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** Monthly promotion news. Subject of the Observer pattern. */
public class Promotion {
    private int promotionId;
    private String title;
    private String text;
    private double discountPercent;
    private YearMonth month;
    private LocalDate releaseDate;
    private boolean published;
    private List<PromotionSubscriber> subscribers = new ArrayList<>();

    public Promotion(int promotionId, String title, String text, double discountPercent, YearMonth month) {
        this.promotionId = promotionId;
        this.title = title;
        this.text = text;
        this.discountPercent = discountPercent;
        this.month = month;
        this.releaseDate = month.atDay(1);
    }

    public void attach(PromotionSubscriber s) {
        if (!subscribers.contains(s)) {
            subscribers.add(s);
        }
    }

    public void detach(PromotionSubscriber s) {
        subscribers.remove(s);
    }

    /** Pushes this promotion to every attached subscriber and marks it as published. */
    public void notifySubscribers() {
        for (PromotionSubscriber s : subscribers) {
            s.update(this);
        }
        published = true;
    }

    /** Due when not yet published and the release date has been reached. */
    public boolean isDue(LocalDate today) {
        return !published && !releaseDate.isAfter(today);
    }

    public int getPromotionId() { return promotionId; }
    public void setPromotionId(int promotionId) { this.promotionId = promotionId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public double getDiscountPercent() { return discountPercent; }
    public void setDiscountPercent(double discountPercent) { this.discountPercent = discountPercent; }
    public YearMonth getMonth() { return month; }
    public void setMonth(YearMonth month) { this.month = month; this.releaseDate = month.atDay(1); }
    public LocalDate getReleaseDate() { return releaseDate; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public List<PromotionSubscriber> getSubscribers() { return subscribers; }

    @Override
    public String toString() {
        return title + " (" + month + ")";
    }
}
