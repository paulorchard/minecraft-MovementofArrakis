package com.paulorchard.islandcraft.movementofarrakis.client;

import com.paulorchard.islandcraft.movementofarrakis.core.ClimbTimeline;

/** One climb as this client plays it, for its own player or another. */
final class ClientClimb {
    final ClimbTimeline timeline;
    final float slow;
    /** Clip time when this client's tick counter was zero. */
    double offset;
    int ticks;
    double pullStart = -1;
    boolean pullQueued;
    /** Ticks since the server said the climb finished (other players only). */
    int finishedTicks = -1;

    ClientClimb(ClimbTimeline timeline, float slow, double offset) {
        this.timeline = timeline;
        this.slow = slow;
        this.offset = offset;
    }

    double time(double ticksElapsed) {
        return offset + Math.max(0, ticksElapsed) * 0.05 * slow;
    }

    /** Matches how Minecraft interpolates positions: partial 0 is the previous tick. */
    ClimbTimeline.Frame renderFrame(float partialTick) {
        return timeline.sample(time(ticks - 1 + partialTick), pullStart);
    }

    boolean poseDone(float partialTick) {
        return pullStart >= 0 && time(ticks - 1 + partialTick) >= timeline.endTime(pullStart);
    }
}
