package com.paulorchard.islandcraft.movementofarrakis.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArmsTest {
    private static final ArmSetting.Source S = ArmSetting.Source.DEFAULTS;
    private static final double RISE = 0.3, LEAD = 0.15, JOIN = 0.26;

    private static double hang(double t, double pullStart) {
        return ArmMotion.weight(t, pullStart, RISE, -1, JOIN, S);
    }

    @Test
    void handWeightOverAHangClimb() {
        assertEquals(0, hang(0, -1), 1e-9);
        assertEquals(0, hang(0.15, -1), 1e-9);
        assertEquals(0.5, hang(0.225, -1), 1e-9);
        assertEquals(1, hang(0.3, -1), 1e-9);
        assertEquals(1, hang(5, -1), 1e-9);
        assertEquals(1, hang(1.0 + 0.5, 1.0), 1e-9);
        assertEquals(0.5, hang(1.0 + 0.575, 1.0), 1e-9);
        assertEquals(0, hang(1.0 + 0.65, 1.0), 1e-9);
    }

    @Test
    void handWeightOverADirectClimb() {
        assertEquals(0, ArmMotion.weight(0, 0, RISE, LEAD, JOIN, S), 1e-9);
        assertEquals(0.5, ArmMotion.weight(LEAD / 2, 0, RISE, LEAD, JOIN, S), 1e-9);
        assertEquals(1, ArmMotion.weight(LEAD, 0, RISE, LEAD, JOIN, S), 1e-9);
        // pt = release when t = lead + (0.50 - 0.26)
        assertEquals(1, ArmMotion.weight(LEAD + 0.24, 0, RISE, LEAD, JOIN, S), 1e-9);
        assertEquals(0, ArmMotion.weight(LEAD + 0.39, 0, RISE, LEAD, JOIN, S), 1e-9);
    }

    @Test
    void dipFollowsThePushOff() {
        assertEquals(0, ArmMotion.dip(0.8, -1, -1, JOIN, S), 1e-9);
        assertEquals(0, ArmMotion.dip(1.1, 1.0, -1, JOIN, S), 1e-9);
        assertEquals(34, ArmMotion.dip(1.4, 1.0, -1, JOIN, S), 1e-9);
        assertEquals(0, ArmMotion.dip(1.7, 1.0, -1, JOIN, S), 1e-9);
        // After the lead-in a direct climb is on the same curve.
        assertEquals(34 * Math.sin(Math.PI * (JOIN - 0.1) / 0.6), ArmMotion.dip(LEAD, 0, LEAD, JOIN, S), 1e-9);
    }

    @Test
    void directDipStartsWithoutASnap() {
        for (double lead : new double[] {0.05, 0.15, 0.5}) {
            double previous = ArmMotion.dip(0, 0, lead, JOIN, S);
            assertEquals(0, previous, 1e-9);
            for (double t = 0.001; t < lead + 0.5; t += 0.001) {
                double now = ArmMotion.dip(t, 0, lead, JOIN, S);
                // 600 degrees a second at most.
                assertTrue(Math.abs(now - previous) < 0.6, "lead " + lead + " snaps at " + t);
                previous = now;
            }
        }
    }

    @Test
    void inTheHangTheHandIsExactlyAtThePinnedPoint() {
        for (int dir = 0; dir < 4; dir++) {
            int fx = ClimbPlan.stepX(dir), fz = ClimbPlan.stepZ(dir);
            int rx = -fz, rz = fx;
            double face = (fx + fz) > 0 ? 10 : -10;
            double sign = fx + fz;
            // The player's centre 0.26 short of the face, 1.82 below a lip at 67.
            double along = face - sign * 0.26;
            double px = fx != 0 ? along : 3.5, pz = fz != 0 ? along : 3.5;
            ClimbPlan plan = new ClimbPlan(dir, face, 3.5, 67, px - fx * 0.4, 64, pz - fz * 0.4);
            for (int side : new int[] {1, -1}) {
                ArmPlacement p = ArmPlacement.of(px, 65.18, pz, plan, 1, side, S);
                double[] expected = {
                        px + fx * 0.31 + rx * side * 0.365,
                        67.03,
                        pz + fz * 0.31 + rz * side * 0.365};
                assertArrayEquals(expected, p.hand(), 1e-9, "dir " + dir + " side " + side);
                double[] shoulder = {
                        px - fx * 0.30 + rx * side * 0.385,
                        65.18 + 1.62 - 0.55,
                        pz - fz * 0.30 + rz * side * 0.385};
                assertArrayEquals(shoulder, p.shoulder(), 1e-9, "dir " + dir + " side " + side);
                assertProperRotation(p);
            }
        }
    }

    @Test
    void atZeroWeightTheHandIsAtRest() {
        ClimbPlan plan = new ClimbPlan(0, 10, 3.5, 67, 3.5, 64, 9.4);
        ArmPlacement p = ArmPlacement.of(3.5, 64, 9.4, plan, 0, 1, S);
        assertEquals(p.shoulder()[1] - 0.6, p.hand()[1], 1e-9);
        assertEquals(p.shoulder()[2] + 0.3, p.hand()[2], 1e-9);
    }

    /** Unit axes, right-handed, with the arm pointing from shoulder to hand: the model is not mirrored. */
    private static void assertProperRotation(ArmPlacement p) {
        double[] x = p.axisX(), y = p.axisY(), z = p.axisZ();
        double determinant = x[0] * (y[1] * z[2] - y[2] * z[1]) - x[1] * (y[0] * z[2] - y[2] * z[0])
                + x[2] * (y[0] * z[1] - y[1] * z[0]);
        assertEquals(1, determinant, 1e-9);
        double toHand = 0;
        for (int i = 0; i < 3; i++) toHand += (p.hand()[i] - p.shoulder()[i]) * y[i];
        assertTrue(toHand > 0);
    }
}
