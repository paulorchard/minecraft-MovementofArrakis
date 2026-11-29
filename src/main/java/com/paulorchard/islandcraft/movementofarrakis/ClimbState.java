package com.paulorchard.islandcraft.movementofarrakis;

import com.paulorchard.islandcraft.movementofarrakis.server.ServerClimbs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.function.Predicate;

/** Answers "is this player climbing" for either side without loading client classes on a server. */
public final class ClimbState {
    private static Predicate<Player> client = player -> false;

    private ClimbState() {}

    /** Set by the client entry point. */
    public static void clientQuery(Predicate<Player> query) {
        client = query;
    }

    public static boolean isClimbing(Player player) {
        return player instanceof ServerPlayer server ? ServerClimbs.isClimbing(server) : client.test(player);
    }
}
