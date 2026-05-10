package dlha.ui;

import dlha.simulation.SimulationEngine;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class MainWindow extends JFrame {

    private final SimulationEngine engine;
    private final MapPanel mapPanel;
    private final StatsPanel statsPanel;
    private final EventLogPanel logPanel;
    private javax.swing.Timer animTimer;

    private static final Color BG_BASE = new Color(0x0A, 0x10, 0x14);
    private static final Color DIVIDER = new Color(0x20, 0x30, 0x3C);

    public MainWindow() {
        super("DLHA – Dynamic Load-Balanced Hungarian Assignment");
        this.engine = new SimulationEngine();
        this.mapPanel   = new MapPanel(engine);
        this.statsPanel = new StatsPanel(engine);
        this.logPanel   = new EventLogPanel(engine);

        engine.setOnAssign(evt -> {
            mapPanel.notifyNewOrder(evt.order.getId());
        });

        buildLayout();
        startAnimLoop();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                if (animTimer != null) animTimer.stop();
                engine.stop();
            }
        });

        pack();
        setLocationRelativeTo(null);
        setResizable(true);
        setMinimumSize(new Dimension(1100, 660));
    }

    private void buildLayout() {
        getContentPane().setBackground(BG_BASE);

        // Top toolbar
        JPanel toolbar = buildToolbar();

        // Main content
        JPanel content = new JPanel(new BorderLayout(0, 0));
        content.setBackground(BG_BASE);

        // Left controls
        ControlPanel ctrlPanel = new ControlPanel(engine);

        // Center map
        JPanel mapWrap = new JPanel(new BorderLayout());
        mapWrap.setBackground(BG_BASE);
        mapWrap.setBorder(BorderFactory.createLineBorder(DIVIDER, 1));
        mapWrap.add(mapPanel, BorderLayout.CENTER);

        // Right stats
        JPanel rightPanel = new JPanel(new BorderLayout(0, 6));
        rightPanel.setBackground(BG_BASE);
        rightPanel.add(statsPanel, BorderLayout.CENTER);
        rightPanel.add(logPanel, BorderLayout.SOUTH);

        // Separator lines
        JSeparator sep1 = new JSeparator(JSeparator.VERTICAL);
        sep1.setForeground(DIVIDER);
        sep1.setBackground(DIVIDER);

        content.add(ctrlPanel, BorderLayout.WEST);
        content.add(mapWrap,   BorderLayout.CENTER);
        content.add(rightPanel, BorderLayout.EAST);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(toolbar, BorderLayout.NORTH);
        getContentPane().add(content, BorderLayout.CENTER);
        getContentPane().add(buildStatusBar(), BorderLayout.SOUTH);
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(0x10, 0x18, 0x22));
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, DIVIDER));
        bar.setPreferredSize(new Dimension(0, 44));

        JLabel title = new JLabel("  🚴  DLHA – Dynamic Load-Balanced Hungarian Assignment");
        title.setFont(new Font("SansSerif", Font.BOLD, 13));
        title.setForeground(new Color(0xEE, 0xF2, 0xF5));

        JLabel sub = new JLabel("Food Delivery Optimization · DAA Project   ");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 11));
        sub.setForeground(new Color(0x66, 0x88, 0x99));

        bar.add(title, BorderLayout.WEST);
        bar.add(sub,   BorderLayout.EAST);
        return bar;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 3));
        bar.setBackground(new Color(0x0C, 0x14, 0x1A));
        bar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, DIVIDER));
        bar.setPreferredSize(new Dimension(0, 26));

        String[] badges = {
            "■ O(n³) Hungarian Matching",
            "■ Multi-Objective Cost: α·D + β·L + γ·R",
            "■ Dynamic Partial Reallocation O(k³)",
            "■ Time-Window Processing"
        };
        Color[] colors = {
            new Color(0x00, 0xD4, 0xAA),
            new Color(0xFF, 0xD6, 0x00),
            new Color(0xFF, 0x6B, 0x35),
            new Color(0xB5, 0x83, 0xFF)
        };

        for (int i = 0; i < badges.length; i++) {
            JLabel l = new JLabel(badges[i]);
            l.setFont(new Font("SansSerif", Font.PLAIN, 9));
            l.setForeground(colors[i]);
            bar.add(l);
        }
        return bar;
    }

    private void startAnimLoop() {
        final long[] lastTime = {System.nanoTime()};
        animTimer = new javax.swing.Timer(33, e -> {
            long now = System.nanoTime();
            double dt = (now - lastTime[0]) / 1e9;
            lastTime[0] = now;
            dt = Math.min(dt, 0.1); // cap delta

            engine.tick(dt);
            statsPanel.recordTick();

            mapPanel.repaint();
            statsPanel.repaint();
            logPanel.repaint();
        });
        animTimer.start();
    }

    public static void main(String[] args) {
        // Apply dark system look
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            UIManager.put("Panel.background",      new Color(0x10, 0x18, 0x20));
            UIManager.put("Label.foreground",       new Color(0xCC, 0xDD, 0xEE));
            UIManager.put("Button.background",      new Color(0x20, 0x30, 0x40));
            UIManager.put("Slider.foreground",      new Color(0x00, 0xD4, 0xAA));
            UIManager.put("Slider.background",      new Color(0x18, 0x24, 0x2C));
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            MainWindow win = new MainWindow();
            win.setVisible(true);
        });
    }
}
