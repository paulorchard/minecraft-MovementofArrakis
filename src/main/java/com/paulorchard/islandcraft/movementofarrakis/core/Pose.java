package com.paulorchard.islandcraft.movementofarrakis.core;

/** One sampled frame as a flat channel array. Rotations are in degrees; up and gap are in blocks. */
public final class Pose {
    public static final int UP = 0, GAP = 1, LEAN = 2;
    /** First of three channels (xRot, yRot, zRot) for each model part. */
    public static final int HEAD = 3, BODY = 6, RIGHT_ARM = 9, LEFT_ARM = 12, RIGHT_LEG = 15, LEFT_LEG = 18;
    public static final int CHANNELS = 21;

    private Pose() {}

    public static double[] lerp(double[] a, double[] b, double w) {
        double[] out = new double[CHANNELS];
        for (int i = 0; i < CHANNELS; i++) out[i] = a[i] + (b[i] - a[i]) * w;
        return out;
    }
}
