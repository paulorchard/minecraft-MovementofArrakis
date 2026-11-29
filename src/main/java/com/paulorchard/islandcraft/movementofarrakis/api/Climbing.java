package com.paulorchard.islandcraft.movementofarrakis.api;

import com.paulorchard.islandcraft.movementofarrakis.ClimbState;
import net.minecraft.world.entity.player.Player;

/** Questions about climbs in progress. */
public final class Climbing {
    private Climbing() {}

    /**
     * Whether this player has a climb in progress: rising, hanging, pulling up or climbing directly.
     *
     * <p>On the server, true while the server has an accepted climb that has not ended. On a client, true
     * only for its own player's predicted climb; always false for other players. Call it from the thread of
     * the side the player belongs to.
     */
    public static boolean isClimbing(Player player) {
        return ClimbState.isClimbing(player);
    }
}
