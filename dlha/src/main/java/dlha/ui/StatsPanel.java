package dlha.ui;

import dlha.model.Agent;
import dlha.simulation.SimulationEngine;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

public class StatsPanel extends JPanel {

    private final SimulationEngine engine;
    private final List<Integer> deliveryHistory = new ArrayList<>();
    private final List<Double>  costHistory     = new ArrayList<>();
    private int lastDelivered = 0;
    private double lastCost   = 0;

    private static final Color BG_DARK  = new Color(0x10, 0x18, 0x1E);
    private static final Color BG_CARD  = new Color(0x16, 0x22, 0x2A);
    private static final Color ACCENT1  = new Color(0x00, 0xD4, 0xAA);
    private static final Color ACCENT2  = new Color(0xFF, 0x6B, 0x35);
    private static final Color ACCENT3  = new Color(0xB5, 0x83, 0xFF);
    private static final Color ACCENT4  = new Color(0xFF, 0xD6, 0x00);
    private static final Color TEXT_PRI = new Color(0xEE, 0xF2, 0xF5);
    private static final Color TEXT_SEC = new Color(0x88, 0x99, 0xA8);

    public StatsPanel(SimulationEngine engine) {
        this.engine = engine;
        setBackground(BG_DARK);
        setPreferredSize(new Dimension(280, 600));
    }

    public void recordTick() {
        int d = engine.getTotalDelivered();
        double c = engine.getAvgCost();
        if (d != lastDelivered || deliveryHistory.isEmpty()) {
            deliveryHistory.add(d);
            costHistory.add(c);
            if (deliveryHistory.size() > 60) {
                deliveryHistory.remove(0);
                costHistory.remove(0);
            }
            lastDelivered = d;
            lastCost = c;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int y = 12;

        // Header
        g2.setColor(BG_DARK);
        g2.fillRect(0, 0, w, getHeight());

        y = drawHeader(g2, w, y);
        y = drawKPICards(g2, w, y);
        y = drawDeliveryChart(g2, w, y);
        y = drawAgentTable(g2, w, y);
        drawCostChart(g2, w, y);
    }

    private int drawHeader(Graphics2D g2, int w, int y) {
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        g2.setColor(ACCENT1);
        g2.drawString("DLHA METRICS", 14, y + 14);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g2.setColor(TEXT_SEC);
        g2.drawString(String.format("Sim Time: %.1fs", engine.getSimTime()), 14, y + 28);

        // Animated dot
        long t = System.currentTimeMillis();
        float blink = (float)(Math.sin(t * 0.004) * 0.5 + 0.5);
        g2.setColor(new Color(0, (int)(200 * blink + 55), (int)(100 * blink + 100)));
        g2.fillOval(w - 20, y + 8, 8, 8);

        return y + 38;
    }

    private int drawKPICards(Graphics2D g2, int w, int y) {
        String[][] kpis = {
            {String.valueOf(engine.getTotalDelivered()), "Delivered", "#00D4AA"},
            {String.valueOf(engine.getTotalAssigned()),  "Assigned",  "#FF6B35"},
            {String.valueOf(engine.getPendingCount()),   "Pending",   "#FFD600"},
            {String.format("%.3f", engine.getAvgCost()), "Avg Cost", "#B583FF"},
        };

        int cardW = (w - 20) / 2;
        int cardH = 52;
        int margin = 8;

        for (int i = 0; i < kpis.length; i++) {
            int cx = margin + (i % 2) * (cardW + margin / 2);
            int cy = y + (i / 2) * (cardH + 6);

            // Card bg
            g2.setColor(BG_CARD);
            g2.fillRoundRect(cx, cy, cardW, cardH, 8, 8);

            Color accent = Color.decode(kpis[i][2]);
            g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 40));
            g2.fillRoundRect(cx, cy, cardW, cardH, 8, 8);

            // Left accent bar
            g2.setColor(accent);
            g2.fillRoundRect(cx, cy, 3, cardH, 3, 3);

            // Value
            g2.setFont(new Font("SansSerif", Font.BOLD, 20));
            g2.setColor(TEXT_PRI);
            g2.drawString(kpis[i][0], cx + 10, cy + 28);

            // Label
            g2.setFont(new Font("SansSerif", Font.PLAIN, 9));
            g2.setColor(TEXT_SEC);
            g2.drawString(kpis[i][1], cx + 10, cy + 43);
        }
        return y + 2 * (cardH + 6) + 12;
    }

    private int drawDeliveryChart(Graphics2D g2, int w, int y) {
        if (deliveryHistory.size() < 2) return y + 80;

        String title = "Deliveries Over Time";
        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        g2.setColor(TEXT_PRI);
        g2.drawString(title, 14, y + 12);

        int cx = 10, cy = y + 18, cw = w - 20, ch = 60;
        g2.setColor(BG_CARD);
        g2.fillRoundRect(cx, cy, cw, ch, 6, 6);

        // Draw sparkline
        int n = deliveryHistory.size();
        int maxD = deliveryHistory.stream().mapToInt(Integer::intValue).max().orElse(1);
        if (maxD == 0) maxD = 1;

        Path2D path = new Path2D.Float();
        Path2D fill = new Path2D.Float();
        for (int i = 0; i < n; i++) {
            float px = cx + 4 + (float)i / (n - 1) * (cw - 8);
            float py = cy + ch - 4 - (float)deliveryHistory.get(i) / maxD * (ch - 8);
            if (i == 0) { path.moveTo(px, py); fill.moveTo(px, cy + ch - 2); fill.lineTo(px, py); }
            else        { path.lineTo(px, py); fill.lineTo(px, py); }
        }
        fill.lineTo(cx + cw - 4, cy + ch - 2);
        fill.closePath();

        // Fill gradient
        GradientPaint gp = new GradientPaint(cx, cy, new Color(0, 212, 170, 60),
                                             cx, cy + ch, new Color(0, 212, 170, 5));
        g2.setPaint(gp);
        g2.fill(fill);

        g2.setColor(ACCENT1);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(path);

        return y + 18 + ch + 14;
    }

    private int drawAgentTable(Graphics2D g2, int w, int y) {
        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        g2.setColor(TEXT_PRI);
        g2.drawString("AGENT STATUS", 14, y + 12);

        int rowH = 28;
        List<Agent> agents = engine.getAgents();

        // Header row
        int hx = 10, hy = y + 16;
        g2.setColor(new Color(0x1E, 0x2E, 0x38));
        g2.fillRoundRect(hx, hy, w - 20, 18, 4, 4);
        g2.setFont(new Font("SansSerif", Font.BOLD, 8));
        g2.setColor(TEXT_SEC);
        g2.drawString("AGENT", hx + 6, hy + 12);
        g2.drawString("STATUS", hx + 82, hy + 12);
        g2.drawString("LOAD", hx + 148, hy + 12);
        g2.drawString("DELV", hx + 204, hy + 12);

        for (int i = 0; i < agents.size(); i++) {
            Agent a = agents.get(i);
            int rx = hx, ry = hy + 18 + i * rowH;

            // Alternating row bg
            g2.setColor(i % 2 == 0 ? BG_CARD : new Color(0x14, 0x1E, 0x26));
            g2.fillRect(rx, ry, w - 20, rowH);

            // Agent color dot + name
            g2.setColor(a.getColor());
            g2.fillOval(rx + 6, ry + 9, 8, 8);
            g2.setFont(new Font("SansSerif", Font.BOLD, 9));
            g2.setColor(TEXT_PRI);
            g2.drawString(a.getName(), rx + 18, ry + 17);

            // Status badge
            Color sc = switch (a.getStatus()) {
                case IDLE       -> ACCENT1;
                case EN_ROUTE   -> ACCENT4;
                case DELIVERING -> ACCENT2;
            };
            String statusText = switch (a.getStatus()) {
                case IDLE       -> "IDLE";
                case EN_ROUTE   -> "PICKUP";
                case DELIVERING -> "DELIVER";
            };
            g2.setColor(new Color(sc.getRed(), sc.getGreen(), sc.getBlue(), 40));
            g2.fillRoundRect(rx + 80, ry + 7, 55, 14, 4, 4);
            g2.setColor(sc);
            g2.setFont(new Font("SansSerif", Font.BOLD, 7));
            drawCenteredStringRect(g2, statusText, rx + 80, ry + 7, 55, 14);

            // Load bar
            int lbw = 40, lbh = 6;
            int lbx = rx + 148, lby = ry + 11;
            g2.setColor(new Color(30, 40, 50));
            g2.fillRoundRect(lbx, lby, lbw, lbh, 3, 3);
            Color loadC = a.getLoadRatio() > 0.8 ? ACCENT2 :
                          a.getLoadRatio() > 0.5 ? ACCENT4 : ACCENT1;
            g2.setColor(loadC);
            int filled = (int)(lbw * a.getLoadRatio());
            if (filled > 0) g2.fillRoundRect(lbx, lby, filled, lbh, 3, 3);

            // Deliveries count
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            g2.setColor(ACCENT3);
            g2.drawString(String.valueOf(a.getTotalDeliveries()), rx + 206, ry + 17);
        }

        return y + 16 + 18 + agents.size() * rowH + 12;
    }

    private void drawCostChart(Graphics2D g2, int w, int y) {
        if (costHistory.size() < 2) return;

        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        g2.setColor(TEXT_PRI);
        g2.drawString("Avg Assignment Cost", 14, y + 12);

        int cx = 10, cy = y + 18, cw = w - 20, ch = 50;
        if (cy + ch > getHeight() - 10) return;

        g2.setColor(BG_CARD);
        g2.fillRoundRect(cx, cy, cw, ch, 6, 6);

        int n = costHistory.size();
        double maxC = costHistory.stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
        if (maxC == 0) maxC = 1;

        Path2D path = new Path2D.Float();
        for (int i = 0; i < n; i++) {
            float px = cx + 4 + (float)i / (n - 1) * (cw - 8);
            float py = cy + ch - 4 - (float)(costHistory.get(i) / maxC) * (ch - 8);
            if (i == 0) path.moveTo(px, py);
            else        path.lineTo(px, py);
        }
        g2.setColor(ACCENT3);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(path);

        // Min label
        g2.setFont(new Font("SansSerif", Font.PLAIN, 8));
        g2.setColor(TEXT_SEC);
        g2.drawString(String.format("%.3f", maxC), cx + 4, cy + 12);
    }

    private void drawCenteredStringRect(Graphics2D g2, String s, int rx, int ry, int rw, int rh) {
        FontMetrics fm = g2.getFontMetrics();
        int tx = rx + (rw - fm.stringWidth(s)) / 2;
        int ty = ry + (rh + fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(s, tx, ty);
    }
}
