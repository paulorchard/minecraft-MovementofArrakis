package com.paulorchard.islandcraft.movementofarrakis.core;

import com.paulorchard.islandcraft.movementofarrakis.core.ArmSetting.Source;

/**
 * Where one first-person arm goes, in world coordinates, in a frame aligned to the wall.
 *
 * @param shoulder the point the arm points back towards
 * @param hand the hand end of the arm
 * @param axisX the arm model's +X in the world (the player's left)
 * @param axisY the arm model's +Y: from the shoulder towards the hand
 * @param axisZ the arm model's +Z
 */
public record ArmPlacement(double[] shoulder, double[] hand, double[] axisX, double[] axisY, double[] axisZ) {
    private static final double EYE = 1.62;
    private static final double REST_DOWN = 0.6;
    private static final double REST_FORWARD = 0.3;

    /**
     * @param px the player's drawn position (feet), likewise {@code py}, {@code pz}
     * @param w hand weight
     * @param side +1 right, -1 left
     */
    public static ArmPlacement of(double px, double py, double pz, ClimbPlan plan, double w, int side, Source s) {
        double[] forward = {ClimbPlan.stepX(plan.dir()), 0, ClimbPlan.stepZ(plan.dir())};
        double[] right = {-forward[2], 0, forward[0]};
        double[] player = {px, py, pz};

        double[] eye = add(add(player, new double[] {0, 1, 0}, EYE), forward, -s.get(ArmSetting.camBack) * w);
        double[] shoulder = add(eye, right, side * s.get(ArmSetting.shoulderW) / 2);
        shoulder = add(shoulder, new double[] {0, 1, 0}, -s.get(ArmSetting.shoulderDrop));
        shoulder = add(shoulder, forward, -s.get(ArmSetting.shoulderBack));

        double toFace = plan.startGap() + (plan.startX() - px) * forward[0] + (plan.startZ() - pz) * forward[2];
        double[] pinned = add(player, forward, toFace + s.get(ArmSetting.handIn));
        pinned = add(pinned, right, side * s.get(ArmSetting.spread) / 2);
        pinned[1] = plan.topY() + s.get(ArmSetting.handUp);

        double[] rest = add(add(shoulder, new double[] {0, 1, 0}, -REST_DOWN), forward, REST_FORWARD);
        double[] hand = new double[3];
        for (int i = 0; i < 3; i++) hand[i] = rest[i] + (pinned[i] - rest[i]) * w;

        double[] y = normalize(add(hand, shoulder, -1));
        double[] left = {-right[0], 0, -right[2]};
        double[] x = normalize(add(left, y, -dot(left, y)));
        return new ArmPlacement(shoulder, hand, x, y, cross(x, y));
    }

    private static double[] add(double[] a, double[] b, double scale) {
        return new double[] {a[0] + b[0] * scale, a[1] + b[1] * scale, a[2] + b[2] * scale};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] normalize(double[] a) {
        double length = Math.sqrt(dot(a, a));
        // Only reachable with extreme settings: point straight up.
        if (length < 1.0E-6) return new double[] {0, 1, 0};
        return new double[] {a[0] / length, a[1] / length, a[2] / length};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }
}
