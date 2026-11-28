package com.paulorchard.islandcraft.movementofarrakis.core;

/** An animation clip: shared key times, one value array per channel. */
public record Clip(double dur, boolean loop, String[] names, double[] times, double[][] channels) {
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

    /** Each channel's rate of change per second at key {@code i}. */
    public double[] keySlope(int i) {
        double[] out = new double[Pose.CHANNELS];
        for (int c = 0; c < Pose.CHANNELS; c++) out[c] = Spline.keySlope(times, channels[c], i, loop, dur);
        return out;
    }

    public int keyIndex(String name) {
        for (int i = 0; i < names.length; i++) {
            if (names[i].equals(name)) return i;
        }
        throw new IllegalStateException("Clip has no key named " + name);
    }

    public double keyTime(String name) {
        return times[keyIndex(name)];
    }
}
