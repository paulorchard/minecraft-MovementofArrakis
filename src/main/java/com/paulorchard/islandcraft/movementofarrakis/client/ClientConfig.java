package com.paulorchard.islandcraft.movementofarrakis.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** This player's own preferences. Read live, so changes need no restart. */
public final class ClientConfig {
    /** What the first-person view shows during a climb. */
    public enum Hands {
        /** Empty hands, and this client reports its own player as climbing, for animation mods to react to. */
        climbing,
        /** Hands and held items as vanilla draws them. */
        vanilla,
        /** No hands. */
        hidden
    }

    static final ModConfigSpec SPEC;
    static final ModConfigSpec.EnumValue<Hands> FIRST_PERSON_HANDS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        FIRST_PERSON_HANDS = b.comment("First-person view during a climb: climbing, vanilla or hidden.")
                .defineEnum("FirstPersonHands", Hands.climbing);
        SPEC = b.build();
    }

    private ClientConfig() {}
}
