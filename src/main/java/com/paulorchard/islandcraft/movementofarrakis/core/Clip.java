package com.paulorchard.islandcraft.movementofarrakis.core;

/** An animation clip: shared key times, one value array per channel. */
public record Clip(double dur, boolean loop, double[] times, double[][] channels) {
    public double[] sample(double t) {
        double[] out = new double[Pose.CHANNELS];
        for (int c = 0; c < Pose.CHANNELS; c++) out[c] = Spline.sample(times, channels[c], t, loop, dur);
        return out;
    }

    public double[] key(int i) {
        double[] out = new double[Pose.CHANNELS];
        for (int c = 0; c < Pose.CHANNELS; c++) out[c] = channels[c][i];
        return out;
    }
}
