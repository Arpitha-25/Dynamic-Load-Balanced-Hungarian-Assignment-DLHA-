package dlha.ui;

import dlha.model.Agent;
import dlha.model.Order;
import dlha.simulation.SimulationEngine;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;

public class MapPanel extends JPanel {

    private final SimulationEngine engine;
    private BufferedImage gridCache;
    private int cachedW = 0, cachedH = 0;

    // Pulse animation for new orders
    private final java.util.Map<Integer, Float> pulseMap = new java.util.HashMap<>();

    private static final Color BG       = new Color(0x0D, 0x13, 0x17);
    private static final Color GRID     = new Color(0x1A, 0x26, 0x2E);
    private static final Color ROAD     = new Color(0x16, 0x21, 0x29);
    private static final Color PENDING_CLR  = new Color(0xFF, 0xC1, 0x07);
    private static final Color ASSIGNED_CLR = new Color(0x00, 0xD4, 0xAA);
    private static final Color PICKUP_CLR   = new Color(0xFF, 0x6B, 0x35);
    private static final Color DELIVERY_CLR = new Color(0xB5, 0x83, 0xFF);

    public MapPanel(SimulationEngine engine) {
        this.engine = engine;
        setBackground(BG);
        setPreferredSize(new Dimension(SimulationEngine.MAP_W, SimulationEngine.MAP_H));
        setDoubleBuffered(true);
    }

    public void notifyNewOrder(int orderId) {
        pulseMap.put(orderId, 0f);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        int w = getWidth(), h = getHeight();

        drawGrid(g2, w, h);
        drawOrders(g2);
        drawAgents(g2);
        drawLegend(g2);
        advancePulses();
    }

    private void drawGrid(Graphics2D g2, int w, int h) {
        // Background
        g2.setColor(BG);
        g2.fillRect(0, 0, w, h);

        // Grid lines
        g2.setColor(GRID);
        g2.setStroke(new BasicStroke(0.5f));
        int step = 50;
        for (int x = 0; x < w; x += step) g2.drawLine(x, 0, x, h);
        for (int y = 0; y < h; y += step) g2.drawLine(0, y, w, y);

        // Subtle road network
        g2.setColor(ROAD);
        g2.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int[] roadX = {150, 150, 400, 400, 650, 650};
        int[] roadY = {0,   600, 600,  0,   0,  600};
        g2.drawLine(150,  0,  150, h);
        g2.drawLine(400,  0,  400, h);
        g2.drawLine(650,  0,  650, h);
        g2.drawLine(0,   150, w, 150);
        g2.drawLine(0,   350, w, 350);
        g2.drawLine(0,   500, w, 500);
    }

    private void drawOrders(Graphics2D g2) {
        for (Order o : engine.getOrders()) {
            if (o.getStatus() == Order.Status.DELIVERED) continue;

            // Draw route line for assigned orders
            if (o.getAssignedAgent() != null &&
                (o.getStatus() == Order.Status.ASSIGNED || o.getStatus() == Order.Status.PICKED_UP)) {
                Color agentColor = o.getAssignedAgent().getColor();
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    0, new float[]{6, 4}, 0));
                g2.setColor(new Color(agentColor.getRed(), agentColor.getGreen(), agentColor.getBlue(), 80));
                g2.drawLine((int)o.getPickupX(), (int)o.getPickupY(),
                            (int)o.getDeliveryX(), (int)o.getDeliveryY());
            }

            // Pickup marker
            drawPickup(g2, o);
            // Delivery marker
            drawDelivery(g2, o);
        }
    }

    private void drawPickup(Graphics2D g2, Order o) {
        int x = (int) o.getPickupX();
        int y = (int) o.getPickupY();
        int r = 8;

        Color c = o.getStatus() == Order.Status.PICKED_UP ? new Color(0x44, 0x44, 0x44) : PICKUP_CLR;

        // Pulse effect for new orders
        Float pulse = pulseMap.get(o.getId());
        if (pulse != null && pulse < 1.0f) {
            float pr = r + pulse * 20;
            int alpha = (int)(200 * (1 - pulse));
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha));
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new Ellipse2D.Float(x - pr, y - pr, pr * 2, pr * 2));
        }

        // Pin shape
        g2.setColor(c);
        g2.fillOval(x - r, y - r, r * 2, r * 2);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Monospaced", Font.BOLD, 8));
        drawCenteredString(g2, "R", x, y + 3);

        // Order ID label
        g2.setFont(new Font("SansSerif", Font.BOLD, 9));
        g2.setColor(new Color(0xFF, 0xD6, 0x00));
        g2.drawString("#" + o.getId(), x + r + 2, y - r);
    }

    private void drawDelivery(Graphics2D g2, Order o) {
        int x = (int) o.getDeliveryX();
        int y = (int) o.getDeliveryY();
        int r = 7;

        if (o.getStatus() == Order.Status.DELIVERED) return;

        // Diamond shape for delivery
        int[] dx = {x, x + r, x, x - r};
        int[] dy = {y - r, y, y + r, y};
        g2.setColor(o.getStatus() == Order.Status.PICKED_UP ? DELIVERY_CLR : new Color(0x80, 0x60, 0xAA));
        g2.fillPolygon(dx, dy, 4);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Monospaced", Font.BOLD, 8));
        drawCenteredString(g2, "D", x, y + 3);
    }

    private void drawAgents(Graphics2D g2) {
        for (Agent a : engine.getAgents()) {
            int ax = (int) a.getX();
            int ay = (int) a.getY();

            // Draw path line to target when moving
            if (a.isMoving()) {
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    0, new float[]{4, 3}, 0));
                g2.setColor(new Color(a.getColor().getRed(), a.getColor().getGreen(),
                    a.getColor().getBlue(), 120));
                g2.drawLine(ax, ay, (int)a.getTargetX(), (int)a.getTargetY());
            }

            // Glow effect
            Color ac = a.getColor();
            for (int glow = 14; glow >= 4; glow -= 3) {
                int alpha = 20 + (14 - glow) * 8;
                g2.setColor(new Color(ac.getRed(), ac.getGreen(), ac.getBlue(),
                    Math.min(alpha, 255)));
                g2.fillOval(ax - glow, ay - glow, glow * 2, glow * 2);
            }

            // Agent body
            int r = 12;
            g2.setColor(ac);
            g2.fillOval(ax - r, ay - r, r * 2, r * 2);

            // Status ring
            Color ringColor = switch (a.getStatus()) {
                case IDLE      -> new Color(0x00, 0xFF, 0x88);
                case EN_ROUTE  -> new Color(0xFF, 0xC1, 0x07);
                case DELIVERING-> new Color(0xFF, 0x6B, 0x35);
            };
            g2.setColor(ringColor);
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawOval(ax - r, ay - r, r * 2, r * 2);

            // Load bar above agent
            int barW = 24, barH = 4;
            int bx = ax - barW / 2;
            int by = ay - r - 8;
            g2.setColor(new Color(30, 30, 30, 200));
            g2.fillRoundRect(bx, by, barW, barH, 3, 3);
            int filled = (int)(barW * a.getLoadRatio());
            Color loadColor = a.getLoadRatio() > 0.8 ? new Color(0xFF, 0x4D, 0x4D) :
                              a.getLoadRatio() > 0.5 ? new Color(0xFF, 0xC1, 0x07) :
                                                        new Color(0x00, 0xD4, 0xAA);
            g2.setColor(loadColor);
            if (filled > 0) g2.fillRoundRect(bx, by, filled, barH, 3, 3);

            // Name label
            g2.setFont(new Font("SansSerif", Font.BOLD, 9));
            g2.setColor(Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(a.getName());
            g2.setColor(new Color(0, 0, 0, 150));
            g2.fillRoundRect(ax - tw / 2 - 2, ay + r + 1, tw + 4, 11, 3, 3);
            g2.setColor(ac);
            g2.drawString(a.getName(), ax - tw / 2, ay + r + 10);
        }
    }

    private void drawLegend(Graphics2D g2) {
        int lx = 10, ly = 10;
        g2.setColor(new Color(0, 0, 0, 160));
        g2.fillRoundRect(lx - 4, ly - 4, 165, 78, 8, 8);

        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        String[] labels = {"Restaurant (Pickup)", "Customer (Delivery)", "Agent Path"};
        Color[]  colors = {PICKUP_CLR, DELIVERY_CLR, new Color(0x80, 0xA0, 0xC0)};
        for (int i = 0; i < labels.length; i++) {
            g2.setColor(colors[i]);
            g2.fillOval(lx, ly + i * 18 + 4, 8, 8);
            g2.setColor(new Color(0xCC, 0xCC, 0xCC));
            g2.drawString(labels[i], lx + 14, ly + i * 18 + 12);
        }
        // Status colors
        g2.setFont(new Font("SansSerif", Font.PLAIN, 9));
        String[] statuses = {"● Idle", "● En Route", "● Delivering"};
        Color[] sc = {new Color(0x00,0xFF,0x88), new Color(0xFF,0xC1,0x07), new Color(0xFF,0x6B,0x35)};
        for (int i = 0; i < statuses.length; i++) {
            g2.setColor(sc[i]);
            g2.drawString(statuses[i], lx + i * 52, ly + 64);
        }
    }

    private void advancePulses() {
        pulseMap.replaceAll((id, v) -> v + 0.04f);
        pulseMap.entrySet().removeIf(e -> e.getValue() >= 1.0f);
    }

    private void drawCenteredString(Graphics2D g2, String s, int cx, int cy) {
        FontMetrics fm = g2.getFontMetrics();
        int x = cx - fm.stringWidth(s) / 2;
        g2.drawString(s, x, cy);
    }
}
