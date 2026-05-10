package dlha.model;

public class Order {
    public enum Status { PENDING, ASSIGNED, PICKED_UP, DELIVERED }

    private static int nextId = 1;

    private final int id;
    private final double pickupX, pickupY;
    private final double deliveryX, deliveryY;
    private final double weight;
    private final double maxDelay; // seconds
    private Status status;
    private Agent assignedAgent;
    private long createdAt;
    private long assignedAt;
    private long deliveredAt;
    private final String restaurantName;
    private final String customerName;

    private static final String[] RESTAURANTS = {
        "Biryani House", "Pizza Palace", "Burger Barn", "Spice Garden",
        "Sushi Spot", "Taco Town", "Pasta Place", "Curry Corner",
        "Wok Express", "Kebab King"
    };
    private static final String[] CUSTOMERS = {
        "Rahul M.", "Sneha P.", "Amit K.", "Pooja R.", "Vijay S.",
        "Lakshmi N.", "Rohan G.", "Deepa T.", "Sanjay B.", "Kavitha L."
    };

    public Order(double pickupX, double pickupY, double deliveryX, double deliveryY,
                 double weight, double maxDelay) {
        this.id = nextId++;
        this.pickupX = pickupX;
        this.pickupY = pickupY;
        this.deliveryX = deliveryX;
        this.deliveryY = deliveryY;
        this.weight = weight;
        this.maxDelay = maxDelay;
        this.status = Status.PENDING;
        this.createdAt = System.currentTimeMillis();
        this.restaurantName = RESTAURANTS[(id - 1) % RESTAURANTS.length];
        this.customerName = CUSTOMERS[(id - 1) % CUSTOMERS.length];
    }

    public static void resetIdCounter() { nextId = 1; }

    public double getDeliveryDistance() {
        return Math.hypot(deliveryX - pickupX, deliveryY - pickupY);
    }

    public double getAgeSeconds() {
        return (System.currentTimeMillis() - createdAt) / 1000.0;
    }

    public long getDeliveryTimeMs() {
        return deliveredAt > 0 ? deliveredAt - assignedAt : 0;
    }

    // Getters & Setters
    public int getId() { return id; }
    public double getPickupX() { return pickupX; }
    public double getPickupY() { return pickupY; }
    public double getDeliveryX() { return deliveryX; }
    public double getDeliveryY() { return deliveryY; }
    public double getWeight() { return weight; }
    public double getMaxDelay() { return maxDelay; }
    public Status getStatus() { return status; }
    public void setStatus(Status s) { this.status = s; }
    public Agent getAssignedAgent() { return assignedAgent; }
    public void setAssignedAgent(Agent a) { this.assignedAgent = a; }
    public long getCreatedAt() { return createdAt; }
    public void setAssignedAt(long t) { this.assignedAt = t; }
    public void setDeliveredAt(long t) { this.deliveredAt = t; }
    public String getRestaurantName() { return restaurantName; }
    public String getCustomerName() { return customerName; }
}
