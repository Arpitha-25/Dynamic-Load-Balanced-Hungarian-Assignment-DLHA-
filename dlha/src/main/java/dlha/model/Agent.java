package dlha.model;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

public class Agent {
    public enum Status { IDLE, EN_ROUTE, DELIVERING }

    private final int id;
    private double x, y;
    private final double maxCapacity;
    private double currentLoad;
    private Status status;
    private final Color color;
    private final String name;
    private List<Order> assignedOrders;
    private double totalDistanceTraveled;
    private int totalDeliveries;

    // Animation fields
    private double targetX, targetY;
    private double startX, startY;
    private double animProgress = 1.0;

    private static final Color[] AGENT_COLORS = {
        new Color(0xFF, 0x6B, 0x35), // orange
        new Color(0x00, 0xD4, 0xAA), // teal
        new Color(0xFF, 0xD6, 0x00), // yellow
        new Color(0xB5, 0x83, 0xFF), // purple
        new Color(0xFF, 0x4D, 0x6D), // red
        new Color(0x4D, 0xC4, 0xFF), // sky blue
        new Color(0x7F, 0xFF, 0x00), // chartreuse
        new Color(0xFF, 0x9A, 0xF8), // pink
    };

    private static final String[] AGENT_NAMES = {
        "Arjun", "Priya", "Ravi", "Meera", "Kiran", "Divya", "Suresh", "Anita"
    };

    public Agent(int id, double x, double y, double maxCapacity) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.targetX = x;
        this.targetY = y;
        this.startX = x;
        this.startY = y;
        this.maxCapacity = maxCapacity;
        this.currentLoad = 0;
        this.status = Status.IDLE;
        this.color = AGENT_COLORS[id % AGENT_COLORS.length];
        this.name = AGENT_NAMES[id % AGENT_NAMES.length];
        this.assignedOrders = new ArrayList<>();
        this.totalDistanceTraveled = 0;
        this.totalDeliveries = 0;
    }

    public void moveTo(double tx, double ty) {
        this.startX = this.x;
        this.startY = this.y;
        this.targetX = tx;
        this.targetY = ty;
        this.animProgress = 0.0;
    }

    public void tick(double dt) {
        if (animProgress < 1.0) {
            double dist = Math.hypot(targetX - startX, targetY - startY);
            totalDistanceTraveled += dist * dt * 2.0;
            animProgress = Math.min(1.0, animProgress + dt * 1.8);
            double t = easeInOut(animProgress);
            x = startX + (targetX - startX) * t;
            y = startY + (targetY - startY) * t;
        }
    }

    private double easeInOut(double t) {
        return t < 0.5 ? 2*t*t : -1+(4-2*t)*t;
    }

    public boolean isMoving() { return animProgress < 1.0; }

    public double getLoadRatio() {
        return maxCapacity == 0 ? 0 : currentLoad / maxCapacity;
    }

    // Getters & Setters
    public int getId() { return id; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getMaxCapacity() { return maxCapacity; }
    public double getCurrentLoad() { return currentLoad; }
    public void setCurrentLoad(double l) { this.currentLoad = l; }
    public Status getStatus() { return status; }
    public void setStatus(Status s) { this.status = s; }
    public Color getColor() { return color; }
    public String getName() { return name; }
    public List<Order> getAssignedOrders() { return assignedOrders; }
    public void setAssignedOrders(List<Order> o) { this.assignedOrders = o; }
    public double getTotalDistanceTraveled() { return totalDistanceTraveled; }
    public int getTotalDeliveries() { return totalDeliveries; }
    public void incrementDeliveries() { this.totalDeliveries++; }
    public double getTargetX() { return targetX; }
    public double getTargetY() { return targetY; }
}