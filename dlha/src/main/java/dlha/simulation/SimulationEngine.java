package dlha.simulation;

import dlha.algorithm.DLHAAssigner;
import dlha.algorithm.DLHAAssigner.AssignmentEvent;
import dlha.model.Agent;
import dlha.model.Order;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class SimulationEngine {

    public static final int MAP_W = 800;
    public static final int MAP_H = 600;

    private final List<Agent> agents = new CopyOnWriteArrayList<>();
    private final List<Order> orders  = new CopyOnWriteArrayList<>();
    private final DLHAAssigner assigner = new DLHAAssigner();

    private final List<String> eventLog = new CopyOnWriteArrayList<>();
    private Consumer<AssignmentEvent> onAssign;
    private Consumer<Order> onDeliver;
    private Runnable onTick;

    // Stats
    private int totalDelivered = 0;
    private int totalAssigned  = 0;
    private double totalCost   = 0;
    private long simStartTime;

    private boolean running = false;
    private double orderRate = 5.0; // seconds per new order
    private double lastOrderTime = 0;
    private double simTime = 0;

    private Random rng = new Random(42);

    public SimulationEngine() {
        Order.resetIdCounter();
        initAgents();
    }

    private void initAgents() {
        agents.clear();
        int numAgents = 6;
        for (int i = 0; i < numAgents; i++) {
            double x = 80 + rng.nextDouble() * (MAP_W - 160);
            double y = 80 + rng.nextDouble() * (MAP_H - 160);
            double cap = 2 + rng.nextInt(4); // 2-5 kg capacity
            agents.add(new Agent(i, x, y, cap));
        }
    }

    public void start() {
        running = true;
        simStartTime = System.currentTimeMillis();
        scheduleOrderWave();
    }

    public void stop() {
        running = false;
    }

    public void reset() {
        running = false;
        agents.clear();
        orders.clear();
        eventLog.clear();
        totalDelivered = 0;
        totalAssigned  = 0;
        totalCost      = 0;
        simTime        = 0;
        lastOrderTime  = 0;
        Order.resetIdCounter();
        rng = new Random(42);
        initAgents();
    }

    /** Called every ~33ms by the UI timer */
    public void tick(double dt) {
        if (!running) return;
        simTime += dt;

        // Animate agents
        for (Agent a : agents) {
            a.tick(dt);
        }

        // Progress agent deliveries
        for (Agent a : agents) {
            if (a.getStatus() == Agent.Status.EN_ROUTE && !a.isMoving()) {
                handleAgentArrival(a);
            } else if (a.getStatus() == Agent.Status.DELIVERING && !a.isMoving()) {
                handleDeliveryComplete(a);
            }
        }

        // Remove stale delivered orders after 3s
        long now = System.currentTimeMillis();
        orders.removeIf(o -> o.getStatus() == Order.Status.DELIVERED
            && (now - o.getCreatedAt()) > 8000);

        // Spawn new orders
        if (simTime - lastOrderTime > orderRate) {
            spawnOrder();
            lastOrderTime = simTime;
        }

        // Run DLHA assignment every 2.5s
        if (Math.round(simTime * 10) % 25 == 0) {
            runAssignment();
        }

        if (onTick != null) onTick.run();
    }

    private void handleAgentArrival(Agent a) {
        // Agent arrived at pickup; now go to delivery
        List<Order> assigned = a.getAssignedOrders();
        if (!assigned.isEmpty()) {
            Order o = assigned.get(0);
            if (o.getStatus() == Order.Status.ASSIGNED) {
                o.setStatus(Order.Status.PICKED_UP);
                a.setStatus(Agent.Status.DELIVERING);
                a.moveTo(o.getDeliveryX(), o.getDeliveryY());
                log("📦 " + a.getName() + " picked up Order #" + o.getId()
                    + " from " + o.getRestaurantName());
            }
        }
    }

    private void handleDeliveryComplete(Agent a) {
        List<Order> assigned = a.getAssignedOrders();
        if (!assigned.isEmpty()) {
            Order o = assigned.remove(0);
            if (o.getStatus() == Order.Status.PICKED_UP) {
                o.setStatus(Order.Status.DELIVERED);
                o.setDeliveredAt(System.currentTimeMillis());
                a.setCurrentLoad(Math.max(0, a.getCurrentLoad() - o.getWeight()));
                a.incrementDeliveries();
                totalDelivered++;
                log("✅ " + a.getName() + " delivered Order #" + o.getId()
                    + " to " + o.getCustomerName());
                if (onDeliver != null) onDeliver.accept(o);
            }
        }

        if (a.getAssignedOrders().isEmpty()) {
            a.setStatus(Agent.Status.IDLE);
        } else {
            // Move to next pickup
            a.setStatus(Agent.Status.EN_ROUTE);
            Order next = a.getAssignedOrders().get(0);
            a.moveTo(next.getPickupX(), next.getPickupY());
        }
    }

    private void runAssignment() {
        List<AssignmentEvent> events = assigner.assignBatch(agents, orders);
        for (AssignmentEvent e : events) {
            totalAssigned++;
            totalCost += e.cost;
            log("🔗 DLHA assigned Order #" + e.order.getId()
                + " → " + e.agent.getName()
                + String.format(" (cost=%.3f, %s)", e.cost, e.method));
            if (onAssign != null) onAssign.accept(e);
        }
    }

    private void spawnOrder() {
        double px = 60 + rng.nextDouble() * (MAP_W - 120);
        double py = 60 + rng.nextDouble() * (MAP_H - 120);
        double dx = 60 + rng.nextDouble() * (MAP_W - 120);
        double dy = 60 + rng.nextDouble() * (MAP_H - 120);
        double weight = 0.5 + rng.nextDouble() * 3.0;
        double delay  = 15 + rng.nextDouble() * 20;
        Order o = new Order(px, py, dx, dy, weight, delay);
        orders.add(o);
        log("🆕 Order #" + o.getId() + " from " + o.getRestaurantName()
            + " for " + o.getCustomerName());

        // Try immediate realloc for urgent order
        if (o.getMaxDelay() < 20) {
            List<AssignmentEvent> evts = assigner.partialRealloc(agents, o);
            for (AssignmentEvent e : evts) {
                totalAssigned++;
                totalCost += e.cost;
                log("⚡ REALLOC Order #" + e.order.getId()
                    + " → " + e.agent.getName()
                    + String.format(" (cost=%.3f)", e.cost));
                if (onAssign != null) onAssign.accept(e);
            }
        }
    }

    private void scheduleOrderWave() {
        // Spawn initial batch
        for (int i = 0; i < 4; i++) spawnOrder();
        runAssignment();
    }

    private void log(String msg) {
        String ts = String.format("[%.1fs] ", simTime);
        eventLog.add(0, ts + msg);
        if (eventLog.size() > 200) eventLog.remove(eventLog.size() - 1);
    }

    // Getters
    public List<Agent> getAgents()    { return agents; }
    public List<Order>  getOrders()   { return orders; }
    public List<String> getEventLog() { return Collections.unmodifiableList(eventLog); }
    public int getTotalDelivered()    { return totalDelivered; }
    public int getTotalAssigned()     { return totalAssigned; }
    public double getTotalCost()      { return totalCost; }
    public double getAvgCost()        { return totalAssigned == 0 ? 0 : totalCost / totalAssigned; }
    public boolean isRunning()        { return running; }
    public double getSimTime()        { return simTime; }
    public double getOrderRate()      { return orderRate; }
    public void setOrderRate(double r){ this.orderRate = r; }
    public DLHAAssigner getAssigner() { return assigner; }

    public int getPendingCount()  { return (int) orders.stream().filter(o -> o.getStatus() == Order.Status.PENDING).count(); }
    public int getAssignedCount() { return (int) orders.stream().filter(o -> o.getStatus() == Order.Status.ASSIGNED || o.getStatus() == Order.Status.PICKED_UP).count(); }

    public void setOnAssign(Consumer<AssignmentEvent> c) { this.onAssign = c; }
    public void setOnDeliver(Consumer<Order> c) { this.onDeliver = c; }
    public void setOnTick(Runnable r) { this.onTick = r; }
}
