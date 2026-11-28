package com.paulorchard.islandcraft.movementofarrakis.client;

import com.paulorchard.islandcraft.movementofarrakis.core.ClimbTimeline;
import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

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

    // Own climb only: what the climbing flag needs, and what to put back afterwards.
    double lastY;
    @Nullable BlockPos lip;
    @Nullable Optional<BlockPos> savedClimbablePos;

    ClientClimb(ClimbTimeline timeline, float slow, double offset) {
        this.timeline = timeline;
        this.slow = slow;
        this.offset = offset;
        this.lastY = timeline.plan().startY();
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
