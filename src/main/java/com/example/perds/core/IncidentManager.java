package com.example.perds.core;

import com.example.perds.model.Incident;
import com.example.perds.model.IncidentStatus;
import com.example.perds.model.IncidentType;

import java.time.Instant;
import java.util.*;

public class IncidentManager {
    private final Map<String, Incident> incidents = new LinkedHashMap<>();

    public Incident registerIncident(String id, String locationNodeId, int severity, IncidentType type) {
        if (incidents.containsKey(id)) throw new IllegalArgumentException("Incident already exists: " + id);
        Incident incident = new Incident(id, locationNodeId, severity, type, Instant.now());
        incidents.put(id, incident);
        return incident;
    }

    public Optional<Incident> getIncident(String id) {
        return Optional.ofNullable(incidents.get(id));
    }

    public List<Incident> getOpenIncidents() {
        return incidents.values().stream()
                .filter(i -> i.getStatus() != IncidentStatus.RESOLVED)
                .toList();
    }

    public void resolveIncident(String id) {
        Incident incident = incidents.get(id);
        if (incident == null) throw new IllegalArgumentException("Unknown incident: " + id);
        incident.setStatus(IncidentStatus.RESOLVED);
    }
}
