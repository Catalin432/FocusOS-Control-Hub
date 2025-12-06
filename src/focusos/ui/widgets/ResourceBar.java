package focusos.ui.widgets;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

import focusos.ui.Theme;

public class ResourceBar extends JPanel {

    private double value;
    private String label = "";
    private final JLabel titleLabel;

    public ResourceBar(String title, String emoji) {
        setOpaque(false);
        setLayout(new java.awt.BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(8, 12, 10, 12));
        setPreferredSize(new java.awt.Dimension(0, 110));

        titleLabel = new JLabel(emoji + "  " + title);
        titleLabel.setForeground(Theme.TEXT_SECONDARY);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 14f));
        add(titleLabel, java.awt.BorderLayout.NORTH);
    }

    public void setData(double value, String label) {
        this.value = Math.max(0, Math.min(100, value));
        this.label = label;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth() - 40;
        int h = 28;
        int x = 20;
        int y = getHeight() - h - 14;

        g2.setColor(new Color(34, 40, 66));
        g2.fillRoundRect(x, y, w, h, h, h);

        Color fill;
        if (value < 60) fill = Theme.SUCCESS;
        else if (value < 85) fill = Theme.WARNING;
        else fill = Theme.DANGER;

        int filled = (int) (w * value / 100.0);
        g2.setColor(fill);
        g2.fillRoundRect(x, y, filled, h, h, h);

        g2.setColor(new Color(10, 10, 16));
        g2.setStroke(new BasicStroke(1.6f));
        g2.drawRoundRect(x, y, w, h, h, h);

        g2.setFont(getFont().deriveFont(Font.BOLD, 13f));
        String text = label;
        int tw = g2.getFontMetrics().stringWidth(text);
        int tx = x + w / 2 - tw / 2;
        int ty = y + h / 2 + g2.getFontMetrics().getAscent() / 2 - 3;
        g2.setColor(Theme.TEXT_PRIMARY);
        g2.drawString(text, tx, ty);

        g2.dispose();
    }
}
