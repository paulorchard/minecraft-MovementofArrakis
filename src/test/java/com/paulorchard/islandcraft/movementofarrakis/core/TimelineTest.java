package com.paulorchard.islandcraft.movementofarrakis.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Facing south: the wall face is at z = 10, so gap = 10 - z. The player starts with feet at y = 64. */
class TimelineTest {
    private static final double RISE = 0.3, LEAD = 0.15, FEET = 64, FACE = 10;
    private static final double[] GAPS = {0.29, 0.3, 0.38, 0.5, 0.65, 0.8};
    private final Clips clips = Clips.get();

    private ClimbTimeline climb(double height, double gap, double lead) {
        return new ClimbTimeline(new ClimbPlan(0, FACE, 0.5, FEET + height, 0.5, FEET, FACE - gap), clips, RISE, lead);
    }

    @Test
    void riseStartsAndEndsExactly() {
        for (double height : new double[] {1.9, 2.5, 3, 4, 4.5}) {
            for (double gap : GAPS) {
                ClimbTimeline t = climb(height, gap, -1);
                ClimbTimeline.Frame start = t.sample(0, -1);
                assertEquals(FEET, start.y(), 1e-9);
                assertEquals(FACE - gap, start.z(), 1e-9);
                assertEquals(0, start.blend(), 1e-9);
                // Just before the end of the rise, at its end, and the pull-up's first frame: the same place.
                for (ClimbTimeline.Frame f : new ClimbTimeline.Frame[] {
                        t.sample(RISE - 1e-9, -1), t.sample(RISE, -1), t.sample(RISE, RISE)}) {
                    assertEquals(FEET + height - 1.82, f.y(), 1e-6);
                    assertEquals(FACE - 0.26, f.z(), 1e-6);
                    assertArrayEquals(clips.hang().sample(0), f.pose(), 1e-5);
                }
            }
        }
    }

    @Test
    void limbsBlendInOverTheStartOfTheRiseOnly() {
        ClimbTimeline t = climb(3, 0.5, -1);
        assertEquals(0.5, t.sample(0.04, -1).blend(), 1e-9);
        assertTrue(t.sample(0.08, -1).blend() < 0);
        // Limbs are the clip's own, whatever the ledge.
        assertEquals(-169.875, t.sample(0.24, -1).pose()[Pose.RIGHT_ARM], 0.002);
    }

    @Test
    void hangClimbIsContinuousFromGrabToStanding() {
        ClimbTimeline t = climb(3, 0.6, -1);
        double pullStart = RISE + 0.7;
        ClimbTimeline.Frame previous = t.sample(0, -1);
        for (double s = 0.002; s <= t.endTime(pullStart); s += 0.002) {
            ClimbTimeline.Frame now = t.sample(s, s >= pullStart ? pullStart : -1);
            assertTrue(Math.abs(now.y() - previous.y()) < 0.05, "y jumps at " + s);
            assertTrue(Math.abs(now.z() - previous.z()) < 0.05, "z jumps at " + s);
            previous = now;
        }
        ClimbTimeline.Frame end = t.sample(t.endTime(pullStart), pullStart);
        assertEquals(FEET + 3, end.y(), 1e-9);
        assertEquals(FACE + 0.55, end.z(), 1e-9);
    }

    @Test
    void directClimbStartsJoinsAndEndsExactly() {
        for (double height : new double[] {1.9, 2.0, 2.49, 4.5}) {
            for (double gap : GAPS) {
                ClimbTimeline t = climb(height, gap, LEAD);
                ClimbTimeline.Frame start = t.sample(0, 0);
                assertEquals(FEET, start.y(), 1e-9);
                assertEquals(FACE - gap, start.z(), 1e-9);
                // The lead-in ends on the Drive key, where the scaling no longer matters.
                for (double s : new double[] {LEAD - 1e-9, LEAD}) {
                    assertEquals(FEET + height - 1.15, t.sample(s, 0).y(), 1e-6);
                    assertEquals(FACE - 0.38, t.sample(s, 0).z(), 1e-6);
                }
                ClimbTimeline.Frame end = t.sample(t.endTime(0), 0);
                assertEquals(FEET + height, end.y(), 1e-9);
                assertEquals(FACE + 0.55, end.z(), 1e-9);
            }
        }
        assertEquals(0.64, climb(2, 0.5, LEAD).endTime(0), 1e-9);
    }

    /**
     * Every accepted combination: the path stays inside what the server allows, does not jump, does not go
     * noticeably under the ground, and does not come near its end early (the server finishes a climb when the
     * player is within 0.05 of the end).
     */
    @Test
    void everyPathStaysInsideItsBoundsAndEndsOnlyAtTheEnd() {
        for (int h = 190; h <= 450; h++) {
            double height = h / 100.0;
            for (double gap : GAPS) {
                for (double lead : new double[] {-1, LEAD}) {
                    ClimbTimeline t = climb(height, gap, lead);
                    double pullStart = lead >= 0 ? 0 : RISE;
                    double end = t.endTime(pullStart);
                    Box box = t.bounds();
                    ClimbTimeline.Frame last = t.sample(end, pullStart);
                    ClimbTimeline.Frame previous = t.sample(0, -1);
                    for (double s = 0.001; s <= end; s += 0.001) {
                        ClimbTimeline.Frame f = t.sample(s, s >= pullStart ? pullStart : -1);
                        String where = "height " + height + " gap " + gap + " lead " + lead + " at " + s;
                        // The server allows 0.5 beyond these bounds.
                        assertTrue(f.y() > box.minY() - 0.01 && f.y() < box.maxY() + 0.01, where);
                        assertTrue(f.z() > box.minZ() - 0.01 && f.z() < box.maxZ() + 0.01, where);
                        assertTrue(Math.abs(f.y() - previous.y()) < 0.04, "y jumps: " + where);
                        assertTrue(Math.abs(f.z() - previous.z()) < 0.01, "z jumps: " + where);
                        assertTrue(f.y() > FEET - 0.05, "under the ground: " + where);
                        if (s < end - 0.06) {
                            assertTrue(Math.hypot(f.y() - last.y(), f.z() - last.z()) > 0.05, "ends early: " + where);
                        }
                        previous = f;
                    }
                }
            }
        }
    }
}
