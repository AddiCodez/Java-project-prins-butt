package com.example.perds.model;

public record Edge(double distanceKm, int travelTimeMin) {
    public Edge {
        if (distanceKm <= 0) throw new IllegalArgumentException("distanceKm must be > 0");
        if (travelTimeMin <= 0) throw new IllegalArgumentException("travelTimeMin must be > 0");
    }
}
