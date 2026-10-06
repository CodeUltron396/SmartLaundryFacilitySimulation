import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Specialized visual icon for Self-Service Payment Kiosks.
 * Renders digital touchscreen terminal, card swipe, contactless tap sensor,
 * paper receipt slot, and failure/out-of-order warning graphics.
 */
public class KioskIcon extends ResourceIcon {
    private boolean blinkingState = false;
    private javax.swing.Timer blinkTimer;

    public KioskIcon(String title) {
        super(title);
        lblTitle.setForeground(new Color(134, 239, 172));

        blinkTimer = new javax.swing.Timer(500, e -> {
            if (currentState == State.FAILED || currentState == State.OUT_OF_ORDER) {
                blinkingState = !blinkingState;
                repaint();
            }
        });
    }

    @Override
    public void setBusy(int customerId, long durationMillis) {
        super.setBusy(customerId, durationMillis);
        lblStatus.setText("PAYING");
        lblStatus.setForeground(new Color(52, 211, 153));
        progressBar.setForeground(new Color(16, 185, 129));
        if (blinkTimer.isRunning()) blinkTimer.stop();
        blinkingState = false;
        repaint();
    }

    @Override
    public void setIdle() {
        super.setIdle();
        if (blinkTimer.isRunning()) blinkTimer.stop();
        blinkingState = false;
        repaint();
    }

    @Override
    public void setFailed(int customerId) {
        super.setFailed(customerId);
        lblStatus.setText("ERR RETRY");
        lblStatus.setForeground(new Color(239, 68, 68));
        blinkTimer.restart();
        repaint();
    }

    @Override
    public void setOutOfOrder(boolean outOfOrder) {
        super.setOutOfOrder(outOfOrder);
        if (outOfOrder) {
            blinkTimer.restart();
        } else {
            blinkTimer.stop();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int screenW = 46;
        int screenH = 40;
        int screenX = getWidth() - screenW - 10;
        int screenY = (getHeight() - screenH) / 2 - 2;

        g2.setColor(new Color(71, 85, 105));
        g2.fill(new RoundRectangle2D.Float(screenX, screenY, screenW, screenH, 4, 4));

        if (currentState == State.BUSY) {
            g2.setColor(new Color(6, 78, 59));
        } else if (currentState == State.FAILED || currentState == State.OUT_OF_ORDER) {
            g2.setColor(blinkingState ? new Color(153, 27, 27) : new Color(69, 10, 10));
        } else {
            g2.setColor(new Color(15, 23, 42));
        }
        g2.fill(new RoundRectangle2D.Float(screenX + 2, screenY + 2, screenW - 4, screenH - 12, 3, 3));

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Monospaced", Font.BOLD, 8));
        if (currentState == State.BUSY) {
            g2.drawString("💳 TAP", screenX + 6, screenY + 16);
        } else if (currentState == State.FAILED) {
            g2.setColor(Color.YELLOW);
            g2.drawString("⚠️ ERR", screenX + 6, screenY + 16);
        } else if (currentState == State.OUT_OF_ORDER) {
            g2.setColor(Color.RED);
            g2.drawString("OFFLINE", screenX + 4, screenY + 16);
        } else {
            g2.setColor(new Color(52, 211, 153));
            g2.drawString("READY", screenX + 8, screenY + 16);
        }

        g2.setColor(new Color(30, 41, 59));
        g2.fillRect(screenX + 6, screenY + screenH - 8, screenW - 12, 3);
        g2.setColor(new Color(148, 163, 184));
        g2.drawRect(screenX + 6, screenY + screenH - 8, screenW - 12, 3);

        g2.dispose();
    }
}