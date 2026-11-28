package com.paulorchard.islandcraft.movementofarrakis.core;

/** What the first-person view shows during a climb. */
public enum HandsMode {
    /** The mod's own two arms on the ledge, with the camera pull-back and dip. */
    arms,
    /** No hands or arms, no camera effects. */
    hidden,
    /** Hands and held items as vanilla draws them, no camera effects. */
    vanilla;

    /** Whether a saved value is one we understand, including retired ones. */
    public static boolean isSavable(String saved) {
        return isOld(saved) || find(saved) != null;
    }

    /** A value an earlier version could save, which is now {@link #arms}. */
    public static boolean isOld(String saved) {
        return "auto".equalsIgnoreCase(saved) || "climbing".equalsIgnoreCase(saved);
    }

    /** The mode a saved value stands for. */
    public static HandsMode parse(String saved) {
        HandsMode mode = find(saved);
        return mode != null ? mode : arms;
    }

    /** Whether vanilla's first-person hands and items are suppressed during a climb. */
    public boolean hidesVanillaHands() {
        return this != vanilla;
    }

    private static HandsMode find(String saved) {
        for (HandsMode mode : values()) {
            if (mode.name().equalsIgnoreCase(saved)) return mode;
        }
        return null;
    }
}
