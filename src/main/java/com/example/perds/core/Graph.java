package com.example.perds.core;

import com.example.perds.model.Edge;

import java.util.*;

public class Graph {
    private final Map<String, Map<String, Edge>> adjacency = new HashMap<>();

    public void addNode(String id) {
        validateId(id);
        adjacency.computeIfAbsent(id, k -> new HashMap<>());
    }

    public void removeNode(String id) {
        validateId(id);
        if (!adjacency.containsKey(id)) return;
        for (var neighbors : adjacency.values()) neighbors.remove(id);
        adjacency.remove(id);
    }

    /** Undirected */
    public void addOrUpdateEdge(String from, String to, double distanceKm, int travelTimeMin) {
        validateId(from);
        validateId(to);
        if (from.equals(to)) throw new IllegalArgumentException("from cannot equal to");
        addNode(from);
        addNode(to);
        Edge edge = new Edge(distanceKm, travelTimeMin);
        adjacency.get(from).put(to, edge);
        adjacency.get(to).put(from, edge);
    }

    public void removeEdge(String from, String to) {
        validateId(from);
        validateId(to);
        var m1 = adjacency.get(from);
        var m2 = adjacency.get(to);
        if (m1 != null) m1.remove(to);
        if (m2 != null) m2.remove(from);
    }

    public Map<String, Integer> dijkstraTimesByMin(String start) {
        validateId(start);
        if (!adjacency.containsKey(start)) throw new IllegalArgumentException("Unknown start node: " + start);

        Map<String, Integer> dist = new HashMap<>();
        for (String n : adjacency.keySet()) dist.put(n, Integer.MAX_VALUE);
        dist.put(start, 0);

        record State(String node, int t) {}
        PriorityQueue<State> pq = new PriorityQueue<>(Comparator.comparingInt(State::t));
        pq.add(new State(start, 0));

        while (!pq.isEmpty()) {
            State cur = pq.poll();
            if (cur.t() != dist.get(cur.node())) continue;

            for (var e : adjacency.get(cur.node()).entrySet()) {
                String next = e.getKey();
                int w = e.getValue().travelTimeMin();
                int nt = cur.t() + w;
                if (nt < dist.get(next)) {
                    dist.put(next, nt);
                    pq.add(new State(next, nt));
                }
            }
        }
        return dist;
    }

    private static void validateId(String id) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("id required");
    }
}
