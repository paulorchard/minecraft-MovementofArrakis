package com.paulorchard.islandcraft.movementofarrakis.core;

/**
 * The whole move as a function of clip time (seconds since the grab, at normal speed). Four kinds:
 *
 * <ul>
 * <li>Hang climb ({@code lead < 0}, no {@code air}): the rise clip, stretched to {@code rise} seconds, the hang
 * loop, then the pull-up from {@code pullStart}, which is negative until asked for and never earlier than
 * {@code rise}.</li>
 * <li>Direct climb ({@code lead >= 0}): the direct clip, with its part up to the Drive key stretched to
 * {@code lead} seconds. {@code pullStart} is 0 throughout.</li>
 * <li>Air catch into a hang: like a hang climb, but {@code rise} is the catch time, the body eases in from the
 * catch point and the limbs play the rise clip from its Reach key.</li>
 * <li>Going straight over from the air: the pull clip from its Crest key. {@code pullStart} is 0 throughout.</li>
 * </ul>
 *
 * <p>Limb, head and lean values are the clips' own. {@code up} and {@code gap} are fitted so that every climb
 * starts where the player really is; the plan's start is that point.
 */
public record ClimbTimeline(ClimbPlan plan, Clips clips, double rise, double lead, Air air) {
    private static final double RISE_BLEND = 0.08;
    private static final double AIR_BLEND = 0.1;
    private static final double PULL_BLEND = 0.08;
    private static final String DIRECT_KEY = "Drive";
    private static final String CATCH_KEY = "Reach";
    private static final String OVER_FROM_KEY = "Crest";
    private static final String OVER_FITTED_KEY = "Over";

    /**
     * How a climb that starts in the air begins.
     *
     * @param over straight over the top, without hanging
     * @param vUp the player's speed at the catch in blocks per second, upwards
     * @param vGap likewise away from the wall
     * @param vLateral likewise across the wall, along the world axis of {@link ClimbPlan#startLateral}
     * @param dip how far below the hang the body may swing
     */
    public record Air(boolean over, double vUp, double vGap, double vLateral, double dip) {
        /** From a velocity in world axes, in blocks per tick. */
        public static Air of(ClimbPlan plan, boolean over, double vx, double vy, double vz, double dip) {
            int sx = ClimbPlan.stepX(plan.dir()), sz = ClimbPlan.stepZ(plan.dir());
            double toward = vx * sx + vz * sz;
            double across = sx != 0 ? vz : vx;
            return new Air(over, vy * 20, -toward * 20, across * 20, dip);
        }
    }

    /**
     * A frame: the pose channels and where the player's feet are.
     *
     * @param blend negative normally. At the start of a climb it runs from 0 to 1: how far the model's parts
     *     have gone from whatever pose the model has to {@code pose}.
     */
    public record Frame(double[] pose, double x, double y, double z, double blend) {}

    public ClimbTimeline(ClimbPlan plan, Clips clips, double rise, double lead) {
        this(plan, clips, rise, lead, null);
    }

    /** True for the climbs that go all the way up at once: no hang, no second press, no letting go. */
    public boolean direct() {
        return lead >= 0 || over();
    }

    public boolean over() {
        return air != null && air.over();
    }

    /** The pull clip's time at the first frame of an over climb. */
    public double overFrom() {
        return clips.pull().keyTime(OVER_FROM_KEY);
    }

    public double endTime(double pullStart) {
        if (over()) return clips.pull().dur() - overFrom();
        if (direct()) return lead + clips.direct().dur() - clips.direct().keyTime(DIRECT_KEY);
        return pullStart + clips.pull().dur();
    }

    public Frame sample(double t, double pullStart) {
        if (over()) return overSample(Math.max(0, t));
        if (direct()) return directSample(t);
        double[] pose;
        double lateral = plan.lateral();
        double blend = -1;
        if (pullStart >= 0 && t >= pullStart) {
            double pt = t - pullStart;
            pose = clips.pull().sample(Math.min(pt, clips.pull().dur()));
            if (pt < PULL_BLEND) pose = Pose.lerp(hang(pullStart), pose, pt / PULL_BLEND);
        } else if (t < rise) {
            if (air != null) return catchSample(Math.max(0, t));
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

    private Frame catchSample(double t) {
        Clip clip = clips.rise();
        double from = clip.keyTime(CATCH_KEY);
        double u = t / rise;
        double[] pose = clip.sample(from + (clip.dur() - from) * u);
        double[] hang = clips.hang().sample(0);
        double startUp = plan.startY() - plan.topY();

        // Momentum carries on a little the way it was going, never wildly.
        double low = air.vUp() < 0 ? air.dip() : 0;
        double high = air.vUp() > 0 && startUp > hang[Pose.UP] ? AirCatch.DIP : 0;
        pose[Pose.UP] = CatchPath.ease(startUp, hang[Pose.UP], air.vUp() * rise, low, high, u);
        pose[Pose.GAP] = CatchPath.ease(plan.startGap(), hang[Pose.GAP], air.vGap() * rise, 0, 0, u);
        double lateral = CatchPath.ease(plan.startLateral(), plan.lateral(), air.vLateral() * rise, 0, 0, u);
        return blendedIn(pose, lateral, t, Math.min(AIR_BLEND, rise));
    }

    private Frame overSample(double t) {
        Clip pull = clips.pull();
        double from = overFrom();
        double[] pose = pull.sample(Math.min(from + t, pull.dur()));
        // What is left of the difference between where the player is and where the clip would be.
        double[] first = pull.sample(from);
        double fitTime = pull.keyTime(OVER_FITTED_KEY) - from;
        double w = 1 - smooth(t / fitTime);
        pose[Pose.UP] += (plan.startY() - plan.topY() - first[Pose.UP]) * w;
        pose[Pose.GAP] += (plan.startGap() - first[Pose.GAP]) * w;
        double lateral = lerp(plan.startLateral(), plan.lateral(), smooth(t / fitTime));
        return blendedIn(pose, lateral, t, AIR_BLEND);
    }

    /** A frame early in an air climb: limbs and lean come in from the pose the model had. */
    private Frame blendedIn(double[] pose, double lateral, double t, double blendTime) {
        if (t >= blendTime) return frame(pose, lateral, -1);
        double blend = smooth(t / blendTime);
        pose[Pose.LEAN] *= blend;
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
