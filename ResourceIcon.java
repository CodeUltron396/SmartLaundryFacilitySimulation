import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Base visual component representing a physical facility resource (Washer, Dryer, Kiosk).
 * Renders state styling (IDLE, BUSY, FAILED), animated cycle progress bar,
 * customer badge tag, and dynamic hardware feedback.
 */
public class ResourceIcon extends JPanel {
    public enum State { IDLE, BUSY, FAILED, OUT_OF_ORDER }

    protected final String title;
    protected State currentState = State.IDLE;
    protected int currentCustomerId = -1;
    protected long cycleDurationMs = 0;
    protected long cycleStartTimeMs = 0;

    protected JLabel lblTitle;
    protected JLabel lblStatus;
    protected JLabel lblCustomer;
    protected JProgressBar progressBar;
    protected javax.swing.Timer progressAnimTimer;

    protected static final Color COLOR_BG = new Color(30, 41, 59);
    protected static final Color COLOR_BORDER_IDLE = new Color(51, 65, 85);
    protected static final Color COLOR_IDLE_ACCENT = new Color(34, 197, 94);
    protected static final Color COLOR_BUSY_ACCENT = new Color(59, 130, 246);
    protected static final Color COLOR_FAILED_ACCENT = new Color(239, 68, 68);

    public ResourceIcon(String title) {
        this.title = title;
        initComponent();
    }

    protected void initComponent() {
        setLayout(new BorderLayout(4, 4));
        setBackground(COLOR_BG);
        setPreferredSize(new Dimension(140, 110));
        setBorder(new EmptyBorder(6, 6, 6, 6));

        lblTitle = new JLabel(title, SwingConstants.CENTER);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblTitle.setForeground(new Color(241, 245, 249));
        add(lblTitle, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new GridLayout(2, 1, 2, 2));
        centerPanel.setOpaque(false);

        lblStatus = new JLabel("IDLE", SwingConstants.CENTER);
        lblStatus.setFont(new Font("Monospaced", Font.BOLD, 11));
        lblStatus.setForeground(COLOR_IDLE_ACCENT);

        lblCustomer = new JLabel("Free", SwingConstants.CENTER);
        lblCustomer.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblCustomer.setForeground(new Color(148, 163, 184));

        centerPanel.add(lblStatus);
        centerPanel.add(lblCustomer);
        add(centerPanel, BorderLayout.CENTER);

        progressBar = new JProgressBar(0, 100);
        progressBar.setValue(0);
        progressBar.setStringPainted(true);
        progressBar.setFont(new Font("Monospaced", Font.BOLD, 9));
        progressBar.setForeground(COLOR_BUSY_ACCENT);
        progressBar.setBackground(new Color(15, 23, 42));
        progressBar.setBorder(BorderFactory.createLineBorder(new Color(51, 65, 85), 1));
        progressBar.setPreferredSize(new Dimension(120, 14));
        add(progressBar, BorderLayout.SOUTH);

        progressAnimTimer = new javax.swing.Timer(40, e -> updateProgress());
    }

    private void updateProgress() {
        if (currentState != State.BUSY || cycleDurationMs <= 0) {
            progressBar.setValue(0);
            return;
        }

        long elapsed = System.currentTimeMillis() - cycleStartTimeMs;
        int pct = (int) Math.min(100, (elapsed * 100) / cycleDurationMs);
        progressBar.setValue(pct);
        progressBar.setString(pct + "%");

        if (pct >= 100) {
            progressAnimTimer.stop();
        }
    }

    public void setBusy(int customerId, long durationMillis) {
        this.currentState = State.BUSY;
        this.currentCustomerId = customerId;
        this.cycleDurationMs = durationMillis;
        this.cycleStartTimeMs = System.currentTimeMillis();

        lblStatus.setText("BUSY");
        lblStatus.setForeground(new Color(251, 191, 36));
        lblCustomer.setText("Cust #" + customerId);
        lblCustomer.setForeground(new Color(226, 232, 240));

        progressBar.setValue(0);
        progressBar.setString("0%");
        progressBar.setForeground(COLOR_BUSY_ACCENT);

        progressAnimTimer.restart();
        repaint();
    }

    public void setIdle() {
        if (progressAnimTimer.isRunning()) progressAnimTimer.stop();
        this.currentState = State.IDLE;
        this.currentCustomerId = -1;
        this.cycleDurationMs = 0;

        lblStatus.setText("IDLE");
        lblStatus.setForeground(COLOR_IDLE_ACCENT);
        lblCustomer.setText("Free");
        lblCustomer.setForeground(new Color(148, 163, 184));

        progressBar.setValue(0);
        progressBar.setString("Ready");
        progressBar.setForeground(COLOR_IDLE_ACCENT);
        repaint();
    }

    public void setFailed(int customerId) {
        if (progressAnimTimer.isRunning()) progressAnimTimer.stop();
        this.currentState = State.FAILED;
        this.currentCustomerId = customerId;

        lblStatus.setText("FAILED");
        lblStatus.setForeground(COLOR_FAILED_ACCENT);
        lblCustomer.setText("Cust #" + customerId + " Retrying");
        lblCustomer.setForeground(COLOR_FAILED_ACCENT);

        progressBar.setValue(100);
        progressBar.setString("ERROR");
        progressBar.setForeground(COLOR_FAILED_ACCENT);
        repaint();
    }

    public void setOutOfOrder(boolean outOfOrder) {
        if (outOfOrder) {
            this.currentState = State.OUT_OF_ORDER;
            lblStatus.setText("BROKEN");
            lblStatus.setForeground(COLOR_FAILED_ACCENT);
            lblCustomer.setText("Out of Order");
            progressBar.setString("OFFLINE");
            progressBar.setForeground(COLOR_FAILED_ACCENT);
        } else {
            setIdle();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color borderColor = COLOR_BORDER_IDLE;
        if (currentState == State.BUSY) borderColor = new Color(59, 130, 246);
        else if (currentState == State.FAILED || currentState == State.OUT_OF_ORDER) borderColor = COLOR_FAILED_ACCENT;

        g2.setColor(borderColor);
        g2.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 8, 8));
        g2.dispose();
    }
}