import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Interactive Graphics2D panel that renders the TouristGraph (vertices and weighted edges),
 * highlights the generated itinerary route with directional arrows, and supports clicking nodes.
 */
public class GraphMapPanel extends JPanel {

    private TouristGraph graph;
    private Itinerary activeItinerary;
    private String startingPoint = "City Center";
    private Destination selectedDestination;

    private static final int NODE_RADIUS = 18;
    private static final int PADDING = 68;

    private static final Color BG_COLOR = new Color(248, 250, 252);
    private static final Color GRID_COLOR = new Color(226, 232, 240);
    private static final Color EDGE_COLOR = new Color(148, 163, 184);
    private static final Color ROUTE_COLOR = new Color(13, 148, 136);
    private static final Color START_HALO = new Color(245, 158, 11);

    public GraphMapPanel(TouristGraph graph) {
        this.graph = graph;
        setBackground(BG_COLOR);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                handleMouseClick(e.getX(), e.getY());
            }
        });
    }

    public void setGraph(TouristGraph graph) {
        this.graph = graph;
        repaint();
    }

    public void setRoute(Itinerary itinerary, String startingPoint) {
        this.activeItinerary = itinerary;
        this.startingPoint = startingPoint;
        repaint();
    }

    private Point toScreenPoint(Destination dest) {
        int w = Math.max(getWidth() - 2 * PADDING, 200);
        int h = Math.max(getHeight() - 2 * PADDING - 34, 200);
        int x = PADDING + (int) Math.round(dest.getMapX() * w);
        int y = PADDING + (int) Math.round(dest.getMapY() * h);
        return new Point(x, y);
    }

    private void handleMouseClick(int mx, int my) {
        if (graph == null) {
            return;
        }
        Destination clicked = null;
        for (Destination d : graph.getAllDestinations()) {
            Point p = toScreenPoint(d);
            double dist = Math.hypot(mx - p.x, my - p.y);
            if (dist <= NODE_RADIUS + 6) {
                clicked = d;
                break;
            }
        }
        selectedDestination = clicked;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawBackgroundGrid(g2);

        if (graph == null || graph.getAllDestinations().isEmpty()) {
            g2.setColor(new Color(100, 116, 139));
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            g2.drawString("No destinations in the tourist network.", 40, 60);
            g2.dispose();
            return;
        }

        // Build lookup of route order and route edges
        Map<String, Integer> stopOrder = new HashMap<>();
        Set<String> routeEdgeKeys = new HashSet<>();
        if (activeItinerary != null) {
            List<Destination> stops = activeItinerary.getOrderedDestinations();
            String prev = startingPoint;
            for (int i = 0; i < stops.size(); i++) {
                Destination stop = stops.get(i);
                stopOrder.put(stop.getName().toLowerCase(), i + 1);
                if (prev != null) {
                    routeEdgeKeys.add(edgeKey(prev, stop.getName()));
                }
                prev = stop.getName();
            }
        }

        // Draw base edges (avoid drawing undirected edges twice)
        Set<String> drawnEdges = new HashSet<>();
        for (Destination src : graph.getAllDestinations()) {
            Point p1 = toScreenPoint(src);
            for (TouristGraph.Edge edge : graph.getNeighbours(src.getName())) {
                Destination dst = edge.getTarget();
                String key = edgeKey(src.getName(), dst.getName());
                if (drawnEdges.contains(key)) {
                    continue;
                }
                drawnEdges.add(key);

                Point p2 = toScreenPoint(dst);
                boolean isRouteEdge = routeEdgeKeys.contains(key);

                g2.setStroke(new BasicStroke(isRouteEdge ? 2.8f : 1.6f));
                g2.setColor(isRouteEdge ? new Color(13, 148, 136, 170) : EDGE_COLOR);
                g2.draw(new Line2D.Double(p1.x, p1.y, p2.x, p2.y));

                // Edge weight label
                int mx = (p1.x + p2.x) / 2;
                int my = (p1.y + p2.y) / 2;
                String label = String.format("%.1f km", edge.getDistanceKm());
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                FontMetrics fm = g2.getFontMetrics();
                int lw = fm.stringWidth(label) + 8;
                g2.setColor(new Color(255, 255, 255, 225));
                g2.fillRoundRect(mx - lw / 2, my - 9, lw, 16, 6, 6);
                g2.setColor(isRouteEdge ? ROUTE_COLOR.darker() : new Color(100, 116, 139));
                g2.drawString(label, mx - lw / 2 + 4, my + 3);
            }
        }

        // Draw directional route arrows (including multi-hop shortest path if needed)
        if (activeItinerary != null && !activeItinerary.getOrderedDestinations().isEmpty()) {
            String prevName = startingPoint;
            for (Destination stop : activeItinerary.getOrderedDestinations()) {
                TouristGraph.PathInfo pathInfo = graph.findShortestPath(prevName, stop.getName());
                if (pathInfo != null && pathInfo.getPath().size() >= 2) {
                    List<Destination> pathNodes = pathInfo.getPath();
                    for (int i = 0; i < pathNodes.size() - 1; i++) {
                        Point a = toScreenPoint(pathNodes.get(i));
                        Point b = toScreenPoint(pathNodes.get(i + 1));
                        drawRouteArrow(g2, a, b);
                    }
                }
                prevName = stop.getName();
            }
        }

        // Draw destination vertices
        for (Destination dest : graph.getAllDestinations()) {
            Point p = toScreenPoint(dest);
            boolean isStart = startingPoint != null && dest.getName().equalsIgnoreCase(startingPoint);
            Integer order = stopOrder.get(dest.getName().toLowerCase());
            boolean isSelected = selectedDestination != null
                    && selectedDestination.getName().equalsIgnoreCase(dest.getName());

            // Highlight halo for start, route stop, or selected node
            if (isSelected) {
                g2.setColor(new Color(59, 130, 246, 70));
                g2.fill(new Ellipse2D.Double(p.x - NODE_RADIUS - 8, p.y - NODE_RADIUS - 8,
                        (NODE_RADIUS + 8) * 2, (NODE_RADIUS + 8) * 2));
            } else if (isStart) {
                g2.setColor(new Color(245, 158, 11, 75));
                g2.fill(new Ellipse2D.Double(p.x - NODE_RADIUS - 6, p.y - NODE_RADIUS - 6,
                        (NODE_RADIUS + 6) * 2, (NODE_RADIUS + 6) * 2));
            } else if (order != null) {
                g2.setColor(new Color(13, 148, 136, 65));
                g2.fill(new Ellipse2D.Double(p.x - NODE_RADIUS - 6, p.y - NODE_RADIUS - 6,
                        (NODE_RADIUS + 6) * 2, (NODE_RADIUS + 6) * 2));
            }

            Color nodeColor = categoryColor(dest.getCategory());
            g2.setColor(nodeColor);
            g2.fill(new Ellipse2D.Double(p.x - NODE_RADIUS, p.y - NODE_RADIUS,
                    NODE_RADIUS * 2, NODE_RADIUS * 2));

            g2.setColor(isStart ? START_HALO : (order != null ? ROUTE_COLOR : Color.WHITE));
            g2.setStroke(new BasicStroke(isStart || order != null ? 3.0f : 2.0f));
            g2.draw(new Ellipse2D.Double(p.x - NODE_RADIUS, p.y - NODE_RADIUS,
                    NODE_RADIUS * 2, NODE_RADIUS * 2));

            // Inside node text: stop number, START, or ID
            String badge = order != null ? String.valueOf(order) : (isStart ? "S" : dest.getId());
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, order != null ? 13 : 10));
            FontMetrics fm = g2.getFontMetrics();
            int bw = fm.stringWidth(badge);
            g2.drawString(badge, p.x - bw / 2, p.y + 4);

            // Node name label below vertex
            g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
            fm = g2.getFontMetrics();
            int nw = fm.stringWidth(dest.getName());
            g2.setColor(new Color(255, 255, 255, 225));
            g2.fillRoundRect(p.x - nw / 2 - 5, p.y + NODE_RADIUS + 4, nw + 10, 18, 6, 6);
            g2.setColor(new Color(15, 23, 42));
            g2.drawString(dest.getName(), p.x - nw / 2, p.y + NODE_RADIUS + 17);
        }

        drawLegend(g2);
        drawInspectorBar(g2);

        g2.dispose();
    }

    private void drawBackgroundGrid(Graphics2D g2) {
        g2.setColor(GRID_COLOR);
        g2.setStroke(new BasicStroke(1f));
        int step = 40;
        for (int x = 0; x < getWidth(); x += step) {
            g2.drawLine(x, 0, x, getHeight());
        }
        for (int y = 0; y < getHeight(); y += step) {
            g2.drawLine(0, y, getWidth(), y);
        }
    }

    private void drawRouteArrow(Graphics2D g2, Point from, Point to) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double len = Math.hypot(dx, dy);
        if (len < 1) {
            return;
        }
        double ux = dx / len;
        double uy = dy / len;

        int x1 = (int) (from.x + ux * (NODE_RADIUS + 2));
        int y1 = (int) (from.y + uy * (NODE_RADIUS + 2));
        int x2 = (int) (to.x - ux * (NODE_RADIUS + 4));
        int y2 = (int) (to.y - uy * (NODE_RADIUS + 4));

        g2.setColor(ROUTE_COLOR);
        g2.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(x1, y1, x2, y2);

        double angle = Math.atan2(y2 - y1, x2 - x1);
        AffineTransform old = g2.getTransform();
        g2.translate(x2, y2);
        g2.rotate(angle);
        Polygon arrowHead = new Polygon();
        arrowHead.addPoint(0, 0);
        arrowHead.addPoint(-10, -5);
        arrowHead.addPoint(-10, 5);
        g2.fill(arrowHead);
        g2.setTransform(old);
    }

    private void drawLegend(Graphics2D g2) {
        int x = 14;
        int y = 12;
        g2.setColor(new Color(255, 255, 255, 235));
        g2.fillRoundRect(x, y, 520, 28, 10, 10);
        g2.setColor(new Color(203, 213, 225));
        g2.drawRoundRect(x, y, 520, 28, 10, 10);

        g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        int cx = x + 12;
        cx = drawLegendItem(g2, cx, y + 18, START_HALO, "Start (S)");
        cx = drawLegendItem(g2, cx, y + 18, ROUTE_COLOR, "Itinerary Stop (1..N)");
        cx = drawLegendItem(g2, cx, y + 18, categoryColor("Historical Places"), "Historical");
        cx = drawLegendItem(g2, cx, y + 18, categoryColor("Nature & Parks"), "Nature");
        cx = drawLegendItem(g2, cx, y + 18, categoryColor("Cultural & Art"), "Cultural");
        drawLegendItem(g2, cx, y + 18, categoryColor("Adventure"), "Adventure / Other");
    }

    private int drawLegendItem(Graphics2D g2, int x, int y, Color color, String text) {
        g2.setColor(color);
        g2.fillOval(x, y - 9, 10, 10);
        g2.setColor(new Color(30, 41, 59));
        g2.drawString(text, x + 14, y);
        return x + 14 + g2.getFontMetrics().stringWidth(text) + 14;
    }

    private void drawInspectorBar(Graphics2D g2) {
        int barH = 32;
        int y = getHeight() - barH;
        g2.setColor(new Color(15, 23, 42, 235));
        g2.fillRect(0, y, getWidth(), barH);

        g2.setColor(new Color(226, 232, 240));
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        String msg;
        if (selectedDestination != null) {
            msg = "Selected: " + selectedDestination.getDetails()
                    + "   |   Connected to " + graph.getNeighbours(selectedDestination.getName()).size() + " destinations";
        } else {
            msg = "Tip: Click any destination node on the graph to inspect its rating, entry fee, visit duration, and connections.";
        }
        g2.drawString(msg, 14, y + 20);
    }

    private String edgeKey(String a, String b) {
        String k1 = a.trim().toLowerCase();
        String k2 = b.trim().toLowerCase();
        return k1.compareTo(k2) <= 0 ? k1 + "::" + k2 : k2 + "::" + k1;
    }

    private Color categoryColor(String category) {
        if (category == null) {
            return new Color(71, 85, 105);
        }
        switch (category) {
            case "Historical Places":
                return new Color(180, 83, 9);
            case "Nature & Parks":
                return new Color(22, 163, 74);
            case "Cultural & Art":
                return new Color(124, 58, 237);
            case "Adventure":
                return new Color(220, 38, 38);
            case "Shopping & Food":
                return new Color(219, 39, 119);
            case "Hub":
                return new Color(30, 41, 59);
            default:
                return new Color(37, 99, 235);
        }
    }
}
