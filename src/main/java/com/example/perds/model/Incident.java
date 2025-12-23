package com.example.perds.model;

import java.time.Instant;

public class Incident {
    private final String id;
    private final String locationNodeId;
    private final int severity; // 1..5
    private final IncidentType type;
    private final Instant reportedAt;
    private IncidentStatus status;

    public Incident(String id, String locationNodeId, int severity, IncidentType type, Instant reportedAt) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Incident id required");
        if (locationNodeId == null || locationNodeId.isBlank()) throw new IllegalArgumentException("locationNodeId required");
        if (severity < 1 || severity > 5) throw new IllegalArgumentException("severity must be 1..5");
        if (type == null) throw new IllegalArgumentException("type required");
        if (reportedAt == null) throw new IllegalArgumentException("reportedAt required");
        this.id = id;
        this.locationNodeId = locationNodeId;
        this.severity = severity;
        this.type = type;
        this.reportedAt = reportedAt;
        this.status = IncidentStatus.REPORTED;
    }

    public String getId() { return id; }
    public String getLocationNodeId() { return locationNodeId; }
    public int getSeverity() { return severity; }
    public IncidentType getType() { return type; }
    public Instant getReportedAt() { return reportedAt; }

    public IncidentStatus getStatus() { return status; }
    public void setStatus(IncidentStatus status) {
        if (status == null) throw new IllegalArgumentException("status required");
        this.status = status;
    }

    @Override
    public String toString() {
        return "Incident{" +
                "id='" + id + '\'' +
                ", locationNodeId='" + locationNodeId + '\'' +
                ", severity=" + severity +
                ", type=" + type +
                ", reportedAt=" + reportedAt +
                ", status=" + status +
                '}';
    }
}
