package com.paulorchard.islandcraft.movementofarrakis.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The player stands at (0.5, 0, 0.6) on a floor, facing south; walls start at z = 1 (gap 0.4). */
class LedgeCheckTest {
    private static final LedgeCheck.Params PARAMS = new LedgeCheck.Params(2.0, 4.0, 0.8);

    private final List<Box> world = new ArrayList<>(List.of(new Box(-5, -1, -5, 5, 0, 5)));

    private void add(double x0, double y0, double z0, double x1, double y1, double z1) {
        world.add(new Box(x0, y0, z0, x1, y1, z1));
    }

    private void wall(double height) {
        world.subList(1, world.size()).clear();
        for (int y = 0; y < Math.floor(height); y++) {
            for (int x = -1; x <= 1; x++) add(x, y, 1, x + 1, y + 1, 2);
        }
        if (height % 1 != 0) add(-1, Math.floor(height), 1, 2, height, 2);
    }

    private LedgeCheck.Result check() {
        return check(0.5, 0, 0.6);
    }

    private LedgeCheck.Result check(double x, double y, double z) {
        return LedgeCheck.check(q -> world.stream().filter(q::intersects).toList(), x, y, z, 0, PARAMS);
    }

    @Test
    void grabsTwoThreeAndFourBlockWalls() {
        for (int h = 2; h <= 4; h++) {
            wall(h);
            LedgeCheck.Result r = check();
            assertEquals(LedgeCheck.Fail.NONE, r.fail(), "height " + h);
            assertEquals(h, r.height(), 1e-9);
            assertEquals(1.0, r.plan().face(), 1e-9);
            assertEquals(0.4, r.plan().startGap(), 1e-9);
        }
    }

    @Test
    void refusesOneAndFiveBlockWalls() {
        wall(1);
        assertEquals(LedgeCheck.Fail.HEIGHT, check().fail());
        wall(5);
        assertEquals(LedgeCheck.Fail.HEIGHT, check().fail());
    }

    @Test
    void usesTheRealShapeHeight() {
        wall(3.125); // three blocks with one sand layer on top
        assertEquals(LedgeCheck.Fail.NONE, check().fail());
        assertEquals(3.125, check().height(), 1e-9);
        wall(4.125);
        assertEquals(LedgeCheck.Fail.HEIGHT, check().fail());
    }

    @Test
    void onlyTheLipNeedsToBeSolid() {
        add(-1, 2, 1, 2, 3, 2);
        assertEquals(LedgeCheck.Fail.NONE, check().fail());
    }

    @Test
    void refusesARoofOverTheLip() {
        wall(3);
        add(-1, 4, 1, 2, 5, 2); // one block of air above the lip
        assertEquals(LedgeCheck.Fail.NO_ROOM_ON_TOP, check().fail());
    }

    @Test
    void refusesAnOverhangInFrontOfTheFace() {
        wall(3);
        add(-1, 3, 0, 2, 4, 1);
        assertEquals(LedgeCheck.Fail.WAY_BLOCKED, check().fail());
    }

    @Test
    void refusesWhenTooFarAway() {
        wall(3);
        assertEquals(LedgeCheck.Fail.NO_WALL, check(0.5, 0, 0.1).fail());
    }

    @Test
    void refusesFromUnderTheLip() {
        add(-1, 3, 1, 2, 4, 2);
        assertEquals(LedgeCheck.Fail.UNDER_LIP, check(0.5, 0, 1.2).fail());
    }

    @Test
    void refusesAThinTopWithNothingToStandOn() {
        add(-1, 0, 1, 2, 3, 1.125);
        assertEquals(LedgeCheck.Fail.NO_FOOTING, check().fail());
    }

    @Test
    void movesInFromABlockEdgeWhenTheNeighbourIsHigher() {
        add(0, 0, 1, 1, 3, 2);
        add(1, 0, 1, 2, 5, 2);
        LedgeCheck.Result r = check(0.9, 0, 0.6);
        assertEquals(LedgeCheck.Fail.NONE, r.fail());
        assertEquals(0.7, r.plan().lateral(), 1e-9);
    }
}
