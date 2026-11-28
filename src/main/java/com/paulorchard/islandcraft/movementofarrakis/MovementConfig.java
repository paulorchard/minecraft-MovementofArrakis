package com.paulorchard.islandcraft.movementofarrakis;

import com.paulorchard.islandcraft.movementofarrakis.core.LedgeCheck;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config; NeoForge syncs it to clients, so prediction and validation use the same numbers. */
public final class MovementConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.DoubleValue MIN_LEDGE_HEIGHT;
    public static final ModConfigSpec.DoubleValue MAX_LEDGE_HEIGHT;
    public static final ModConfigSpec.DoubleValue GRAB_REACH;
    public static final ModConfigSpec.DoubleValue RISE_SECONDS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("Ledge grabbing on or off.").define("Enabled", true);
        MIN_LEDGE_HEIGHT = b.comment("Lowest ledge top above the feet, in blocks.")
                .defineInRange("MinLedgeHeight", 2.0, 1.9, 8.0);
        MAX_LEDGE_HEIGHT = b.comment("Highest ledge top above the feet, in blocks.")
                .defineInRange("MaxLedgeHeight", 4.0, 1.9, 8.0);
        GRAB_REACH = b.comment("Furthest the player's centre may be from the wall face, in blocks.")
                .defineInRange("GrabReach", 0.8, 0.3, 1.5);
        RISE_SECONDS = b.comment("Time to rise from the ground into the hang, in seconds.")
                .defineInRange("RiseSeconds", 0.3, 0.05, 2.0);
        SPEC = b.build();
    }

    private MovementConfig() {}

    public static LedgeCheck.Params ledgeParams() {
        return new LedgeCheck.Params(MIN_LEDGE_HEIGHT.get(), MAX_LEDGE_HEIGHT.get(), GRAB_REACH.get());
    }
}
