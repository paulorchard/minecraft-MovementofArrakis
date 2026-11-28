package com.paulorchard.islandcraft.movementofarrakis.core;

/** The previs' cubic Hermite spline for one channel, ported from its JavaScript. */
public final class Spline {
    private Spline() {}

    /**
     * @param times key times, ascending
     * @param values key values
     * @param loop true for a looping channel; {@code t} may then be any value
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
        while (i < n - 1 && times[i + 1] <= t) i++;
        double at = time(times, i, loop, dur), bt = time(times, i + 1, loop, dur);
        double av = value(values, i, loop), bv = value(values, i + 1, loop);
        double h = bt - at, u = (t - at) / h, u2 = u * u, u3 = u2 * u;
        return av * (2 * u3 - 3 * u2 + 1)
                + slope(times, values, i, loop, dur) * h * (u3 - 2 * u2 + u)
                + bv * (-2 * u3 + 3 * u2)
                + slope(times, values, i + 1, loop, dur) * h * (u3 - u2);
    }

    /** The slope the curve has as it passes key {@code j}. */
    public static double keySlope(double[] times, double[] values, int j, boolean loop, double dur) {
        return slope(times, values, j, loop, dur);
    }

    private static double time(double[] times, int i, boolean loop, double dur) {
        if (!loop) return times[i];
        int w = Math.floorDiv(i, times.length);
        return times[i - w * times.length] + w * dur;
    }

    private static double value(double[] values, int i, boolean loop) {
        return loop ? values[Math.floorMod(i, values.length)] : values[i];
    }

    private static double slope(double[] times, double[] values, int j, boolean loop, double dur) {
        if (!loop && (j <= 0 || j >= times.length - 1)) return 0;
        double pt = time(times, j - 1, loop, dur), ct = time(times, j, loop, dur), qt = time(times, j + 1, loop, dur);
        double pv = value(values, j - 1, loop), cv = value(values, j, loop), qv = value(values, j + 1, loop);
        double s0 = (cv - pv) / (ct - pt), s1 = (qv - cv) / (qt - ct);
        return s0 * s1 <= 0 ? 0 : 2 * s0 * s1 / (s0 + s1);
    }
}
