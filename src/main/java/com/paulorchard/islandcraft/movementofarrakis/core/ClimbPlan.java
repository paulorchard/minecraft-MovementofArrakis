package com.paulorchard.islandcraft.movementofarrakis.core;

/**
 * Everything needed to reproduce one climb on any side.
 *
 * @param dir 0 south (+Z), 1 west (-X), 2 north (-Z), 3 east (+X): the way the player faces
 * @param face world coordinate of the wall face along the facing axis
 * @param lateral world coordinate across the face while hanging and pulling
 * @param topY ledge top
 */
public record ClimbPlan(int dir, double face, double lateral, double topY,
                        double startX, double startY, double startZ) {
    public static int dirFromYaw(float yaw) {
        return Math.floorMod((int) Math.floor(yaw / 90.0 + 0.5), 4);
    }

    public static int stepX(int dir) {
        return dir == 1 ? -1 : dir == 3 ? 1 : 0;
    }

    public static int stepZ(int dir) {
        return dir == 0 ? 1 : dir == 2 ? -1 : 0;
    }

    public float yaw() {
        return dir * 90.0F;
    }

    private boolean alongX() {
        return stepX(dir) != 0;
    }

    private int sign() {
        return stepX(dir) + stepZ(dir);
    }

    public double startGap() {
        return (face - (alongX() ? startX : startZ)) * sign();
    }

    public double startLateral() {
        return alongX() ? startZ : startX;
    }

    public double x(double gap, double lat) {
        return alongX() ? face - sign() * gap : lat;
    }

    public double z(double gap, double lat) {
        return alongX() ? lat : face - sign() * gap;
    }
}
