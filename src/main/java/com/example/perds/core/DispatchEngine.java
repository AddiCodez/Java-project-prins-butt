package com.example.perds.core;

import com.example.perds.model.*;

import java.util.*;

/**
 * 2:1-level dispatch engine:
 * - Multi-criteria scoring (ETA + type suitability + severity weight)
 * - Resource management (unit lifecycle + freeing units on resolve)
 * - Basic preemption: if a severity>=4 incident arrives and no free unit, steal from a lower-severity incident
 * - Can be called incrementally: handleNewIncident / handleTrafficUpdate / handleUnitUnavailable / resolveIncident
 */
public class DispatchEngine {

    public record Assignment(String incidentId, String unitId, int etaMin, int score) {}

    private final Graph graph;
    private final IncidentManager incidentManager;
    private final HotspotPredictor predictor;
    private final List<ResponseUnit> units;

    // incidentId -> assignment
    private final Map<String, Assignment> assignments = new LinkedHashMap<>();

    public DispatchEngine(Graph graph, IncidentManager incidentManager, HotspotPredictor predictor, List<ResponseUnit> units) {
        this.graph = Objects.requireNonNull(graph);
        this.incidentManager = Objects.requireNonNull(incidentManager);
        this.predictor = Objects.requireNonNull(predictor);
        this.units = Objects.requireNonNull(units);
    }

    public Map<String, Assignment> getAssignments() {
        return Collections.unmodifiableMap(assignments);
    }

    public void handleNewIncident(Incident incident) {
        predictor.recordIncidentLocation(incident.getLocationNodeId());
        allocateOrQueue(incident);
    }

    public void handleTrafficUpdate(String from, String to, double distanceKm, int travelTimeMin) {
        graph.addOrUpdateEdge(from, to, distanceKm, travelTimeMin);
        // Incremental-ish: re-score current assignments for safety; if any assignment becomes very bad, reallocate that incident.
        // To keep it simple and robust, we re-evaluate open incidents, but keep preemption/availability logic.
        reallocateOpenIncidents();
    }

    public void handleRoadClosure(String from, String to) {
        graph.removeEdge(from, to);
        reallocateOpenIncidents();
    }

    public void handleUnitUnavailable(String unitId) {
        ResponseUnit u = findUnit(unitId);
        // if it had an assignment, unassign and reallocate that incident
        String incidentId = u.getAssignedIncidentId();
        u.clearAssignment(); // becomes available, but we'll mark it unavailable via status simulation (set to EN_ROUTE not possible)
        // We'll model "unavailable" by setting it to EN_ROUTE with a dummy assignment so it won't be considered.
        u.assignToIncident("__UNAVAILABLE__");
        if (incidentId != null) {
            assignments.remove(incidentId);
            incidentManager.getIncident(incidentId).ifPresent(i -> i.setStatus(IncidentStatus.REPORTED));
        }
        reallocateOpenIncidents();
    }

    public void resolveIncident(String incidentId) {
        incidentManager.resolveIncident(incidentId);
        Assignment a = assignments.remove(incidentId);
        if (a != null) {
            ResponseUnit u = findUnit(a.unitId());
            u.clearAssignment();
        }
        // after freeing a unit, try to allocate queued incidents
        reallocateOpenIncidents();
    }

    /** Predict and pre-position ONE available unit to the hotspot (if any). */
    public Optional<String> prepositionOneUnitToHotspot() {
        Optional<String> hotspotOpt = predictor.predictHotspot();
        if (hotspotOpt.isEmpty()) return Optional.empty();
        String hotspot = hotspotOpt.get();

        // choose the closest AVAILABLE unit to hotspot and move it there
        Map<String, Integer> times = graph.dijkstraTimesByMin(hotspot);
        ResponseUnit best = units.stream()
                .filter(ResponseUnit::isAvailable)
                .filter(u -> !hotspot.equals(u.getCurrentLocationNodeId()))
                .min(Comparator.comparingInt(u -> times.getOrDefault(u.getCurrentLocationNodeId(), Integer.MAX_VALUE)))
                .orElse(null);

        if (best == null) return Optional.empty();
        best.setCurrentLocationNodeId(hotspot);
        return Optional.of(best.getUnitId());
    }

    private void reallocateOpenIncidents() {
        // Keep it understandable: clear only real assignments and reallocate in priority order.
        // (We do NOT touch units marked "__UNAVAILABLE__".)
        // Free units that were assigned (except unavailable dummy)
        for (ResponseUnit u : units) {
            if (u.getAssignedIncidentId() != null && !"__UNAVAILABLE__".equals(u.getAssignedIncidentId())) {
                u.clearAssignment();
            }
        }
        assignments.clear();

        List<Incident> open = new ArrayList<>(incidentManager.getOpenIncidents());
        open.removeIf(i -> i.getStatus() == IncidentStatus.RESOLVED);

        open.sort(Comparator
                .comparingInt(Incident::getSeverity).reversed()
                .thenComparing(Incident::getReportedAt));

        for (Incident i : open) {
            if (i.getStatus() == IncidentStatus.RESOLVED) continue;
            allocateOrQueue(i);
        }
    }

    private void allocateOrQueue(Incident incident) {
        Optional<ScoredCandidate> best = findBestCandidate(incident);

        if (best.isPresent()) {
            ScoredCandidate c = best.get();
            ResponseUnit u = c.unit;
            u.assignToIncident(incident.getId());
            incident.setStatus(IncidentStatus.DISPATCHED);
            assignments.put(incident.getId(), new Assignment(incident.getId(), u.getUnitId(), c.etaMin, c.score));
            return;
        }

        // No available unit. Try preemption for high severity incidents.
        if (incident.getSeverity() >= 4) {
            Optional<Incident> stealFrom = findLowestSeverityDispatchedIncident();
            if (stealFrom.isPresent() && stealFrom.get().getSeverity() < incident.getSeverity()) {
                Incident victim = stealFrom.get();
                Assignment victimAssign = assignments.remove(victim.getId());
                if (victimAssign != null) {
                    ResponseUnit victimUnit = findUnit(victimAssign.unitId());
                    victimUnit.clearAssignment();
                    victim.setStatus(IncidentStatus.REPORTED);

                    // now allocate again
                    Optional<ScoredCandidate> best2 = findBestCandidate(incident);
                    if (best2.isPresent()) {
                        ScoredCandidate c2 = best2.get();
                        c2.unit.assignToIncident(incident.getId());
                        incident.setStatus(IncidentStatus.DISPATCHED);
                        assignments.put(incident.getId(), new Assignment(incident.getId(), c2.unit.getUnitId(), c2.etaMin, c2.score));
                        return;
                    }
                }
            }
        }

        // Still none
        incident.setStatus(IncidentStatus.REPORTED);
    }

    private Optional<Incident> findLowestSeverityDispatchedIncident() {
        return incidentManager.getOpenIncidents().stream()
                .filter(i -> i.getStatus() == IncidentStatus.DISPATCHED)
                .min(Comparator.comparingInt(Incident::getSeverity));
    }

    private static UnitType requiredUnitType(IncidentType type) {
        return switch (type) {
            case MEDICAL -> UnitType.AMBULANCE;
            case FIRE -> UnitType.FIRE;
            case CRIME -> UnitType.POLICE;
        };
    }

    private record ScoredCandidate(ResponseUnit unit, int etaMin, int score) {}

    private Optional<ScoredCandidate> findBestCandidate(Incident incident) {
        UnitType required = requiredUnitType(incident.getType());

        Map<String, Integer> timesFromIncident = graph.dijkstraTimesByMin(incident.getLocationNodeId());

        int severityWeight = incident.getSeverity() * 10; // larger = better, we subtract from score

        ScoredCandidate best = null;

        for (ResponseUnit u : units) {
            if (!u.isAvailable()) continue;
            if ("__UNAVAILABLE__".equals(u.getAssignedIncidentId())) continue;

            int eta = timesFromIncident.getOrDefault(u.getCurrentLocationNodeId(), Integer.MAX_VALUE);
            if (eta == Integer.MAX_VALUE) continue;

            int wrongTypePenalty = (u.getUnitType() == required) ? 0 : 1000;

            int score = eta + wrongTypePenalty - severityWeight;

            if (best == null || score < best.score) {
                best = new ScoredCandidate(u, eta, score);
            }
        }

        return Optional.ofNullable(best);
    }

    private ResponseUnit findUnit(String unitId) {
        return units.stream()
                .filter(u -> u.getUnitId().equals(unitId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown unitId: " + unitId));
    }
}
