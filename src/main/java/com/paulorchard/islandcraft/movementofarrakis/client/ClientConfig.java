package com.paulorchard.islandcraft.movementofarrakis.client;

import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.core.ArmSetting;
import com.paulorchard.islandcraft.movementofarrakis.core.HandsMode;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.EnumMap;
import java.util.Map;

/** This player's own preferences. Read live, so changes need no restart. */
public final class ClientConfig {
    static final ModConfigSpec SPEC;
    /** A string, so that values earlier versions saved are accepted rather than treated as a broken file. */
    private static final ModConfigSpec.ConfigValue<String> FIRST_PERSON_HANDS;
    private static final Map<ArmSetting, ModConfigSpec.DoubleValue> ARMS = new EnumMap<>(ArmSetting.class);

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        FIRST_PERSON_HANDS = b.comment("First-person view during a climb: arms, hidden or vanilla.")
                .define("FirstPersonHands", HandsMode.arms.name(),
                        value -> value instanceof String s && HandsMode.isSavable(s));
        b.comment("First-person arms. Also: /arrakis-movement arms <name> <value>").push("arms");
        for (ArmSetting s : ArmSetting.values()) {
            ARMS.put(s, b.comment(s.comment).defineInRange(s.name(), s.def, s.min, s.max));
        }
        b.pop();
        SPEC = b.build();
    }

    private ClientConfig() {}

    static HandsMode hands() {
        return HandsMode.parse(FIRST_PERSON_HANDS.get());
    }

    static void setHands(HandsMode mode) {
        FIRST_PERSON_HANDS.set(mode.name());
        FIRST_PERSON_HANDS.save();
    }

    static double arm(ArmSetting setting) {
        return ARMS.get(setting).get();
    }

    static void setArm(ArmSetting setting, double value) {
        ARMS.get(setting).set(value);
        ARMS.get(setting).save();
    }

    static void resetArms() {
        ARMS.forEach((setting, value) -> value.set(setting.def));
        SPEC.save();
    }

    /** On joining a world: rewrite a retired value, and log what is in effect. */
    static void report() {
        String saved = FIRST_PERSON_HANDS.get();
        boolean old = HandsMode.isOld(saved);
        if (old) setHands(HandsMode.arms);
        MovementOfArrakis.LOGGER.info("First-person hands: saved mode {}{}", hands(),
                old ? " (was " + saved + ", now removed)" : "");
    }
}
