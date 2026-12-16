/**
 * Holds user trip requirements and validates input constraints.
 */
public class Preferences {
    private final String startingPoint;
    private final double budget;
    private final double availableHours;
    private final String preferredCategory;
    private final int maxDestinations;

    public Preferences(String startingPoint, double budget, double availableHours,
                       String preferredCategory, int maxDestinations) {
        this.startingPoint = startingPoint;
        this.budget = budget;
        this.availableHours = availableHours;
        this.preferredCategory = preferredCategory;
        this.maxDestinations = maxDestinations;
    }

    public String getStartingPoint() {
        return startingPoint;
    }

    public double getBudget() {
        return budget;
    }

    public double getAvailableHours() {
        return availableHours;
    }

    public String getPreferredCategory() {
        return preferredCategory;
    }

    public int getMaxDestinations() {
        return maxDestinations;
    }

    /**
     * Validates trip preferences against the graph.
     *
     * @return null if valid, or a descriptive error message if invalid.
     */
    public String validateInputs(TouristGraph graph) {
        if (startingPoint == null || startingPoint.trim().isEmpty()) {
            return "Please select a starting location.";
        }
        if (graph == null || !graph.hasDestination(startingPoint)) {
            return "Starting location '" + startingPoint + "' does not exist in the tourist network.";
        }
        if (budget < 0) {
            return "Budget cannot be negative.";
        }
        if (availableHours <= 0) {
            return "Available trip duration must be greater than 0 hours.";
        }
        if (maxDestinations <= 0) {
            return "Maximum number of destinations must be at least 1.";
        }
        return null;
    }
}
