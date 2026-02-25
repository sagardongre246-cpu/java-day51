import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

class CacheNode {
    private final String nodeId;
    private final ConcurrentHashMap<String, String> storage;
    private final AtomicBoolean active;

    public CacheNode(String nodeId) {
        this.nodeId = nodeId;
        this.storage = new ConcurrentHashMap<>();
        this.active = new AtomicBoolean(true);
    }

    public void put(String key, String value) {
        if (active.get()) {
            storage.put(key, value);
        }
    }

    public String get(String key) {
        return active.get() ? storage.get(key) : null;
    }

    public Map<String, String> getAllData() {
        return new HashMap<>(storage);
    }

    public void deactivate() {
        active.set(false);
        System.out.println("❌ Node " + nodeId + " failed.");
    }

    public void activate() {
        active.set(true);
        System.out.println("✅ Node " + nodeId + " recovered.");
    }

    public boolean isActive() {
        return active.get();
    }

    public String getNodeId() {
        return nodeId;
    }
}

public class SelfHealingCacheSystem {

    private static final int REPLICA_COUNT = 2;
    private static final List<CacheNode> nodes = new ArrayList<>();

    public static void main(String[] args) throws InterruptedException {

        // Create nodes
        for (int i = 1; i <= 3; i++) {
            nodes.add(new CacheNode("Node-" + i));
        }

        // Insert Data
        put("user1", "Sagar");
        put("project", "Blockchain Hackathon");

        // Simulate node failure
        nodes.get(0).deactivate();

        // Start health monitor
        ScheduledExecutorService monitor = Executors.newScheduledThreadPool(1);
        monitor.scheduleAtFixedRate(SelfHealingCacheSystem::selfHeal, 3, 5, TimeUnit.SECONDS);

        Thread.sleep(15000);
        monitor.shutdown();
    }

    public static void put(String key, String value) {
        int primaryIndex = Math.abs(key.hashCode()) % nodes.size();

        for (int i = 0; i < REPLICA_COUNT; i++) {
            CacheNode node = nodes.get((primaryIndex + i) % nodes.size());
            node.put(key, value);
        }

        System.out.println("Stored key: " + key);
    }

    public static void selfHeal() {
        for (CacheNode node : nodes) {
            if (!node.isActive()) {
                System.out.println("🔄 Attempting recovery for " + node.getNodeId());

                for (CacheNode healthyNode : nodes) {
                    if (healthyNode.isActive()) {
                        node.activate();
                        healthyNode.getAllData()
                                .forEach(node::put);
                        break;
                    }
                }
            }
        }
    }
}