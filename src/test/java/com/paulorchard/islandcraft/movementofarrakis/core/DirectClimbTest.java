package com.paulorchard.islandcraft.movementofarrakis.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DirectClimbTest {
    private static final LedgeCheck.Params PARAMS = new LedgeCheck.Params(1.9, 4.5, 0.8);
    private static final double HANG_MIN = 2.5;
    private static final double LEAD = 0.15;
    private final Clips clips = Clips.get();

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

    private ClimbTimeline direct(double height, double startGap) {
        return new ClimbTimeline(new ClimbPlan(0, 10.0, 0.5, 64.0 + height, 0.5, 64.0, 10.0 - startGap),
                clips, 0.3, LEAD);
    }

    @Test
    void noPositionJumpFromStandingToTheTop() {
        for (double height : new double[] {1.9, 2.0, 2.49}) {
            for (double gap : new double[] {0.3, 0.8}) {
                ClimbTimeline t = direct(height, gap);
                ClimbTimeline.Frame previous = t.sample(0, 0);
                assertEquals(64.0, previous.y(), 1e-9);
                assertEquals(10.0 - gap, previous.z(), 1e-9);
                for (double s = 0.001; s <= t.endTime(0); s += 0.001) {
                    ClimbTimeline.Frame now = t.sample(s, 0);
                    // 15 blocks a second at most.
                    assertTrue(Math.abs(now.y() - previous.y()) < 0.015, "y jumps at " + s);
                    assertTrue(Math.abs(now.z() - previous.z()) < 0.015, "z jumps at " + s);
                    previous = now;
                }
                ClimbTimeline.Frame end = t.sample(t.endTime(0), 0);
                assertEquals(64.0 + height, end.y(), 1e-9);
                assertEquals(10.55, end.z(), 1e-9);
            }
        }
        assertEquals(0.64, direct(2.0, 0.5).endTime(0), 1e-9);
    }

    @Test
    void carriesSpeedThroughTheJoin() {
        ClimbTimeline t = direct(2.0, 0.5);
        double h = 1e-5;
        double before = (t.sample(LEAD, 0).y() - t.sample(LEAD - h, 0).y()) / h;
        double after = (t.sample(LEAD + h, 0).y() - t.sample(LEAD, 0).y()) / h;
        assertEquals(before, after, 0.05);
        assertEquals(3.814, after, 0.01); // blocks per second, upwards
        // The rise never stops or reverses before the join.
        for (double s = 0.002; s <= LEAD; s += 0.002) {
            assertTrue(t.sample(s, 0).y() > t.sample(s - 0.002, 0).y(), "stalls at " + s);
        }
    }

    @Test
    void limbsArriveAtDriveAtTheClipsSpeed() {
        ClimbTimeline t = direct(2.0, 0.5);
        double h = 1e-5;
        ClimbTimeline.Frame nearJoin = t.sample(LEAD - h, 0);
        double[] join = t.sample(LEAD, 0).pose();
        double[] next = t.sample(LEAD + h, 0).pose();
        for (int c = Pose.HEAD; c < Pose.CHANNELS; c++) {
            double from = 0; // any starting angle; take a standing model
            double u = nearJoin.blend();
            double blended = Pose.approach(from, nearJoin.pose()[c], nearJoin.arrival()[c], u);
            double before = (join[c] - blended) / h;
            double after = (next[c] - join[c]) / h;
            assertEquals(after, before, 2.0, "channel " + c + " (degrees per second)");
        }
    }

    @Test
    void oldDefaultHeightsAreReplacedButChosenOnesKept() {
        assertEquals(new ConfigUpgrade.Heights(1.9, 4.5), ConfigUpgrade.heights(1, 2.0, 4.0));
        assertEquals(new ConfigUpgrade.Heights(1.9, 6.0), ConfigUpgrade.heights(1, 2.0, 6.0));
        assertEquals(new ConfigUpgrade.Heights(2.0, 4.0), ConfigUpgrade.heights(2, 2.0, 4.0));
    }
}
