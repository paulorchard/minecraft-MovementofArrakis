package com.paulorchard.islandcraft.movementofarrakis.core;

/** The tunable numbers of the first-person arms. Lengths in blocks, times in seconds, angles in degrees. */
public enum ArmSetting {
    camBack(0.25, 0, 1, "camera pull-back from the wall at full weight"),
    nod(34, 0, 60, "view dip in degrees"),
    spread(0.73, 0, 2, "distance between the hands"),
    handUp(0.03, -0.5, 0.5, "hand height above the lip"),
    handIn(0.05, -0.5, 0.5, "hand past the wall face"),
    thick(0.94, 0.2, 2, "arm thickness factor"),
    shoulderW(0.77, 0, 2, "shoulder width"),
    shoulderDrop(0.55, -0.5, 1.5, "shoulders below the eye"),
    shoulderBack(0.05, -0.5, 1, "shoulders behind the eye"),
    armLen(0.74, 0.2, 1.5, "arm length"),
    release(0.50, 0, 0.75, "pull-clip time the hands leave the lip"),
    releaseDur(0.15, 0.01, 0.75, "time the hands take to leave"),
    grabIn(0.15, 0.01, 1, "time the hands take to arrive at the end of the rise");

    public final double def;
    public final double min;
    public final double max;
    public final String comment;

    ArmSetting(double def, double min, double max, String comment) {
        this.def = def;
        this.min = min;
        this.max = max;
        this.comment = comment;
    }

    /** Where the current values come from. */
    @FunctionalInterface
    public interface Source {
        double get(ArmSetting setting);

        Source DEFAULTS = setting -> setting.def;
    }
}
