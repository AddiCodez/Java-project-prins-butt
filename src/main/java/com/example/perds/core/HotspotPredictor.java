package com.example.perds.core;

import java.util.*;

/**
 * Simple predictive logic:
 * keeps a sliding window of the last N incident locations and predicts the "hotspot"
 * as the most frequent location in that window.
 */
public class HotspotPredictor {
    private final int windowSize;
    private final Deque<String> window = new ArrayDeque<>();
    private final Map<String, Integer> counts = new HashMap<>();

    public HotspotPredictor(int windowSize) {
        if (windowSize <= 0) throw new IllegalArgumentException("windowSize must be > 0");
        this.windowSize = windowSize;
    }

    public void recordIncidentLocation(String locationNodeId) {
        if (locationNodeId == null || locationNodeId.isBlank()) return;

        window.addLast(locationNodeId);
        counts.put(locationNodeId, counts.getOrDefault(locationNodeId, 0) + 1);

        while (window.size() > windowSize) {
            String removed = window.removeFirst();
            int c = counts.getOrDefault(removed, 0) - 1;
            if (c <= 0) counts.remove(removed);
            else counts.put(removed, c);
        }
    }

    public Optional<String> predictHotspot() {
        return counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey);
    }
}
