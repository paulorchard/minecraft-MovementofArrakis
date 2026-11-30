package com.paulorchard.islandcraft.movementofarrakis.core;

/** The price of a late catch. */
public final class CatchDamage {
    private static final double EPS = 1.0E-3;

    private CatchDamage() {}

    /** Whether a catch after falling this far costs anything at all. */
    public static boolean costs(double fall, double freeDistance) {
        return fall > freeDistance + EPS;
    }

    /**
     * What a catch takes.
     *
     * @param full what landing now would do after armour, enchantments and effects, before absorption
     * @param pool the player's health and absorption together
     */
    public static float of(float full, float pool, double factor) {
        return full >= pool ? full : (float) (full * factor);
    }
}
