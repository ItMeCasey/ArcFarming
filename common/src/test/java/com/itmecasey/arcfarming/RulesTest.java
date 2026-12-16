package com.itmecasey.arcfarming;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RulesTest {
    @Test
    void sizesAreOddAndGrow() {
        for (Rules.Area area : Rules.Area.values()) {
            int last = 0;
            for (int t = 0; t <= 5; t++) {
                int size = Rules.size(area, t);
                assertEquals(1, size % 2, area + " " + t);
                assertTrue(size >= last);
                last = size;
            }
        }
        assertEquals(3, Rules.size(Rules.Area.FIELD, 0));
        assertEquals(15, Rules.size(Rules.Area.FIELD, 5));
        assertEquals(11, Rules.size(Rules.Area.PEN, 5));
        assertEquals(17, Rules.size(Rules.Area.PYLON, 5));
    }

    @Test
    void speedRunsFromTwentyTicksToTwo() {
        assertEquals(20, Rules.interval(0));
        assertEquals(2, Rules.interval(5));
        assertEquals(2, Rules.interval(99));
    }

    @Test
    void costs() {
        assertEquals(60, Rules.cost(60, 0, 0, 0, 100));
        assertEquals(120, Rules.cost(60, 5, 0, 0, 100));
        assertEquals(150, Rules.cost(60, 0, 5, 0, 100));
        assertEquals(110, Rules.cost(60, 0, 0, 1, 100));
        assertEquals(30, Rules.cost(60, 0, 0, 0, 50));
    }
}
