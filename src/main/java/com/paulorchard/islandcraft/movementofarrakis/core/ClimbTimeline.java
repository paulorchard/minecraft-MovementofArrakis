package com.paulorchard.islandcraft.movementofarrakis.core;

/**
 * The whole move as a function of clip time (seconds since the grab, at normal speed).
 * {@code pullStart} is negative until the pull-up has been asked for, and never earlier than {@code rise}.
 */
public record ClimbTimeline(ClimbPlan plan, Clips clips, double rise) {
    private static final double STRIDE_BLEND = 0.1;
    private static final double PULL_BLEND = 0.08;

    /** A frame: the pose channels and where the player's feet are. */
    public record Frame(double[] pose, double x, double y, double z) {}

    public double endTime(double pullStart) {
        return pullStart + clips.pull().dur();
    }

    public Frame sample(double t, double pullStart) {
        double[] pose;
        double lateral = plan.lateral();
        if (pullStart >= 0 && t >= pullStart) {
            double pt = t - pullStart;
            pose = clips.pull().sample(Math.min(pt, clips.pull().dur()));
            if (pt < PULL_BLEND) pose = Pose.lerp(hang(pullStart), pose, pt / PULL_BLEND);
        } else if (t < rise) {
            double u = smooth(t / rise);
            double[] hang0 = clips.hang().sample(0);
            double up = lerp(plan.startY() - plan.topY(), hang0[Pose.UP], u);
            double gap = lerp(plan.startGap(), hang0[Pose.GAP], u);
            double blend = Math.min(STRIDE_BLEND, rise);
            pose = Pose.lerp(LadderStride.pose(plan.topY() + up), hang0, smooth((t - (rise - blend)) / blend));
            pose[Pose.UP] = up;
            pose[Pose.GAP] = gap;
            lateral = lerp(plan.startLateral(), plan.lateral(), u);
        } else {
            pose = hang(t);
        }
        double gap = pose[Pose.GAP];
        return new Frame(pose, plan.x(gap, lateral), plan.topY() + pose[Pose.UP], plan.z(gap, lateral));
    }

    private double[] hang(double t) {
        return clips.hang().sample(Math.max(0, t - rise));
    }

    private static double lerp(double a, double b, double w) {
        return a + (b - a) * w;
    }

    private static double smooth(double u) {
        u = Math.max(0, Math.min(1, u));
        return u * u * (3 - 2 * u);
    }
}
