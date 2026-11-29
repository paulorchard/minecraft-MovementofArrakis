package com.paulorchard.islandcraft.movementofarrakis.core;

import java.util.function.BooleanSupplier;

/** Whether the client starts a queued pull-up this tick. */
public final class PullGate {
    public enum Outcome {
        /** Nothing to do: not pressed, already pulling, or still rising. */
        WAIT,
        START,
        /** Keep hanging and drop the press. */
        NO_ROOM,
        /** Another mod said no: keep hanging and drop the press. */
        REFUSED
    }

    private PullGate() {}

    /**
     * @param nextTime clip time at the end of this tick
     * @param fits this mod's own check, asked only once the press is due
     * @param allowed the other mods' say, asked last and only if everything else has passed
     */
    public static Outcome decide(boolean queued, boolean started, double nextTime, double rise,
                                 BooleanSupplier fits, BooleanSupplier allowed) {
        if (!queued || started || nextTime < rise) return Outcome.WAIT;
        if (!fits.getAsBoolean()) return Outcome.NO_ROOM;
        return allowed.getAsBoolean() ? Outcome.START : Outcome.REFUSED;
    }
}
