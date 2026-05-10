package dlha.ui;

import dlha.simulation.SimulationEngine;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class EventLogPanel extends JPanel {

    private final SimulationEngine engine;
    private static final Color BG       = new Color(0x0D, 0x13, 0x17);
    private static final Color ROW_ALT  = new Color(0x14, 0x1E, 0x26);
    private static final Color TEXT_PRI = new Color(0xDD, 0xE6, 0xED);
    private static final Color TEXT_SEC = new Color(0x66, 0x80, 0x90);

    private static final Color[] ROW_COLORS = {
        new Color(0x00, 0xD4, 0xAA, 30),  // delivered
        new Color(0x00, 0xD4, 0xAA, 15),  // DLHA assigned
        new Color(0xFF, 0xD6, 0x00, 20),  // realloc
        new Color(0xFF, 0x6B, 0x35, 15),  // pickup
        new Color(0x30, 0x50, 0x60, 20),  // new order
    };

    public EventLogPanel(SimulationEngine engine) {
        this.engine = engine;
        setBackground(BG);
        setPreferredSize(new Dimension(300, 200));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();
        g2.setColor(BG);
        g2.fillRect(0, 0, w, h);

        // Header
        g2.setColor(new Color(0x1A, 0x26, 0x2E));
        g2.fillRect(0, 0, w, 24);
        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        g2.setColor(new Color(0x00, 0xD4, 0xAA));
        g2.drawString("EVENT LOG", 10, 16);

        // Log entries
        List<String> log = engine.getEventLog();
        int maxVisible = (h - 26) / 18;
        g2.setFont(new Font("Monospaced", Font.PLAIN, 10));

        for (int i = 0; i < Math.min(log.size(), maxVisible); i++) {
            String entry = log.get(i);
            int rowY = 24 + i * 18;

            // Row background
            Color rowBg = getRowColor(entry);
            g2.setColor(rowBg);
            g2.fillRect(0, rowY, w, 18);

            // Left accent
            Color accent = getAccentColor(entry);
            g2.setColor(accent);
            g2.fillRect(0, rowY, 2, 18);

            // Text
            float alpha = Math.max(0.3f, 1.0f - i * 0.06f);
            Color tc = new Color(TEXT_PRI.getRed(), TEXT_PRI.getGreen(), TEXT_PRI.getBlue(),
                (int)(TEXT_PRI.getAlpha() * alpha));
            g2.setColor(tc);

            // Truncate if too long
            String display = entry.length() > 52 ? entry.substring(0, 50) + "…" : entry;
            g2.drawString(display, 8, rowY + 13);
        }
    }

    private Color getRowColor(String entry) {
        if (entry.contains("✅")) return ROW_COLORS[0];
        if (entry.contains("DLHA")) return ROW_COLORS[1];
        if (entry.contains("REALLOC") || entry.contains("⚡")) return ROW_COLORS[2];
        if (entry.contains("📦")) return ROW_COLORS[3];
        return ROW_COLORS[4];
    }

    private Color getAccentColor(String entry) {
        if (entry.contains("✅")) return new Color(0x00, 0xD4, 0xAA);
        if (entry.contains("DLHA")) return new Color(0x4D, 0xC4, 0xFF);
        if (entry.contains("REALLOC") || entry.contains("⚡")) return new Color(0xFF, 0xD6, 0x00);
        if (entry.contains("📦")) return new Color(0xFF, 0x6B, 0x35);
        return new Color(0x60, 0x80, 0x90);
    }
}
