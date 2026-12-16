/**
 * Represents a tourist destination (vertex) in the trip planner graph.
 */
public class Destination {
    private final String id;
    private final String name;
    private final String category;
    private final double rating;
    private final double entryFee;
    private final double visitDuration; // in hours
    private final double mapX;          // normalized [0.0, 1.0] for GraphMapPanel
    private final double mapY;          // normalized [0.0, 1.0] for GraphMapPanel

    public Destination(String id, String name, String category, double rating,
                       double entryFee, double visitDuration, double mapX, double mapY) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.rating = rating;
        this.entryFee = entryFee;
        this.visitDuration = visitDuration;
        this.mapX = mapX;
        this.mapY = mapY;
    }

    public Destination(String id, String name, String category, double rating,
                       double entryFee, double visitDuration) {
        this(id, name, category, rating, entryFee, visitDuration, 0.5, 0.5);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public double getRating() {
        return rating;
    }

    public double getEntryFee() {
        return entryFee;
    }

    public double getVisitDuration() {
        return visitDuration;
    }

    public double getMapX() {
        return mapX;
    }

    public double getMapY() {
        return mapY;
    }

    public String getDetails() {
        return String.format("[%s] %s | Category: %s | Rating: %.1f/5.0 | Entry Fee: Rs. %.0f | Visit Time: %.1f hrs",
                id, name, category, rating, entryFee, visitDuration);
    }

    @Override
    public String toString() {
        return name;
    }
}
