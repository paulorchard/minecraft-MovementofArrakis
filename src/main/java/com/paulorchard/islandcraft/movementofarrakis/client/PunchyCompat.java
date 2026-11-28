package com.paulorchard.islandcraft.movementofarrakis.client;

import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;

import java.util.function.BooleanSupplier;

/**
 * Asks Punchy! to step aside while a condition holds, through its publicly documented API
 * (https://wiki.punchymod.com/punchy/api), by name only. Used only when the mod {@code punchy} is loaded.
 */
final class PunchyCompat {
    private PunchyCompat() {}

    static void register(BooleanSupplier climbing) {
        try {
            Class<?> api = Class.forName("punchy.api.PunchyApi");
            int version;
            try {
                version = (int) api.getMethod("version").invoke(null);
            } catch (NoSuchMethodException e) {
                version = 1; // the documentation: version 1 has no version()
            }
            api.getMethod("disable", String.class, BooleanSupplier.class)
                    .invoke(null, MovementOfArrakis.MOD_ID, climbing);
            MovementOfArrakis.LOGGER.info("Punchy API version {}: asked it to step aside during climbs", version);
        } catch (Throwable e) {
            MovementOfArrakis.LOGGER.warn("Could not ask Punchy to step aside during climbs: {}", e.toString());
        }
    }
}
