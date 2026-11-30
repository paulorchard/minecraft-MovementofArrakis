package com.paulorchard.islandcraft.movementofarrakis.core;

/**
 * Plays the rest of a jump forward with vanilla's air movement, to tell whether it will land on a ledge by
 * itself. Tried both with forward held and with nothing held, so that a jump which can still be steered onto
 * the ledge is left alone.
 */
public final class JumpPrediction {
    private static final double HALF_WIDTH = 0.3;
    private static final double HEIGHT = 1.8;
    /** Walking steps up this much, so landing this close below the top is as good as landing on it. */
    private static final double STEP_UP = 0.6;
    /** About the height of a plain jump. */
    private static final double JUMP = 1.25;
    private static final int MAX_TICKS = 100;

    /**
     * @param vx the next tick's movement, as vanilla holds it (blocks per tick), likewise vy and vz
     * @param ax what holding forward adds to the movement each tick, likewise az
     * @param gravity blocks per tick per tick
     * @param takeoffY the ground this jump (or fall) started from
     */
    public record State(double x, double y, double z, double vx, double vy, double vz, boolean onGround,
                        double ax, double az, double gravity, boolean slowFalling, double takeoffY) {}

    private JumpPrediction() {}

    /** Whether vanilla movement alone gets the player onto a ledge with this top. */
    public static boolean carries(LedgeCheck.Boxes boxes, State s, double top) {
        if (s.onGround()) return reaches(s.y(), s.takeoffY(), top);
        return reaches(landing(boxes, s, s.ax(), s.az(), top), s.takeoffY(), top)
                || reaches(landing(boxes, s, 0, 0, top), s.takeoffY(), top);
    }

    private static boolean reaches(double landing, double takeoff, double top) {
        if (landing >= top - STEP_UP - 1.0E-6) return true;
        // A jump up onto a step, from which the ledge is an ordinary jump away: stairs.
        return landing > takeoff + 0.5 && landing >= top - JUMP;
    }

    /** Feet height where this movement lands, or NaN if it drops well below the ledge first. */
    static double landing(LedgeCheck.Boxes boxes, State s, double ax, double az, double top) {
        double x = s.x(), y = s.y(), z = s.z(), vx = s.vx(), vy = s.vy(), vz = s.vz();
        for (int tick = 0; tick < MAX_TICKS; tick++) {
            vx += ax;
            vz += az;
            double my = clip(boxes, x, y, z, 1, vy);
            y += my;
            double mx, mz;
            if (Math.abs(vx) >= Math.abs(vz)) {
                mx = clip(boxes, x, y, z, 0, vx);
                x += mx;
                mz = clip(boxes, x, y, z, 2, vz);
                z += mz;
            } else {
                mz = clip(boxes, x, y, z, 2, vz);
                z += mz;
                mx = clip(boxes, x, y, z, 0, vx);
                x += mx;
            }
            if (mx != vx) vx = 0;
            if (mz != vz) vz = 0;
            if (my != vy) {
                if (vy < 0) return y;
                vy = 0;
            }
            double gravity = s.slowFalling() && vy <= 0 ? Math.min(s.gravity(), 0.01) : s.gravity();
            vy = (vy - gravity) * 0.98;
            vx *= 0.91;
            vz *= 0.91;
            if (vy < 0 && y < top - JUMP) break;
        }
        return Double.NaN;
    }

    /** How far the player's box can move along one axis (0 x, 1 y, 2 z). */
    private static double clip(LedgeCheck.Boxes boxes, double x, double y, double z, int axis, double d) {
        if (d == 0) return 0;
        double[] min = {x - HALF_WIDTH, y, z - HALF_WIDTH}, max = {x + HALF_WIDTH, y + HEIGHT, z + HALF_WIDTH};
        double[] lo = min.clone(), hi = max.clone();
        if (d > 0) hi[axis] += d;
        else lo[axis] += d;
        double allowed = d;
        for (Box b : boxes.in(new Box(lo[0], lo[1], lo[2], hi[0], hi[1], hi[2]))) {
            double[] bMin = {b.minX(), b.minY(), b.minZ()}, bMax = {b.maxX(), b.maxY(), b.maxZ()};
            boolean beside = false;
            for (int a = 0; a < 3; a++) {
                if (a != axis && (bMax[a] <= min[a] + 1.0E-7 || bMin[a] >= max[a] - 1.0E-7)) beside = true;
            }
            if (beside) continue;
            if (d > 0 && bMin[axis] >= max[axis] - 1.0E-7) allowed = Math.min(allowed, Math.max(0, bMin[axis] - max[axis]));
            if (d < 0 && bMax[axis] <= min[axis] + 1.0E-7) allowed = Math.max(allowed, Math.min(0, bMax[axis] - min[axis]));
        }
        return allowed;
    }
}
