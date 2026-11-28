package com.paulorchard.islandcraft.movementofarrakis.client;

import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.core.HandsMode;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;

/** This player's own preferences. Read live, so changes need no restart. */
public final class ClientConfig {
    private static final String FIRST_PERSON_MODEL = "firstperson";

    static final ModConfigSpec SPEC;
    /** A string, so that the value 0.2.0 could save is accepted rather than treated as a broken file. */
    private static final ModConfigSpec.ConfigValue<String> FIRST_PERSON_HANDS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        FIRST_PERSON_HANDS = b.comment("First-person view during a climb: auto, hidden or vanilla.",
                        "auto hides the separate hands if First-person Model is installed, and is vanilla otherwise.")
                .define("FirstPersonHands", HandsMode.auto.name(),
                        value -> value instanceof String s && HandsMode.isSavable(s));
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

    static boolean firstPersonModel() {
        return ModList.get().isLoaded(FIRST_PERSON_MODEL);
    }

    /** On joining a world: rewrite a retired value, and log what is in effect. */
    static void report() {
        boolean old = HandsMode.isOld(FIRST_PERSON_HANDS.get());
        if (old) setHands(HandsMode.auto);
        MovementOfArrakis.LOGGER.info("First-person hands: saved mode {}{}", hands().describe(firstPersonModel()),
                old ? " (was climbing, now removed)" : "");
    }
}
