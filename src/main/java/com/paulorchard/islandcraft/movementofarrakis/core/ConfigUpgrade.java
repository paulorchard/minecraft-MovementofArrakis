package com.paulorchard.islandcraft.movementofarrakis.core;

/** Moves a config file written by version 1 to the current height defaults. */
public final class ConfigUpgrade {
    public static final int VERSION = 2;

    private ConfigUpgrade() {}

    public record Heights(double min, double max) {}

    /** A value still at its old default is replaced; anything the owner changed is kept. */
    public static Heights heights(int fromVersion, double min, double max) {
        if (fromVersion >= VERSION) return new Heights(min, max);
        return new Heights(min == 2.0 ? 1.9 : min, max == 4.0 ? 4.5 : max);
    }
}
