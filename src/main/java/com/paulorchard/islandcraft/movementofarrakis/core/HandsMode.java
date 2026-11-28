package com.paulorchard.islandcraft.movementofarrakis.core;

import java.util.Locale;

/** What the first-person view draws in the way of separate hands during a climb. */
public enum HandsMode {
    /** As {@link #hidden} if First-person Model is installed, otherwise as {@link #vanilla}. */
    auto,
    /** No separate hands or items. */
    hidden,
    /** Hands and held items as vanilla draws them. */
    vanilla;

    /** A value 0.2.0 could save, which is now {@link #auto}. */
    private static final String OLD_CLIMBING = "climbing";

    /** Whether a saved value is one we understand, including the retired one. */
    public static boolean isSavable(String saved) {
        return OLD_CLIMBING.equalsIgnoreCase(saved) || find(saved) != null;
    }

    /** The mode a saved value stands for. */
    public static HandsMode parse(String saved) {
        HandsMode mode = find(saved);
        return mode != null ? mode : auto;
    }

    public static boolean isOld(String saved) {
        return OLD_CLIMBING.equalsIgnoreCase(saved);
    }

    public boolean hidesHands(boolean firstPersonModel) {
        return this == hidden || this == auto && firstPersonModel;
    }

    /** One line saying what this mode does here. */
    public String describe(boolean firstPersonModel) {
        String effect = hidesHands(firstPersonModel)
                ? "no separate hands during climbs"
                : "vanilla hands and items during climbs";
        return name().toLowerCase(Locale.ROOT) + " (First-person Model " + (firstPersonModel ? "found" : "not found")
                + "): " + effect;
    }

    private static HandsMode find(String saved) {
        for (HandsMode mode : values()) {
            if (mode.name().equalsIgnoreCase(saved)) return mode;
        }
        return null;
    }
}
