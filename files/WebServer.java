import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure-Java HTTP server (using built-in jdk.httpserver) that exposes the
 * Tourist Trip Planner DSA backend to a browser-based interactive frontend.
 */
public class WebServer {

    private final TouristGraph graph;
    private final ItineraryPlanner planner;

    public WebServer() {
        this.graph = ItineraryPlanner.createSampleGraph();
        this.planner = new ItineraryPlanner(graph);
    }

    public static void main(String[] args) throws IOException {
        int port = 8080;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {
            }
        }
        new WebServer().start(port);
    }

    public void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);

        server.createContext("/", exchange -> {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "text/plain", "Method Not Allowed");
                return;
            }
            sendResponse(exchange, 200, "text/html; charset=utf-8", buildHtmlPage());
        });

        server.createContext("/api/graph", exchange -> {
            sendResponse(exchange, 200, "application/json; charset=utf-8", graphToJson());
        });

        server.createContext("/api/plan", exchange -> {
            Map<String, String> params = parseParams(exchange);
            String start = params.getOrDefault("start", "City Center");
            double budget = parseDouble(params.get("budget"), 2000.0);
            double hours = parseDouble(params.get("hours"), 8.0);
            String category = params.getOrDefault("category", "Historical Places");
            int maxStops = (int) parseDouble(params.get("maxStops"), 3);

            Preferences prefs = new Preferences(start, budget, hours, category, maxStops);
            String error = prefs.validateInputs(graph);
            if (error != null) {
                sendResponse(exchange, 400, "application/json; charset=utf-8",
                        "{\"error\":\"" + escapeJson(error) + "\"}");
                return;
            }

            Itinerary greedy = planner.planGreedy(prefs);
            Itinerary backtrack = planner.exploreBacktracking(prefs);

            String json = "{"
                    + "\"start\":\"" + escapeJson(start) + "\","
                    + "\"budget\":" + budget + ","
                    + "\"greedy\":" + itineraryToJson(greedy) + ","
                    + "\"backtrack\":" + itineraryToJson(backtrack)
                    + "}";
            sendResponse(exchange, 200, "application/json; charset=utf-8", json);
        });

        server.createContext("/api/sort", exchange -> {
            Map<String, String> params = parseParams(exchange);
            String criteria = params.getOrDefault("criteria", "rating");
            String filterCat = params.getOrDefault("category", "Any Category");
            String preferredCat = params.getOrDefault("preferred", "Historical Places");

            List<Destination> filtered = new ArrayList<>();
            for (Destination d : graph.getAllDestinations()) {
                if ("Any Category".equalsIgnoreCase(filterCat) || d.getCategory().equalsIgnoreCase(filterCat)) {
                    filtered.add(d);
                }
            }

            List<Destination> sorted;
            String algo;
            switch (criteria) {
                case "cost":
                    sorted = SortingUtility.sortByCost(filtered);
                    algo = "Quick Sort (Entry Fee)";
                    break;
                case "duration":
                    sorted = SortingUtility.sortByDuration(filtered);
                    algo = "Merge Sort (Visit Duration)";
                    break;
                case "priority":
                    sorted = SortingUtility.sortByPriority(filtered, preferredCat);
                    algo = "Quick Sort (Priority Score)";
                    break;
                default:
                    sorted = SortingUtility.sortByRating(filtered);
                    algo = "Merge Sort (Rating)";
                    break;
            }

            StringBuilder sb = new StringBuilder();
            sb.append("{\"algorithm\":\"").append(escapeJson(algo)).append("\",\"items\":[");
            for (int i = 0; i < sorted.size(); i++) {
                if (i > 0) sb.append(",");
                Destination d = sorted.get(i);
                double score = SortingUtility.computePriorityScore(d, preferredCat);
                sb.append(destinationToJson(d, score));
            }
            sb.append("]}");
            sendResponse(exchange, 200, "application/json; charset=utf-8", sb.toString());
        });

        server.createContext("/api/destination", exchange -> {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "application/json", "{\"error\":\"POST required\"}");
                return;
            }
            Map<String, String> params = parseParams(exchange);
            String name = params.getOrDefault("name", "").trim();
            if (name.isEmpty()) {
                sendResponse(exchange, 400, "application/json", "{\"error\":\"Destination name is required.\"}");
                return;
            }
            if (graph.hasDestination(name)) {
                sendResponse(exchange, 400, "application/json", "{\"error\":\"Destination already exists.\"}");
                return;
            }
            String id = String.format("D%02d", graph.getAllDestinations().size() + 1);
            String category = params.getOrDefault("category", "Historical Places");
            double rating = parseDouble(params.get("rating"), 4.5);
            double fee = parseDouble(params.get("fee"), 150.0);
            double duration = parseDouble(params.get("duration"), 1.5);

            int count = graph.getAllDestinations().size();
            double angle = count * 2.39996;
            double mx = Math.max(0.10, Math.min(0.90, 0.50 + 0.34 * Math.cos(angle)));
            double my = Math.max(0.12, Math.min(0.88, 0.50 + 0.34 * Math.sin(angle)));

            graph.addDestination(new Destination(id, name, category, rating, fee, duration, mx, my));
            sendResponse(exchange, 200, "application/json; charset=utf-8", "{\"ok\":true}");
        });

        server.createContext("/api/connection", exchange -> {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "application/json", "{\"error\":\"POST required\"}");
                return;
            }
            Map<String, String> params = parseParams(exchange);
            String from = params.getOrDefault("from", "");
            String to = params.getOrDefault("to", "");
            double dist = parseDouble(params.get("distance"), 4.5);
            double time = parseDouble(params.get("time"), 0.3);

            if (!graph.addConnection(from, to, dist, time)) {
                sendResponse(exchange, 400, "application/json", "{\"error\":\"Select two different valid destinations.\"}");
                return;
            }
            sendResponse(exchange, 200, "application/json; charset=utf-8", "{\"ok\":true}");
        });

        server.setExecutor(null);
        server.start();
        System.out.println("Tourist Trip Planner Web Server running at http://127.0.0.1:" + port);
    }

    private String graphToJson() {
        StringBuilder nodes = new StringBuilder("[");
        List<Destination> all = graph.getAllDestinations();
        for (int i = 0; i < all.size(); i++) {
            if (i > 0) nodes.append(",");
            nodes.append(destinationToJson(all.get(i), 0.0));
        }
        nodes.append("]");

        StringBuilder edges = new StringBuilder("[");
        Set<String> seen = new HashSet<>();
        boolean first = true;
        for (Destination src : all) {
            for (TouristGraph.Edge e : graph.getNeighbours(src.getName())) {
                String k1 = src.getName().toLowerCase();
                String k2 = e.getTarget().getName().toLowerCase();
                String key = k1.compareTo(k2) <= 0 ? k1 + "::" + k2 : k2 + "::" + k1;
                if (seen.add(key)) {
                    if (!first) edges.append(",");
                    first = false;
                    edges.append("{")
                            .append("\"from\":\"").append(escapeJson(src.getName())).append("\",")
                            .append("\"to\":\"").append(escapeJson(e.getTarget().getName())).append("\",")
                            .append("\"distance\":").append(e.getDistanceKm()).append(",")
                            .append("\"time\":").append(e.getTravelTimeHours())
                            .append("}");
                }
            }
        }
        edges.append("]");

        return "{\"nodes\":" + nodes + ",\"edges\":" + edges + "}";
    }

    private String destinationToJson(Destination d, double priorityScore) {
        return "{"
                + "\"id\":\"" + escapeJson(d.getId()) + "\","
                + "\"name\":\"" + escapeJson(d.getName()) + "\","
                + "\"category\":\"" + escapeJson(d.getCategory()) + "\","
                + "\"rating\":" + d.getRating() + ","
                + "\"entryFee\":" + d.getEntryFee() + ","
                + "\"visitDuration\":" + d.getVisitDuration() + ","
                + "\"mapX\":" + d.getMapX() + ","
                + "\"mapY\":" + d.getMapY() + ","
                + "\"priority\":" + String.format(java.util.Locale.US, "%.2f", priorityScore)
                + "}";
    }

    private String itineraryToJson(Itinerary it) {
        StringBuilder legs = new StringBuilder("[");
        List<Itinerary.Leg> legList = it.getLegs();
        for (int i = 0; i < legList.size(); i++) {
            if (i > 0) legs.append(",");
            Itinerary.Leg leg = legList.get(i);
            Destination d = leg.getDestination();
            legs.append("{")
                    .append("\"stop\":").append(i + 1).append(",")
                    .append("\"from\":\"").append(escapeJson(leg.getFromName())).append("\",")
                    .append("\"name\":\"").append(escapeJson(d.getName())).append("\",")
                    .append("\"category\":\"").append(escapeJson(d.getCategory())).append("\",")
                    .append("\"distanceKm\":").append(leg.getTravelDistanceKm()).append(",")
                    .append("\"travelHours\":").append(leg.getTravelTimeHours()).append(",")
                    .append("\"visitHours\":").append(d.getVisitDuration()).append(",")
                    .append("\"entryFee\":").append(d.getEntryFee()).append(",")
                    .append("\"rating\":").append(d.getRating())
                    .append("}");
        }
        legs.append("]");

        return "{"
                + "\"algorithm\":\"" + escapeJson(it.getAlgorithmName()) + "\","
                + "\"totalCost\":" + it.getTotalCost() + ","
                + "\"totalDistance\":" + it.getTotalDistance() + ","
                + "\"totalTime\":" + it.getTotalTime() + ","
                + "\"averageRating\":" + it.getAverageRating() + ","
                + "\"execMicros\":" + it.getExecutionTimeMicros() + ","
                + "\"legs\":" + legs
                + "}";
    }

    private Map<String, String> parseParams(HttpExchange exchange) throws IOException {
        Map<String, String> map = new HashMap<>();
        String query = exchange.getRequestURI().getRawQuery();
        parseQueryString(query, map);

        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            try (InputStream is = exchange.getRequestBody()) {
                String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                parseQueryString(body, map);
            }
        }
        return map;
    }

    private void parseQueryString(String qs, Map<String, String> map) {
        if (qs == null || qs.isEmpty()) return;
        for (String pair : qs.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(key, val);
            }
        }
    }

    private double parseDouble(String s, double fallback) {
        if (s == null || s.isEmpty()) return fallback;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private void sendResponse(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String buildHtmlPage() {
        return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Tourist Trip Planner — DSA & Core Java</title>
<style>
  :root {
    --dark: #0f172a;
    --teal: #0d9488;
    --teal-light: #ccfbf1;
    --bg: #f1f5f9;
    --card: #ffffff;
    --border: #cbd5e1;
    --muted: #64748b;
  }
  * { box-sizing: border-box; font-family: 'Segoe UI', system-ui, sans-serif; }
  body { margin: 0; background: var(--bg); color: var(--dark); }
  header {
    background: var(--dark); color: #fff; padding: 14px 24px;
    display: flex; justify-content: space-between; align-items: center;
  }
  header h1 { margin: 0; font-size: 20px; }
  header p { margin: 2px 0 0; font-size: 12px; color: #94a3b8; }
  .badge {
    border: 1px solid #14b8a6; color: #5eead4; padding: 5px 12px;
    border-radius: 999px; font-size: 12px; font-weight: 600;
  }
  .layout {
    display: grid; grid-template-columns: 300px 1fr; gap: 16px; padding: 16px;
    max-width: 1400px; margin: 0 auto;
  }
  .card {
    background: var(--card); border: 1px solid var(--border);
    border-radius: 10px; padding: 16px;
  }
  .sidebar label { display: block; font-size: 12px; font-weight: 700; margin: 10px 0 4px; color: #334155; }
  .sidebar input, .sidebar select {
    width: 100%; padding: 8px 10px; border: 1px solid var(--border);
    border-radius: 6px; font-size: 13px;
  }
  .btn {
    width: 100%; padding: 10px; border: none; border-radius: 6px;
    font-weight: 700; cursor: pointer; margin-top: 12px; font-size: 13px;
  }
  .btn-primary { background: var(--teal); color: #fff; }
  .btn-primary:hover { background: #0f766e; }
  .btn-secondary { background: #e2e8f0; color: var(--dark); margin-top: 8px; }
  .tabs { display: flex; gap: 8px; margin-bottom: 12px; flex-wrap: wrap; }
  .tab-btn {
    padding: 8px 14px; border: 1px solid var(--border); background: #fff;
    border-radius: 8px; cursor: pointer; font-weight: 600; font-size: 13px;
  }
  .tab-btn.active { background: var(--dark); color: #fff; border-color: var(--dark); }
  .tab-panel { display: none; }
  .tab-panel.active { display: block; }
  .kpis { display: grid; grid-template-columns: repeat(5, 1fr); gap: 10px; margin-bottom: 14px; }
  .kpi { background: #fff; border: 1px solid var(--border); border-radius: 8px; padding: 12px; }
  .kpi small { color: var(--muted); font-size: 11px; display: block; }
  .kpi strong { font-size: 18px; color: var(--teal); }
  table { width: 100%; border-collapse: collapse; font-size: 13px; }
  th, td { padding: 9px 10px; border-bottom: 1px solid #e2e8f0; text-align: left; }
  th { background: #f8fafc; font-weight: 700; }
  svg { width: 100%; height: 500px; background: #f8fafc; border: 1px solid var(--border); border-radius: 8px; }
  .compare-box {
    background: #f8fafc; border: 1px solid var(--border); border-radius: 8px;
    padding: 12px; font-family: Consolas, monospace; font-size: 12px;
    white-space: pre-wrap; margin-top: 12px;
  }
  .grid-2 { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
  .inspector {
    margin-top: 8px; padding: 8px 12px; background: var(--dark); color: #e2e8f0;
    border-radius: 6px; font-size: 12px;
  }
  @media (max-width: 960px) {
    .layout { grid-template-columns: 1fr; }
    .kpis { grid-template-columns: repeat(2, 1fr); }
    .grid-2 { grid-template-columns: 1fr; }
  }
</style>
</head>
<body>
<header>
  <div>
    <h1>Tourist Trip Planner</h1>
    <p>Core Java DSA Backend &bull; Weighted Graph (Dijkstra) &bull; Greedy &bull; Backtracking &bull; Merge &amp; Quick Sort</p>
  </div>
  <span class="badge">Java HttpServer Web UI</span>
</header>

<div class="layout">
  <aside class="card sidebar">
    <h3 style="margin:0 0 4px;">Trip Preferences</h3>
    <small style="color:var(--muted);">Configure constraints for itinerary planning</small>

    <label>Starting Location</label>
    <select id="startSelect"></select>

    <label>Total Budget (Rs.)</label>
    <input id="budgetInput" type="number" value="2000" min="0" step="100">

    <label>Available Duration (Hours)</label>
    <input id="hoursInput" type="number" value="8" min="1" step="0.5">

    <label>Preferred Category</label>
    <select id="categorySelect">
      <option>Any Category</option>
      <option selected>Historical Places</option>
      <option>Nature &amp; Parks</option>
      <option>Cultural &amp; Art</option>
      <option>Adventure</option>
      <option>Shopping &amp; Food</option>
    </select>

    <label>Maximum Destinations</label>
    <input id="maxStopsInput" type="number" value="3" min="1" max="15">

    <label>Display Algorithm</label>
    <select id="algoSelect">
      <option value="backtrack">Backtracking (Optimal)</option>
      <option value="greedy">Greedy Algorithm</option>
    </select>

    <button class="btn btn-primary" onclick="generatePlan()">Generate Itinerary</button>
    <button class="btn btn-secondary" onclick="resetDefaults()">Reset Defaults</button>
  </aside>

  <main>
    <div class="tabs">
      <button class="tab-btn active" onclick="showTab('mapTab', this)">Route Map (Graph)</button>
      <button class="tab-btn" onclick="showTab('itineraryTab', this)">Itinerary &amp; Comparison</button>
      <button class="tab-btn" onclick="showTab('sortTab', this)">Explore &amp; Sort (DSA)</button>
      <button class="tab-btn" onclick="showTab('networkTab', this)">Manage Network</button>
    </div>

    <section id="mapTab" class="tab-panel active card">
      <svg id="graphSvg" viewBox="0 0 880 500"></svg>
      <div id="nodeInspector" class="inspector">Click any destination node on the graph to inspect its details.</div>
    </section>

    <section id="itineraryTab" class="tab-panel card">
      <div class="kpis">
        <div class="kpi"><small>Destinations</small><strong id="kpiStops">0</strong></div>
        <div class="kpi"><small>Total Cost</small><strong id="kpiCost">Rs. 0</strong></div>
        <div class="kpi"><small>Total Distance</small><strong id="kpiDist">0.0 km</strong></div>
        <div class="kpi"><small>Total Time</small><strong id="kpiTime">0.0 hrs</strong></div>
        <div class="kpi"><small>Remaining Budget</small><strong id="kpiRem">Rs. 0</strong></div>
      </div>
      <table>
        <thead>
          <tr><th>Stop</th><th>Destination</th><th>Category</th><th>From</th><th>Travel</th><th>Visit</th><th>Fee</th><th>Rating</th></tr>
        </thead>
        <tbody id="itineraryBody"></tbody>
      </table>
      <div id="compareBox" class="compare-box"></div>
    </section>

    <section id="sortTab" class="tab-panel card">
      <div style="display:flex; gap:10px; align-items:center; margin-bottom:12px; flex-wrap:wrap;">
        <select id="sortFilterCat" onchange="loadSorted()">
          <option>Any Category</option>
          <option>Historical Places</option>
          <option>Nature &amp; Parks</option>
          <option>Cultural &amp; Art</option>
          <option>Adventure</option>
          <option>Shopping &amp; Food</option>
        </select>
        <select id="sortCriteria" onchange="loadSorted()">
          <option value="rating">Rating (High to Low) — Merge Sort</option>
          <option value="cost">Entry Fee (Low to High) — Quick Sort</option>
          <option value="duration">Visit Duration (Short to Long) — Merge Sort</option>
          <option value="priority">Priority Score — Quick Sort</option>
        </select>
        <span id="sortAlgoLabel" style="font-size:12px;color:var(--muted);"></span>
      </div>
      <table>
        <thead>
          <tr><th>ID</th><th>Name</th><th>Category</th><th>Rating</th><th>Entry Fee</th><th>Visit Time</th><th>Priority</th></tr>
        </thead>
        <tbody id="sortBody"></tbody>
      </table>
    </section>

    <section id="networkTab" class="tab-panel card">
      <div class="grid-2">
        <div class="sidebar">
          <h3 style="margin-top:0;">Add New Destination</h3>
          <label>Name</label><input id="newName" placeholder="e.g. Sunset Point">
          <label>Category</label>
          <select id="newCat">
            <option>Historical Places</option>
            <option>Nature &amp; Parks</option>
            <option>Cultural &amp; Art</option>
            <option>Adventure</option>
            <option>Shopping &amp; Food</option>
          </select>
          <label>Rating (1.0 - 5.0)</label><input id="newRating" type="number" value="4.6" step="0.1" min="1" max="5">
          <label>Entry Fee (Rs.)</label><input id="newFee" type="number" value="150" step="50" min="0">
          <label>Visit Duration (Hours)</label><input id="newDur" type="number" value="1.5" step="0.5" min="0.5">
          <button class="btn btn-primary" onclick="addDestination()">Add Destination</button>
        </div>
        <div class="sidebar">
          <h3 style="margin-top:0;">Add Travel Connection</h3>
          <label>From</label><select id="edgeFrom"></select>
          <label>To</label><select id="edgeTo"></select>
          <label>Distance (km)</label><input id="edgeDist" type="number" value="4.5" step="0.5" min="0.5">
          <label>Travel Time (Hours)</label><input id="edgeTime" type="number" value="0.3" step="0.1" min="0.1">
          <button class="btn btn-primary" onclick="addConnection()">Add Connection</button>
        </div>
      </div>
    </section>
  </main>
</div>

<script>
let graphData = { nodes: [], edges: [] };
let lastPlan = null;

function showTab(id, btn) {
  document.querySelectorAll('.tab-panel').forEach(p => p.classList.remove('active'));
  document.querySelectorAll('.tab-btn').forEach(b => b.classList.remove('active'));
  document.getElementById(id).classList.add('active');
  btn.classList.add('active');
}

function catColor(cat) {
  const map = {
    'Historical Places': '#b45309',
    'Nature & Parks': '#16a34a',
    'Cultural & Art': '#7c3aed',
    'Adventure': '#dc2626',
    'Shopping & Food': '#db2777',
    'Hub': '#1e293b'
  };
  return map[cat] || '#2563eb';
}

async function loadGraph() {
  const res = await fetch('/api/graph');
  graphData = await res.json();
  const selects = ['startSelect', 'edgeFrom', 'edgeTo'];
  selects.forEach(id => {
    const el = document.getElementById(id);
    const prev = el.value;
    el.innerHTML = '';
    graphData.nodes.forEach(n => {
      const opt = document.createElement('option');
      opt.value = n.name; opt.textContent = n.name;
      el.appendChild(opt);
    });
    if (prev && graphData.nodes.some(n => n.name === prev)) el.value = prev;
    else if (id === 'startSelect') el.value = 'City Center';
  });
  drawGraph();
}

async function generatePlan() {
  const body = new URLSearchParams({
    start: document.getElementById('startSelect').value,
    budget: document.getElementById('budgetInput').value,
    hours: document.getElementById('hoursInput').value,
    category: document.getElementById('categorySelect').value,
    maxStops: document.getElementById('maxStopsInput').value
  });
  const res = await fetch('/api/plan', { method: 'POST', body });
  const data = await res.json();
  if (data.error) { alert(data.error); return; }
  lastPlan = data;
  renderPlan();
  loadSorted();
}

function renderPlan() {
  if (!lastPlan) return;
  const mode = document.getElementById('algoSelect').value;
  const active = mode === 'greedy' ? lastPlan.greedy : lastPlan.backtrack;

  document.getElementById('kpiStops').textContent = active.legs.length;
  document.getElementById('kpiCost').textContent = 'Rs. ' + Math.round(active.totalCost);
  document.getElementById('kpiDist').textContent = active.totalDistance.toFixed(1) + ' km';
  document.getElementById('kpiTime').textContent = active.totalTime.toFixed(2) + ' hrs';
  document.getElementById('kpiRem').textContent = 'Rs. ' + Math.max(0, Math.round(lastPlan.budget - active.totalCost));

  const tbody = document.getElementById('itineraryBody');
  tbody.innerHTML = '';
  active.legs.forEach(l => {
    const tr = document.createElement('tr');
    tr.innerHTML = `<td>${l.stop}</td><td><b>${l.name}</b></td><td>${l.category}</td><td>${l.from}</td>
      <td>${l.distanceKm.toFixed(1)} km / ${l.travelHours.toFixed(2)} hrs</td>
      <td>${l.visitHours.toFixed(1)} hrs</td><td>Rs. ${Math.round(l.entryFee)}</td><td>${l.rating.toFixed(1)} / 5.0</td>`;
    tbody.appendChild(tr);
  });

  const fmt = (label, it) => {
    const route = it.legs.map(l => l.name).join(' -> ') || '(None)';
    return `${label} | Stops: ${it.legs.length} | Cost: Rs. ${Math.round(it.totalCost)} | Dist: ${it.totalDistance.toFixed(1)} km | Time: ${it.totalTime.toFixed(2)} hrs | Avg Rating: ${it.averageRating.toFixed(2)} | Exec: ${it.execMicros} us\n  Route: ${route}`;
  };
  document.getElementById('compareBox').textContent =
    fmt('Greedy Algorithm     ', lastPlan.greedy) + '\\n\\n' + fmt('Backtracking (Optimal)', lastPlan.backtrack);

  drawGraph();
}

function drawGraph() {
  const svg = document.getElementById('graphSvg');
  svg.innerHTML = '';
  const W = 880, H = 500, PAD = 60;
  const pos = {};
  graphData.nodes.forEach(n => {
    pos[n.name] = { x: PAD + n.mapX * (W - 2 * PAD), y: PAD + n.mapY * (H - 2 * PAD) };
  });

  const mode = document.getElementById('algoSelect').value;
  const active = lastPlan ? (mode === 'greedy' ? lastPlan.greedy : lastPlan.backtrack) : null;
  const stopMap = {};
  const routePairs = new Set();
  if (active) {
    let prev = lastPlan.start;
    active.legs.forEach(l => {
      stopMap[l.name] = l.stop;
      routePairs.add([prev, l.name].sort().join('::'));
      prev = l.name;
    });
  }

  graphData.edges.forEach(e => {
    const p1 = pos[e.from], p2 = pos[e.to];
    if (!p1 || !p2) return;
    const isRoute = routePairs.has([e.from, e.to].sort().join('::'));
    const line = document.createElementNS('http://www.w3.org/2000/svg', 'line');
    line.setAttribute('x1', p1.x); line.setAttribute('y1', p1.y);
    line.setAttribute('x2', p2.x); line.setAttribute('y2', p2.y);
    line.setAttribute('stroke', isRoute ? '#0d9488' : '#cbd5e1');
    line.setAttribute('stroke-width', isRoute ? '3.5' : '1.8');
    svg.appendChild(line);

    const txt = document.createElementNS('http://www.w3.org/2000/svg', 'text');
    txt.setAttribute('x', (p1.x + p2.x) / 2);
    txt.setAttribute('y', (p1.y + p2.y) / 2 - 4);
    txt.setAttribute('text-anchor', 'middle');
    txt.setAttribute('font-size', '10');
    txt.setAttribute('fill', isRoute ? '#0f766e' : '#64748b');
    txt.textContent = e.distance.toFixed(1) + ' km';
    svg.appendChild(txt);
  });

  graphData.nodes.forEach(n => {
    const p = pos[n.name];
    const order = stopMap[n.name];
    const isStart = lastPlan && lastPlan.start === n.name;
    const g = document.createElementNS('http://www.w3.org/2000/svg', 'g');
    g.style.cursor = 'pointer';
    g.onclick = () => {
      document.getElementById('nodeInspector').textContent =
        `Selected: [${n.id}] ${n.name} | Category: ${n.category} | Rating: ${n.rating}/5.0 | Entry Fee: Rs. ${n.entryFee} | Visit Time: ${n.visitDuration} hrs`;
    };

    const c = document.createElementNS('http://www.w3.org/2000/svg', 'circle');
    c.setAttribute('cx', p.x); c.setAttribute('cy', p.y); c.setAttribute('r', '18');
    c.setAttribute('fill', catColor(n.category));
    c.setAttribute('stroke', isStart ? '#f59e0b' : (order ? '#0d9488' : '#ffffff'));
    c.setAttribute('stroke-width', isStart || order ? '3.5' : '2');
    g.appendChild(c);

    const badge = document.createElementNS('http://www.w3.org/2000/svg', 'text');
    badge.setAttribute('x', p.x); badge.setAttribute('y', p.y + 4);
    badge.setAttribute('text-anchor', 'middle');
    badge.setAttribute('fill', '#ffffff');
    badge.setAttribute('font-size', '11');
    badge.setAttribute('font-weight', '700');
    badge.textContent = order ? order : (isStart ? 'S' : n.id);
    g.appendChild(badge);

    const lbl = document.createElementNS('http://www.w3.org/2000/svg', 'text');
    lbl.setAttribute('x', p.x); lbl.setAttribute('y', p.y + 32);
    lbl.setAttribute('text-anchor', 'middle');
    lbl.setAttribute('fill', '#0f172a');
    lbl.setAttribute('font-size', '11');
    lbl.setAttribute('font-weight', '700');
    lbl.textContent = n.name;
    g.appendChild(lbl);

    svg.appendChild(g);
  });
}

async function loadSorted() {
  const params = new URLSearchParams({
    criteria: document.getElementById('sortCriteria').value,
    category: document.getElementById('sortFilterCat').value,
    preferred: document.getElementById('categorySelect').value
  });
  const res = await fetch('/api/sort?' + params.toString());
  const data = await res.json();
  document.getElementById('sortAlgoLabel').textContent = 'Algorithm: ' + data.algorithm;
  const tbody = document.getElementById('sortBody');
  tbody.innerHTML = '';
  data.items.forEach(d => {
    const tr = document.createElement('tr');
    tr.innerHTML = `<td>${d.id}</td><td><b>${d.name}</b></td><td>${d.category}</td>
      <td>${d.rating.toFixed(1)} / 5.0</td><td>Rs. ${Math.round(d.entryFee)}</td>
      <td>${d.visitDuration.toFixed(1)} hrs</td><td>${d.priority}</td>`;
    tbody.appendChild(tr);
  });
}

async function addDestination() {
  const body = new URLSearchParams({
    name: document.getElementById('newName').value,
    category: document.getElementById('newCat').value,
    rating: document.getElementById('newRating').value,
    fee: document.getElementById('newFee').value,
    duration: document.getElementById('newDur').value
  });
  const res = await fetch('/api/destination', { method: 'POST', body });
  const data = await res.json();
  if (data.error) { alert(data.error); return; }
  document.getElementById('newName').value = '';
  await loadGraph();
  await loadSorted();
  alert('Destination added! Now connect it to an existing destination.');
}

async function addConnection() {
  const body = new URLSearchParams({
    from: document.getElementById('edgeFrom').value,
    to: document.getElementById('edgeTo').value,
    distance: document.getElementById('edgeDist').value,
    time: document.getElementById('edgeTime').value
  });
  const res = await fetch('/api/connection', { method: 'POST', body });
  const data = await res.json();
  if (data.error) { alert(data.error); return; }
  await loadGraph();
  alert('Connection added!');
}

function resetDefaults() {
  document.getElementById('startSelect').value = 'City Center';
  document.getElementById('budgetInput').value = 2000;
  document.getElementById('hoursInput').value = 8;
  document.getElementById('categorySelect').value = 'Historical Places';
  document.getElementById('maxStopsInput').value = 3;
  document.getElementById('algoSelect').value = 'backtrack';
  generatePlan();
}

document.getElementById('algoSelect').addEventListener('change', renderPlan);

(async function init() {
  await loadGraph();
  await generatePlan();
})();
</script>
</body>
</html>
""";
    }
}
