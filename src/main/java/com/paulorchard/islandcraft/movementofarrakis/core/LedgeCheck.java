package com.paulorchard.islandcraft.movementofarrakis.core;

import java.util.List;

/** Looks for a grabbable ledge in front of a player, using only collision boxes. */
public final class LedgeCheck {
    /** Returns every block collision box that overlaps {@code area}. */
    @FunctionalInterface
    public interface Boxes {
        List<Box> in(Box area);
    }

    /** @param hangBelow how far below the lip the clear column must reach for a hang, or 0 not to ask */
    public record Params(double minHeight, double maxHeight, double reach, double hangBelow) {
        public Params(double minHeight, double maxHeight, double reach) {
            this(minHeight, maxHeight, reach, 0);
        }
    }

    public enum Fail {
        NONE("ok"),
        NO_WALL("no wall ahead"),
        UNDER_LIP("too close to or under the lip; step back"),
        HEIGHT("ledge height out of range"),
        NO_ROOM_ON_TOP("no room to stand on top"),
        NO_FOOTING("nothing to stand on at the top"),
        WAY_BLOCKED("something blocks the way up");

        public final String text;

        Fail(String text) {
            this.text = text;
        }
    }

    /** @param height ledge top above the feet, or NaN when no top was found */
    public record Result(Fail fail, double height, ClimbPlan plan) {
        public boolean ok() {
            return fail == Fail.NONE;
        }
    }

    private static final double HALF_WIDTH = 0.3;
    private static final double STAND_HEIGHT = 1.8;
    private static final double MIN_GAP = 0.29;
    private static final double EPS = 1.0E-4;
    /** How far behind the face the player ends up (the last pull-up key's gap is -0.55). */
    private static final double END_DEPTH = 0.55;
    /** Furthest gap on the path (0.38) plus half a player. */
    private static final double COLUMN_DEPTH = 0.68;

    private LedgeCheck() {}

    /** Whether a ledge of this height is climbed in one movement instead of via the hang. */
    public static boolean direct(double height, double hangMinHeight) {
        return height < hangMinHeight - EPS;
    }

    /** Local frame: depth runs forward from the player's centre, lateral is the world coordinate across. */
    private record Frame(Boxes boxes, int dir, double px, double pz) {
        boolean alongX() {
            return ClimbPlan.stepX(dir) != 0;
        }

        int sign() {
            return ClimbPlan.stepX(dir) + ClimbPlan.stepZ(dir);
        }

        double lateral() {
            return alongX() ? pz : px;
        }

        Box box(double d0, double d1, double l0, double l1, double y0, double y1) {
            double origin = alongX() ? px : pz;
            double a = origin + sign() * d0, b = origin + sign() * d1;
            double lo = Math.min(a, b), hi = Math.max(a, b);
            return alongX() ? new Box(lo, y0, l0, hi, y1, l1) : new Box(l0, y0, lo, l1, y1, hi);
        }

        /** Depth of the side of {@code b} that faces the player. */
        double near(Box b) {
            double origin = alongX() ? px : pz;
            double coord = alongX() ? (sign() > 0 ? b.minX() : b.maxX()) : (sign() > 0 ? b.minZ() : b.maxZ());
            return (coord - origin) * sign();
        }

        /** True if anything is inside the region (shrunk a little, so touching does not count). */
        boolean any(double d0, double d1, double l0, double l1, double y0, double y1) {
            if (d1 - d0 <= 2 * EPS || y1 - y0 <= 2 * EPS) return false;
            Box q = box(d0 + EPS, d1 - EPS, l0 + EPS, l1 - EPS, y0 + EPS, y1 - EPS);
            for (Box b : boxes.in(q)) {
                if (b.intersects(q)) return true;
            }
            return false;
        }
    }

    public static Result check(Boxes boxes, double px, double py, double pz, int dir, Params params) {
        Frame f = new Frame(boxes, dir, px, pz);
        double l = f.lateral();
        Box search = f.box(0, params.reach(), l - 0.001, l + 0.001, py + Math.min(0.5, params.minHeight() / 2),
                py + params.maxHeight() + 3.0);

        boolean wall = false, tooClose = false;
        double bestGap = Double.MAX_VALUE, bestTop = Double.MAX_VALUE;
        double otherGap = Double.MAX_VALUE, otherTop = Double.NaN;
        for (Box b : boxes.in(search)) {
            if (!b.intersects(search)) continue;
            double gap = f.near(b);
            if (gap > params.reach() + EPS) continue;
            if (gap < MIN_GAP) {
                tooClose = true;
                continue;
            }
            wall = true;
            double top = b.maxY();
            // Exposed top: nothing sits just above the front edge of this box.
            if (f.any(gap, gap + 0.05, l - 0.002, l + 0.002, top, top + 0.02)) continue;
            double height = top - py;
            if (height >= params.minHeight() - EPS && height <= params.maxHeight() + EPS) {
                if (gap < bestGap - EPS || (gap < bestGap + EPS && top < bestTop)) {
                    bestGap = gap;
                    bestTop = top;
                }
            } else if (gap < otherGap - EPS || (gap < otherGap + EPS && top < otherTop)) {
                otherGap = gap;
                otherTop = top;
            }
        }
        if (bestTop == Double.MAX_VALUE) {
            if (wall) return new Result(Fail.HEIGHT, otherTop - py, null);
            return new Result(tooClose ? Fail.UNDER_LIP : Fail.NO_WALL, Double.NaN, null);
        }

        // Keep the player where they are across the face; if that does not fit, move in from the block edge.
        double block = Math.floor(l);
        double centred = block + Math.max(HALF_WIDTH, Math.min(1 - HALF_WIDTH, l - block));
        Fail fail = room(f, py, bestGap, bestTop, l, params);
        double lateral = l;
        if (fail != Fail.NONE && Math.abs(centred - l) > EPS
                && room(f, py, bestGap, bestTop, centred, params) == Fail.NONE) {
            fail = Fail.NONE;
            lateral = centred;
        }
        if (fail != Fail.NONE) return new Result(fail, bestTop - py, null);

        double face = (f.alongX() ? px : pz) + f.sign() * bestGap;
        return new Result(Fail.NONE, bestTop - py, new ClimbPlan(dir, face, lateral, bestTop, px, py, pz));
    }

    /** Whether the body can swing {@code depth} below the hang position, {@code hangBelow} under the lip. */
    public static boolean clearBelow(Boxes boxes, ClimbPlan plan, double hangBelow, double depth) {
        Frame f = new Frame(boxes, plan.dir(), plan.startX(), plan.startZ());
        double gap = plan.startGap(), low = plan.topY() - hangBelow;
        return !f.any(gap - COLUMN_DEPTH, gap, plan.lateral() - HALF_WIDTH, plan.lateral() + HALF_WIDTH,
                low - depth, low);
    }

    private static Fail room(Frame f, double py, double gap, double top, double lat, Params params) {
        double l0 = lat - HALF_WIDTH, l1 = lat + HALF_WIDTH;
        double endNear = gap + END_DEPTH - HALF_WIDTH, endFar = gap + END_DEPTH + HALF_WIDTH;
        if (f.any(endNear, endFar, l0, l1, top, top + STAND_HEIGHT)) return Fail.NO_ROOM_ON_TOP;
        if (!f.any(endNear, endFar, l0, l1, top - 0.05, top)) return Fail.NO_FOOTING;
        // Over the lip.
        if (f.any(gap, endFar, l0, l1, top, top + 1.88)) return Fail.WAY_BLOCKED;
        // In front of the face, from the lowest point of the hang and pull to head height over the lip.
        // A catch from above the hang position comes down to it, so that must be clear too.
        double lowest = params.hangBelow() > 0 ? Math.min(py, top - params.hangBelow()) : py;
        if (f.any(gap - COLUMN_DEPTH, gap, l0, l1, Math.max(lowest, top - 1.9), top + 1.9)) return Fail.WAY_BLOCKED;
        // Where the player starts, upwards.
        double from = f.lateral();
        if (f.any(-HALF_WIDTH, Math.min(HALF_WIDTH, gap), Math.min(l0, from - HALF_WIDTH),
                Math.max(l1, from + HALF_WIDTH), py, top)) {
            return Fail.WAY_BLOCKED;
        }
        return Fail.NONE;
    }
}
