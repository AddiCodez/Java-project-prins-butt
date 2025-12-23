package com.example.perds;

import com.example.perds.core.Graph;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class GraphTest {
    @Test
    void dijkstraByTimeFindsShortestTime() {
        Graph g = new Graph();
        g.addOrUpdateEdge("A","B",5,10);
        g.addOrUpdateEdge("B","C",5,10);
        g.addOrUpdateEdge("A","C",20,50);

        var t = g.dijkstraTimesByMin("A");
        assertEquals(20, t.get("C"));
    }
}
