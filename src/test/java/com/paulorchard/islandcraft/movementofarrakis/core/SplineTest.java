package com.paulorchard.islandcraft.movementofarrakis.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SplineTest {
    private final Clips clips = Clips.get();

    @Test
    void returnsEveryKeyAtItsTime() {
        for (Clip clip : new Clip[] {clips.hang(), clips.pull()}) {
            for (int k = 0; k < clip.times().length; k++) {
                assertArrayEquals(clip.key(k), clip.sample(clip.times()[k]), 1e-9, "key " + k);
            }
        }
    }

    @Test
    void hangLoopsWithoutAJump() {
        Clip hang = clips.hang();
        assertArrayEquals(hang.sample(0), hang.sample(hang.dur()), 1e-9);
        assertArrayEquals(hang.sample(0), hang.sample(hang.dur() - 1e-7), 1e-3);
        double[] previous = hang.sample(0);
        for (double t = 0.001; t < hang.dur() * 2.5; t += 0.001) {
            double[] now = hang.sample(t);
            for (int c = 0; c < Pose.CHANNELS; c++) {
                assertTrue(Math.abs(now[c] - previous[c]) < 0.1, "channel " + c + " jumps at " + t);
            }
            previous = now;
        }
    }

    /** Expected values worked out from the previs formula. */
    @Test
    void matchesThePrevisBetweenKeys() {
        // 0 -> 1 -> 3 at t = 0, 1, 2: end slope 0, middle slope 2*1*2/(1+2) = 4/3.
        double[] t = {0, 1, 2}, v = {0, 1, 3};
        assertEquals(0.5 - 4.0 / 3 / 8, Spline.sample(t, v, 0.5, false, 2), 1e-9);
    }

    @Test
    void timelineIsContinuousFromGrabToStanding() {
        ClimbPlan plan = new ClimbPlan(0, 10.0, 0.5, 67.0, 0.5, 64.0, 9.4);
        ClimbTimeline timeline = new ClimbTimeline(plan, clips, 0.3, -1);
        double pullStart = 0.3 + 0.7;
        ClimbTimeline.Frame previous = timeline.sample(0, -1);
        assertEquals(64.0, previous.y(), 1e-9);
        assertEquals(9.4, previous.z(), 1e-9);
        for (double s = 0.002; s <= timeline.endTime(pullStart); s += 0.002) {
            ClimbTimeline.Frame now = timeline.sample(s, s >= pullStart ? pullStart : -1);
            assertTrue(Math.abs(now.y() - previous.y()) < 0.05, "y jumps at " + s);
            assertTrue(Math.abs(now.z() - previous.z()) < 0.05, "z jumps at " + s);
            previous = now;
        }
        ClimbTimeline.Frame end = timeline.sample(timeline.endTime(pullStart), pullStart);
        assertEquals(67.0, end.y(), 1e-9);
        assertEquals(10.55, end.z(), 1e-9);
    }
}
