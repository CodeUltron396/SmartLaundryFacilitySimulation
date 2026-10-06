import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

/**
 * Specialized visual icon for Washing Machines and Clothes Dryers.
 * Renders physical machine chassis, porthole drum window, water level,
 * thermal glow, and dynamic drum rotation animation.
 */
public class MachineIcon extends ResourceIcon {
    public enum Type { WASHER, DRYER }

    private final Type machineType;
    private double drumRotationAngle = 0;
    private javax.swing.Timer drumAnimTimer;

    public MachineIcon(String title, Type machineType) {
        super(title);
        this.machineType = machineType;

        if (machineType == Type.WASHER) {
            lblTitle.setForeground(new Color(147, 197, 253));
        } else {
            lblTitle.setForeground(new Color(253, 186, 116));
        }

        drumAnimTimer = new javax.swing.Timer(50, e -> {
            if (currentState == State.BUSY) {
                drumRotationAngle += (machineType == Type.WASHER ? 0.25 : 0.35);
                if (drumRotationAngle > Math.PI * 2) {
                    drumRotationAngle -= Math.PI * 2;
                }
                repaint();
            }
        });
    }

    @Override
    public void setBusy(int customerId, long durationMillis) {
        super.setBusy(customerId, durationMillis);
        if (machineType == Type.WASHER) {
            lblStatus.setText("WASHING");
            lblStatus.setForeground(new Color(96, 165, 250));
            progressBar.setForeground(new Color(59, 130, 246));
        } else {
            lblStatus.setText("DRYING");
            lblStatus.setForeground(new Color(251, 146, 60));
            progressBar.setForeground(new Color(249, 115, 22));
        }
        drumAnimTimer.restart();
    }

    @Override
    public void setIdle() {
        super.setIdle();
        if (drumAnimTimer != null && drumAnimTimer.isRunning()) {
            drumAnimTimer.stop();
        }
        repaint();
    }

    @Override
    public void setFailed(int customerId) {
        super.setFailed(customerId);
        if (drumAnimTimer != null && drumAnimTimer.isRunning()) {
            drumAnimTimer.stop();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int drumSize = 34;
        int drumX = getWidth() - drumSize - 10;
        int drumY = (getHeight() - drumSize) / 2 - 2;

        g2.setColor(new Color(71, 85, 105));
        g2.fill(new Ellipse2D.Float(drumX, drumY, drumSize, drumSize));

        if (currentState == State.BUSY) {
            if (machineType == Type.WASHER) {
                g2.setPaint(new GradientPaint(drumX, drumY, new Color(14, 116, 144),
                        drumX, drumY + drumSize, new Color(6, 182, 212)));
            } else {
                g2.setPaint(new GradientPaint(drumX, drumY, new Color(194, 65, 12),
                        drumX, drumY + drumSize, new Color(249, 115, 22)));
            }
        } else if (currentState == State.FAILED) {
            g2.setColor(new Color(153, 27, 27));
        } else {
            g2.setColor(new Color(15, 23, 42));
        }
        g2.fill(new Ellipse2D.Float(drumX + 2, drumY + 2, drumSize - 4, drumSize - 4));

        if (currentState == State.BUSY) {
            int cx = drumX + drumSize / 2;
            int cy = drumY + drumSize / 2;
            int r = (drumSize - 8) / 2;

            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.8f));
            for (int i = 0; i < 3; i++) {
                double angle = drumRotationAngle + (i * (2 * Math.PI / 3));
                int px = cx + (int) (r * Math.cos(angle));
                int py = cy + (int) (r * Math.sin(angle));
                g2.draw(new Line2D.Float(cx, cy, px, py));
            }
        }

        g2.setColor(new Color(255, 255, 255, 60));
        g2.fillArc(drumX + 3, drumY + 3, drumSize - 6, drumSize - 6, 45, 90);
        g2.dispose();
    }
}