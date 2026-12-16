import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stores the final ordered list of selected destinations and summarizes
 * total cost, travel distance, total time, and per-leg details.
 */
public class Itinerary {

    public static class Leg {
        private final String fromName;
        private final Destination destination;
        private final double travelDistanceKm;
        private final double travelTimeHours;

        public Leg(String fromName, Destination destination, double travelDistanceKm, double travelTimeHours) {
            this.fromName = fromName;
            this.destination = destination;
            this.travelDistanceKm = travelDistanceKm;
            this.travelTimeHours = travelTimeHours;
        }

        public String getFromName() {
            return fromName;
        }

        public Destination getDestination() {
            return destination;
        }

        public double getTravelDistanceKm() {
            return travelDistanceKm;
        }

        public double getTravelTimeHours() {
            return travelTimeHours;
        }
    }

    private final List<Destination> orderedDestinations = new ArrayList<>();
    private final List<Leg> legs = new ArrayList<>();
    private double totalCost;
    private double totalDistance;
    private double totalTime;
    private double averageRating;
    private String algorithmName = "";
    private long executionTimeMicros;

    public void addDestination(Destination destination) {
        if (destination != null) {
            orderedDestinations.add(destination);
        }
    }

    public void removeLastDestination() {
        if (!orderedDestinations.isEmpty()) {
            orderedDestinations.remove(orderedDestinations.size() - 1);
        }
    }

    public List<Destination> getOrderedDestinations() {
        return Collections.unmodifiableList(orderedDestinations);
    }

    public List<Leg> getLegs() {
        return Collections.unmodifiableList(legs);
    }

    public double getTotalCost() {
        return totalCost;
    }

    public double getTotalDistance() {
        return totalDistance;
    }

    public double getTotalTime() {
        return totalTime;
    }

    public double getAverageRating() {
        return averageRating;
    }

    public String getAlgorithmName() {
        return algorithmName;
    }

    public void setAlgorithmName(String algorithmName) {
        this.algorithmName = algorithmName;
    }

    public long getExecutionTimeMicros() {
        return executionTimeMicros;
    }

    public void setExecutionTimeMicros(long executionTimeMicros) {
        this.executionTimeMicros = executionTimeMicros;
    }

    /**
     * Recomputes total cost, distance, time, average rating, and step-by-step legs.
     */
    public void calculateSummary(TouristGraph graph, String startingPoint) {
        legs.clear();
        totalCost = 0.0;
        totalDistance = 0.0;
        totalTime = 0.0;
        double ratingSum = 0.0;

        String currentLocation = startingPoint;
        for (Destination dest : orderedDestinations) {
            double legDist = graph.getDistance(currentLocation, dest.getName());
            double legTravelTime = graph.getTravelTime(currentLocation, dest.getName());
            if (Double.isInfinite(legDist)) {
                legDist = 0.0;
            }
            if (Double.isInfinite(legTravelTime)) {
                legTravelTime = 0.0;
            }

            legs.add(new Leg(currentLocation, dest, legDist, legTravelTime));
            totalDistance += legDist;
            totalTime += legTravelTime + dest.getVisitDuration();
            totalCost += dest.getEntryFee();
            ratingSum += dest.getRating();

            currentLocation = dest.getName();
        }

        averageRating = orderedDestinations.isEmpty() ? 0.0 : ratingSum / orderedDestinations.size();
    }

    public Itinerary copy() {
        Itinerary clone = new Itinerary();
        for (Destination d : orderedDestinations) {
            clone.addDestination(d);
        }
        clone.algorithmName = this.algorithmName;
        clone.executionTimeMicros = this.executionTimeMicros;
        return clone;
    }
}
