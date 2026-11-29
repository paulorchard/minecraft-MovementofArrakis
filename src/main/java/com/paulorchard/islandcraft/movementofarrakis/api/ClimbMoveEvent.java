package com.paulorchard.islandcraft.movementofarrakis.api;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * A player's climbing move, posted on {@code NeoForge.EVENT_BUS}. The player is {@link #getEntity()}.
 * Listen to {@link Check} or {@link Performed}; NeoForge does not allow listeners on this abstract class.
 */
public abstract class ClimbMoveEvent extends PlayerEvent {
    private final ClimbMove move;

    private ClimbMoveEvent(Player player, ClimbMove move) {
        super(player);
        this.move = move;
    }

    public ClimbMove getMove() {
        return move;
    }

    /**
     * May this player start this move? Cancel to refuse it. Posted after all of this mod's own refusals
     * have passed.
     *
     * <p>Posted on both sides: on the client for its own player's prediction, and on the server, which has
     * the authority. Use {@code getEntity().level().isClientSide()} to tell them apart, and answer the same
     * on both. It is only a question: the move may still be refused by another listener, so charge for a
     * move in {@link Performed}, not here.
     */
    public static final class Check extends ClimbMoveEvent implements ICancellableEvent {
        @ApiStatus.Internal
        public Check(Player player, ClimbMove move) {
            super(player, move);
        }
    }

    /** The server has accepted the move. Posted on the server only, exactly once per move that happens. */
    public static final class Performed extends ClimbMoveEvent {
        @ApiStatus.Internal
        public Performed(Player player, ClimbMove move) {
            super(player, move);
        }
    }
}
