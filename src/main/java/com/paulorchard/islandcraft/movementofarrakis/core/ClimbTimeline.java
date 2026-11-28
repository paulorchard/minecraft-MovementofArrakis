package com.paulorchard.islandcraft.movementofarrakis.core;

/**
 * The whole move as a function of clip time (seconds since the grab, at normal speed). Two kinds:
 *
 * <ul>
 * <li>Hang climb ({@code lead < 0}): rise, hang, then the pull-up from {@code pullStart}, which is negative
 * until asked for and never earlier than {@code rise}.</li>
 * <li>Direct climb ({@code lead >= 0}): a lead-in of that length straight to the pull clip's Drive key,
 * then the rest of the pull clip. {@code pullStart} is 0 throughout.</li>
 * </ul>
 */
public record ClimbTimeline(ClimbPlan plan, Clips clips, double rise, double lead) {
    private static final double STRIDE_BLEND = 0.1;
    private static final double PULL_BLEND = 0.08;
    private static final String DIRECT_KEY = "Drive";

    /**
     * A frame: the pose channels and where the player's feet are.
     *
     * @param blend negative normally. In a direct climb's lead-in it runs from 0 to 1; the limb channels of
     *     {@code pose} are then the target (Drive), to be blended from whatever pose the model has with
     *     {@link Pose#approach} using {@code arrival}.
     * @param arrival per channel, the target's rate of change times the lead-in length
     */
    public record Frame(double[] pose, double x, double y, double z, double blend, double[] arrival) {}

    public boolean direct() {
        return lead >= 0;
    }

    public double endTime(double pullStart) {
        if (direct()) return lead + clips.pull().dur() - clips.pull().keyTime(DIRECT_KEY);
        return pullStart + clips.pull().dur();
    }

    public Frame sample(double t, double pullStart) {
        if (direct()) return directSample(t);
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
        return frame(pose, lateral, -1, null);
    }

    private Frame directSample(double t) {
        Clip pull = clips.pull();
        double join = pull.keyTime(DIRECT_KEY);
        if (t >= lead) {
            double pt = Math.min(join + (t - lead), pull.dur());
            return frame(pull.sample(pt), plan.lateral(), -1, null);
        }
        double u = Math.max(0, t / lead);
        int key = pull.keyIndex(DIRECT_KEY);
        double[] target = pull.key(key);
        double[] arrival = pull.keySlope(key);
        for (int c = 0; c < Pose.CHANNELS; c++) arrival[c] *= lead;

        // The body starts from where the player stands, and arrives at Drive moving as the clip does there.
        double[] pose = target.clone();
        pose[Pose.UP] = Pose.approach(plan.startY() - plan.topY(), target[Pose.UP], arrival[Pose.UP], u);
        pose[Pose.GAP] = Pose.approach(plan.startGap(), target[Pose.GAP], arrival[Pose.GAP], u);
        pose[Pose.LEAN] = Pose.approach(0, target[Pose.LEAN], arrival[Pose.LEAN], u);
        return frame(pose, lerp(plan.startLateral(), plan.lateral(), smooth(u)), u, arrival);
    }

    private Frame frame(double[] pose, double lateral, double blend, double[] arrival) {
        double gap = pose[Pose.GAP];
        return new Frame(pose, plan.x(gap, lateral), plan.topY() + pose[Pose.UP], plan.z(gap, lateral), blend, arrival);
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
