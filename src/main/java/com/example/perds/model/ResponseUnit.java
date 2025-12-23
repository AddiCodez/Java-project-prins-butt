package com.example.perds.model;

public class ResponseUnit {
    private final String unitId;
    private final UnitType unitType;
    private String currentLocationNodeId;
    private UnitStatus status;
    private String assignedIncidentId; // null when none

    public ResponseUnit(String unitId, UnitType unitType, String currentLocationNodeId) {
        if (unitId == null || unitId.isBlank()) throw new IllegalArgumentException("unitId required");
        if (unitType == null) throw new IllegalArgumentException("unitType required");
        if (currentLocationNodeId == null || currentLocationNodeId.isBlank()) {
            throw new IllegalArgumentException("currentLocationNodeId required");
        }
        this.unitId = unitId;
        this.unitType = unitType;
        this.currentLocationNodeId = currentLocationNodeId;
        this.status = UnitStatus.AVAILABLE;
        this.assignedIncidentId = null;
    }

    public String getUnitId() { return unitId; }
    public UnitType getUnitType() { return unitType; }
    public String getCurrentLocationNodeId() { return currentLocationNodeId; }
    public UnitStatus getStatus() { return status; }
    public String getAssignedIncidentId() { return assignedIncidentId; }

    public boolean isAvailable() { return status == UnitStatus.AVAILABLE; }

    public void setCurrentLocationNodeId(String nodeId) {
        if (nodeId == null || nodeId.isBlank()) throw new IllegalArgumentException("nodeId required");
        this.currentLocationNodeId = nodeId;
    }

    public void assignToIncident(String incidentId) {
        if (incidentId == null || incidentId.isBlank()) throw new IllegalArgumentException("incidentId required");
        this.assignedIncidentId = incidentId;
        this.status = UnitStatus.EN_ROUTE;
    }

    public void arriveOnScene() {
        if (assignedIncidentId == null) throw new IllegalStateException("Unit is not assigned to an incident");
        this.status = UnitStatus.ON_SCENE;
    }

    public void clearAssignment() {
        this.assignedIncidentId = null;
        this.status = UnitStatus.AVAILABLE;
    }

    @Override
    public String toString() {
        return "ResponseUnit{" +
                "unitId='" + unitId + '\'' +
                ", unitType=" + unitType +
                ", currentLocationNodeId='" + currentLocationNodeId + '\'' +
                ", status=" + status +
                ", assignedIncidentId=" + (assignedIncidentId == null ? "null" : "'" + assignedIncidentId + "'") +
                '}';
    }
}
