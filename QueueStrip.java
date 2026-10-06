import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Visual strip component displaying a FIFO line of customers waiting for resources.
 * Supports dynamic customer avatar badges and emergency owner alert rendering for
 * the Bonus Congested Scenario.
 */
public class QueueStrip extends JPanel {
    private final String queueName;
    private final String stageName;
    private final Color themeColor;

    private final JLabel lblCount;
    private final JPanel avatarContainer;
    private final JLabel lblAlert;
    private final List<Integer> queuedCustomerIds = new ArrayList<>();
    private boolean isOwnerAlertActive = false;

    public QueueStrip(String queueName, String stageName, Color themeColor) {
        this.queueName = queueName;
        this.stageName = stageName;
        this.themeColor = themeColor;

        setLayout(new BorderLayout(6, 2));
        setOpaque(false);
        setBorder(new EmptyBorder(2, 4, 4, 4));

        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        header.setOpaque(false);

        JLabel lblName = new JLabel(queueName + ":");
        lblName.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblName.setForeground(themeColor);

        lblCount = new JLabel("0 Waiting");
        lblCount.setFont(new Font("Monospaced", Font.BOLD, 11));
        lblCount.setForeground(new Color(203, 213, 225));

        lblAlert = new JLabel("");
        lblAlert.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblAlert.setForeground(new Color(239, 68, 68));
        lblAlert.setVisible(false);

        header.add(lblName);
        header.add(lblCount);
        header.add(lblAlert);
        add(header, BorderLayout.WEST);

        avatarContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        avatarContainer.setOpaque(false);
        add(avatarContainer, BorderLayout.CENTER);
    }

    public synchronized void setWaitingCount(int count) {
        lblCount.setText(count + " Waiting");
    }

    public synchronized void addCustomer(int customerId) {
        if (!queuedCustomerIds.contains(customerId)) {
            queuedCustomerIds.add(customerId);
            refreshAvatars();
        }
    }

    public synchronized void removeCustomer(int customerId) {
        if (queuedCustomerIds.remove(Integer.valueOf(customerId))) {
            refreshAvatars();
        }
    }

    public synchronized void clearQueue() {
        queuedCustomerIds.clear();
        refreshAvatars();
    }

    public synchronized void setOwnerAlert(boolean active) {
        this.isOwnerAlertActive = active;
        if (active) {
            lblAlert.setText("🚨 OWNER SUMMONED: Queue reached critical threshold (30+ customers)!");
            lblAlert.setVisible(true);
        } else {
            lblAlert.setVisible(false);
        }
        revalidate();
        repaint();
    }

    private void refreshAvatars() {
        avatarContainer.removeAll();
        int displayLimit = Math.min(16, queuedCustomerIds.size());
        for (int i = 0; i < displayLimit; i++) {
            int cid = queuedCustomerIds.get(i);
            PersonIcon icon = new PersonIcon(cid, themeColor);
            icon.setStatusDescription(stageName);
            avatarContainer.add(icon);
        }

        if (queuedCustomerIds.size() > displayLimit) {
            JLabel moreLabel = new JLabel("+" + (queuedCustomerIds.size() - displayLimit) + " more");
            moreLabel.setFont(new Font("SansSerif", Font.BOLD, 10));
            moreLabel.setForeground(new Color(148, 163, 184));
            avatarContainer.add(moreLabel);
        }

        avatarContainer.revalidate();
        avatarContainer.repaint();
    }
}