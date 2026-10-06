import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;

/**
 * Main Swing GUI for visualising the Smart Laundry Facility in real-time.
 * Coordinates visual tiles for 6 washers, 4 dryers, 2 payment kiosks,
 * interactive queue strips, live concurrency counters, an animated clock,
 * and an auto-scrolling activity log.
 * Adheres strictly to the Swing Single-Threaded Rule (all mutations via EDT).
 */
public class LaundryGUI extends JFrame implements LaundrySimulation.SimulationListener, Logger.LogListener {
    private final LaundrySimulation simulation;
    private final LaundryStats stats;

    private final MachineIcon[] washerIcons = new MachineIcon[Config.NUM_WASHING_MACHINES];
    private final MachineIcon[] dryerIcons = new MachineIcon[Config.NUM_DRYERS];
    private final KioskIcon[] kioskIcons = new KioskIcon[Config.NUM_PAYMENT_KIOSKS];

    private QueueStrip washerQueueStrip;
    private QueueStrip dryerQueueStrip;
    private QueueStrip paymentQueueStrip;

    private JLabel lblElapsed;
    private JLabel lblStatus;
    private JLabel lblArrived;
    private JLabel lblServed;
    private JLabel lblAvgTime;
    private JLabel lblWashers;
    private JLabel lblDryers;
    private JLabel lblKiosks;
    private JLabel lblFailures;

    private JButton btnStart;
    private JButton btnCongested;
    private JButton btnPause;
    private JButton btnReset;
    private JComboBox<String> cmbSpeed;

    private JTextArea logArea;
    private JScrollPane logScrollPane;
    private javax.swing.Timer refreshTimer;
    private long startTimeMillis = 0;

    public LaundryGUI(LaundrySimulation simulation) {
        super("Smart Self-Service Laundry Facility Simulation");
        this.simulation = simulation;
        this.stats = simulation.getStats();

        simulation.addListener(this);
        Logger.addListener(this);
        initUI();
    }

    private void initUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 840);
        setMinimumSize(new Dimension(1024, 720));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(new Color(18, 24, 38));
        root.setBorder(new EmptyBorder(12, 14, 12, 14));
        setContentPane(root);

        JPanel topPanel = new JPanel(new BorderLayout(8, 8));
        topPanel.setOpaque(false);
        topPanel.add(buildHeaderBar(), BorderLayout.NORTH);
        topPanel.add(buildStatsStrip(), BorderLayout.CENTER);
        root.add(topPanel, BorderLayout.NORTH);

        root.add(buildFloorPanel(), BorderLayout.CENTER);
        root.add(buildLogPanel(), BorderLayout.SOUTH);

        refreshTimer = new javax.swing.Timer(100, e -> refreshLiveDisplay());
        refreshTimer.start();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (refreshTimer != null) refreshTimer.stop();
                simulation.stopSimulation();
            }
        });
    }

    private JPanel buildHeaderBar() {
        JPanel bar = new JPanel(new BorderLayout(12, 6));
        bar.setOpaque(false);

        JPanel titleBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        titleBox.setOpaque(false);

        JLabel iconLabel = new JLabel("🌀");
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 26));

        JLabel title = new JLabel("SMART LAUNDRY FACILITY");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(new Color(241, 245, 249));

        lblStatus = new JLabel("READY (50 Customers Planned)");
        lblStatus.setFont(new Font("Monospaced", Font.BOLD, 12));
        lblStatus.setForeground(new Color(148, 163, 184));
        lblStatus.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(51, 65, 85), 1, true),
                new EmptyBorder(3, 8, 3, 8)));

        titleBox.add(iconLabel);
        titleBox.add(title);
        titleBox.add(lblStatus);

        JPanel controlsBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        controlsBox.setOpaque(false);

        btnStart = new JButton("▶ Start Normal");
        btnStart.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnStart.setBackground(new Color(16, 185, 129));
        btnStart.setForeground(Color.WHITE);
        btnStart.setFocusPainted(false);
        btnStart.addActionListener(e -> {
            simulation.setCongestedScenario(false);
            startSim();
        });

        btnCongested = new JButton("🚨 Congested Mode");
        btnCongested.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnCongested.setBackground(new Color(239, 68, 68));
        btnCongested.setForeground(Color.WHITE);
        btnCongested.setFocusPainted(false);
        btnCongested.addActionListener(e -> {
            simulation.setCongestedScenario(true);
            startSim();
        });

        btnPause = new JButton("⏸ Pause");
        btnPause.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnPause.setBackground(new Color(71, 85, 105));
        btnPause.setForeground(Color.WHITE);
        btnPause.setEnabled(false);
        btnPause.addActionListener(e -> {
            boolean nextState = !simulation.isPaused();
            simulation.setPaused(nextState);
            btnPause.setText(nextState ? "▶ Resume" : "⏸ Pause");
        });

        btnReset = new JButton("↺ Reset");
        btnReset.setFont(new Font("SansSerif", Font.PLAIN, 12));
        btnReset.setBackground(new Color(51, 65, 85));
        btnReset.setForeground(Color.WHITE);
        btnReset.addActionListener(e -> resetSim());

        JLabel lblSpd = new JLabel("Speed:");
        lblSpd.setForeground(new Color(203, 213, 225));
        lblSpd.setFont(new Font("SansSerif", Font.PLAIN, 12));

        String[] speeds = {"1x (Normal)", "2x (Fast)", "4x (Turbo)", "8x (Ultra)"};
        cmbSpeed = new JComboBox<>(speeds);
        cmbSpeed.setFont(new Font("SansSerif", Font.PLAIN, 12));
        cmbSpeed.addActionListener(e -> {
            int idx = cmbSpeed.getSelectedIndex();
            if (idx == 0) Config.speedMultiplier = 1.0;
            else if (idx == 1) Config.speedMultiplier = 2.0;
            else if (idx == 2) Config.speedMultiplier = 4.0;
            else if (idx == 3) Config.speedMultiplier = 8.0;
        });

        controlsBox.add(btnStart);
        controlsBox.add(btnCongested);
        controlsBox.add(btnPause);
        controlsBox.add(btnReset);
        controlsBox.add(lblSpd);
        controlsBox.add(cmbSpeed);

        bar.add(titleBox, BorderLayout.WEST);
        bar.add(controlsBox, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildStatsStrip() {
        JPanel strip = new JPanel(new GridLayout(1, 7, 8, 0));
        strip.setOpaque(false);
        strip.setBorder(new EmptyBorder(4, 0, 6, 0));

        lblElapsed = new JLabel("00:00.0", SwingConstants.CENTER);
        lblArrived = new JLabel("0 / 50", SwingConstants.CENTER);
        lblServed = new JLabel("0", SwingConstants.CENTER);
        lblAvgTime = new JLabel("0.0s", SwingConstants.CENTER);
        lblWashers = new JLabel("0 / 6 (Max: 0)", SwingConstants.CENTER);
        lblDryers = new JLabel("0 / 4 (Max: 0)", SwingConstants.CENTER);
        lblFailures = new JLabel("W:0 | P:0", SwingConstants.CENTER);

        strip.add(createStatCard("ELAPSED TIME", lblElapsed, new Color(56, 189, 248)));
        strip.add(createStatCard("ARRIVED", lblArrived, new Color(168, 85, 247)));
        strip.add(createStatCard("SERVED", lblServed, new Color(34, 197, 94)));
        strip.add(createStatCard("AVG DURATION", lblAvgTime, new Color(251, 191, 36)));
        strip.add(createStatCard("WASHERS IN USE", lblWashers, new Color(59, 130, 246)));
        strip.add(createStatCard("DRYERS IN USE", lblDryers, new Color(249, 115, 22)));
        strip.add(createStatCard("FAILURES", lblFailures, new Color(239, 68, 68)));
        return strip;
    }

    private JPanel createStatCard(String labelText, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(2, 2));
        card.setBackground(new Color(30, 41, 59));
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(51, 65, 85), 1, true),
                new EmptyBorder(6, 6, 6, 6)));

        JLabel title = new JLabel(labelText, SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 10));
        title.setForeground(new Color(148, 163, 184));

        valueLabel.setFont(new Font("Monospaced", Font.BOLD, 15));
        valueLabel.setForeground(accent);

        card.add(title, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFloorPanel() {
        JPanel floor = new JPanel(new GridLayout(3, 1, 8, 8));
        floor.setOpaque(false);

        JPanel washSection = new JPanel(new BorderLayout(8, 4));
        washSection.setBackground(new Color(23, 32, 51));
        washSection.setBorder(BorderFactory.createTitledBorder(
                new LineBorder(new Color(59, 130, 246), 1, true),
                " 1. Washing Machine Facility (6 Units · 4–6s cycle · 5% fail risk) ",
                TitledBorder.LEFT, TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 13), new Color(147, 197, 253)));

        washerQueueStrip = new QueueStrip("Wash Queue", "Waiting for Washer", new Color(59, 130, 246));
        washSection.add(washerQueueStrip, BorderLayout.NORTH);

        JPanel washerGrid = new JPanel(new GridLayout(1, 6, 8, 0));
        washerGrid.setOpaque(false);
        for (int i = 0; i < Config.NUM_WASHING_MACHINES; i++) {
            washerIcons[i] = new MachineIcon("Washer #" + (i + 1), MachineIcon.Type.WASHER);
            washerGrid.add(washerIcons[i]);
        }
        washSection.add(washerGrid, BorderLayout.CENTER);
        floor.add(washSection);

        JPanel drySection = new JPanel(new BorderLayout(8, 4));
        drySection.setBackground(new Color(23, 32, 51));
        drySection.setBorder(BorderFactory.createTitledBorder(
                new LineBorder(new Color(249, 115, 22), 1, true),
                " 2. Clothes Drying Facility (4 Units · 3–5s cycle · Safe) ",
                TitledBorder.LEFT, TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 13), new Color(253, 186, 116)));

        dryerQueueStrip = new QueueStrip("Dry Queue", "Waiting for Dryer", new Color(249, 115, 22));
        drySection.add(dryerQueueStrip, BorderLayout.NORTH);

        JPanel dryerGrid = new JPanel(new GridLayout(1, 4, 8, 0));
        dryerGrid.setOpaque(false);
        for (int i = 0; i < Config.NUM_DRYERS; i++) {
            dryerIcons[i] = new MachineIcon("Dryer #" + (i + 1), MachineIcon.Type.DRYER);
            dryerGrid.add(dryerIcons[i]);
        }
        drySection.add(dryerGrid, BorderLayout.CENTER);
        floor.add(drySection);

        JPanel paySection = new JPanel(new BorderLayout(8, 4));
        paySection.setBackground(new Color(23, 32, 51));
        paySection.setBorder(BorderFactory.createTitledBorder(
                new LineBorder(new Color(34, 197, 94), 1, true),
                " 3. Payment Processing Kiosks (2 Units · 1–2s · 5% fail risk) ",
                TitledBorder.LEFT, TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 13), new Color(134, 239, 172)));

        paymentQueueStrip = new QueueStrip("Payment Queue", "Waiting to Pay", new Color(34, 197, 94));
        paySection.add(paymentQueueStrip, BorderLayout.NORTH);

        JPanel kioskGrid = new JPanel(new GridLayout(1, 2, 12, 0));
        kioskGrid.setOpaque(false);
        for (int i = 0; i < Config.NUM_PAYMENT_KIOSKS; i++) {
            kioskIcons[i] = new KioskIcon("Payment Kiosk #" + (i + 1));
            kioskGrid.add(kioskIcons[i]);
        }
        paySection.add(kioskGrid, BorderLayout.CENTER);
        floor.add(paySection);

        return floor;
    }

    private JPanel buildLogPanel() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(1200, 170));

        JPanel logHeader = new JPanel(new BorderLayout());
        logHeader.setOpaque(false);

        JLabel lblTitle = new JLabel("Live Facility Concurrency Activity Log");
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblTitle.setForeground(new Color(148, 163, 184));

        JButton btnClear = new JButton("Clear Log");
        btnClear.setFont(new Font("SansSerif", Font.PLAIN, 11));
        btnClear.setBackground(new Color(51, 65, 85));
        btnClear.setForeground(Color.WHITE);
        btnClear.addActionListener(e -> logArea.setText(""));

        logHeader.add(lblTitle, BorderLayout.WEST);
        logHeader.add(btnClear, BorderLayout.EAST);
        panel.add(logHeader, BorderLayout.NORTH);

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        logArea.setBackground(new Color(15, 23, 42));
        logArea.setForeground(new Color(226, 232, 240));

        logScrollPane = new JScrollPane(logArea);
        logScrollPane.setBorder(new LineBorder(new Color(51, 65, 85)));
        panel.add(logScrollPane, BorderLayout.CENTER);

        return panel;
    }

    private void startSim() {
        btnStart.setEnabled(false);
        btnCongested.setEnabled(false);
        btnPause.setEnabled(true);
        startTimeMillis = System.currentTimeMillis();
        simulation.startSimulation();
    }

    private void resetSim() {
        simulation.stopSimulation();
        stats.reset();
        startTimeMillis = 0;
        lblElapsed.setText("00:00.0");
        lblStatus.setText("READY (50 Customers Planned)");
        lblStatus.setForeground(new Color(148, 163, 184));
        btnStart.setEnabled(true);
        btnCongested.setEnabled(true);
        btnPause.setEnabled(false);
        btnPause.setText("⏸ Pause");

        for (MachineIcon icon : washerIcons) icon.setIdle();
        for (MachineIcon icon : dryerIcons) icon.setIdle();
        for (KioskIcon icon : kioskIcons) icon.setIdle();

        washerQueueStrip.clearQueue();
        dryerQueueStrip.clearQueue();
        paymentQueueStrip.clearQueue();
        paymentQueueStrip.setOwnerAlert(false);

        logArea.setText("");
        Logger.info("System", "Simulation environment reset.");
    }

    private void refreshLiveDisplay() {
        if (simulation.isRunning() && startTimeMillis > 0) {
            long elapsed = System.currentTimeMillis() - startTimeMillis;
            long mins = (elapsed / 1000) / 60;
            long secs = (elapsed / 1000) % 60;
            long tenths = (elapsed % 1000) / 100;
            lblElapsed.setText(String.format("%02d:%02d.%d", mins, secs, tenths));

            lblStatus.setText(simulation.isCongestedScenarioActive()
                    ? (stats.isOwnerArrived() ? "CONGESTED (OWNER INTERVENED)" : "CONGESTED SCENARIO ACTIVE")
                    : "SIMULATION RUNNING");
            lblStatus.setForeground(simulation.isCongestedScenarioActive()
                    ? new Color(239, 68, 68) : new Color(34, 197, 94));
        }

        lblArrived.setText(stats.getTotalArrived() + " / " + Config.TOTAL_CUSTOMERS);
        lblServed.setText(String.valueOf(stats.getTotalServed()));
        lblAvgTime.setText(String.format("%.1fs", stats.getAverageTimeSeconds()));
        lblWashers.setText(String.format("%d / %d (Max: %d)",
                stats.getCurrentWashers(), Config.NUM_WASHING_MACHINES, stats.getMaxConcurrentWashers()));
        lblDryers.setText(String.format("%d / %d (Max: %d)",
                stats.getCurrentDryers(), Config.NUM_DRYERS, stats.getMaxConcurrentDryers()));
        lblFailures.setText(String.format("W:%d | P:%d",
                stats.getWasherFailures(), stats.getPaymentFailures()));

        washerQueueStrip.setWaitingCount(stats.getWaitingWashers());
        dryerQueueStrip.setWaitingCount(stats.getWaitingDryers());
        paymentQueueStrip.setWaitingCount(stats.getWaitingKiosks());

        if (simulation.isCongestedScenarioActive()) {
            boolean overLimit = stats.getWaitingKiosks() >= Config.CONGESTED_OWNER_TRIGGER_COUNT;
            paymentQueueStrip.setOwnerAlert(overLimit || stats.isOwnerArrived());
        }
    }

    @Override
    public void onMachineBusy(String type, int machineId, int customerId, long durationMillis) {
        SwingUtilities.invokeLater(() -> {
            if ("WASHER".equalsIgnoreCase(type) && machineId >= 1 && machineId <= washerIcons.length) {
                washerIcons[machineId - 1].setBusy(customerId, durationMillis);
                washerQueueStrip.removeCustomer(customerId);
            } else if ("DRYER".equalsIgnoreCase(type) && machineId >= 1 && machineId <= dryerIcons.length) {
                dryerIcons[machineId - 1].setBusy(customerId, durationMillis);
                dryerQueueStrip.removeCustomer(customerId);
            } else if ("KIOSK".equalsIgnoreCase(type) && machineId >= 1 && machineId <= kioskIcons.length) {
                kioskIcons[machineId - 1].setBusy(customerId, durationMillis);
                paymentQueueStrip.removeCustomer(customerId);
            }
        });
    }

    @Override
    public void onMachineIdle(String type, int machineId) {
        SwingUtilities.invokeLater(() -> {
            if ("WASHER".equalsIgnoreCase(type) && machineId >= 1 && machineId <= washerIcons.length) {
                washerIcons[machineId - 1].setIdle();
            } else if ("DRYER".equalsIgnoreCase(type) && machineId >= 1 && machineId <= dryerIcons.length) {
                dryerIcons[machineId - 1].setIdle();
            } else if ("KIOSK".equalsIgnoreCase(type) && machineId >= 1 && machineId <= kioskIcons.length) {
                kioskIcons[machineId - 1].setIdle();
            }
        });
    }

    @Override
    public void onMachineFailed(String type, int machineId, int customerId) {
        SwingUtilities.invokeLater(() -> {
            if ("WASHER".equalsIgnoreCase(type) && machineId >= 1 && machineId <= washerIcons.length) {
                washerIcons[machineId - 1].setFailed(customerId);
            } else if ("KIOSK".equalsIgnoreCase(type) && machineId >= 1 && machineId <= kioskIcons.length) {
                kioskIcons[machineId - 1].setFailed(customerId);
            }
        });
    }

    @Override
    public void onCustomerStateChanged(Customer customer) {
        SwingUtilities.invokeLater(() -> {
            Customer.State state = customer.getCurrentState();
            int cid = customer.getId();
            if (state == Customer.State.WAITING_WASHER) {
                washerQueueStrip.addCustomer(cid);
            } else if (state == Customer.State.WAITING_DRYER) {
                washerQueueStrip.removeCustomer(cid);
                dryerQueueStrip.addCustomer(cid);
            } else if (state == Customer.State.WAITING_PAYMENT) {
                dryerQueueStrip.removeCustomer(cid);
                paymentQueueStrip.addCustomer(cid);
            } else if (state == Customer.State.COMPLETED) {
                paymentQueueStrip.removeCustomer(cid);
            }
        });
    }

    @Override
    public void onOwnerSummoned(int queueLength) {
        SwingUtilities.invokeLater(() -> {
            paymentQueueStrip.setOwnerAlert(true);
            lblStatus.setText("🚨 OWNER CALLED: PAYMENT QUEUE REACHED " + queueLength + "!");
            lblStatus.setForeground(new Color(239, 68, 68));
            JOptionPane.showMessageDialog(this,
                    "Bonus Congested Scenario Triggered: 30+ customers queued at payment kiosks. Owner summoned!",
                    "Owner Summoned", JOptionPane.WARNING_MESSAGE);
        });
    }

    @Override
    public void onSimulationFinished() {
        SwingUtilities.invokeLater(() -> {
            lblStatus.setText("SIMULATION COMPLETED");
            lblStatus.setForeground(new Color(56, 189, 248));
            btnStart.setEnabled(true);
            btnCongested.setEnabled(true);
            btnPause.setEnabled(false);
        });
    }

    @Override
    public void onLog(String formattedLine) {
        SwingUtilities.invokeLater(() -> {
            if (logArea != null) {
                logArea.append(formattedLine + "\n");
                logArea.setCaretPosition(logArea.getDocument().getLength());
            }
        });
    }
}