package focusos.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

import focusos.model.ProcessInfo;
import focusos.model.SystemSnapshot;
import focusos.ui.widgets.ResourceBar;
import focusos.ui.widgets.SmallChart;

public class DashboardPanel extends JPanel {

    private final ResourceBar cpuBar;
    private final ResourceBar ramBar;

    private final SmallChart cpuChart = new SmallChart();
    private final SmallChart ramChart = new SmallChart();
    private final SmallChart netChart = new SmallChart();

    private final JLabel cpuChip = new JLabel();
    private final JLabel ramChip = new JLabel();
    private final JLabel tempChip = new JLabel();
    private final JLabel netChip = new JLabel();

    private final JLabel heatStatus = new JLabel();
    private final JLabel gamingStatus = new JLabel();
    private final JLabel focusStatus = new JLabel();
    private final JLabel netStatus = new JLabel();

    public DashboardPanel(ResourceBar cpuBar, ResourceBar ramBar) {
        this.cpuBar = cpuBar;
        this.ramBar = ramBar;

        setLayout(new BorderLayout(10, 10));
        Theme.styleRoot(this);

        buildTopBars();
        buildCharts();
        buildBottomCards();
    }

    private void buildTopBars() {
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setBackground(Theme.BG_DARK);
        top.setBorder(BorderFactory.createEmptyBorder(4, 0, 8, 0));

        JPanel bars = new JPanel(new GridLayout(1, 2, 10, 0));
        bars.setBackground(Theme.BG_DARK);
        bars.setBorder(BorderFactory.createEmptyBorder(6, 8, 4, 8));
        bars.setPreferredSize(new Dimension(0, 130));
        bars.add(cpuBar);
        bars.add(ramBar);

        JPanel chips = new JPanel(new GridLayout(1, 4, 8, 0));
        chips.setBackground(Theme.BG_DARK);
        chips.setBorder(BorderFactory.createEmptyBorder(2, 8, 0, 8));

        styleChip(cpuChip, "\uD83D\uDD25 CPU");
        styleChip(ramChip, "\uD83D\uDCBE RAM");
        styleChip(tempChip, "\uD83E\uDD75 TEMP");
        styleChip(netChip, "\uD83D\uDCE1 NET");

        chips.add(cpuChip);
        chips.add(ramChip);
        chips.add(tempChip);
        chips.add(netChip);

        top.add(bars, BorderLayout.NORTH);
        top.add(chips, BorderLayout.SOUTH);

        add(top, BorderLayout.NORTH);
    }

    private void styleChip(JLabel l, String label) {
        l.setOpaque(true);
        l.setBackground(Theme.BG_CARD);
        l.setForeground(Theme.TEXT_PRIMARY);
        l.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        l.setText(label + ": --");
    }

    private void buildCharts() {
        JPanel charts = new JPanel(new GridLayout(1, 3, 10, 10));
        charts.setBackground(Theme.BG_DARK);
        charts.setBorder(BorderFactory.createEmptyBorder(12, 8, 8, 8));

        charts.add(wrapChart(cpuChart, "CPU timeline"));
        charts.add(wrapChart(ramChart, "RAM timeline"));
        charts.add(wrapChart(netChart, "Network timeline"));

        cpuChart.setPreferredSize(new Dimension(200, 120));
        ramChart.setPreferredSize(new Dimension(200, 120));
        netChart.setPreferredSize(new Dimension(200, 120));

        add(charts, BorderLayout.CENTER);
    }

    private JPanel wrapChart(SmallChart chart, String title) {
        JPanel card = new JPanel(new BorderLayout());
        Theme.styleCard(card);
        card.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        JLabel l = Theme.subtitleLabel(title);
        l.setForeground(Theme.ACCENT_SOFT);
        card.add(l, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private void buildBottomCards() {
        JPanel bottom = new JPanel(new GridLayout(1, 4, 10, 10));
        bottom.setBackground(Theme.BG_DARK);
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));

        JPanel heat = makeInfoCard("Heat Alert", heatStatus);
        JPanel game = makeInfoCard("Gaming Boost", gamingStatus);
        JPanel focus = makeInfoCard("Focus Productivity", focusStatus);
        JPanel net = makeInfoCard("Network Health", netStatus);

        bottom.add(heat);
        bottom.add(game);
        bottom.add(focus);
        bottom.add(net);

        add(bottom, BorderLayout.SOUTH);
    }

    private JPanel makeInfoCard(String title, JLabel valueLabel) {
        JPanel card = new JPanel(new BorderLayout());
        Theme.styleCard(card);
        JLabel tl = Theme.subtitleLabel(title);
        valueLabel.setForeground(Theme.TEXT_PRIMARY);
        valueLabel.setFont(valueLabel.getFont().deriveFont(13f));
        card.add(tl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    public void updateFromSnapshot(SystemSnapshot snap) {
        double ramPercent = 100.0 * snap.ramUsedMb / snap.ramTotalMb;
        double cpuPercent = snap.cpuPercent;

        cpuBar.setData(cpuPercent, String.format("%.1f%%", cpuPercent));
        ramBar.setData(ramPercent, String.format("%.0f MB / %.0f MB", snap.ramUsedMb, snap.ramTotalMb));

        cpuChart.addSample(cpuPercent);
        ramChart.addSample(ramPercent);

        double netAvg = 0;
        if (!snap.processes.isEmpty()) {
            double sum = 0;
            for (ProcessInfo p : snap.processes) {
                sum += p.netDownKb + p.netUpKb;
            }
            netAvg = sum / snap.processes.size();
        }
        netChart.addSample(netAvg);

        cpuChip.setText(String.format("\uD83D\uDD25 CPU: %.1f%%", cpuPercent));
        ramChip.setText(String.format("\uD83D\uDCBE RAM: %.0f%%", ramPercent));
        tempChip.setText(String.format("\uD83E\uDD75 TEMP: %.1f°C", snap.temperatureC));
        netChip.setText(String.format("\uD83D\uDCE1 NET: %.1f KB/s", netAvg));

        // Heat card
        String heatText;
        if (snap.temperatureC < 65) {
            heatStatus.setForeground(Theme.SUCCESS);
            heatText = "Temperatur\u0103 normal\u0103";
        } else if (snap.temperatureC < 80) {
            heatStatus.setForeground(Theme.WARNING);
            heatText = "Avertizare: \u00cenc\u0103rcare mare";
        } else {
            heatStatus.setForeground(Theme.DANGER);
            heatText = "CRITIC: throttle recomandat";
        }
        heatStatus.setText(heatText);

        // Gaming card
        boolean gameRunning = false;
        for (ProcessInfo p : snap.processes) {
            if (p.game && p.cpuPercent > 10) {
                gameRunning = true;
                break;
            }
        }
        if (gameRunning) {
            gamingStatus.setForeground(Theme.ACCENT_SOFT);
            gamingStatus.setText("Game detectat – boost CPU / Net");
        } else {
            gamingStatus.setForeground(Theme.TEXT_SECONDARY);
            gamingStatus.setText("Niciun joc activ");
        }

        // Focus card
        int blocked = 0;
        for (ProcessInfo p : snap.processes) {
            if (p.distracting && !p.system) blocked++;
        }
        focusStatus.setText("Aplica\u021bii \"distractive\" identificate: " + blocked);

        // Network card
        if (netAvg < 80) {
            netStatus.setForeground(Theme.SUCCESS);
            netStatus.setText("Re\u021bea stabil\u0103");
        } else if (netAvg < 220) {
            netStatus.setForeground(Theme.WARNING);
            netStatus.setText("Trafic mediu – verific\u0103");
        } else {
            netStatus.setForeground(Theme.DANGER);
            netStatus.setText("Trafic ridicat – posibil download");
        }
    }
}
