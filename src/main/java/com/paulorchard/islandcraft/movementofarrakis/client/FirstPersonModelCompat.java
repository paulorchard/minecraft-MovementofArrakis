package com.paulorchard.islandcraft.movementofarrakis.client;

import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;

import java.lang.reflect.Proxy;
import java.util.function.BooleanSupplier;

/**
 * Suppresses First-person Model's body view while a condition holds, through its public API, by name only.
 * Its own on/off setting is not touched. Used only when the mod {@code firstperson} is loaded.
 */
final class FirstPersonModelCompat {
    private FirstPersonModelCompat() {}

    static void register(BooleanSupplier suppress) {
        try {
            Class<?> handlerType = Class.forName("dev.tr7zw.firstperson.api.ActivationHandler");
            Object handler = Proxy.newProxyInstance(handlerType.getClassLoader(), new Class<?>[] {handlerType},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "preventFirstperson" -> suppress.getAsBoolean();
                        case "equals" -> proxy == args[0];
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "toString" -> MovementOfArrakis.MOD_ID + " activation handler";
                        default -> null;
                    });
            Class.forName("dev.tr7zw.firstperson.api.FirstPersonAPI")
                    .getMethod("registerPlayerHandler", Object.class)
                    .invoke(null, handler);
            MovementOfArrakis.LOGGER.info("First-person Model: its view is suppressed during climbs in arms mode");
        } catch (Throwable e) {
            MovementOfArrakis.LOGGER.debug("First-person Model API not used: {}", e.toString());
        }
    }
}
