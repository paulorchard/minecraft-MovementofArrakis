package com.paulorchard.islandcraft.movementofarrakis.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SplineTest {
    private final Clips clips = Clips.get();

    @Test
    void returnsEveryKeyAtItsTime() {
        for (Clip clip : new Clip[] {clips.rise(), clips.hang(), clips.pull(), clips.direct()}) {
            for (int k = 0; k < clip.times().length; k++) {
                assertArrayEquals(clip.key(k), clip.sample(clip.times()[k]), 1e-9, "key " + k);
            }
        }
    }

    /** The approved values: t, up, gap, lean, rightArm x, rightLeg x, head y. */
    @Test
    void matchesTheApprovedTable() {
        row(clips.rise(), 0.04, -2.936, 0.478, 3.375, -14.625, -15.125, 0);
        row(clips.rise(), 0.24, -1.889, 0.283, -2.375, -169.875, 0.125, 0);
        row(clips.hang(), 0.6, -1.835, 0.26, 1, -156, -6, 3);
        row(clips.hang(), 1.8, -1.835, 0.26, 1, -156, -6, 3);
        row(clips.pull(), 0.18, -1.558, 0.329, 0.562, -124.25, -31.25, 0);
        row(clips.pull(), 0.65, 0.089, -0.272, 12.375, 10.063, -42.25, 0);
        row(clips.direct(), 0.075, -1.603, 0.444, 2.25, -44.5, -36.625, 0);
        row(clips.direct(), 0.22, -0.921, 0.36, 12, -67.25, -14.625, 0);
    }

    private static void row(Clip clip, double t, double... expected) {
        int[] channels = {Pose.UP, Pose.GAP, Pose.LEAN, Pose.RIGHT_ARM, Pose.RIGHT_LEG, Pose.HEAD + 1};
        double[] pose = clip.sample(t);
        for (int i = 0; i < channels.length; i++) {
            assertEquals(expected[i], pose[channels[i]], 0.002, "t " + t + " channel " + channels[i]);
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

    @Test
    void riseHangAndPullMeetExactly() {
        double[] caught = clips.rise().sample(clips.rise().dur());
        assertArrayEquals(caught, clips.hang().sample(0), 1e-9);
        assertArrayEquals(caught, clips.pull().sample(0), 1e-9);
    }
}
