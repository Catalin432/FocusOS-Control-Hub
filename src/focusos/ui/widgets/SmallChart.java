package focusos.ui.widgets;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayDeque;
import java.util.Deque;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

import focusos.ui.Theme;

public class SmallChart extends JPanel {

    private final Deque<Double> series = new ArrayDeque<>();
    private final int maxPoints = 60;

    public SmallChart() {
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
    }

    public void addSample(double v) {
        if (series.size() >= maxPoints) {
            series.removeFirst();
        }
        series.addLast(v);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int inset = 14;
        int w = getWidth() - inset * 2;
        int h = getHeight() - inset * 2;
        int x0 = inset;
        int y0 = inset;

        g2.setColor(Theme.BG_PANEL);
        g2.fillRoundRect(x0, y0, w, h, 14, 14);

        g2.setColor(new Color(70, 84, 120));
        g2.setStroke(new BasicStroke(1.3f));
        g2.drawRoundRect(x0, y0, w, h, 14, 14);

        if (series.size() < 2) {
            g2.dispose();
            return;
        }

        double[] arr = series.stream().mapToDouble(Double::doubleValue).toArray();
        double maxVal = 0;
        for (double v : arr) {
            if (v > maxVal) maxVal = v;
        }
        if (maxVal < 1) maxVal = 1;

        int plotX = x0 + 8;
        int plotY = y0 + 8;
        int plotW = w - 16;
        int plotH = h - 16;

        double stepX = plotW / (double) (maxPoints - 1);
        int baseY = plotY + plotH - 6;

        g2.setColor(new Color(130, 180, 255));
        g2.setStroke(new BasicStroke(1.5f));
        g2.setClip(plotX, plotY, plotW, plotH);

        for (int i = 1; i < arr.length; i++) {
            int x1 = plotX + (int) (stepX * (i - 1));
            int x2 = plotX + (int) (stepX * i);
            int y1 = baseY - (int) (plotH * arr[i - 1] / maxVal);
            int y2 = baseY - (int) (plotH * arr[i] / maxVal);
            g2.drawLine(x1, y1, x2, y2);
        }

        g2.setClip(null);
        g2.dispose();
    }
}
