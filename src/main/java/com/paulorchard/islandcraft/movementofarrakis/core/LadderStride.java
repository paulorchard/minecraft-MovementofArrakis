package com.paulorchard.islandcraft.movementofarrakis.core;

/**
 * The limb "stride" used while rising into the hang. Derived from the ladder animation of
 * Not Enough Animations by tr7zw; see THIRD-PARTY-NOTICES.
 */
public final class LadderStride {
    private LadderStride() {}

    /** @param y the player's current Y in blocks. Leaves up, gap and lean at zero. */
    public static double[] pose(double y) {
        double f = -Math.cos(y * 2.0) * 0.35;
        double[] p = new double[Pose.CHANNELS];
        p[Pose.HEAD] = -20;
        limb(p, Pose.RIGHT_ARM, -1.7 - f, -0.2, 0.3);
        limb(p, Pose.LEFT_ARM, -1.7 + f, 0.2, -0.3);
        limb(p, Pose.RIGHT_LEG, -1.0 - f, -0.2, 0.3);
        limb(p, Pose.LEFT_LEG, -1.0 + f, 0.2, -0.3);
        return p;
    }

    private static void limb(double[] p, int at, double x, double y, double z) {
        p[at] = Math.toDegrees(x);
        p[at + 1] = Math.toDegrees(y);
        p[at + 2] = Math.toDegrees(z);
    }
}
