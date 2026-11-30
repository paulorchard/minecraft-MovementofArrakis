package com.paulorchard.islandcraft.movementofarrakis.core;

import com.paulorchard.islandcraft.movementofarrakis.core.ArmSetting.Source;

/**
 * How much the hands are on the lip, and how far the view dips, over a climb. {@code t}, {@code pullStart},
 * {@code rise} and {@code lead} are as in {@link ClimbTimeline}; {@code join} is the pull-clip time at which
 * a direct climb enters the clip.
 */
public final class ArmMotion {
    private static final double DIP_EASE_IN = 0.15;

    private ArmMotion() {}

    public static double smooth(double x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }

    /** 1 = hands on the lip, 0 = away. */
    public static double weight(double t, double pullStart, double rise, double lead, double join, Source s) {
        if (lead >= 0) {
            if (t < lead) return smooth(t / lead);
            return releasing(join + (t - lead), s);
        }
        if (pullStart >= 0 && t >= pullStart) return releasing(t - pullStart, s);
        if (t >= rise) return 1;
        double grabIn = Math.min(s.get(ArmSetting.grabIn), rise);
        return smooth((t - (rise - grabIn)) / grabIn);
    }

    /** An air catch into a hang: the hands arrive over the whole catch. */
    public static double catchWeight(double t, double pullStart, double catchTime, Source s) {
        if (pullStart >= 0 && t >= pullStart) return releasing(t - pullStart, s);
        return smooth(t / catchTime);
    }

    /**
     * Going straight over: pull-clip time {@code from + t}, the hands arriving as the limbs blend in. The dip
     * of such a climb is {@link #dip} with a lead of 0 and a join of {@code from}.
     */
    public static double overWeight(double t, double from, Source s) {
        return smooth(t / 0.1) * releasing(from + t, s);
    }

    private static double releasing(double pt, Source s) {
        return 1 - smooth((pt - s.get(ArmSetting.release)) / s.get(ArmSetting.releaseDur));
    }

    /** Degrees to add to the drawn camera pitch (positive looks down). */
    public static double dip(double t, double pullStart, double lead, double join, Source s) {
        double pt;
        double fadeIn = 1;
        if (lead >= 0) {
            pt = join + (t - lead);
            // A direct climb starts part way up the curve; ease in so the view does not snap.
            fadeIn = smooth(t / Math.max(lead, DIP_EASE_IN));
        } else {
            if (pullStart < 0 || t < pullStart) return 0;
            pt = t - pullStart;
        }
        double phase = Math.max(0, Math.min(1, (pt - 0.1) / 0.6));
        return fadeIn * s.get(ArmSetting.nod) * Math.sin(Math.PI * phase);
    }
}
