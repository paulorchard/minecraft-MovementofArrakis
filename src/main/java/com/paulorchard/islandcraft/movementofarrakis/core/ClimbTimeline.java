package com.paulorchard.islandcraft.movementofarrakis.core;

/**
 * The whole move as a function of clip time (seconds since the grab, at normal speed). Two kinds:
 *
 * <ul>
 * <li>Hang climb ({@code lead < 0}): the rise clip, stretched to {@code rise} seconds, the hang loop, then the
 * pull-up from {@code pullStart}, which is negative until asked for and never earlier than {@code rise}.</li>
 * <li>Direct climb ({@code lead >= 0}): the direct clip, with its part up to the Drive key stretched to
 * {@code lead} seconds. {@code pullStart} is 0 throughout.</li>
 * </ul>
 *
 * <p>Limb, head and lean values are the clips' own. {@code up} and {@code gap} are scaled in the rise and in a
 * direct climb's lead-in, so that they start where the player really stands.
 */
public record ClimbTimeline(ClimbPlan plan, Clips clips, double rise, double lead) {
    private static final double RISE_BLEND = 0.08;
    private static final double PULL_BLEND = 0.08;
    private static final String DIRECT_KEY = "Drive";

    /**
     * A frame: the pose channels and where the player's feet are.
     *
     * @param blend negative normally. At the start of a climb it runs from 0 to 1: how far the model's parts
     *     have gone from whatever pose the model has to {@code pose}.
     */
    public record Frame(double[] pose, double x, double y, double z, double blend) {}

    public boolean direct() {
        return lead >= 0;
    }

    public double endTime(double pullStart) {
        if (direct()) return lead + clips.direct().dur() - clips.direct().keyTime(DIRECT_KEY);
        return pullStart + clips.pull().dur();
    }

    public Frame sample(double t, double pullStart) {
        if (direct()) return directSample(t);
        double[] pose;
        double lateral = plan.lateral();
        double blend = -1;
        if (pullStart >= 0 && t >= pullStart) {
            double pt = t - pullStart;
            pose = clips.pull().sample(Math.min(pt, clips.pull().dur()));
            if (pt < PULL_BLEND) pose = Pose.lerp(hang(pullStart), pose, pt / PULL_BLEND);
        } else if (t < rise) {
            Clip clip = clips.rise();
            pose = clip.sample(t / rise * clip.dur());
            // From the real start to the clip's last key, which is where the hang begins.
            fit(pose, clip.key(0), clip.key(clip.times().length - 1));
            lateral = lerp(plan.startLateral(), plan.lateral(), smooth(t / rise));
            double blendTime = Math.min(RISE_BLEND, rise);
            if (t < blendTime) blend = smooth(t / blendTime);
        } else {
            pose = hang(t);
        }
        return frame(pose, lateral, blend);
    }

    /** Everything the feet pass through, from the start position to the end. */
    public Box bounds() {
        double pullStart = direct() ? 0 : rise;
        double end = endTime(pullStart);
        double x0 = plan.startX(), y0 = plan.startY(), z0 = plan.startZ();
        double x1 = x0, y1 = y0, z1 = z0;
        for (int i = 0; ; i++) {
            double s = Math.min(i * 0.01, end);
            Frame f = sample(s, s >= pullStart ? pullStart : -1);
            x0 = Math.min(x0, f.x());
            y0 = Math.min(y0, f.y());
            z0 = Math.min(z0, f.z());
            x1 = Math.max(x1, f.x());
            y1 = Math.max(y1, f.y());
            z1 = Math.max(z1, f.z());
            if (s >= end) return new Box(x0, y0, z0, x1, y1, z1);
        }
    }

    private Frame directSample(double t) {
        Clip clip = clips.direct();
        int key = clip.keyIndex(DIRECT_KEY);
        double join = clip.times()[key];
        if (t >= lead) return frame(clip.sample(Math.min(join + (t - lead), clip.dur())), plan.lateral(), -1);
        double u = Math.max(0, t / lead);
        double[] pose = clip.sample(u * join);
        fit(pose, clip.key(0), clip.key(key));
        return frame(pose, lerp(plan.startLateral(), plan.lateral(), smooth(u)), smooth(u));
    }

    /**
     * Scales the body movement about {@code anchor}, so that the clip's {@code first} key lands on where the
     * player really started and the anchor stays where it is.
     */
    private void fit(double[] pose, double[] first, double[] anchor) {
        pose[Pose.UP] = scale(pose[Pose.UP], anchor[Pose.UP], first[Pose.UP], plan.startY() - plan.topY());
        pose[Pose.GAP] = scale(pose[Pose.GAP], anchor[Pose.GAP], first[Pose.GAP], plan.startGap());
    }

    private static double scale(double value, double anchor, double clipStart, double realStart) {
        return anchor + (value - anchor) * (realStart - anchor) / (clipStart - anchor);
    }

    private Frame frame(double[] pose, double lateral, double blend) {
        double gap = pose[Pose.GAP];
        return new Frame(pose, plan.x(gap, lateral), plan.topY() + pose[Pose.UP], plan.z(gap, lateral), blend);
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
