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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;
import javax.swing.RowFilter;

import focusos.model.ProcessInfo;
import focusos.model.SystemSnapshot;

public class ProcessPanel extends JPanel {

    private enum Filter { ALL, CPU_HEAVY, RAM_HEAVY, THREAD_HEAVY, NET_HEAVY, RISKY }

    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTable table;
    private final JLabel cpuCard = new JLabel();
    private final JLabel ramCard = new JLabel();
    private final JLabel procCard = new JLabel();
    private final JLabel threadCard = new JLabel();
    private final JLabel predictedLabel = new JLabel();

    private final JLabel detailName = new JLabel("Selecteaza un proces");
    private final JLabel detailPid = new JLabel();
    private final JLabel detailPath = new JLabel();
    private final JLabel detailUser = new JLabel();
    private final JLabel detailStart = new JLabel();
    private final JLabel detailRisk = new JLabel();
    private final Sparkline sparkline = new Sparkline();
    private final javax.swing.DefaultListModel<String> threadListModel = new javax.swing.DefaultListModel<>();
    private final JList<String> threadList = new JList<>(threadListModel);

    private final Map<Long, Deque<Double>> cpuHistory = new HashMap<>();
    private final Map<Long, ProcessInfo> lastProcesses = new HashMap<>();
    private Filter activeFilter = Filter.ALL;

    public ProcessPanel() {
        setLayout(new BorderLayout(8, 8));
        Theme.styleRoot(this);

        JPanel top = buildTopCards();
        JPanel filters = buildFilters();

        String[] cols = { "PID", "Proces", "CPU%", "RAM MB", "Threads", "Net KB/s", "Risk", "Icons" };
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 0 || columnIndex == 4) return Integer.class;
                if (columnIndex == 2 || columnIndex == 3 || columnIndex == 5) return Double.class;
                return String.class;
            }
        };

        table = new JTable(model);
        table.setRowHeight(28);
        table.setBackground(Theme.BG_PANEL);
        table.setForeground(Theme.TEXT_PRIMARY);
        table.setShowGrid(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setIntercellSpacing(new Dimension(0, 2));
        table.setSelectionBackground(Theme.ACCENT);
        table.setSelectionForeground(Color.WHITE);
        table.setDefaultRenderer(Object.class, new BaseCellRenderer());

        table.getColumnModel().getColumn(2).setCellRenderer(new MiniBarRenderer(true));
        table.getColumnModel().getColumn(3).setCellRenderer(new MiniBarRenderer(false));
        table.getColumnModel().getColumn(6).setCellRenderer(new RiskCellRenderer());
        table.getColumnModel().getColumn(7).setCellRenderer(new IconCellRenderer());

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JTableHeader th = table.getTableHeader();
        th.setBackground(Theme.ACCENT_SOFT);
        th.setForeground(Color.BLACK);
        th.setFont(th.getFont().deriveFont(Font.BOLD, 12f));

        JScrollPane scroll = new JScrollPane(table);
        scroll.getViewport().setBackground(Theme.BG_DARK);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        JPanel insight = buildInsightsPanel();

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, scroll, insight);
        split.setResizeWeight(0.68);
        split.setBorder(BorderFactory.createEmptyBorder());

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(Theme.BG_DARK);
        center.add(filters, BorderLayout.NORTH);
        center.add(split, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                clearDetails();
                return;
            }
            int modelRow = table.convertRowIndexToModel(viewRow);
            long pid = ((Number) model.getValueAt(modelRow, 0)).longValue();
            ProcessInfo info = lastProcesses.get(pid);
            if (info != null) updateDetails(info);
        });
    }

    private JPanel buildTopCards() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 6));
        wrapper.setBackground(Theme.BG_DARK);

        JLabel title = Theme.titleLabel("Process Analyzer");
        JLabel subtitle = Theme.subtitleLabel("Card summary + filtre rapide + insight vizual pentru fiecare proces.");
        JPanel titles = new JPanel(new BorderLayout());
        titles.setBackground(Theme.BG_DARK);
        titles.add(title, BorderLayout.NORTH);
        titles.add(subtitle, BorderLayout.SOUTH);

        JPanel cards = new JPanel(new java.awt.GridLayout(1, 4, 10, 0));
        cards.setBackground(Theme.BG_DARK);
        cards.add(statCard("CPU Usage", cpuCard));
        cards.add(statCard("RAM Usage", ramCard));
        cards.add(statCard("Procese", procCard));
        cards.add(statCard("Thread-uri", threadCard));

        JPanel predicted = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        predicted.setBackground(Theme.BG_DARK);
        predictedLabel.setForeground(Theme.ACCENT_SOFT);
        predictedLabel.setFont(predictedLabel.getFont().deriveFont(Font.BOLD, 12f));
        JLabel predictedTitle = new JLabel("\uD83D\uDCAA Predicted Next CPU Winner:");
        predictedTitle.setForeground(Theme.TEXT_SECONDARY);
        predicted.add(predictedTitle);
        predicted.add(predictedLabel);

        wrapper.add(titles, BorderLayout.NORTH);
        wrapper.add(cards, BorderLayout.CENTER);
        wrapper.add(predicted, BorderLayout.SOUTH);
        return wrapper;
    }

    private JPanel buildFilters() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        p.setBackground(Theme.BG_DARK);
        p.setBorder(BorderFactory.createEmptyBorder(4, 0, 2, 0));

        p.add(filterButton("All", Filter.ALL));
        p.add(filterButton("CPU > 20%", Filter.CPU_HEAVY));
        p.add(filterButton("RAM > 500 MB", Filter.RAM_HEAVY));
        p.add(filterButton("Threads > 50", Filter.THREAD_HEAVY));
        p.add(filterButton("Network heavy", Filter.NET_HEAVY));
        p.add(filterButton("Risky", Filter.RISKY));
        return p;
    }

    private JButton filterButton(String label, Filter filter) {
        JButton b = new JButton(label);
        Theme.styleSecondaryButton(b);
        b.addActionListener(e -> {
            activeFilter = filter;
            applyFilter();
        });
        return b;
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

    private JPanel buildInsightsPanel() {
        JPanel card = new JPanel(new BorderLayout(8, 6));
        Theme.styleCard(card);
        card.setPreferredSize(new Dimension(340, 0));

        JLabel title = Theme.subtitleLabel("Process Insights");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));

        JPanel meta = new JPanel(new java.awt.GridLayout(5, 1, 4, 4));
        meta.setBackground(Theme.BG_CARD);
        meta.add(detailName);
        meta.add(detailPid);
        meta.add(detailUser);
        meta.add(detailPath);
        meta.add(detailStart);
        detailName.setForeground(Theme.TEXT_PRIMARY);
        detailName.setFont(detailName.getFont().deriveFont(Font.BOLD, 14f));

        detailRisk.setForeground(Theme.TEXT_SECONDARY);
        detailRisk.setFont(detailRisk.getFont().deriveFont(Font.BOLD, 13f));

        JPanel trendCard = new JPanel(new BorderLayout());
        trendCard.setBackground(Theme.BG_CARD);
        JLabel trendTitle = Theme.subtitleLabel("CPU trend (10s)");
        trendCard.add(trendTitle, BorderLayout.NORTH);
        trendCard.add(sparkline, BorderLayout.CENTER);
        sparkline.setPreferredSize(new Dimension(300, 80));

        JPanel threadsCard = new JPanel(new BorderLayout());
        threadsCard.setBackground(Theme.BG_CARD);
        JLabel tl = Theme.subtitleLabel("Thread-uri");
        threadsCard.add(tl, BorderLayout.NORTH);
        threadList.setBackground(Theme.BG_PANEL);
        threadList.setForeground(Theme.TEXT_PRIMARY);
        threadList.setFont(threadList.getFont().deriveFont(12f));
        JScrollPane sp = new JScrollPane(threadList);
        sp.setPreferredSize(new Dimension(300, 100));
        sp.getViewport().setBackground(Theme.BG_PANEL);
        threadsCard.add(sp, BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Theme.BG_CARD);
        top.add(title, BorderLayout.NORTH);
        top.add(meta, BorderLayout.CENTER);
        top.add(detailRisk, BorderLayout.SOUTH);

        card.add(top, BorderLayout.NORTH);
        card.add(trendCard, BorderLayout.CENTER);
        card.add(threadsCard, BorderLayout.SOUTH);
        return card;
    }

    public void updateProcesses(SystemSnapshot snap) {
        Integer selectedPid = null;
        int viewRow = table.getSelectedRow();
        if (viewRow >= 0) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            selectedPid = (Integer) model.getValueAt(modelRow, 0);
        }

        model.setRowCount(0);
        lastProcesses.clear();

        double totalCpu = 0;
        long totalRam = 0;
        long totalThreads = 0;
        double totalNet = 0;
        int active = 0;
        int background = 0;
        int heavyCpu = 0;

        ProcessInfo sjf = null;
        ProcessInfo fcfs = null;
        ProcessInfo rr = null;

        List<ProcessInfo> list = snap.processes;
        for (int i = 0; i < list.size(); i++) {
            ProcessInfo p = list.get(i);
            lastProcesses.put(p.pid, p);

            double net = p.netDownKb + p.netUpKb;
            String risk = riskLabel(p);
            String icons = iconSet(p, net);

            model.addRow(new Object[] {
                    (int) p.pid,
                    p.name,
                    p.cpuPercent,
                    (double) p.ramMb,
                    p.threadCount,
                    net,
                    risk,
                    icons
            });

            pushHistory(p.pid, p.cpuPercent);

            totalCpu += p.cpuPercent;
            totalRam += p.ramMb;
            totalThreads += p.threadCount;
            totalNet += net;
            if (p.cpuPercent > 2 || net > 10) active++;
            if (p.background) background++;
            if (p.cpuPercent > 50) heavyCpu++;

            if (sjf == null || p.cpuPercent < sjf.cpuPercent) sjf = p;
            if (fcfs == null || p.pid < fcfs.pid) fcfs = p;
            if (rr == null || p.cpuPercent > rr.cpuPercent) rr = p;
        }

        reselectRow(selectedPid);

        cpuCard.setText(String.format("%.1f%%", snap.cpuPercent));
        ramCard.setText(String.format("%.1f / %.0f GB", snap.ramUsedMb / 1024.0, snap.ramTotalMb / 1024.0));
        procCard.setText(String.format("%d (active %d / bg %d)", list.size(), active, background));
        threadCard.setText(String.format("%d thr (CPU heavy %d)", totalThreads, heavyCpu));

        predictedLabel.setText(formatPredicted(sjf, fcfs, rr));
    }

    private void pushHistory(long pid, double cpu) {
        Deque<Double> deque = cpuHistory.computeIfAbsent(pid, k -> new ArrayDeque<>());
        if (deque.size() >= 40) deque.removeFirst();
        deque.addLast(cpu);
    }

    private String riskLabel(ProcessInfo p) {
        double net = p.netDownKb + p.netUpKb;
        double score = 0;
        if (p.cpuPercent > 60) score += 2;
        else if (p.cpuPercent > 30) score += 1;
        if (p.ramMb > 900) score += 1.5;
        if (p.threadCount > 80) score += 1;
        if (p.distracting) score += 1;
        if (net > 200) score += 1;

        if (score >= 3.5) return "High";
        if (score >= 1.8) return "Med";
        return "Low";
    }

    private String iconSet(ProcessInfo p, double net) {
        StringBuilder sb = new StringBuilder();
        if (p.system) sb.append("\u2699 "); // gear
        if (p.game) sb.append("\uD83C\uDFAE "); // gamepad
        if (net > 200) sb.append("\uD83D\uDD17 "); // link for net heavy
        if (p.cpuPercent > 55) sb.append("\uD83D\uDD25 "); // fire
        if (p.distracting) sb.append("\u26AA "); // neutral dot for risky
        return sb.toString().trim();
    }

    private void applyFilter() {
        RowFilter<DefaultTableModel, Object> rf = null;
        switch (activeFilter) {
            case CPU_HEAVY:
                rf = RowFilter.numberFilter(RowFilter.ComparisonType.AFTER, 20.0, 2);
                break;
            case RAM_HEAVY:
                rf = RowFilter.numberFilter(RowFilter.ComparisonType.AFTER, 500.0, 3);
                break;
            case THREAD_HEAVY:
                rf = RowFilter.numberFilter(RowFilter.ComparisonType.AFTER, 50.0, 4);
                break;
            case NET_HEAVY:
                rf = RowFilter.numberFilter(RowFilter.ComparisonType.AFTER, 120.0, 5);
                break;
            case RISKY:
                rf = RowFilter.regexFilter("High|Med", 6);
                break;
            default:
                rf = null;
        }
        sorter.setRowFilter(rf);
    }

    private void updateDetails(ProcessInfo p) {
        detailName.setText(p.name + " (" + p.type + ")");
        detailPid.setText("PID: " + p.pid + "  |  Threads: " + p.threadCount);
        detailUser.setText("User: " + p.user);
        detailPath.setText("Path: " + p.path);
        detailStart.setText("Start: " + p.startTime);
        detailRisk.setText("Risk score: " + riskLabel(p));

        threadListModel.clear();
        for (String t : p.threadStates) threadListModel.addElement(t);

        Deque<Double> hist = cpuHistory.get(p.pid);
        sparkline.setData(hist);
    }

    private void clearDetails() {
        detailName.setText("Selecteaza un proces");
        detailPid.setText("");
        detailUser.setText("");
        detailPath.setText("");
        detailStart.setText("");
        detailRisk.setText("");
        threadListModel.clear();
        sparkline.setData(null);
    }

    private String formatPredicted(ProcessInfo sjf, ProcessInfo fcfs, ProcessInfo rr) {
        if (sjf == null) return "n/a";
        String sjfText = "SJF: " + sjf.name + " (PID " + sjf.pid + ")";
        String fcfsText = "FCFS: " + fcfs.name + " (PID " + fcfs.pid + ")";
        String rrText = "RR: " + rr.name + " (PID " + rr.pid + ")";
        return sjfText + " | " + fcfsText + " | " + rrText;
    }

    private void reselectRow(Integer pid) {
        applyFilter();
        if (pid == null) {
            clearDetails();
            return;
        }
        for (int r = 0; r < model.getRowCount(); r++) {
            if (((Integer) model.getValueAt(r, 0)).intValue() == pid) {
                int viewRow = table.convertRowIndexToView(r);
                if (viewRow >= 0) {
                    table.getSelectionModel().setSelectionInterval(viewRow, viewRow);
                    ProcessInfo info = lastProcesses.get(pid.longValue());
                    if (info != null) updateDetails(info);
                    return;
                }
            }
        }
        clearDetails();
    }

    private static class MiniBarRenderer extends JPanel implements TableCellRenderer {
        private double value;
        private final boolean cpu;

        MiniBarRenderer(boolean cpu) {
            this.cpu = cpu;
            setOpaque(true);
            setPreferredSize(new Dimension(90, 24));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object val, boolean isSelected, boolean hasFocus,
                int row, int column) {
            value = val instanceof Number ? ((Number) val).doubleValue() : 0;
            setBackground(isSelected ? Theme.ACCENT : Theme.BG_PANEL);
            setForeground(isSelected ? Color.WHITE : Theme.TEXT_PRIMARY);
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

            Color fill = cpu ? Theme.SUCCESS : Theme.ACCENT_SOFT;
            if (cpu && value > 70) fill = Theme.DANGER;
            else if (cpu && value > 45) fill = Theme.WARNING;

            int barW = (int) (w * Math.min(100, value) / 100.0);
            g2.setColor(fill);
            g2.fillRoundRect(x, y, barW, h, h, h);

            g2.setColor(Theme.TEXT_PRIMARY);
            g2.setFont(g2.getFont().deriveFont(Font.BOLD, 11f));
            String text = cpu ? String.format("%.1f%%", value) : String.format("%.0f MB", value);
            g2.drawString(text, x + 6, y + h / 2 + 4);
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

    private static class IconCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            c.setBackground(isSelected ? Theme.ACCENT : Theme.BG_PANEL);
            c.setForeground(isSelected ? Color.WHITE : Theme.TEXT_PRIMARY);
            setHorizontalAlignment(SwingConstants.LEFT);
            return c;
        }
    }

    private static class BaseCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            c.setBackground(isSelected ? Theme.ACCENT : Theme.BG_PANEL);
            c.setForeground(isSelected ? Color.WHITE : Theme.TEXT_PRIMARY);
            if (c instanceof JLabel) {
                ((JLabel) c).setHorizontalAlignment(column == 0 ? SwingConstants.CENTER : SwingConstants.LEFT);
            }
            return c;
        }
    }

    private static class Sparkline extends JPanel {
        private Deque<Double> series = new ArrayDeque<>();

        public void setData(Deque<Double> data) {
            if (data == null) {
                series = new ArrayDeque<>();
            } else {
                series = new ArrayDeque<>(data);
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int inset = 8;
            int w = getWidth() - inset * 2;
            int h = getHeight() - inset * 2;
            int x0 = inset;
            int y0 = inset;

            g2.setColor(Theme.BG_PANEL);
            g2.fillRoundRect(x0, y0, w, h, 12, 12);
            g2.setColor(new Color(60, 70, 100));
            g2.drawRoundRect(x0, y0, w, h, 12, 12);

            if (series.size() < 2) {
                g2.dispose();
                return;
            }

            double max = series.stream().mapToDouble(Double::doubleValue).max().orElse(1);
            double step = w / (double) Math.max(1, series.size() - 1);
            int baseY = y0 + h - 4;

            g2.setColor(Theme.ACCENT_SOFT);
            g2.setStroke(new java.awt.BasicStroke(1.6f));

            Double[] arr = series.toArray(new Double[0]);
            for (int i = 1; i < arr.length; i++) {
                int x1 = x0 + (int) (step * (i - 1));
                int x2 = x0 + (int) (step * i);
                int y1 = baseY - (int) (h * arr[i - 1] / max);
                int y2 = baseY - (int) (h * arr[i] / max);
                g2.drawLine(x1, y1, x2, y2);
            }
            g2.dispose();
        }
    }
}
