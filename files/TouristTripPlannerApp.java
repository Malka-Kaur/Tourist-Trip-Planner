import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Main Java Swing GUI application for the Tourist Trip Planner (DSA & Core Java).
 */
public class TouristTripPlannerApp extends JFrame {

    private static final Color PRIMARY_DARK = new Color(15, 23, 42);
    private static final Color ACCENT_TEAL = new Color(13, 148, 136);
    private static final Color SURFACE_BG = new Color(241, 245, 249);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color BORDER_COLOR = new Color(203, 213, 225);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);

    private final TouristGraph graph;
    private final ItineraryPlanner planner;

    // Preferences sidebar controls
    private JComboBox<String> startCombo;
    private JSpinner budgetSpinner;
    private JSpinner hoursSpinner;
    private JComboBox<String> categoryCombo;
    private JSpinner maxStopsSpinner;
    private JComboBox<String> algorithmCombo;

    // Map & Itinerary views
    private GraphMapPanel graphMapPanel;
    private JLabel kpiStopsValue;
    private JLabel kpiCostValue;
    private JLabel kpiDistanceValue;
    private JLabel kpiTimeValue;
    private JLabel kpiRemainingValue;
    private DefaultTableModel itineraryTableModel;
    private JTextArea comparisonArea;

    // Explore & Sort views
    private JComboBox<String> sortCriteriaCombo;
    private JComboBox<String> filterCategoryCombo;
    private DefaultTableModel exploreTableModel;
    private JLabel sortAlgorithmLabel;

    // Network Management views
    private JTextField newDestNameField;
    private JComboBox<String> newDestCatCombo;
    private JSpinner newDestRatingSpinner;
    private JSpinner newDestFeeSpinner;
    private JSpinner newDestDurationSpinner;
    private JComboBox<String> edgeFromCombo;
    private JComboBox<String> edgeToCombo;
    private JSpinner edgeDistSpinner;
    private JSpinner edgeTimeSpinner;

    public TouristTripPlannerApp() {
        this.graph = ItineraryPlanner.createSampleGraph();
        this.planner = new ItineraryPlanner(graph);

        setTitle("Tourist Trip Planner — DSA & Core Java");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1240, 780);
        setMinimumSize(new Dimension(1060, 680));
        setLocationRelativeTo(null);

        initUI();
        refreshLocationCombos();
        refreshExploreTable();
        generateItinerary();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(SURFACE_BG);

        root.add(createHeaderPanel(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(14, 14));
        body.setBackground(SURFACE_BG);
        body.setBorder(new EmptyBorder(14, 14, 14, 14));

        body.add(createSidebarPanel(), BorderLayout.WEST);
        body.add(createMainTabs(), BorderLayout.CENTER);

        root.add(body, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY_DARK);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));

        JLabel title = new JLabel("Tourist Trip Planner");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("DSA in Core Java  •  Weighted Graph (Dijkstra)  •  Greedy Algorithm  •  Backtracking  •  Merge & Quick Sort");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(148, 163, 184));

        JPanel left = new JPanel(new GridLayout(2, 1, 0, 2));
        left.setOpaque(false);
        left.add(title);
        left.add(subtitle);

        JLabel badge = new JLabel("Java Swing Frontend");
        badge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        badge.setForeground(new Color(94, 234, 212));
        badge.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(20, 184, 166), 1, true),
                new EmptyBorder(5, 12, 5, 12)));

        header.add(left, BorderLayout.WEST);
        header.add(badge, BorderLayout.EAST);
        return header;
    }

    private JPanel createSidebarPanel() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(CARD_BG);
        sidebar.setPreferredSize(new Dimension(300, 0));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(16, 16, 16, 16)));

        JLabel heading = new JLabel("Trip Preferences");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 16));
        heading.setForeground(PRIMARY_DARK);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(heading);

        JLabel sub = new JLabel("Configure constraints for itinerary planning");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sub.setForeground(TEXT_MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(sub);
        sidebar.add(Box.createVerticalStrut(14));

        startCombo = new JComboBox<>();
        sidebar.add(labeledField("Starting Location", startCombo));

        budgetSpinner = new JSpinner(new SpinnerNumberModel(2000.0, 0.0, 100000.0, 100.0));
        sidebar.add(labeledField("Total Budget (Rs.)", budgetSpinner));

        hoursSpinner = new JSpinner(new SpinnerNumberModel(8.0, 1.0, 72.0, 0.5));
        sidebar.add(labeledField("Available Duration (Hours)", hoursSpinner));

        categoryCombo = new JComboBox<>(ItineraryPlanner.getAvailableCategories().toArray(new String[0]));
        categoryCombo.setSelectedItem("Historical Places");
        sidebar.add(labeledField("Preferred Category", categoryCombo));

        maxStopsSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 15, 1));
        sidebar.add(labeledField("Maximum Destinations", maxStopsSpinner));

        algorithmCombo = new JComboBox<>(new String[]{
                "Compare Both (Greedy vs Backtracking)",
                "Backtracking (Optimal)",
                "Greedy Algorithm"
        });
        sidebar.add(labeledField("Planning Algorithm", algorithmCombo));

        sidebar.add(Box.createVerticalStrut(10));

        JButton generateBtn = new JButton("Generate Itinerary");
        generateBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        generateBtn.setBackground(ACCENT_TEAL);
        generateBtn.setForeground(Color.WHITE);
        generateBtn.setFocusPainted(false);
        generateBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        generateBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        generateBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        generateBtn.addActionListener(e -> generateItinerary());
        sidebar.add(generateBtn);

        sidebar.add(Box.createVerticalStrut(8));

        JButton resetBtn = new JButton("Reset Defaults");
        resetBtn.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        resetBtn.setBackground(new Color(241, 245, 249));
        resetBtn.setForeground(PRIMARY_DARK);
        resetBtn.setFocusPainted(false);
        resetBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        resetBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        resetBtn.addActionListener(e -> resetDefaults());
        sidebar.add(resetBtn);

        sidebar.add(Box.createVerticalGlue());

        JLabel note = new JLabel("<html><body style='width:240px;color:#64748b;font-size:11px;'>"
                + "<b>DSA Note:</b> Greedy picks the best immediate stop; Backtracking explores constrained combinations to maximize total trip value."
                + "</body></html>");
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(note);

        return sidebar;
    }

    private JPanel labeledField(String labelText, JComponent field) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Segoe UI", Font.BOLD, 12));
        label.setForeground(new Color(51, 65, 85));

        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setPreferredSize(new Dimension(240, 30));

        panel.add(label, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        panel.setBorder(new EmptyBorder(0, 0, 10, 0));
        return panel;
    }

    private JTabbedPane createMainTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));

        graphMapPanel = new GraphMapPanel(graph);
        JPanel mapWrapper = new JPanel(new BorderLayout());
        mapWrapper.setBorder(new LineBorder(BORDER_COLOR, 1));
        mapWrapper.add(graphMapPanel, BorderLayout.CENTER);

        tabs.addTab("Route Map (Graph)", mapWrapper);
        tabs.addTab("Itinerary & Comparison", createItineraryTab());
        tabs.addTab("Explore & Sort (DSA)", createExploreTab());
        tabs.addTab("Manage Network", createManageNetworkTab());

        return tabs;
    }

    private JPanel createItineraryTab() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(SURFACE_BG);
        panel.setBorder(new EmptyBorder(10, 4, 4, 4));

        // KPI Row
        JPanel kpiRow = new JPanel(new GridLayout(1, 5, 10, 0));
        kpiRow.setOpaque(false);
        kpiStopsValue = new JLabel("0");
        kpiCostValue = new JLabel("Rs. 0");
        kpiDistanceValue = new JLabel("0.0 km");
        kpiTimeValue = new JLabel("0.0 hrs");
        kpiRemainingValue = new JLabel("Rs. 0");

        kpiRow.add(createKpiCard("Destinations", kpiStopsValue, new Color(13, 148, 136)));
        kpiRow.add(createKpiCard("Total Entry Cost", kpiCostValue, new Color(37, 99, 235)));
        kpiRow.add(createKpiCard("Total Distance", kpiDistanceValue, new Color(124, 58, 237)));
        kpiRow.add(createKpiCard("Total Time", kpiTimeValue, new Color(217, 119, 6)));
        kpiRow.add(createKpiCard("Remaining Budget", kpiRemainingValue, new Color(22, 163, 74)));

        panel.add(kpiRow, BorderLayout.NORTH);

        // Itinerary Table
        String[] cols = {"Stop #", "Destination", "Category", "From", "Travel (km / hrs)", "Visit Time", "Entry Fee", "Rating"};
        itineraryTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(itineraryTableModel);
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createTitledBorder("Recommended Travel Itinerary"));

        // Comparison Area
        comparisonArea = new JTextArea(7, 40);
        comparisonArea.setEditable(false);
        comparisonArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        comparisonArea.setBackground(new Color(248, 250, 252));
        comparisonArea.setBorder(new EmptyBorder(8, 10, 8, 10));
        JScrollPane compScroll = new JScrollPane(comparisonArea);
        compScroll.setBorder(BorderFactory.createTitledBorder("Algorithm Comparison (Greedy vs Backtracking)"));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScroll, compScroll);
        split.setResizeWeight(0.60);
        split.setBorder(null);

        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(10, 12, 10, 12)));

        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        t.setForeground(TEXT_MUTED);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        valueLabel.setForeground(accent);

        card.add(t, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel createExploreTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(SURFACE_BG);
        panel.setBorder(new EmptyBorder(10, 4, 4, 4));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        toolbar.setBackground(CARD_BG);
        toolbar.setBorder(new LineBorder(BORDER_COLOR, 1, true));

        filterCategoryCombo = new JComboBox<>(ItineraryPlanner.getAvailableCategories().toArray(new String[0]));
        sortCriteriaCombo = new JComboBox<>(new String[]{
                "Rating (High to Low) — Merge Sort",
                "Entry Fee (Low to High) — Quick Sort",
                "Visit Duration (Short to Long) — Merge Sort",
                "Priority Score (Category + Rating) — Quick Sort"
        });

        JButton applySortBtn = new JButton("Apply Sort");
        applySortBtn.setBackground(ACCENT_TEAL);
        applySortBtn.setForeground(Color.WHITE);
        applySortBtn.setFocusPainted(false);
        applySortBtn.addActionListener(e -> refreshExploreTable());

        filterCategoryCombo.addActionListener(e -> refreshExploreTable());
        sortCriteriaCombo.addActionListener(e -> refreshExploreTable());

        sortAlgorithmLabel = new JLabel("Algorithm: Merge Sort");
        sortAlgorithmLabel.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        sortAlgorithmLabel.setForeground(TEXT_MUTED);

        toolbar.add(new JLabel("Category:"));
        toolbar.add(filterCategoryCombo);
        toolbar.add(new JLabel("Sort By:"));
        toolbar.add(sortCriteriaCombo);
        toolbar.add(applySortBtn);
        toolbar.add(sortAlgorithmLabel);

        String[] cols = {"ID", "Destination Name", "Category", "Rating", "Entry Fee (Rs.)", "Visit Duration (hrs)", "Priority Score"};
        exploreTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(exploreTableModel);
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));

        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createManageNetworkTab() {
        JPanel panel = new JPanel(new GridLayout(1, 2, 14, 0));
        panel.setBackground(SURFACE_BG);
        panel.setBorder(new EmptyBorder(10, 4, 4, 4));

        // Left Card: Add Destination
        JPanel destCard = new JPanel();
        destCard.setLayout(new BoxLayout(destCard, BoxLayout.Y_AXIS));
        destCard.setBackground(CARD_BG);
        destCard.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(16, 16, 16, 16)));

        JLabel dTitle = new JLabel("Add New Tourist Destination (Vertex)");
        dTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        dTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        destCard.add(dTitle);
        destCard.add(Box.createVerticalStrut(12));

        newDestNameField = new JTextField();
        destCard.add(labeledField("Destination Name", newDestNameField));

        List<String> cats = new ArrayList<>(ItineraryPlanner.getAvailableCategories());
        cats.remove("Any Category");
        newDestCatCombo = new JComboBox<>(cats.toArray(new String[0]));
        destCard.add(labeledField("Category", newDestCatCombo));

        newDestRatingSpinner = new JSpinner(new SpinnerNumberModel(4.5, 1.0, 5.0, 0.1));
        destCard.add(labeledField("Visitor Rating (1.0 - 5.0)", newDestRatingSpinner));

        newDestFeeSpinner = new JSpinner(new SpinnerNumberModel(150.0, 0.0, 10000.0, 50.0));
        destCard.add(labeledField("Entry Fee (Rs.)", newDestFeeSpinner));

        newDestDurationSpinner = new JSpinner(new SpinnerNumberModel(1.5, 0.5, 12.0, 0.5));
        destCard.add(labeledField("Visit Duration (Hours)", newDestDurationSpinner));

        JButton addDestBtn = new JButton("Add Destination to Graph");
        addDestBtn.setBackground(ACCENT_TEAL);
        addDestBtn.setForeground(Color.WHITE);
        addDestBtn.setFocusPainted(false);
        addDestBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        addDestBtn.addActionListener(e -> handleAddDestination());
        destCard.add(addDestBtn);
        destCard.add(Box.createVerticalGlue());

        // Right Card: Add Connection
        JPanel edgeCard = new JPanel();
        edgeCard.setLayout(new BoxLayout(edgeCard, BoxLayout.Y_AXIS));
        edgeCard.setBackground(CARD_BG);
        edgeCard.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(16, 16, 16, 16)));

        JLabel eTitle = new JLabel("Add Travel Connection (Weighted Edge)");
        eTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        eTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        edgeCard.add(eTitle);
        edgeCard.add(Box.createVerticalStrut(12));

        edgeFromCombo = new JComboBox<>();
        edgeCard.add(labeledField("Source Destination", edgeFromCombo));

        edgeToCombo = new JComboBox<>();
        edgeCard.add(labeledField("Target Destination", edgeToCombo));

        edgeDistSpinner = new JSpinner(new SpinnerNumberModel(4.5, 0.5, 500.0, 0.5));
        edgeCard.add(labeledField("Distance (km)", edgeDistSpinner));

        edgeTimeSpinner = new JSpinner(new SpinnerNumberModel(0.3, 0.1, 24.0, 0.1));
        edgeCard.add(labeledField("Travel Time (Hours)", edgeTimeSpinner));

        JButton addEdgeBtn = new JButton("Add Bidirectional Connection");
        addEdgeBtn.setBackground(PRIMARY_DARK);
        addEdgeBtn.setForeground(Color.WHITE);
        addEdgeBtn.setFocusPainted(false);
        addEdgeBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        addEdgeBtn.addActionListener(e -> handleAddConnection());
        edgeCard.add(addEdgeBtn);
        edgeCard.add(Box.createVerticalGlue());

        panel.add(destCard);
        panel.add(edgeCard);
        return panel;
    }

    private void generateItinerary() {
        String start = (String) startCombo.getSelectedItem();
        double budget = ((Number) budgetSpinner.getValue()).doubleValue();
        double hours = ((Number) hoursSpinner.getValue()).doubleValue();
        String category = (String) categoryCombo.getSelectedItem();
        int maxStops = ((Number) maxStopsSpinner.getValue()).intValue();

        Preferences prefs = new Preferences(start, budget, hours, category, maxStops);
        String error = prefs.validateInputs(graph);
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, "Invalid Preferences", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String mode = (String) algorithmCombo.getSelectedItem();
        Itinerary greedy = planner.planGreedy(prefs);
        Itinerary backtrack = planner.exploreBacktracking(prefs);

        Itinerary primary;
        if ("Greedy Algorithm".equals(mode)) {
            primary = greedy;
        } else {
            primary = backtrack;
        }

        // Update Map & KPIs
        graphMapPanel.setRoute(primary, start);
        updateKpis(primary, budget);
        updateItineraryTable(primary);
        updateComparisonText(greedy, backtrack, mode);
        refreshExploreTable();
    }

    private void updateKpis(Itinerary itinerary, double budget) {
        kpiStopsValue.setText(String.valueOf(itinerary.getOrderedDestinations().size()));
        kpiCostValue.setText(String.format("Rs. %.0f", itinerary.getTotalCost()));
        kpiDistanceValue.setText(String.format("%.1f km", itinerary.getTotalDistance()));
        kpiTimeValue.setText(String.format("%.2f hrs", itinerary.getTotalTime()));
        kpiRemainingValue.setText(String.format("Rs. %.0f", Math.max(0.0, budget - itinerary.getTotalCost())));
    }

    private void updateItineraryTable(Itinerary itinerary) {
        itineraryTableModel.setRowCount(0);
        List<Itinerary.Leg> legs = itinerary.getLegs();
        for (int i = 0; i < legs.size(); i++) {
            Itinerary.Leg leg = legs.get(i);
            Destination d = leg.getDestination();
            itineraryTableModel.addRow(new Object[]{
                    i + 1,
                    d.getName(),
                    d.getCategory(),
                    leg.getFromName(),
                    String.format("%.1f km / %.2f hrs", leg.getTravelDistanceKm(), leg.getTravelTimeHours()),
                    String.format("%.1f hrs", d.getVisitDuration()),
                    String.format("Rs. %.0f", d.getEntryFee()),
                    String.format("%.1f / 5.0", d.getRating())
            });
        }
    }

    private void updateComparisonText(Itinerary greedy, Itinerary backtrack, String mode) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Active Display Mode: %s\n\n", mode));
        sb.append(formatAlgoSummary("Greedy Algorithm     ", greedy)).append("\n");
        sb.append(formatAlgoSummary("Backtracking (Optimal)", backtrack)).append("\n");
        comparisonArea.setText(sb.toString());
    }

    private String formatAlgoSummary(String label, Itinerary it) {
        StringBuilder stops = new StringBuilder();
        List<Destination> list = it.getOrderedDestinations();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                stops.append(" -> ");
            }
            stops.append(list.get(i).getName());
        }
        if (list.isEmpty()) {
            stops.append("(No destinations fit constraints)");
        }
        return String.format("%s | Stops: %d | Cost: Rs. %.0f | Dist: %.1f km | Time: %.2f hrs | Avg Rating: %.2f | Exec: %d us\n   Route: %s",
                label, list.size(), it.getTotalCost(), it.getTotalDistance(),
                it.getTotalTime(), it.getAverageRating(), it.getExecutionTimeMicros(), stops);
    }

    private void refreshExploreTable() {
        String filterCat = (String) filterCategoryCombo.getSelectedItem();
        String preferredCat = (String) categoryCombo.getSelectedItem();
        List<Destination> filtered = new ArrayList<>();
        for (Destination d : graph.getAllDestinations()) {
            if (filterCat == null || "Any Category".equals(filterCat) || d.getCategory().equalsIgnoreCase(filterCat)) {
                filtered.add(d);
            }
        }

        int sortIdx = sortCriteriaCombo.getSelectedIndex();
        List<Destination> sorted;
        switch (sortIdx) {
            case 1:
                sorted = SortingUtility.sortByCost(filtered);
                sortAlgorithmLabel.setText("Algorithm: Quick Sort (Cost)");
                break;
            case 2:
                sorted = SortingUtility.sortByDuration(filtered);
                sortAlgorithmLabel.setText("Algorithm: Merge Sort (Duration)");
                break;
            case 3:
                sorted = SortingUtility.sortByPriority(filtered, preferredCat);
                sortAlgorithmLabel.setText("Algorithm: Quick Sort (Priority)");
                break;
            default:
                sorted = SortingUtility.sortByRating(filtered);
                sortAlgorithmLabel.setText("Algorithm: Merge Sort (Rating)");
                break;
        }

        exploreTableModel.setRowCount(0);
        for (Destination d : sorted) {
            double priority = SortingUtility.computePriorityScore(d, preferredCat);
            exploreTableModel.addRow(new Object[]{
                    d.getId(),
                    d.getName(),
                    d.getCategory(),
                    String.format("%.1f / 5.0", d.getRating()),
                    String.format("Rs. %.0f", d.getEntryFee()),
                    String.format("%.1f hrs", d.getVisitDuration()),
                    String.format("%.2f", priority)
            });
        }
    }

    private void handleAddDestination() {
        String name = newDestNameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a destination name.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (graph.hasDestination(name)) {
            JOptionPane.showMessageDialog(this, "Destination '" + name + "' already exists.", "Duplicate", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String id = String.format("D%02d", graph.getAllDestinations().size() + 1);
        String cat = (String) newDestCatCombo.getSelectedItem();
        double rating = ((Number) newDestRatingSpinner.getValue()).doubleValue();
        double fee = ((Number) newDestFeeSpinner.getValue()).doubleValue();
        double duration = ((Number) newDestDurationSpinner.getValue()).doubleValue();

        // Place new node along a balanced ring on the map
        int count = graph.getAllDestinations().size();
        double angle = (count * 2.39996); // golden angle spread
        double mx = Math.max(0.10, Math.min(0.90, 0.50 + 0.34 * Math.cos(angle)));
        double my = Math.max(0.12, Math.min(0.88, 0.50 + 0.34 * Math.sin(angle)));

        graph.addDestination(new Destination(id, name, cat, rating, fee, duration, mx, my));
        newDestNameField.setText("");
        refreshLocationCombos();
        refreshExploreTable();
        graphMapPanel.repaint();
        JOptionPane.showMessageDialog(this, "Added destination '" + name + "'. Now connect it to an existing node!", "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    private void handleAddConnection() {
        String from = (String) edgeFromCombo.getSelectedItem();
        String to = (String) edgeToCombo.getSelectedItem();
        double dist = ((Number) edgeDistSpinner.getValue()).doubleValue();
        double time = ((Number) edgeTimeSpinner.getValue()).doubleValue();

        if (from == null || to == null || from.equalsIgnoreCase(to)) {
            JOptionPane.showMessageDialog(this, "Please choose two different destinations.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        boolean ok = graph.addConnection(from, to, dist, time);
        if (ok) {
            graphMapPanel.repaint();
            JOptionPane.showMessageDialog(this,
                    String.format("Connected %s <-> %s (%.1f km, %.2f hrs)", from, to, dist, time),
                    "Connection Added", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void refreshLocationCombos() {
        String currentStart = (String) startCombo.getSelectedItem();
        startCombo.removeAllItems();
        edgeFromCombo.removeAllItems();
        edgeToCombo.removeAllItems();

        for (Destination d : graph.getAllDestinations()) {
            startCombo.addItem(d.getName());
            edgeFromCombo.addItem(d.getName());
            edgeToCombo.addItem(d.getName());
        }

        if (currentStart != null && graph.hasDestination(currentStart)) {
            startCombo.setSelectedItem(currentStart);
        } else if (graph.hasDestination("City Center")) {
            startCombo.setSelectedItem("City Center");
        }
    }

    private void resetDefaults() {
        if (graph.hasDestination("City Center")) {
            startCombo.setSelectedItem("City Center");
        }
        budgetSpinner.setValue(2000.0);
        hoursSpinner.setValue(8.0);
        categoryCombo.setSelectedItem("Historical Places");
        maxStopsSpinner.setValue(3);
        algorithmCombo.setSelectedIndex(0);
        generateItinerary();
    }

    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // Fall back to default Swing LookAndFeel
        }

        SwingUtilities.invokeLater(() -> {
            TouristTripPlannerApp app = new TouristTripPlannerApp();
            app.setVisible(true);
        });
    }
}
