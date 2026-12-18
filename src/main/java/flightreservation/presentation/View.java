package flightreservation.presentation;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionListener;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Abstract base class of all boundary classes. Each view owns one window. */
public abstract class View {
    protected static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    protected static final Color ACCENT = new Color(0x1F3864);

    protected JFrame frame;

    protected View(String title, int width, int height) {
        frame = new JFrame("Flight Reservation System – " + title);
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.setSize(width, height);
    }

    /** Shows the window. Subclasses build their content before calling this. */
    public void display() {
        if (!frame.isVisible()) {
            frame.setLocationRelativeTo(null);
        }
        frame.setVisible(true);
        frame.toFront();
    }

    public void showError(String message) {
        JOptionPane.showMessageDialog(frame, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public void showConfirmation(String message) {
        JOptionPane.showMessageDialog(frame, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    // ------------------------------------------------------------------ small UI helpers for the subclasses

    protected static JTable table(String... columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable t = new JTable(model);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setRowHeight(22);
        t.setAutoCreateRowSorter(true);
        return t;
    }

    protected static DefaultTableModel model(JTable t) {
        return (DefaultTableModel) t.getModel();
    }

    /** Index into the backing list of the selected row, or -1 (respects sorting). */
    protected static int selectedIndex(JTable t) {
        int row = t.getSelectedRow();
        return row < 0 ? -1 : t.convertRowIndexToModel(row);
    }

    protected static JButton button(String text, ActionListener action) {
        JButton b = new JButton(text);
        b.addActionListener(action);
        return b;
    }

    protected static JPanel buttonBar(JButton... buttons) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        for (JButton b : buttons) {
            p.add(b);
        }
        return p;
    }

    protected static JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 18f));
        l.setForeground(ACCENT);
        l.setBorder(BorderFactory.createEmptyBorder(10, 12, 6, 12));
        return l;
    }

    protected static String fmt(LocalDateTime t) {
        return t == null ? "" : t.format(DATE_TIME);
    }

    protected static String money(double amount) {
        return String.format("%.2f CAD", amount);
    }
}
