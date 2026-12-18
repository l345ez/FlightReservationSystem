package flightreservation.presentation;

import flightreservation.business.control.PromotionController;
import flightreservation.business.entity.Promotion;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** Monthly promotion news for the administrator (use case Manage monthly news). */
class PromotionEditor extends View {
    private JTable promotionTable;
    private final PromotionController promotionController = new PromotionController();
    private List<Promotion> promotions = new ArrayList<>();

    PromotionEditor() {
        super("Monthly promotion news", 820, 400);
        promotionTable = table("Title", "Month", "Release date", "Discount", "Published");
        frame.add(heading("Monthly promotion news"), BorderLayout.NORTH);
        frame.add(new JScrollPane(promotionTable), BorderLayout.CENTER);
        frame.add(buttonBar(button("New promotion", e -> edit(null)), button("Edit", e -> editSelected()),
                button("Delete", e -> delete()), button("Publish now", e -> publishNow()),
                button("Close", e -> frame.dispose())), BorderLayout.SOUTH);
        reload();
    }

    private void reload() {
        promotions = promotionController.listPromotions();
        model(promotionTable).setRowCount(0);
        for (Promotion p : promotions) {
            model(promotionTable).addRow(new Object[] {p.getTitle(), p.getMonth(), p.getReleaseDate(),
                String.format("%.0f %%", p.getDiscountPercent()), p.isPublished() ? "yes" : "no"});
        }
    }

    private Promotion selected() {
        int i = selectedIndex(promotionTable);
        if (i < 0) {
            showError("Please select a promotion first.");
            return null;
        }
        return promotions.get(i);
    }

    private void editSelected() {
        Promotion p = selected();
        if (p == null) {
            return;
        }
        if (p.isPublished()) {
            showError("This promotion has already been published and can no longer be edited.");
            return;
        }
        edit(p);
    }

    private void edit(Promotion existing) {
        JTextField title = new JTextField(existing == null ? "" : existing.getTitle());
        JTextArea text = new JTextArea(existing == null ? "" : existing.getText(), 4, 30);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        JTextField discount = new JTextField(existing == null ? "15" : String.valueOf(existing.getDiscountPercent()));
        JTextField month = new JTextField(existing == null ? YearMonth.now().plusMonths(1).toString()
                : existing.getMonth().toString());
        Object[] form = {"Title", title, "Text", new JScrollPane(text), "Discount (%)", discount,
            "Month (yyyy-mm, released on the 1st)", month};
        if (JOptionPane.showConfirmDialog(frame, form, existing == null ? "New promotion" : "Edit promotion",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        Promotion p;
        try {
            p = new Promotion(existing == null ? 0 : existing.getPromotionId(), title.getText().trim(),
                    text.getText().trim(), Double.parseDouble(discount.getText().trim()),
                    YearMonth.parse(month.getText().trim()));
        } catch (NumberFormatException | DateTimeParseException ex) {
            showError("Please enter the discount as a number and the month as yyyy-mm.");
            return;
        }
        if (!promotionController.validatePromotion(p)) {
            showError(promotionController.getLastError());
            return;
        }
        for (Promotion other : promotions) {
            if (other.getPromotionId() != p.getPromotionId() && other.getMonth().equals(p.getMonth())) {
                int answer = JOptionPane.showConfirmDialog(frame, "A promotion for " + p.getMonth()
                        + " already exists (\"" + other.getTitle() + "\"). Replace it?", "Replace promotion",
                        JOptionPane.YES_NO_OPTION);
                if (answer != JOptionPane.YES_OPTION) {
                    return;
                }
                promotionController.deletePromotion(other);
            }
        }
        if (existing == null) {
            promotionController.savePromotion(p);
        } else {
            promotionController.editPromotion(p);
        }
        reload();
        showConfirmation("The promotion has been saved. It will be published on " + p.getReleaseDate() + ".");
    }

    private void delete() {
        Promotion p = selected();
        if (p == null) {
            return;
        }
        if (JOptionPane.showConfirmDialog(frame, "Delete \"" + p.getTitle() + "\"?", "Delete promotion",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            promotionController.deletePromotion(p);
            reload();
        }
    }

    private void publishNow() {
        Promotion p = selected();
        if (p == null) {
            return;
        }
        if (p.isPublished()) {
            showError("This promotion has already been published.");
            return;
        }
        promotionController.publishPromotion(p);
        reload();
        showConfirmation("\"" + p.getTitle() + "\" has been published to all subscribed customers.");
    }
}
