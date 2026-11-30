package com.paulorchard.islandcraft.movementofarrakis;

import com.paulorchard.islandcraft.movementofarrakis.core.AirCatch;
import com.paulorchard.islandcraft.movementofarrakis.core.ConfigUpgrade;
import com.paulorchard.islandcraft.movementofarrakis.core.LedgeCheck;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config; NeoForge syncs it to clients, so prediction and validation use the same numbers. */
public final class MovementConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.DoubleValue MIN_LEDGE_HEIGHT;
    public static final ModConfigSpec.DoubleValue MAX_LEDGE_HEIGHT;
    public static final ModConfigSpec.DoubleValue HANG_MIN_HEIGHT;
    public static final ModConfigSpec.DoubleValue GRAB_REACH;
    public static final ModConfigSpec.DoubleValue RISE_SECONDS;
    public static final ModConfigSpec.DoubleValue DIRECT_LEAD_SECONDS;
    public static final ModConfigSpec.BooleanValue AIR_CATCH;
    public static final ModConfigSpec.DoubleValue AIR_HANG_MIN_HEIGHT;
    public static final ModConfigSpec.DoubleValue AIR_MAX_HEIGHT;
    public static final ModConfigSpec.DoubleValue AIR_FALLING_MAX_HEIGHT;
    public static final ModConfigSpec.DoubleValue CATCH_SECONDS;
    public static final ModConfigSpec.DoubleValue AIR_OVER_MAX_FALL;
    public static final ModConfigSpec.DoubleValue FREE_CATCH_DISTANCE;
    public static final ModConfigSpec.DoubleValue CATCH_DAMAGE_FACTOR;
    private static final ModConfigSpec.IntValue CONFIG_VERSION;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("Ledge grabbing on or off.").define("Enabled", true);
        MIN_LEDGE_HEIGHT = b.comment("Lowest ledge top above the feet, in blocks.")
                .defineInRange("MinLedgeHeight", 1.9, 1.9, 8.0);
        MAX_LEDGE_HEIGHT = b.comment("Highest ledge top above the feet, in blocks.")
                .defineInRange("MaxLedgeHeight", 4.5, 1.9, 8.0);
        HANG_MIN_HEIGHT = b.comment("Ledges lower than this are climbed in one movement, without hanging.")
                .defineInRange("HangMinHeight", 2.5, 0.0, 9.0);
        GRAB_REACH = b.comment("Furthest the player's centre may be from the wall face, in blocks.")
                .defineInRange("GrabReach", 0.8, 0.3, 1.5);
        RISE_SECONDS = b.comment("Time to rise from the ground into the hang, in seconds.")
                .defineInRange("RiseSeconds", 0.3, 0.05, 2.0);
        DIRECT_LEAD_SECONDS = b.comment("Direct climb: time to get from standing into the push-up, in seconds.")
                .defineInRange("DirectLeadSeconds", 0.15, 0.05, 0.5);
        AIR_CATCH = b.comment("Catching a ledge in mid-air by holding jump. Heights below are the ledge top",
                "above the feet at the moment of the catch.").define("AirCatch", true);
        AIR_HANG_MIN_HEIGHT = b.comment("Lowest ledge caught into a hang. A lower one is gone straight over.")
                .defineInRange("AirHangMinHeight", 1.2, 0.2, 4.0);
        AIR_MAX_HEIGHT = b.comment("Highest ledge caught while moving up.")
                .defineInRange("AirMaxHeight", 3.75, 0.0, 8.0);
        AIR_FALLING_MAX_HEIGHT = b.comment("Highest ledge caught while falling.")
                .defineInRange("AirFallingMaxHeight", 2.3, 0.0, 8.0);
        CATCH_SECONDS = b.comment("Time to swing from the catch into the hang, in seconds.")
                .defineInRange("CatchSeconds", 0.15, 0.05, 1.0);
        AIR_OVER_MAX_FALL = b.comment("Furthest the player may have fallen and still go straight over.")
                .defineInRange("AirOverMaxFall", 1.5, 0.0, 6.0);
        FREE_CATCH_DISTANCE = b.comment("A catch after falling no further than this costs nothing.")
                .defineInRange("FreeCatchDistance", 6.0, 0.0, 512.0);
        CATCH_DAMAGE_FACTOR = b.comment("Part of the landing damage a later catch takes. A lethal fall stays lethal.")
                .defineInRange("CatchDamageFactor", 0.5, 0.0, 1.0);
        CONFIG_VERSION = b.comment("Used to update old files. Do not edit.")
                .defineInRange("ConfigVersion", 1, 1, ConfigUpgrade.VERSION);
        SPEC = b.build();
    }

    private MovementConfig() {}

    public static LedgeCheck.Params ledgeParams() {
        return new LedgeCheck.Params(MIN_LEDGE_HEIGHT.get(), MAX_LEDGE_HEIGHT.get(), GRAB_REACH.get());
    }

    public static AirCatch.Rules airRules() {
        return new AirCatch.Rules(AIR_HANG_MIN_HEIGHT.get(), AIR_MAX_HEIGHT.get(), AIR_FALLING_MAX_HEIGHT.get(),
                AIR_OVER_MAX_FALL.get(), GRAB_REACH.get());
    }

    /** Lead-in length for a ledge of this height, or -1 if it is climbed via the hang. */
    public static float directLead(double height) {
        return LedgeCheck.direct(height, HANG_MIN_HEIGHT.get()) ? DIRECT_LEAD_SECONDS.get().floatValue() : -1.0F;
    }

    /** New defaults do not overwrite an existing file, so move old default heights across once. */
    static void upgrade() {
        int from = CONFIG_VERSION.get();
        if (from >= ConfigUpgrade.VERSION) return;
        ConfigUpgrade.Heights h = ConfigUpgrade.heights(from, MIN_LEDGE_HEIGHT.get(), MAX_LEDGE_HEIGHT.get());
        MIN_LEDGE_HEIGHT.set(h.min());
        MAX_LEDGE_HEIGHT.set(h.max());
        CONFIG_VERSION.set(ConfigUpgrade.VERSION);
        SPEC.save();
        MovementOfArrakis.LOGGER.info("Updated server config to version {}: MinLedgeHeight={}, MaxLedgeHeight={}",
                ConfigUpgrade.VERSION, h.min(), h.max());
    }
}
