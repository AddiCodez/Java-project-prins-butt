package com.example.perds;

import com.example.perds.core.*;
import com.example.perds.model.*;

import java.util.ArrayList;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        Graph graph = new Graph();

        // Network
        graph.addOrUpdateEdge("London", "Twickenham", 15.0, 35);
        graph.addOrUpdateEdge("Twickenham", "Kingston", 8.0, 20);
        graph.addOrUpdateEdge("London", "Wimbledon", 12.0, 30);
        graph.addOrUpdateEdge("Wimbledon", "Kingston", 10.0, 25);
        graph.addOrUpdateEdge("Kingston", "Richmond", 6.0, 15);
        graph.addOrUpdateEdge("Twickenham", "Richmond", 5.0, 12);

        // Units (types)
        List<ResponseUnit> units = new ArrayList<>();
        units.add(new ResponseUnit("AMB-1", UnitType.AMBULANCE, "London"));
        units.add(new ResponseUnit("AMB-2", UnitType.AMBULANCE, "Kingston"));
        units.add(new ResponseUnit("FIRE-1", UnitType.FIRE, "Wimbledon"));
        units.add(new ResponseUnit("POL-1", UnitType.POLICE, "Richmond"));

        IncidentManager incidentManager = new IncidentManager();
        HotspotPredictor predictor = new HotspotPredictor(20);
        DispatchEngine engine = new DispatchEngine(graph, incidentManager, predictor, units);

        System.out.println("=== LOAD/SIMULATE HISTORICAL INCIDENTS (predict hotspot) ===");
        // Simulated history (enough to demonstrate predictive behaviour)
        String[] history = {"Kingston","Kingston","Twickenham","Kingston","Richmond","Kingston","Wimbledon","Kingston","Twickenham","Kingston"};
        for (int i = 0; i < history.length; i++) predictor.recordIncidentLocation(history[i]);

        predictor.predictHotspot().ifPresent(h -> System.out.println("Predicted hotspot (last 20): " + h));
        engine.prepositionOneUnitToHotspot().ifPresent(u -> System.out.println("Pre-positioned unit to hotspot: " + u));

        // New incidents arrive (incremental handling)
        System.out.println("\n=== NEW INCIDENTS (type + severity + allocation) ===");
        var inc1 = incidentManager.registerIncident("INC-1", "Twickenham", 3, IncidentType.MEDICAL);
        engine.handleNewIncident(inc1);
        printState(incidentManager, units, engine);

        var inc2 = incidentManager.registerIncident("INC-2", "Wimbledon", 4, IncidentType.FIRE);
        engine.handleNewIncident(inc2);
        printState(incidentManager, units, engine);

        var inc3 = incidentManager.registerIncident("INC-3", "Richmond", 2, IncidentType.CRIME);
        engine.handleNewIncident(inc3);
        printState(incidentManager, units, engine);

        System.out.println("\n=== REAL-TIME UPDATE: Traffic London<->Twickenham 35 -> 60 ===");
        engine.handleTrafficUpdate("London", "Twickenham", 15.0, 60);
        printState(incidentManager, units, engine);

        System.out.println("\n=== HIGH SEVERITY INCIDENT (preemption demo if needed) ===");
        var inc4 = incidentManager.registerIncident("INC-4", "Kingston", 5, IncidentType.MEDICAL);
        engine.handleNewIncident(inc4);
        printState(incidentManager, units, engine);

        System.out.println("\n=== RESOLVE an incident (frees unit and reallocates) ===");
        engine.resolveIncident("INC-2");
        printState(incidentManager, units, engine);

        System.out.println("\n=== ROAD CLOSURE: remove edge Wimbledon<->Kingston ===");
        engine.handleRoadClosure("Wimbledon", "Kingston");
        printState(incidentManager, units, engine);
    }

    private static void printState(IncidentManager im, List<ResponseUnit> units, DispatchEngine engine) {
        System.out.println("Open incidents:");
        for (Incident i : im.getOpenIncidents()) System.out.println("  - " + i);

        System.out.println("Units:");
        for (ResponseUnit u : units) System.out.println("  - " + u);

        System.out.println("Assignments:");
        if (engine.getAssignments().isEmpty()) {
            System.out.println("  (none)");
        } else {
            for (var a : engine.getAssignments().values()) {
                System.out.println("  - " + a.incidentId() + " -> " + a.unitId() + " ETA=" + a.etaMin() + " score=" + a.score());
            }
        }
        System.out.println();
    }
}
