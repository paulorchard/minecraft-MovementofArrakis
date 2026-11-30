package com.paulorchard.islandcraft.movementofarrakis.core;

/**
 * Uniform Catmull-Rom through one channel's keys, as Blockbench draws "smooth" keyframes. Key spacing only
 * decides how far along its segment a time is.
 */
public final class Spline {
    private Spline() {}

    /**
     * @param times key times, ascending
     * @param values key values
     * @param loop true for a looping channel, whose last key repeats the first; {@code t} may then be any value
     * @param dur clip length in seconds
     */
    public static double sample(double[] times, double[] values, double t, boolean loop, double dur) {
        int n = times.length;
        if (n == 1) return values[0];
        if (loop) {
            t = t - Math.floor(t / dur) * dur;
        } else {
            if (t <= times[0]) return values[0];
            if (t >= times[n - 1]) return values[n - 1];
        }
        int i = 0;
        while (i < n - 2 && times[i + 1] <= t) i++;
        double p1 = values[i], p2 = values[i + 1];
        double p0 = i > 0 ? values[i - 1] : loop ? values[n - 2] : p1;
        double p3 = i + 2 < n ? values[i + 2] : loop ? values[1] : p2;
        double u = (t - times[i]) / (times[i + 1] - times[i]);
        return 0.5 * (2 * p1 + (p2 - p0) * u + (2 * p0 - 5 * p1 + 4 * p2 - p3) * u * u
                + (3 * p1 - p0 - 3 * p2 + p3) * u * u * u);
    }
}
