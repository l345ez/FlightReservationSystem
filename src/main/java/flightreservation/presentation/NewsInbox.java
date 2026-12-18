package flightreservation.presentation;

import flightreservation.business.entity.Promotion;

import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.util.List;

/** News inbox of a customer: the monthly promotions that were published to them. */
class NewsInbox extends View {
    private JList<Promotion> newsList;
    private final JTextArea detail = new JTextArea();

    NewsInbox() {
        super("News inbox", 640, 380);
    }

    public void displayPromotionNews(List<Promotion> list) {
        DefaultListModel<Promotion> model = new DefaultListModel<>();
        for (Promotion p : list) {
            model.addElement(p);
        }
        newsList = new JList<>(model);
        detail.setEditable(false);
        detail.setLineWrap(true);
        detail.setWrapStyleWord(true);
        newsList.addListSelectionListener(e -> {
            Promotion p = newsList.getSelectedValue();
            detail.setText(p == null ? "" : p.getTitle() + "\n\n" + p.getText() + "\n\nDiscount: "
                    + String.format("%.0f %%", p.getDiscountPercent()) + "\nValid for: " + p.getMonth());
        });
        frame.getContentPane().removeAll();
        frame.getContentPane().setLayout(new BorderLayout());
        frame.add(heading("Monthly promotion news"), BorderLayout.NORTH);
        if (list.isEmpty()) {
            frame.add(new JLabel("   No promotion has arrived yet."), BorderLayout.CENTER);
        } else {
            JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(newsList),
                    new JScrollPane(detail));
            split.setDividerLocation(230);
            frame.add(split, BorderLayout.CENTER);
            newsList.setSelectedIndex(0);
        }
        frame.add(buttonBar(button("Close", e -> frame.dispose())), BorderLayout.SOUTH);
    }
}
