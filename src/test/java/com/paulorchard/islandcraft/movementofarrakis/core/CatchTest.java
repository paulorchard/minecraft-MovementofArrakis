package com.paulorchard.islandcraft.movementofarrakis.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The catch path, going over, and the damage rule. The wall face is at z = 1, top at 10, facing south. */
class CatchTest {
    private static final double T = 0.15;

    private static ClimbTimeline climb(boolean over, double y, double z, double vx, double vy, double vz) {
        ClimbPlan plan = new ClimbPlan(0, 1.0, 0.5, 10, 0.5, y, z);
        return new ClimbTimeline(plan, Clips.get(), T, -1, ClimbTimeline.Air.of(plan, over, vx, vy, vz, 0.15));
    }

    @Test
    void catchStartsExactlyAndEndsInTheHang() {
        // Rising from far below, falling from near the top, and a very fast fall; with sideways movement.
        double[][] cases = {{6.3, 0.2, 0.1, 0.3, 0.3}, {8.7, 0.4, 0, -0.6, 0.1}, {8.6, 0.5, -0.2, -3.9, 0}};
        for (double[] k : cases) {
            ClimbTimeline c = climb(false, k[0], k[1], k[2], k[3], k[4]);
            ClimbTimeline.Frame start = c.sample(0, -1);
            assertEquals(0.5, start.x(), 1e-9);
            assertEquals(k[0], start.y(), 1e-9);
            assertEquals(k[1], start.z(), 1e-9);
            assertEquals(0, start.blend(), 1e-9);
            ClimbTimeline.Frame end = c.sample(T - 1e-6, -1);
            ClimbTimeline.Frame hang = c.sample(T, -1);
            assertEquals(8.18, hang.y(), 1e-6);
            assertEquals(0.74, hang.z(), 1e-6);
            assertEquals(hang.y(), end.y(), 1e-4);
            assertEquals(hang.z(), end.z(), 1e-4);
            for (double t = 0; t <= T; t += 0.002) {
                ClimbTimeline.Frame f = c.sample(t, -1);
                assertTrue(f.y() >= Math.min(k[0], 8.18) - 0.15 - 1e-6, "dips to " + f.y());
                assertTrue(f.y() <= Math.max(k[0], 8.18) + 0.15 + 1e-6, "rises to " + f.y());
                // Never further into the wall than the start or the hang.
                assertTrue(f.z() <= Math.max(k[1], 0.74) + 1e-6, "forward to " + f.z());
                assertTrue(f.z() >= Math.min(k[1], 0.74) - 1e-6);
            }
        }
    }

    @Test
    void catchKeepsTheStartingSpeed() {
        ClimbTimeline c = climb(false, 6.5, 0.3, 0, 0.3, 0);
        double rate = (c.sample(0.001, -1).y() - c.sample(0, -1).y()) / 0.001;
        assertEquals(6.0, rate, 0.2); // 0.3 blocks a tick
    }

    @Test
    void goingOverStartsExactlyAndEndsOnTop() {
        ClimbTimeline c = climb(true, 9.5, 0.4, 0, -0.3, 0.2);
        assertTrue(c.direct());
        ClimbTimeline.Frame start = c.sample(0, 0);
        assertEquals(9.5, start.y(), 1e-9);
        assertEquals(0.4, start.z(), 1e-9);
        assertEquals(0.35, c.endTime(0), 1e-9);
        ClimbTimeline.Frame end = c.sample(c.endTime(0), 0);
        assertEquals(10.0, end.y(), 1e-6);
        assertEquals(1.55, end.z(), 1e-6);
    }

    @Test
    void handsComeInOverTheCatch() {
        ArmSetting.Source s = setting -> setting.def;
        assertEquals(0, ArmMotion.catchWeight(0, -1, T, s), 1e-9);
        assertEquals(1, ArmMotion.catchWeight(T, -1, T, s), 1e-9);
        assertEquals(0, ArmMotion.overWeight(0, 0.4, s), 1e-9);
    }

    @Test
    void damageRule() {
        assertFalse(CatchDamage.costs(6, 6));
        assertTrue(CatchDamage.costs(6.1, 6));
        assertEquals(3.5F, CatchDamage.of(7, 20, 0.5));
        assertEquals(20F, CatchDamage.of(20, 20, 0.5)); // lethal stays lethal
        assertEquals(7F, CatchDamage.of(7, 6, 0.5)); // a hurt player
        assertEquals(3.5F, CatchDamage.of(7, 6 + 4, 0.5)); // absorption counts
    }
}
