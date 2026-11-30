package com.paulorchard.islandcraft.movementofarrakis.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DirectClimbTest {
    private static final LedgeCheck.Params PARAMS = new LedgeCheck.Params(1.9, 4.5, 0.8);
    private static final double HANG_MIN = 2.5;

    /** "direct", "hang" or "refused" for a wall of this height. */
    private static String outcome(double height) {
        List<Box> world = List.of(new Box(-5, -1, -5, 5, 0, 5), new Box(-1, 0, 1, 2, height, 2));
        LedgeCheck.Result r = LedgeCheck.check(q -> world.stream().filter(q::intersects).toList(),
                0.5, 0, 0.6, 0, PARAMS);
        if (!r.ok()) return "refused";
        return LedgeCheck.direct(r.height(), HANG_MIN) ? "direct" : "hang";
    }

    @Test
    void heightsHangOrClimbDirectly() {
        assertEquals("direct", outcome(1.9));
        assertEquals("direct", outcome(2.0));
        assertEquals("direct", outcome(2.49));
        assertEquals("hang", outcome(2.5));
        assertEquals("hang", outcome(4.5));
        assertEquals("refused", outcome(4.6));
    }

    @Test
    void oldDefaultHeightsAreReplacedButChosenOnesKept() {
        assertEquals(new ConfigUpgrade.Heights(1.9, 4.5), ConfigUpgrade.heights(1, 2.0, 4.0));
        assertEquals(new ConfigUpgrade.Heights(1.9, 6.0), ConfigUpgrade.heights(1, 2.0, 6.0));
        assertEquals(new ConfigUpgrade.Heights(2.0, 4.0), ConfigUpgrade.heights(2, 2.0, 4.0));
    }
}
