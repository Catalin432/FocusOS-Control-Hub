package focusos.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.Timer;

import focusos.core.NetworkGuard;
import focusos.core.SystemCore;
import focusos.model.FocusMode;
import focusos.model.SystemSnapshot;
import focusos.ui.widgets.ResourceBar;

public class MainWindow extends JFrame {

    private final SystemCore core = SystemCore.getInstance();
    private final NetworkGuard networkGuard = new NetworkGuard();

    private final ResourceBar cpuBar = new ResourceBar("CPU Usage", "\uD83D\uDEE0");
    private final ResourceBar ramBar = new ResourceBar("RAM Usage", "\uD83D\uDCBE");

    private final DashboardPanel dashboard = new DashboardPanel(cpuBar, ramBar);
    private final ProcessPanel processPanel = new ProcessPanel();
    private final NetworkGuardPanel networkPanel = new NetworkGuardPanel(networkGuard);

    private final JLabel modeLabel = new JLabel();

    private FocusMode manualMode = FocusMode.PRODUCTIVITY;
    private boolean autoMode = true;

    public MainWindow() {
        super("FocusOS Control Hub");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 720));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(8, 8));
        Theme.styleRoot(root);
        setContentPane(root);

        JPanel topBar = buildTopBar();
        root.add(topBar, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(Theme.BG_DARK);
        tabs.setForeground(Theme.TEXT_PRIMARY);

        tabs.addTab("\uD83D\uDCCA Dashboard", dashboard);
        tabs.addTab("\uD83D\uDC64 Procese", processPanel);
        tabs.addTab("\uD83D\uDCF6 Net Shield", networkPanel);

        root.add(tabs, BorderLayout.CENTER);

        JPanel status = new JPanel(new FlowLayout(FlowLayout.LEFT));
        status.setBackground(Theme.BG_PANEL);
        modeLabel.setForeground(Theme.TEXT_SECONDARY);
        status.add(modeLabel);
        root.add(status, BorderLayout.SOUTH);

        Timer t = new Timer(1200, this::tick);
        t.start();
    }

    private JPanel buildTopBar() {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Theme.BG_DARK);

        JPanel left = new JPanel(new BorderLayout());
        left.setBackground(Theme.BG_DARK);
        JLabel title = Theme.titleLabel("FocusOS Control Hub");
        JLabel subtitle = Theme.subtitleLabel("Productivity • Gaming • Auto-Switch • Heat Alerts • Net Shield");
        left.add(title, BorderLayout.NORTH);
        left.add(subtitle, BorderLayout.SOUTH);

        JPanel center = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 6));
        center.setBackground(Theme.BG_DARK);

        JButton prod = new JButton("Productivity");
        Theme.styleSecondaryButton(prod);
        prod.addActionListener(e -> setManualMode(FocusMode.PRODUCTIVITY));

        JButton game = new JButton("Gaming");
        Theme.styleSecondaryButton(game);
        game.addActionListener(e -> setManualMode(FocusMode.GAMING));

        JButton batt = new JButton("Battery");
        Theme.styleSecondaryButton(batt);
        batt.addActionListener(e -> setManualMode(FocusMode.BATTERY));

        JButton autoBtn = new JButton("Auto");
        Theme.stylePrimaryButton(autoBtn);
        autoBtn.addActionListener(e -> setAutoMode());

        center.add(prod);
        center.add(game);
        center.add(batt);
        center.add(autoBtn);

        top.add(left, BorderLayout.WEST);
        top.add(center, BorderLayout.CENTER);

        return top;
    }

    private void setManualMode(FocusMode mode) {
        autoMode = false;
        manualMode = mode;
        core.setActiveMode(mode);
    }

    private void setAutoMode() {
        autoMode = true;
        core.enableAuto();
    }

    private void tick(ActionEvent e) {
        SystemSnapshot snap = core.sample();

        dashboard.updateFromSnapshot(snap);
        processPanel.updateProcesses(snap);
        networkPanel.updateFromSnapshot(snap);

        String text;
        if (autoMode) {
            text = "Auto-Switch activ – mod sugerat: " + snap.suggestedMode;
        } else {
            text = "Mod manual: " + manualMode;
        }
        modeLabel.setText(text);
    }
}
