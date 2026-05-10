package dlha.ui;

import dlha.simulation.SimulationEngine;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ControlPanel extends JPanel {

    private final SimulationEngine engine;

    private static final Color BG     = new Color(0x12, 0x1C, 0x24);
    private static final Color CARD   = new Color(0x1A, 0x26, 0x2E);
    private static final Color ACCENT = new Color(0x00, 0xD4, 0xAA);
    private static final Color TEXT   = new Color(0xCC, 0xDD, 0xE8);
    private static final Color TEXT2  = new Color(0x88, 0x99, 0xA8);

    private JLabel alphaValLbl, betaValLbl, gammaValLbl;
    private JSlider alphaSlider, betaSlider, gammaSlider;

    public ControlPanel(SimulationEngine engine) {
        this.engine = engine;
        setBackground(BG);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(new EmptyBorder(12, 10, 10, 10));
        setPreferredSize(new Dimension(260, 600));
        buildUI();
    }

    private void buildUI() {
        add(makeLabel("DLHA CONTROL", 13, Font.BOLD, ACCENT));
        add(Box.createVerticalStrut(12));

        add(makeLabel("Simulation", 10, Font.BOLD, TEXT2));
        add(Box.createVerticalStrut(6));

        JPanel btnRow = new JPanel(new GridLayout(1, 3, 6, 0));
        btnRow.setBackground(BG);
        btnRow.setMaximumSize(new Dimension(240, 36));
        btnRow.setAlignmentX(LEFT_ALIGNMENT);
        btnRow.add(makeButton("START",  new Color(0x00, 0xBB, 0x88), () -> engine.start()));
        btnRow.add(makeButton("PAUSE",  new Color(0xFF, 0x5C, 0x3A), () -> engine.stop()));
        btnRow.add(makeButton("RESET",  new Color(0x44, 0x66, 0x77), () -> engine.reset()));
        add(btnRow);
        add(Box.createVerticalStrut(18));

        add(makeLabel("Order Rate (sec/order)", 10, Font.BOLD, TEXT2));
        add(Box.createVerticalStrut(4));
        JSlider rateSlider = makeSlider(2, 15, (int) engine.getOrderRate());
        rateSlider.addChangeListener(e -> engine.setOrderRate(rateSlider.getValue()));
        add(rateSlider);
        add(makeLabel("  Fast <----> Slow", 9, Font.PLAIN, TEXT2));
        add(Box.createVerticalStrut(18));

        add(makeLabel("Cost Weights:  alpha*D + beta*L + gamma*R", 10, Font.BOLD, TEXT2));
        add(Box.createVerticalStrut(8));

        int a0 = (int)(engine.getAssigner().getAlpha() * 100);
        int b0 = (int)(engine.getAssigner().getBeta()  * 100);
        int g0 = (int)(engine.getAssigner().getGamma() * 100);

        alphaValLbl = makeLabel(a0 + "%", 10, Font.BOLD, ACCENT);
        betaValLbl  = makeLabel(b0 + "%", 10, Font.BOLD, new Color(0xFF, 0xD6, 0x00));
        gammaValLbl = makeLabel(g0 + "%", 10, Font.BOLD, new Color(0xB5, 0x83, 0xFF));

        alphaSlider = makeSlider(0, 100, a0);
        betaSlider  = makeSlider(0, 100, b0);
        gammaSlider = makeSlider(0, 100, g0);

        add(weightCard("Alpha  Distance",     alphaSlider, alphaValLbl, ACCENT));
        add(Box.createVerticalStrut(6));
        add(weightCard("Beta   Load Penalty", betaSlider,  betaValLbl,  new Color(0xFF,0xD6,0x00)));
        add(Box.createVerticalStrut(6));
        add(weightCard("Gamma  Delay Risk",   gammaSlider, gammaValLbl, new Color(0xB5,0x83,0xFF)));

        alphaSlider.addChangeListener(e -> syncWeights());
        betaSlider.addChangeListener(e -> syncWeights());
        gammaSlider.addChangeListener(e -> syncWeights());

        add(Box.createVerticalStrut(18));
        add(algoCard());
        add(Box.createVerticalGlue());
    }

    private void syncWeights() {
        double a = alphaSlider.getValue() / 100.0;
        double b = betaSlider.getValue()  / 100.0;
        double g = gammaSlider.getValue() / 100.0;
        double sum = a + b + g;
        if (sum < 0.001) sum = 1;
        engine.getAssigner().setWeights(a/sum, b/sum, g/sum);
        alphaValLbl.setText(String.format("%.0f%%", a/sum*100));
        betaValLbl.setText(String.format("%.0f%%",  b/sum*100));
        gammaValLbl.setText(String.format("%.0f%%", g/sum*100));
    }

    private JPanel weightCard(String name, JSlider sl, JLabel valLbl, Color accent) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 70)),
            new EmptyBorder(5, 8, 5, 8)
        ));
        card.setMaximumSize(new Dimension(240, 52));
        card.setAlignmentX(LEFT_ALIGNMENT);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(CARD);
        header.add(makeLabel(name, 10, Font.PLAIN, TEXT), BorderLayout.WEST);
        header.add(valLbl, BorderLayout.EAST);

        sl.setBackground(CARD);
        sl.setMaximumSize(new Dimension(240, 22));
        sl.setAlignmentX(LEFT_ALIGNMENT);

        card.add(header);
        card.add(sl);
        return card;
    }

    private JPanel algoCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(new Color(0x14, 0x20, 0x28));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0x00, 0xD4, 0xAA, 80)),
            new EmptyBorder(8, 10, 8, 10)
        ));
        card.setMaximumSize(new Dimension(240, 120));
        card.setAlignmentX(LEFT_ALIGNMENT);

        String[][] rows = {
            {"Cost(ai,oj) = a*D + b*L + g*R", "BOLD"},
            {"D = distance  agent -> pickup",  "PLAIN"},
            {"L = load ratio  (workload)",     "PLAIN"},
            {"R = delay risk  (age/maxDelay)", "PLAIN"},
            {"Full batch:   O(n^3) Hungarian", "PLAIN"},
            {"Partial realloc: O(k^3), k<<n",  "PLAIN"},
        };
        Color[] colors = {ACCENT, TEXT2, TEXT2, TEXT2,
            new Color(0xFF,0xD6,0x00), new Color(0xFF,0xD6,0x00)};

        for (int i = 0; i < rows.length; i++) {
            int style = rows[i][1].equals("BOLD") ? Font.BOLD : Font.PLAIN;
            JLabel l = new JLabel(rows[i][0]);
            l.setFont(new Font("Monospaced", style, 9));
            l.setForeground(colors[i]);
            l.setAlignmentX(LEFT_ALIGNMENT);
            card.add(l);
            card.add(Box.createVerticalStrut(2));
        }
        return card;
    }

    private JLabel makeLabel(String text, int size, int style, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", style, size));
        l.setForeground(color);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private JSlider makeSlider(int min, int max, int val) {
        JSlider sl = new JSlider(min, max, val);
        sl.setBackground(BG);
        sl.setForeground(ACCENT);
        sl.setMaximumSize(new Dimension(240, 24));
        sl.setAlignmentX(LEFT_ALIGNMENT);
        return sl;
    }

    private JButton makeButton(String text, Color bg, Runnable action) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c = getModel().isRollover() ? bg.brighter() :
                           getModel().isPressed()  ? bg.darker()   : bg;
                g2.setColor(c);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(),
                    (getWidth()  - fm.stringWidth(getText())) / 2,
                    (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            }
        };
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> action.run());
        return btn;
    }
}
