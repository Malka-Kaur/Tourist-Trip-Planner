import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Generates tourist itineraries using Greedy Algorithm and Backtracking
 * over the weighted TouristGraph while enforcing budget, time, and stop limits.
 */
public class ItineraryPlanner {

    private final TouristGraph graph;
    private static final int MAX_BACKTRACK_STATES = 50000;

    private int exploredStates;
    private double bestScore;
    private Itinerary bestItinerary;

    public ItineraryPlanner(TouristGraph graph) {
        this.graph = graph;
    }

    /**
     * Builds an itinerary using a Greedy selection strategy:
     * at each step, selects the reachable unvisited destination with the highest
     * greedy heuristic score (category match + rating + proximity efficiency)
     * that satisfies budget and time constraints.
     */
    public Itinerary planGreedy(Preferences prefs) {
        long startNs = System.nanoTime();

        Itinerary itinerary = new Itinerary();
        itinerary.setAlgorithmName("Greedy Algorithm");

        Set<String> visited = new HashSet<>();
        String currentLocation = prefs.getStartingPoint();
        visited.add(currentLocation.trim().toLowerCase());

        double currentCost = 0.0;
        double currentTime = 0.0;

        while (itinerary.getOrderedDestinations().size() < prefs.getMaxDestinations()) {
            Destination bestCandidate = null;
            double bestCandidateScore = Double.NEGATIVE_INFINITY;
            double bestCandidateTravelTime = 0.0;

            for (Destination candidate : graph.getAllDestinations()) {
                String key = candidate.getName().trim().toLowerCase();
                if (visited.contains(key)) {
                    continue;
                }

                double dist = graph.getDistance(currentLocation, candidate.getName());
                double travelTime = graph.getTravelTime(currentLocation, candidate.getName());
                if (Double.isInfinite(dist) || Double.isInfinite(travelTime)) {
                    continue;
                }

                double nextCost = currentCost + candidate.getEntryFee();
                double nextTime = currentTime + travelTime + candidate.getVisitDuration();

                if (!checkConstraints(nextCost, nextTime, prefs)) {
                    continue;
                }

                double score = computeGreedyScore(candidate, dist, travelTime, prefs.getPreferredCategory());
                if (score > bestCandidateScore) {
                    bestCandidateScore = score;
                    bestCandidate = candidate;
                    bestCandidateTravelTime = travelTime;
                }
            }

            if (bestCandidate == null) {
                break;
            }

            itinerary.addDestination(bestCandidate);
            visited.add(bestCandidate.getName().trim().toLowerCase());
            currentCost += bestCandidate.getEntryFee();
            currentTime += bestCandidateTravelTime + bestCandidate.getVisitDuration();
            currentLocation = bestCandidate.getName();
        }

        itinerary.calculateSummary(graph, prefs.getStartingPoint());
        itinerary.setExecutionTimeMicros((System.nanoTime() - startNs) / 1000L);
        return itinerary;
    }

    /**
     * Explores valid destination sequences using Backtracking with constraint pruning
     * to find a higher-value itinerary within budget, time, and max-stop limits.
     */
    public Itinerary exploreBacktracking(Preferences prefs) {
        long startNs = System.nanoTime();

        exploredStates = 0;
        bestScore = Double.NEGATIVE_INFINITY;
        bestItinerary = new Itinerary();

        List<Destination> candidates = SortingUtility.sortByPriority(
                graph.getAllDestinations(), prefs.getPreferredCategory());

        Set<String> visited = new HashSet<>();
        visited.add(prefs.getStartingPoint().trim().toLowerCase());

        Itinerary current = new Itinerary();
        backtrack(prefs.getStartingPoint(), current, visited, candidates,
                0.0, 0.0, 0.0, 0.0, prefs);

        bestItinerary.setAlgorithmName("Backtracking (Optimal)");
        bestItinerary.calculateSummary(graph, prefs.getStartingPoint());
        bestItinerary.setExecutionTimeMicros((System.nanoTime() - startNs) / 1000L);
        return bestItinerary;
    }

    private void backtrack(String currentLocation, Itinerary current, Set<String> visited,
                           List<Destination> candidates, double currentCost, double currentTime,
                           double currentDist, double currentScore, Preferences prefs) {
        if (exploredStates >= MAX_BACKTRACK_STATES) {
            return;
        }
        exploredStates++;

        if (!current.getOrderedDestinations().isEmpty()) {
            double adjustedScore = currentScore - (currentDist * 0.15) - (currentCost * 0.002);
            if (adjustedScore > bestScore) {
                bestScore = adjustedScore;
                bestItinerary = current.copy();
            }
        }

        if (current.getOrderedDestinations().size() >= prefs.getMaxDestinations()) {
            return;
        }

        for (Destination next : candidates) {
            String key = next.getName().trim().toLowerCase();
            if (visited.contains(key)) {
                continue;
            }

            double dist = graph.getDistance(currentLocation, next.getName());
            double travelTime = graph.getTravelTime(currentLocation, next.getName());
            if (Double.isInfinite(dist) || Double.isInfinite(travelTime)) {
                continue;
            }

            double nextCost = currentCost + next.getEntryFee();
            double nextTime = currentTime + travelTime + next.getVisitDuration();
            if (!checkConstraints(nextCost, nextTime, prefs)) {
                continue;
            }

            double categoryBonus = isCategoryMatch(next, prefs.getPreferredCategory()) ? 20.0 : 0.0;
            double nodeValue = categoryBonus + (next.getRating() * 10.0);

            visited.add(key);
            current.addDestination(next);

            backtrack(next.getName(), current, visited, candidates,
                    nextCost, nextTime, currentDist + dist, currentScore + nodeValue, prefs);

            current.removeLastDestination();
            visited.remove(key);
        }
    }

    public boolean checkConstraints(double totalCost, double totalTime, Preferences prefs) {
        return totalCost <= prefs.getBudget() && totalTime <= prefs.getAvailableHours();
    }

    public double calculateTotalCost(Itinerary itinerary) {
        double cost = 0.0;
        for (Destination d : itinerary.getOrderedDestinations()) {
            cost += d.getEntryFee();
        }
        return cost;
    }

    public double calculateTotalTime(Itinerary itinerary, String startingPoint) {
        itinerary.calculateSummary(graph, startingPoint);
        return itinerary.getTotalTime();
    }

    private boolean isCategoryMatch(Destination dest, String preferredCategory) {
        return preferredCategory != null
                && !preferredCategory.equalsIgnoreCase("Any Category")
                && dest.getCategory().equalsIgnoreCase(preferredCategory);
    }

    private double computeGreedyScore(Destination dest, double distKm, double travelTime, String preferredCategory) {
        double categoryBonus = isCategoryMatch(dest, preferredCategory) ? 15.0 : 0.0;
        double ratingScore = dest.getRating() * 3.0;
        double distancePenalty = distKm * 0.45 + travelTime * 2.0;
        double feePenalty = dest.getEntryFee() / 500.0;
        return categoryBonus + ratingScore - distancePenalty - feePenalty;
    }

    /**
     * Creates a pre-populated sample tourist network matching the project synopsis.
     */
    public static TouristGraph createSampleGraph() {
        TouristGraph graph = new TouristGraph();

        graph.addDestination(new Destination("D01", "City Center", "Hub", 4.4, 0, 0.5, 0.50, 0.50));
        graph.addDestination(new Destination("D02", "Historical Museum", "Historical Places", 4.8, 250, 1.5, 0.28, 0.34));
        graph.addDestination(new Destination("D03", "Heritage Fort", "Historical Places", 4.9, 400, 2.0, 0.16, 0.62));
        graph.addDestination(new Destination("D04", "Ancient Temple", "Historical Places", 4.7, 100, 1.5, 0.40, 0.82));
        graph.addDestination(new Destination("D05", "Botanical Garden", "Nature & Parks", 4.6, 150, 1.5, 0.72, 0.28));
        graph.addDestination(new Destination("D06", "Lakefront Promenade", "Nature & Parks", 4.5, 50, 1.0, 0.82, 0.58));
        graph.addDestination(new Destination("D07", "Artisan Bazaar", "Shopping & Food", 4.4, 0, 1.5, 0.64, 0.78));
        graph.addDestination(new Destination("D08", "Science Planetarium", "Cultural & Art", 4.7, 350, 1.5, 0.46, 0.18));
        graph.addDestination(new Destination("D09", "Hilltop Viewpoint", "Adventure", 4.8, 200, 2.0, 0.18, 0.16));
        graph.addDestination(new Destination("D10", "Royal Palace", "Cultural & Art", 4.9, 600, 2.5, 0.84, 0.84));

        // Bidirectional weighted connections (distance km, travel time hours)
        graph.addConnection("City Center", "Historical Museum", 4.2, 0.25);
        graph.addConnection("City Center", "Botanical Garden", 5.5, 0.30);
        graph.addConnection("City Center", "Artisan Bazaar", 3.8, 0.20);
        graph.addConnection("City Center", "Science Planetarium", 4.8, 0.25);
        graph.addConnection("City Center", "Ancient Temple", 5.0, 0.30);

        graph.addConnection("Historical Museum", "Heritage Fort", 4.5, 0.30);
        graph.addConnection("Historical Museum", "Hilltop Viewpoint", 6.2, 0.40);
        graph.addConnection("Historical Museum", "Science Planetarium", 5.1, 0.30);

        graph.addConnection("Heritage Fort", "Ancient Temple", 5.2, 0.35);
        graph.addConnection("Heritage Fort", "Hilltop Viewpoint", 8.0, 0.50);

        graph.addConnection("Ancient Temple", "Artisan Bazaar", 4.4, 0.25);
        graph.addConnection("Botanical Garden", "Lakefront Promenade", 4.0, 0.25);
        graph.addConnection("Botanical Garden", "Science Planetarium", 4.6, 0.25);

        graph.addConnection("Lakefront Promenade", "Artisan Bazaar", 4.9, 0.30);
        graph.addConnection("Lakefront Promenade", "Royal Palace", 5.4, 0.35);
        graph.addConnection("Artisan Bazaar", "Royal Palace", 4.1, 0.25);

        return graph;
    }

    public static List<String> getAvailableCategories() {
        List<String> categories = new ArrayList<>();
        categories.add("Any Category");
        categories.add("Historical Places");
        categories.add("Nature & Parks");
        categories.add("Cultural & Art");
        categories.add("Adventure");
        categories.add("Shopping & Food");
        return categories;
    }
}
