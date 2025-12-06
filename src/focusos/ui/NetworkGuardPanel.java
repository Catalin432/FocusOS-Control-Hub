package focusos.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;

import focusos.core.NetworkGuard;
import focusos.core.NetworkGuard.NetInfo;
import focusos.model.ProcessInfo;
import focusos.model.SystemSnapshot;

public class NetworkGuardPanel extends JPanel {

    private final NetworkGuard guard;
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTable table;

    private final JLabel downloadCard = new JLabel();
    private final JLabel uploadCard = new JLabel();
    private final JLabel connCard = new JLabel();
    private final JLabel pingCard = new JLabel();
    private final JLabel lossCard = new JLabel();

    private final JLabel gamingLabel = new JLabel();
    private final JLabel autoThrottleLabel = new JLabel();
    private final JLabel firewallLabel = new JLabel("\uD83D\uDEA8 Firewall Simulation: OFF");
    private boolean firewallOn = false;

    private final DualSparkline chart = new DualSparkline();
    private final DefaultListModel<String> alertsModel = new DefaultListModel<>();
    private final JList<String> alertsList = new JList<>(alertsModel);
    private final JLabel protocolLabel = new JLabel();

    public NetworkGuardPanel(NetworkGuard guard) {
        this.guard = guard;
        setLayout(new BorderLayout(8, 8));
        Theme.styleRoot(this);

        JPanel header = buildHeader();
        JPanel stats = buildStats();
        JPanel chartPanel = buildChart();
        JPanel filters = buildFilters();

        String[] cols = { "Proces", "PID", "Down KB/s", "Up KB/s", "Tip", "Risc", "Control" };
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 1) return Integer.class;
                if (columnIndex == 2 || columnIndex == 3) return Double.class;
                return String.class;
            }
        };

        table = new JTable(model);
        table.setRowHeight(26);
        table.setBackground(Theme.BG_PANEL);
        table.setForeground(Theme.TEXT_PRIMARY);
        table.setShowGrid(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setIntercellSpacing(new Dimension(0, 2));
        table.setSelectionBackground(Theme.ACCENT);
        table.setSelectionForeground(Color.WHITE);
        table.setDefaultRenderer(Object.class, new BaseCellRenderer());
        table.getColumnModel().getColumn(2).setCellRenderer(new NetBarRenderer(true));
        table.getColumnModel().getColumn(3).setCellRenderer(new NetBarRenderer(false));
        table.getColumnModel().getColumn(5).setCellRenderer(new RiskCellRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(new ControlCellRenderer());

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JTableHeader th = table.getTableHeader();
        th.setBackground(Theme.ACCENT_SOFT);
        th.setForeground(Color.BLACK);
        th.setFont(th.getFont().deriveFont(Font.BOLD, 12f));

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.getViewport().setBackground(Theme.BG_DARK);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());

        JPanel right = buildAlertsPanel();

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, right);
        split.setResizeWeight(0.63);
        split.setBorder(BorderFactory.createEmptyBorder());

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(Theme.BG_DARK);
        center.add(filters, BorderLayout.NORTH);
        center.add(split, BorderLayout.CENTER);

        JPanel topRow = new JPanel(new BorderLayout(10, 0));
        topRow.setBackground(Theme.BG_DARK);
        topRow.add(stats, BorderLayout.CENTER);
        topRow.add(chartPanel, BorderLayout.EAST);

        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setBackground(Theme.BG_DARK);
        body.add(topRow, BorderLayout.NORTH);
        body.add(center, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BG_DARK);
        JLabel title = Theme.titleLabel("Net Shield");
        JLabel subtitle = Theme.subtitleLabel("Monitorizare trafic + NetBoost + Firewall Simulation");
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);
        return header;
    }

    private JPanel buildStats() {
        JPanel stats = new JPanel(new java.awt.GridLayout(1, 5, 10, 0));
        stats.setBackground(Theme.BG_DARK);
        stats.add(statCard("Total Download", downloadCard));
        stats.add(statCard("Total Upload", uploadCard));
        stats.add(statCard("Conexiuni active", connCard));
        stats.add(statCard("Ping", pingCard));
        stats.add(statCard("Packet Loss", lossCard));
        return stats;
    }

    private JPanel buildChart() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Theme.BG_DARK);
        JPanel card = new JPanel(new BorderLayout());
        Theme.styleCard(card);
        card.setPreferredSize(new Dimension(320, 160));
        JLabel l = Theme.subtitleLabel("Network Activity Timeline");
        l.setFont(l.getFont().deriveFont(Font.BOLD, 13f));
        card.add(l, BorderLayout.NORTH);
        chart.setPreferredSize(new Dimension(250, 130));
        card.add(chart, BorderLayout.CENTER);
        p.add(card, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildFilters() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        p.setBackground(Theme.BG_DARK);

        JButton all = makeFilterButton("All", null);
        JButton http = makeFilterButton("HTTP/HTTPS", "HTTP");
        JButton udp = makeFilterButton("UDP", "UDP");
        JButton risk = makeFilterButton("Risk High", "High");

        p.add(all);
        p.add(http);
        p.add(udp);
        p.add(risk);
        return p;
    }

    private JButton makeFilterButton(String text, String filterKey) {
        JButton b = new JButton(text);
        Theme.styleSecondaryButton(b);
        b.addActionListener(e -> applyFilter(filterKey));
        return b;
    }

    private JPanel buildAlertsPanel() {
        JPanel card = new JPanel(new BorderLayout(6, 6));
        Theme.styleCard(card);
        card.setPreferredSize(new Dimension(360, 0));

        JLabel title = Theme.subtitleLabel("Alerts & Controls");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));

        firewallLabel.setForeground(Theme.TEXT_PRIMARY);
        firewallLabel.setFont(firewallLabel.getFont().deriveFont(Font.BOLD, 12f));
        firewallLabel.setOpaque(true);
        firewallLabel.setBackground(new Color(56, 32, 32));
        firewallLabel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        JButton firewallBtn = new JButton("Toggle Firewall Simulation");
        Theme.stylePrimaryButton(firewallBtn);
        firewallBtn.addActionListener(e -> toggleFirewall());

        gamingLabel.setForeground(Theme.TEXT_SECONDARY);
        autoThrottleLabel.setForeground(Theme.TEXT_SECONDARY);
        protocolLabel.setForeground(Theme.TEXT_SECONDARY);

        alertsList.setBackground(Theme.BG_PANEL);
        alertsList.setForeground(Theme.TEXT_PRIMARY);
        alertsList.setSelectionBackground(Theme.ACCENT);
        alertsList.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        alertsList.setFont(alertsList.getFont().deriveFont(12f));
        JScrollPane sp = new JScrollPane(alertsList);
        sp.getViewport().setBackground(Theme.BG_PANEL);
        sp.setPreferredSize(new Dimension(320, 140));

        JPanel topRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        topRow.setBackground(Theme.BG_CARD);
        topRow.add(firewallBtn);
        topRow.add(firewallLabel);

        JPanel info = new JPanel(new java.awt.GridLayout(3, 1, 4, 4));
        info.setBackground(Theme.BG_CARD);
        info.add(gamingLabel);
        info.add(autoThrottleLabel);
        info.add(protocolLabel);

        JPanel content = new JPanel(new BorderLayout(4, 6));
        content.setBackground(Theme.BG_CARD);
        content.add(topRow, BorderLayout.NORTH);
        content.add(sp, BorderLayout.CENTER);
        content.add(info, BorderLayout.SOUTH);

        card.add(title, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    public void updateFromSnapshot(SystemSnapshot snap) {
        double down = snap.netDownTotalKb;
        double up = snap.netUpTotalKb;
        downloadCard.setText(String.format("%.2f MB/s", down / 1024.0));
        uploadCard.setText(String.format("%.2f MB/s", up / 1024.0));
        connCard.setText(snap.connections + " conexiuni");
        pingCard.setText(String.format("%.0f ms", snap.pingMs));
        lossCard.setText(String.format("%.2f%%", snap.packetLoss));

        chart.addSamples(down, up);

        model.setRowCount(0);
        List<NetInfo> top = guard.topNetworkProcesses(snap.processes, 12);
        for (NetInfo n : top) {
            ProcessInfo p = n.process;
            String tip = p.protocol;
            if (p.game) tip = "UDP (Game)";
            else if (p.protocol.equals("HTTPS")) tip = "HTTPS";
            String risk = guard.riskLabel(p);
            String control = p.blocked ? "Blocked" : (p.throttled ? "Throttled" : "Block | Throttle");
            model.addRow(new Object[] {
                    p.name,
                    (int) p.pid,
                    p.netDownKb,
                    p.netUpKb,
                    tip,
                    risk,
                    control
            });
        }

        alertsModel.clear();
        List<String> alerts = guard.suspiciousConnections(snap.processes);
        if (alerts.isEmpty()) {
            alertsModel.addElement("Nicio conexiune suspecta detectata acum.");
        } else {
            for (String s : alerts) alertsModel.addElement(s);
        }

        gamingLabel.setText(guard.hasGamingBoost(snap.processes)
                ? "\uD83C\uDFAE Gaming NetBoost: ON (prioritize UDP)"
                : "\uD83D\uDC64 Gaming NetBoost: OFF");

        List<String> throttle = guard.autoThrottleTargets(snap.processes);
        if (throttle.isEmpty()) {
            autoThrottleLabel.setText("\u23F3 Auto-Throttle: nimic critic de limitat acum.");
        } else {
            autoThrottleLabel.setText("\u23F3 Auto-Throttle sugereaza limitare pentru: " + String.join(", ", throttle));
        }

        Map<String, Double> share = guard.protocolShare(snap.processes);
        if (share.isEmpty()) {
            protocolLabel.setText("Protocol usage: n/a");
        } else {
            StringBuilder sb = new StringBuilder("Protocol usage: ");
            for (Map.Entry<String, Double> e : share.entrySet()) {
                sb.append(e.getKey()).append(" ").append(String.format("%.0f%%", e.getValue())).append("  ");
            }
            protocolLabel.setText(sb.toString());
        }
    }

    private JPanel statCard(String title, JLabel valueLabel) {
        JPanel card = new JPanel(new BorderLayout());
        Theme.styleCard(card);
        JLabel t = Theme.subtitleLabel(title);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 13f));
        valueLabel.setForeground(Theme.TEXT_PRIMARY);
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 16f));
        card.add(t, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private void applyFilter(String key) {
        if (key == null) {
            sorter.setRowFilter(null);
            return;
        }
        if (key.equals("High")) {
            sorter.setRowFilter(RowFilter.regexFilter("High", 5));
        } else {
            sorter.setRowFilter(RowFilter.regexFilter(key, 4));
        }
    }

    private void toggleFirewall() {
        firewallOn = !firewallOn;
        firewallLabel.setText(firewallOn ? "\uD83D\uDEA8 Firewall Simulation: ON" : "\uD83D\uDEA8 Firewall Simulation: OFF");
        firewallLabel.setBackground(firewallOn ? new Color(86, 36, 36) : new Color(56, 32, 32));
    }

    private static class BaseCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            c.setBackground(isSelected ? Theme.ACCENT : Theme.BG_PANEL);
            c.setForeground(isSelected ? Color.WHITE : Theme.TEXT_PRIMARY);
            if (c instanceof JLabel) {
                ((JLabel) c).setHorizontalAlignment(column == 1 ? SwingConstants.CENTER : SwingConstants.LEFT);
            }
            return c;
        }
    }

    private static class NetBarRenderer extends JPanel implements TableCellRenderer {
        private double value;
        private final boolean download;

        NetBarRenderer(boolean download) {
            this.download = download;
            setOpaque(true);
            setPreferredSize(new Dimension(90, 24));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object val, boolean isSelected, boolean hasFocus,
                int row, int column) {
            value = val instanceof Number ? ((Number) val).doubleValue() : 0;
            setBackground(isSelected ? Theme.ACCENT : Theme.BG_PANEL);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth() - 12;
            int h = getHeight() - 8;
            int x = 6;
            int y = 4;

            g2.setColor(new Color(34, 40, 60));
            g2.fillRoundRect(x, y, w, h, h, h);

            Color fill = download ? Theme.ACCENT_SOFT : Theme.SUCCESS;
            if (!download && value > 200) fill = Theme.WARNING;
            int barW = (int) (w * Math.min(600, value) / 600.0);
            g2.setColor(fill);
            g2.fillRoundRect(x, y, barW, h, h, h);

            g2.setColor(Theme.TEXT_PRIMARY);
            g2.setFont(g2.getFont().deriveFont(Font.BOLD, 11f));
            g2.drawString(String.format("%.0f", value), x + 6, y + h / 2 + 4);
            g2.dispose();
        }
    }

    private static class RiskCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            String risk = value != null ? value.toString() : "";
            Color color = Theme.TEXT_PRIMARY;
            if ("High".equals(risk)) color = Theme.DANGER;
            else if ("Med".equals(risk)) color = Theme.WARNING;
            c.setForeground(isSelected ? Color.WHITE : color);
            c.setBackground(isSelected ? Theme.ACCENT : Theme.BG_PANEL);
            setHorizontalAlignment(SwingConstants.CENTER);
            return c;
        }
    }

    private static class ControlCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            c.setBackground(isSelected ? Theme.ACCENT : Theme.BG_PANEL);
            c.setForeground(isSelected ? Color.WHITE : Theme.TEXT_PRIMARY);
            setHorizontalAlignment(SwingConstants.CENTER);
            return c;
        }
    }

    private static class DualSparkline extends JPanel {
        private final Deque<Double> down = new ArrayDeque<>();
        private final Deque<Double> up = new ArrayDeque<>();
        private final int max = 40;

        public void addSamples(double downVal, double upVal) {
            if (down.size() >= max) down.removeFirst();
            if (up.size() >= max) up.removeFirst();
            down.addLast(downVal);
            up.addLast(upVal);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int inset = 12;
            int w = getWidth() - inset * 2;
            int h = getHeight() - inset * 2;
            int x0 = inset;
            int y0 = inset;

            g2.setColor(Theme.BG_PANEL);
            g2.fillRoundRect(x0, y0, w, h, 12, 12);
            g2.setColor(new Color(60, 70, 100));
            g2.drawRoundRect(x0, y0, w, h, 12, 12);

            if (down.size() < 2) {
                g2.dispose();
                return;
            }

            double maxVal = 1;
            for (Double d : down) maxVal = Math.max(maxVal, d);
            for (Double u : up) maxVal = Math.max(maxVal, u);

            double step = w / (double) Math.max(1, down.size() - 1);
            int baseY = y0 + h - 6;

            Double[] dArr = down.toArray(new Double[0]);
            Double[] uArr = up.toArray(new Double[0]);

            g2.setStroke(new java.awt.BasicStroke(1.6f));
            g2.setColor(Theme.ACCENT_SOFT);
            for (int i = 1; i < dArr.length; i++) {
                int x1 = x0 + (int) (step * (i - 1));
                int x2 = x0 + (int) (step * i);
                int y1 = baseY - (int) (h * dArr[i - 1] / maxVal);
                int y2 = baseY - (int) (h * dArr[i] / maxVal);
                g2.drawLine(x1, y1, x2, y2);
            }

            g2.setColor(Theme.SUCCESS);
            for (int i = 1; i < uArr.length; i++) {
                int x1 = x0 + (int) (step * (i - 1));
                int x2 = x0 + (int) (step * i);
                int y1 = baseY - (int) (h * uArr[i - 1] / maxVal);
                int y2 = baseY - (int) (h * uArr[i] / maxVal);
                g2.drawLine(x1, y1, x2, y2);
            }
            g2.dispose();
        }
    }
}
