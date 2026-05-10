package dlha.algorithm;

import dlha.model.Agent;
import dlha.model.Order;

import java.util.*;

/**
 * Dynamic Load-Balanced Hungarian Assignment (DLHA)
 *
 * Cost(ai, oj) = α·D + β·L + γ·R
 *   D = normalized distance from agent to order pickup
 *   L = load penalty = currentLoad / maxCapacity
 *   R = delay risk = age / maxDelay
 */
public class DLHAAssigner {

    // Tuneable weights
    private double alpha = 0.5;  // distance weight
    private double beta  = 0.3;  // load weight
    private double gamma = 0.2;  // delay risk weight

    private final List<AssignmentEvent> log = new ArrayList<>();

    public static class AssignmentEvent {
        public final Agent agent;
        public final Order order;
        public final double cost;
        public final long timestamp;
        public final String method; // "DLHA" or "REALLOC"

        public AssignmentEvent(Agent a, Order o, double cost, String method) {
            this.agent = a;
            this.order = o;
            this.cost = cost;
            this.timestamp = System.currentTimeMillis();
            this.method = method;
        }
    }

    /**
     * Full DLHA batch assignment: O(n³) Hungarian on current pending orders.
     */
    public List<AssignmentEvent> assignBatch(List<Agent> agents, List<Order> pendingOrders) {
        List<Agent> available = new ArrayList<>();
        for (Agent a : agents) {
            if (a.getStatus() == Agent.Status.IDLE || a.getLoadRatio() < 0.85) {
                available.add(a);
            }
        }

        List<Order> assignable = new ArrayList<>();
        for (Order o : pendingOrders) {
            if (o.getStatus() == Order.Status.PENDING) {
                assignable.add(o);
            }
        }

        if (available.isEmpty() || assignable.isEmpty()) return Collections.emptyList();

        int n = available.size();
        int m = assignable.size();
        double maxDist = computeMaxDist(available, assignable);

        double[][] cost = new double[n][m];
        for (int i = 0; i < n; i++) {
            Agent a = available.get(i);
            for (int j = 0; j < m; j++) {
                Order o = assignable.get(j);
                cost[i][j] = computeCost(a, o, maxDist);
            }
        }

        int[] assignment = HungarianAlgorithm.solve(cost);

        List<AssignmentEvent> events = new ArrayList<>();
        for (int i = 0; i < n && i < assignment.length; i++) {
            int j = assignment[i];
            if (j >= 0 && j < m) {
                Agent a = available.get(i);
                Order o = assignable.get(j);
                if (o.getStatus() == Order.Status.PENDING) {
                    applyAssignment(a, o);
                    events.add(new AssignmentEvent(a, o, cost[i][j], "DLHA"));
                    log.add(events.get(events.size() - 1));
                }
            }
        }
        return events;
    }

    /**
     * Partial reallocation on subset k << n: O(k³)
     * Called when a new high-urgency order arrives mid-window.
     */
    public List<AssignmentEvent> partialRealloc(List<Agent> allAgents, Order urgentOrder) {
        // Pick k nearest idle agents
        int k = Math.min(4, allAgents.size());
        List<Agent> subset = new ArrayList<>(allAgents);
        subset.sort(Comparator.comparingDouble(a ->
            Math.hypot(a.getX() - urgentOrder.getPickupX(),
                       a.getY() - urgentOrder.getPickupY())));
        subset = subset.subList(0, Math.min(k, subset.size()));

        double maxDist = 800;
        double[][] cost = new double[subset.size()][1];
        for (int i = 0; i < subset.size(); i++) {
            cost[i][0] = computeCost(subset.get(i), urgentOrder, maxDist);
        }

        int[] assignment = HungarianAlgorithm.solve(cost);
        List<AssignmentEvent> events = new ArrayList<>();
        for (int i = 0; i < assignment.length; i++) {
            if (assignment[i] == 0 && urgentOrder.getStatus() == Order.Status.PENDING) {
                Agent a = subset.get(i);
                applyAssignment(a, urgentOrder);
                double c = cost[i][0];
                events.add(new AssignmentEvent(a, urgentOrder, c, "REALLOC"));
                log.add(events.get(events.size() - 1));
                break;
            }
        }
        return events;
    }

    private void applyAssignment(Agent agent, Order order) {
        order.setAssignedAgent(agent);
        order.setStatus(Order.Status.ASSIGNED);
        order.setAssignedAt(System.currentTimeMillis());
        agent.setCurrentLoad(agent.getCurrentLoad() + order.getWeight());
        agent.setStatus(Agent.Status.EN_ROUTE);
        agent.getAssignedOrders().add(order);
        agent.moveTo(order.getPickupX(), order.getPickupY());
    }

    private double computeCost(Agent a, Order o, double maxDist) {
        // D: normalized agent-to-pickup distance
        double dist = Math.hypot(a.getX() - o.getPickupX(), a.getY() - o.getPickupY());
        double D = maxDist > 0 ? dist / maxDist : 0;

        // L: load ratio penalty (0 = empty, 1 = full)
        double L = a.getLoadRatio();

        // R: delay risk (0 = fresh, 1 = overdue)
        double R = Math.min(1.0, o.getAgeSeconds() / Math.max(o.getMaxDelay(), 1.0));

        return alpha * D + beta * L + gamma * R;
    }

    private double computeMaxDist(List<Agent> agents, List<Order> orders) {
        double max = 1;
        for (Agent a : agents)
            for (Order o : orders) {
                double d = Math.hypot(a.getX() - o.getPickupX(), a.getY() - o.getPickupY());
                if (d > max) max = d;
            }
        return max;
    }

    public List<AssignmentEvent> getLog() { return Collections.unmodifiableList(log); }

    public void setWeights(double a, double b, double g) {
        this.alpha = a; this.beta = b; this.gamma = g;
    }

    public double getAlpha() { return alpha; }
    public double getBeta()  { return beta; }
    public double getGamma() { return gamma; }
}
