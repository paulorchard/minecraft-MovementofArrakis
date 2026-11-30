package com.paulorchard.islandcraft.movementofarrakis.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player is at x 0.5, facing south; ledges start at z = 1. */
class AirCatchTest {
    private static final AirCatch.Rules RULES = new AirCatch.Rules(1.2, 3.75, 2.3, 1.5, 0.8);

    private final List<Box> world = new ArrayList<>();
    private boolean predict = true;
    private final LedgeCheck.Boxes boxes = q -> world.stream().filter(q::intersects).toList();

    private void add(double x0, double y0, double z0, double x1, double y1, double z1) {
        world.add(new Box(x0, y0, z0, x1, y1, z1));
    }

    /** A floor at 0 and a solid step whose top is at {@code top}. */
    private void step(double top) {
        add(-5, -1, -5, 5, 0, 8);
        add(-1, 0, 1, 2, top, 6);
    }

    /** Only a lip with its top at {@code top}: a thick slab in the air, nothing below. */
    private void lip(double top) {
        add(-1, top - 0.5, 1, 2, top, 4);
    }

    private AirCatch.Result at(double y, boolean rising, double fall) {
        return AirCatch.at(boxes, 0.5, y, 0.6, 0, rising, fall, RULES, top -> false);
    }

    @Test
    void risingBand() {
        lip(10);
        assertEquals(AirCatch.Type.RISING, at(10 - 1.2, true, 0).hit().type());
        assertEquals(AirCatch.Type.RISING, at(10 - 3.75, true, 0).hit().type());
        assertNull(at(10 - 3.9, true, 0).hit());
        // About five blocks above the take-off ground with a plain jump (peak 1.249).
        assertEquals(5.0, 1.249 + RULES.riseMax(), 0.01);
    }

    @Test
    void fallingBandIsShorter() {
        lip(10);
        assertEquals(AirCatch.Type.FALLING, at(10 - 2.3, false, 20).hit().type());
        assertNull(at(10 - 2.5, false, 20).hit());
        assertEquals(AirCatch.Type.FALLING, at(10 - 1.2, false, 20).hit().type());
    }

    @Test
    void overBandOnlyAfterSmallFalls() {
        lip(10);
        assertEquals(AirCatch.Type.OVER, at(10 - 0.2, false, 1.45).hit().type());
        assertEquals(AirCatch.Type.OVER, at(10 - 1.1, true, 0).hit().type());
        AirCatch.Result late = at(10 - 0.8, false, 2.05);
        assertNull(late.hit());
        assertEquals("fallen too far to go straight over", late.refusal());
        assertNull(at(10 - 0.05, false, 0).hit()); // as good as on it
    }

    @Test
    void leavesALandingJumpAlone() {
        lip(10);
        AirCatch.Result r = AirCatch.at(boxes, 0.5, 9.5, 0.6, 0, true, 0, RULES, top -> true);
        assertNull(r.hit());
        assertEquals("the jump lands there by itself", r.refusal());
    }

    @Test
    void noLedgeSaysNothing() {
        AirCatch.Result r = at(5, false, 3);
        assertNull(r.hit());
        assertNull(r.refusal());
    }

    @Test
    void sweepFindsALedgeBetweenTwoTicksAtHighSpeed() {
        lip(100);
        // Three blocks in one tick, from well above the lip to well below the band.
        double[] from = {0.5, 99.5, 0.6}, to = {0.5, 96.5, 0.6};
        assertNull(at(from[1], false, 40).hit());
        assertNull(at(to[1], false, 43).hit());
        AirCatch.Result r = AirCatch.sweep(boxes, from, to, 0, 40, RULES, top -> false);
        assertNotNull(r.hit());
        assertEquals(AirCatch.Type.FALLING, r.hit().type());
        assertTrue(r.hit().height() >= 1.2 - 1e-3 && r.hit().height() <= 1.31, "h " + r.hit().height());
        assertEquals(40 + (99.5 - r.hit().plan().startY()), r.hit().fall(), 1e-9);
    }

    @Test
    void theHangNeedsRoomBelowTheLip() {
        lip(10);
        add(-1, 7.9, 0.5, 2, 8.4, 1); // a shelf in front of the face, below the lip
        assertNull(at(10 - 1.3, false, 3).hit());
    }

    /** Vanilla's air movement from the first tick of a jump, with a floor and a step to hit. */
    private record Flight(double vz, double gap, double top) {}

    /** Flies it with jump held and fails if anything is caught on the way. */
    private AirCatch.Result fly(double takeoffZ, double speed, double jump, double air) {
        double x = 0.5, y = 0, z = takeoffZ, vy = jump, vz = speed, fall = 0;
        for (int tick = 0; tick < 60; tick++) {
            double px = x, py = y, pz = z, pfall = fall;
            double ny = y + vy;
            double nz = z + vz;
            boolean landed = false;
            for (Box b : world) {
                boolean acrossZ = pz + 0.3 > b.minZ() && pz - 0.3 < b.maxZ();
                if (vy < 0 && acrossZ && py >= b.maxY() - 1e-7 && ny < b.maxY()) {
                    ny = b.maxY();
                    landed = true;
                }
            }
            for (Box b : world) {
                if (ny < b.maxY() - 1e-7 && ny + 1.8 > b.minY() && pz + 0.3 <= b.minZ() + 1e-7 && nz + 0.3 > b.minZ()) {
                    nz = b.minZ() - 0.3;
                    vz = 0;
                }
            }
            y = ny;
            z = nz;
            for (Box b : world) {
                boolean acrossZ = z + 0.3 > b.minZ() + 1e-7 && z - 0.3 < b.maxZ();
                if (vy < 0 && acrossZ && py >= b.maxY() - 1e-7 && y <= b.maxY()) {
                    y = b.maxY();
                    landed = true;
                }
            }
            if (y < py) fall += py - y;
            vy = (vy - 0.08) * 0.98;
            vz = vz * 0.91;
            JumpPrediction.State state = new JumpPrediction.State(x, y, z, 0, vy, vz, landed, 0, air * 0.98, 0.08,
                    false, 0);
            if (tick > 0) {
                AirCatch.Result r = AirCatch.sweep(boxes, new double[] {px, py, pz}, new double[] {x, y, z}, 0,
                        pfall, RULES, top -> predict && JumpPrediction.carries(boxes, state, top));
                if (r.hit() != null) return r;
            }
            vz += air * 0.98;
            if (landed || y < -5) break;
        }
        return null;
    }

    @Test
    void aOneBlockHopStaysVanilla() {
        step(1);
        // From against the step, walking and running at it, and from further back.
        assertNull(fly(0.7, 0.0, 0.42, 0.02));
        assertNull(fly(0.2, 0.2, 0.42, 0.02));
        assertNull(fly(-0.8, 0.33, 0.42, 0.026));
        // The control: without the prediction these flights do pass catchable positions.
        predict = false;
        assertNotNull(fly(0.2, 0.2, 0.42, 0.02));
        assertNotNull(fly(0.7, 0.0, 0.42, 0.02));
    }

    @Test
    void anyJumpThatLandsByItselfStaysVanilla() {
        step(1.5);
        assertNull(fly(0.2, 0.2, 0.62, 0.026)); // Jump Boost II
        predict = false;
        assertNotNull(fly(0.2, 0.2, 0.62, 0.026));
    }

    @Test
    void aLedgeTooHighForTheJumpIsCaught() {
        step(3);
        AirCatch.Result r = fly(-1.0, 0.33, 0.42, 0.026);
        assertNotNull(r);
        assertEquals(AirCatch.Type.RISING, r.hit().type());
    }

    @Test
    void predictionCountsJumpBoost() {
        step(1.5);
        JumpPrediction.State plain = new JumpPrediction.State(0.5, 0.42, 0.5, 0, 0.3332, 0, false, 0, 0.0196,
                0.08, false, 0);
        JumpPrediction.State boosted = new JumpPrediction.State(0.5, 0.62, 0.5, 0, 0.5292, 0, false, 0, 0.0196,
                0.08, false, 0);
        assertEquals(false, JumpPrediction.carries(boxes, plain, 2.5));
        assertEquals(true, JumpPrediction.carries(boxes, boosted, 1.5));
    }
}
