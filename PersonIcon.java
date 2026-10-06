import java.awt.*;
import java.awt.geom.Ellipse2D;
import javax.swing.*;

/**
 * Visual avatar icon representing an individual Customer in the laundromat.
 * Displays customer ID and state color coding for queue visualisations.
 */
public class PersonIcon extends JComponent {
    private final int customerId;
    private Color badgeColor;
    private String statusDescription = "Customer";

    public PersonIcon(int customerId, Color badgeColor) {
        this.customerId = customerId;
        this.badgeColor = badgeColor;
        setPreferredSize(new Dimension(28, 28));
        setToolTipText(String.format("Customer #%d", customerId));
    }

    public int getCustomerId() { return customerId; }
    public void setBadgeColor(Color color) {
        this.badgeColor = color;
        repaint();
    }

    public void setStatusDescription(String desc) {
        this.statusDescription = desc;
        setToolTipText(String.format("Customer #%d: %s", customerId, desc));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int size = Math.min(getWidth(), getHeight()) - 4;
        int x = (getWidth() - size) / 2;
        int y = (getHeight() - size) / 2;

        g2.setColor(badgeColor);
        g2.fill(new Ellipse2D.Float(x, y, size, size));

        g2.setColor(new Color(255, 255, 255, 180));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(new Ellipse2D.Float(x, y, size, size));

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        String text = String.valueOf(customerId);
        FontMetrics fm = g2.getFontMetrics();
        int textX = x + (size - fm.stringWidth(text)) / 2;
        int textY = y + ((size - fm.getHeight()) / 2) + fm.getAscent();
        g2.drawString(text, textX, textY);

        g2.dispose();
    }
}