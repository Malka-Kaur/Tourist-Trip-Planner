import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Weighted undirected graph representing tourist destinations (vertices)
 * and travel connections between them (edges) using an adjacency list.
 */
public class TouristGraph {

    /**
     * Represents a weighted edge to a neighbouring destination.
     */
    public static class Edge {
        private final Destination target;
        private final double distanceKm;
        private final double travelTimeHours;

        public Edge(Destination target, double distanceKm, double travelTimeHours) {
            this.target = target;
            this.distanceKm = distanceKm;
            this.travelTimeHours = travelTimeHours;
        }

        public Destination getTarget() {
            return target;
        }

        public double getDistanceKm() {
            return distanceKm;
        }

        public double getTravelTimeHours() {
            return travelTimeHours;
        }
    }

    /**
     * Represents the shortest path result between two destinations.
     */
    public static class PathInfo {
        private final double distanceKm;
        private final double travelTimeHours;
        private final List<Destination> path;

        public PathInfo(double distanceKm, double travelTimeHours, List<Destination> path) {
            this.distanceKm = distanceKm;
            this.travelTimeHours = travelTimeHours;
            this.path = path;
        }

        public double getDistanceKm() {
            return distanceKm;
        }

        public double getTravelTimeHours() {
            return travelTimeHours;
        }

        public List<Destination> getPath() {
            return path;
        }
    }

    private final Map<String, Destination> destinationsByKey = new LinkedHashMap<>();
    private final Map<String, List<Edge>> adjacencyList = new HashMap<>();

    private String normalizeKey(String name) {
        return name == null ? "" : name.trim().toLowerCase();
    }

    public void addDestination(Destination destination) {
        if (destination == null) {
            return;
        }
        String key = normalizeKey(destination.getName());
        destinationsByKey.put(key, destination);
        adjacencyList.putIfAbsent(key, new ArrayList<>());
    }

    public boolean addConnection(String sourceName, String targetName, double distanceKm, double travelTimeHours) {
        String srcKey = normalizeKey(sourceName);
        String dstKey = normalizeKey(targetName);
        Destination src = destinationsByKey.get(srcKey);
        Destination dst = destinationsByKey.get(dstKey);

        if (src == null || dst == null || srcKey.equals(dstKey)) {
            return false;
        }

        addOrUpdateEdge(srcKey, dst, distanceKm, travelTimeHours);
        addOrUpdateEdge(dstKey, src, distanceKm, travelTimeHours);
        return true;
    }

    private void addOrUpdateEdge(String srcKey, Destination target, double distanceKm, double travelTimeHours) {
        List<Edge> edges = adjacencyList.get(srcKey);
        for (int i = 0; i < edges.size(); i++) {
            if (normalizeKey(edges.get(i).getTarget().getName()).equals(normalizeKey(target.getName()))) {
                edges.set(i, new Edge(target, distanceKm, travelTimeHours));
                return;
            }
        }
        edges.add(new Edge(target, distanceKm, travelTimeHours));
    }

    public Destination getDestination(String name) {
        return destinationsByKey.get(normalizeKey(name));
    }

    public boolean hasDestination(String name) {
        return destinationsByKey.containsKey(normalizeKey(name));
    }

    public List<Destination> getAllDestinations() {
        return new ArrayList<>(destinationsByKey.values());
    }

    public List<Edge> getNeighbours(String name) {
        List<Edge> edges = adjacencyList.get(normalizeKey(name));
        return edges == null ? Collections.emptyList() : Collections.unmodifiableList(edges);
    }

    /**
     * Returns direct edge distance if connected, or shortest-path distance via Dijkstra.
     * Returns Double.POSITIVE_INFINITY if unreachable.
     */
    public double getDistance(String sourceName, String targetName) {
        if (normalizeKey(sourceName).equals(normalizeKey(targetName))) {
            return 0.0;
        }
        for (Edge edge : getNeighbours(sourceName)) {
            if (normalizeKey(edge.getTarget().getName()).equals(normalizeKey(targetName))) {
                return edge.getDistanceKm();
            }
        }
        PathInfo shortest = findShortestPath(sourceName, targetName);
        return shortest == null ? Double.POSITIVE_INFINITY : shortest.getDistanceKm();
    }

    /**
     * Returns direct edge travel time if connected, or shortest-path travel time via Dijkstra.
     */
    public double getTravelTime(String sourceName, String targetName) {
        if (normalizeKey(sourceName).equals(normalizeKey(targetName))) {
            return 0.0;
        }
        for (Edge edge : getNeighbours(sourceName)) {
            if (normalizeKey(edge.getTarget().getName()).equals(normalizeKey(targetName))) {
                return edge.getTravelTimeHours();
            }
        }
        PathInfo shortest = findShortestPath(sourceName, targetName);
        return shortest == null ? Double.POSITIVE_INFINITY : shortest.getTravelTimeHours();
    }

    /**
     * Finds the shortest path between two destinations using Dijkstra's algorithm.
     */
    public PathInfo findShortestPath(String sourceName, String targetName) {
        String srcKey = normalizeKey(sourceName);
        String dstKey = normalizeKey(targetName);

        if (!destinationsByKey.containsKey(srcKey) || !destinationsByKey.containsKey(dstKey)) {
            return null;
        }
        if (srcKey.equals(dstKey)) {
            List<Destination> single = new ArrayList<>();
            single.add(destinationsByKey.get(srcKey));
            return new PathInfo(0.0, 0.0, single);
        }

        Map<String, Double> dist = new HashMap<>();
        Map<String, Double> time = new HashMap<>();
        Map<String, String> prev = new HashMap<>();

        for (String key : destinationsByKey.keySet()) {
            dist.put(key, Double.POSITIVE_INFINITY);
            time.put(key, Double.POSITIVE_INFINITY);
        }
        dist.put(srcKey, 0.0);
        time.put(srcKey, 0.0);

        PriorityQueue<String> pq = new PriorityQueue<>(Comparator.comparingDouble(dist::get));
        pq.add(srcKey);

        while (!pq.isEmpty()) {
            String current = pq.poll();
            if (current.equals(dstKey)) {
                break;
            }

            List<Edge> edges = adjacencyList.getOrDefault(current, Collections.emptyList());
            for (Edge edge : edges) {
                String nextKey = normalizeKey(edge.getTarget().getName());
                double newDist = dist.get(current) + edge.getDistanceKm();
                if (newDist < dist.get(nextKey)) {
                    dist.put(nextKey, newDist);
                    time.put(nextKey, time.get(current) + edge.getTravelTimeHours());
                    prev.put(nextKey, current);
                    pq.remove(nextKey);
                    pq.add(nextKey);
                }
            }
        }

        if (Double.isInfinite(dist.get(dstKey))) {
            return null;
        }

        List<Destination> path = new ArrayList<>();
        String step = dstKey;
        while (step != null) {
            path.add(destinationsByKey.get(step));
            step = prev.get(step);
        }
        Collections.reverse(path);

        return new PathInfo(dist.get(dstKey), time.get(dstKey), path);
    }

    public String displayDestinations() {
        StringBuilder sb = new StringBuilder();
        for (Destination d : destinationsByKey.values()) {
            sb.append(d.getDetails()).append("\n");
        }
        return sb.toString();
    }
}
