package com.paulorchard.islandcraft.movementofarrakis.core;

import java.util.function.DoublePredicate;

/**
 * Which ledge, if any, an airborne player catches. {@code h} is always the ledge top minus the feet at the
 * point being tested.
 */
public final class AirCatch {
    /** How far below the lip the hang puts the feet (the hang clip's first key). */
    public static final double HANG_UP = 1.82;
    /** A catch from a fall may swing this far below the hang. */
    public static final double DIP = 0.15;
    /** Closer to the top than this, the player is as good as on it. */
    public static final double OVER_MIN = 0.1;
    /** Spacing of the points tested along one tick's movement. */
    private static final double STEP = 0.1;
    private static final double EPS = 2.0E-4;

    public record Rules(double hangMin, double riseMax, double fallMax, double overMaxFall, double reach) {}

    public enum Type {
        RISING, FALLING, OVER
    }

    /**
     * @param plan starts at the catch point
     * @param fall distance fallen when the player is at the catch point
     * @param dip how far below the hang the body may swing
     */
    public record Hit(Type type, double height, double fall, ClimbPlan plan, double dip) {}

    /** @param refusal why a ledge in front was not caught, or null if there was a hit or no ledge at all */
    public record Result(Hit hit, String refusal, double refusedHeight) {
        private static final Result NOTHING = new Result(null, null, Double.NaN);
    }

    private AirCatch() {}

    /**
     * Tests one position.
     *
     * @param rising whether the player is moving up
     * @param fall distance fallen at this position
     * @param carried whether the player's own jump would put them on a ledge with this top
     */
    public static Result at(LedgeCheck.Boxes boxes, double x, double y, double z, int dir, boolean rising,
                            double fall, Rules rules, DoublePredicate carried) {
        double hangMax = rising ? rules.riseMax() : rules.fallMax();
        LedgeCheck.Result hang = null;
        if (hangMax >= rules.hangMin()) {
            hang = LedgeCheck.check(boxes, x, y, z, dir,
                    new LedgeCheck.Params(rules.hangMin(), hangMax, rules.reach(), HANG_UP));
            if (hang.ok() && !carried.test(hang.plan().topY())) {
                double dip = LedgeCheck.clearBelow(boxes, hang.plan(), HANG_UP, DIP) ? DIP : 0;
                Type type = rising ? Type.RISING : Type.FALLING;
                return new Result(new Hit(type, hang.height(), fall, hang.plan(), dip), null, Double.NaN);
            }
        }
        double overMax = rules.hangMin() - EPS;
        LedgeCheck.Result over = null;
        if (overMax > OVER_MIN + EPS) {
            over = LedgeCheck.check(boxes, x, y, z, dir,
                    new LedgeCheck.Params(OVER_MIN + EPS, overMax, rules.reach()));
            if (over.ok() && !carried.test(over.plan().topY()) && fall <= rules.overMaxFall()) {
                return new Result(new Hit(Type.OVER, over.height(), fall, over.plan(), 0), null, Double.NaN);
            }
        }

        // No catch. Say why, preferring a band in which there is a usable ledge.
        if (over != null && over.ok()) {
            String why = carried.test(over.plan().topY())
                    ? "the jump lands there by itself" : "fallen too far to go straight over";
            return new Result(null, why, over.height());
        }
        if (hang != null && hang.ok()) return new Result(null, "the jump lands there by itself", hang.height());
        LedgeCheck.Result closest = hang != null ? hang : over;
        if (closest != null && closest.fail() != LedgeCheck.Fail.NO_WALL) {
            return new Result(null, closest.fail().text, closest.height());
        }
        return Result.NOTHING;
    }

    /**
     * Tests the whole stretch travelled in one tick, in order, so that fast movement does not skip a ledge.
     * The first point that catches wins.
     *
     * @param from feet at the end of the previous tick, which is not tested again
     * @param to feet now
     * @param fallBefore distance fallen at {@code from}
     */
    public static Result sweep(LedgeCheck.Boxes boxes, double[] from, double[] to, int dir, double fallBefore,
                               Rules rules, DoublePredicate carried) {
        double dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2];
        int n = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dy), Math.max(Math.abs(dx), Math.abs(dz))) / STEP));
        boolean rising = dy > 1.0E-6;
        Result refused = Result.NOTHING;
        for (int i = 1; i <= n; i++) {
            double w = (double) i / n;
            double y = from[1] + dy * w;
            Result r = at(boxes, from[0] + dx * w, y, from[2] + dz * w, dir, rising,
                    fallBefore + Math.max(0, from[1] - y), rules, carried);
            if (r.hit() != null) return r;
            if (r.refusal() != null) refused = r;
        }
        return refused;
    }
}
