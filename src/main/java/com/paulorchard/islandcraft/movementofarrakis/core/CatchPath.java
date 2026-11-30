package com.paulorchard.islandcraft.movementofarrakis.core;

/** The body's way from a catch point into the hang: it starts at the player's speed and ends at rest. */
public final class CatchPath {
    private CatchPath() {}

    /**
     * A cubic from {@code from} to {@code to}.
     *
     * @param m starting speed times the duration
     * @param low how far below the lower of the two ends the path may go
     * @param high how far above the higher of the two ends the path may go
     * @param u 0 at the start, 1 at the end
     */
    public static double ease(double from, double to, double m, double low, double high, double u) {
        double d = from - to;
        double min = Math.min(d, Math.min(0, -low)), max = Math.max(d, Math.max(0, high));
        // The most of the starting speed that keeps the path inside those limits.
        double scale = 1;
        if (!within(d, m, min, max)) {
            double good = 0, bad = 1;
            for (int i = 0; i < 30; i++) {
                double mid = (good + bad) / 2;
                if (within(d, m * mid, min, max)) good = mid;
                else bad = mid;
            }
            scale = good;
        }
        return to + value(d, m * scale, u);
    }

    /** Distance from the target. */
    private static double value(double d, double m, double u) {
        return (1 - u) * (1 - u) * (d * (1 + 2 * u) + m * u);
    }

    private static boolean within(double d, double m, double min, double max) {
        for (int i = 1; i < 100; i++) {
            double v = value(d, m, i / 100.0);
            if (v < min - 1.0E-9 || v > max + 1.0E-9) return false;
        }
        return true;
    }
}
