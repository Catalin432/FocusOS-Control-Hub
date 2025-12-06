package focusos.ui;

import java.awt.Color;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class Theme {

    // Professional dark blue palette
    public static final Color BG_DARK = new Color(8, 12, 24);
    public static final Color BG_PANEL = new Color(18, 22, 38);
    public static final Color BG_CARD = new Color(24, 30, 50);
    public static final Color ACCENT = new Color(72, 137, 255);
    public static final Color ACCENT_SOFT = new Color(120, 170, 255);
    public static final Color TEXT_PRIMARY = new Color(235, 239, 252);
    public static final Color TEXT_SECONDARY = new Color(160, 172, 196);
    public static final Color DANGER = new Color(241, 99, 95);
    public static final Color WARNING = new Color(255, 189, 66);
    public static final Color SUCCESS = new Color(96, 203, 135);

    public static void styleRoot(JPanel p) {
        p.setBackground(BG_DARK);
    }

    public static JLabel titleLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(TEXT_PRIMARY);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 22f));
        return l;
    }

    public static JLabel subtitleLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(TEXT_SECONDARY);
        l.setFont(l.getFont().deriveFont(Font.PLAIN, 13f));
        return l;
    }

    public static void stylePrimaryButton(JButton b) {
        b.setBackground(ACCENT);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(6, 18, 6, 18));
    }

    public static void styleSecondaryButton(JButton b) {
        b.setBackground(new Color(32, 40, 65));
        b.setForeground(TEXT_PRIMARY);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
        b.setContentAreaFilled(true);
        b.setOpaque(true);
    }

    public static void styleChip(JComponent c) {
        c.setBackground(BG_CARD);
        c.setForeground(TEXT_PRIMARY);
        c.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
    }

    public static void styleCard(JPanel p) {
        p.setBackground(BG_CARD);
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    }
}
