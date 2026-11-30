package com.paulorchard.islandcraft.movementofarrakis.net;

import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.core.ClimbPlan;
import com.paulorchard.islandcraft.movementofarrakis.core.ClimbTimeline;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jspecify.annotations.Nullable;

/**
 * Server tells clients about a player's climb.
 *
 * @param rise seconds into the hang: the rise from the ground, or the catch from the air
 * @param lead lead-in seconds of a direct climb, or negative
 * @param time clip seconds already elapsed
 * @param pullStart clip time at which the pull-up began, or negative (0 for a climb without a hang)
 * @param air how a climb from the air begins, or null
 */
public record ClimbPayload(int entityId, Kind kind, ClimbPlan plan, float rise, float lead, float slow,
                           float time, float pullStart, ClimbTimeline.@Nullable Air air) implements CustomPacketPayload {
    public enum Kind {
        /** A climb is in progress (sent on grab, on pull-up and to players who start tracking). */
        STATE,
        /** The server saw the player arrive on top. */
        FINISHED,
        /** The server let go for the player: damage, lip changed, and so on. */
        RELEASED,
        /** The server teleported the player; do not move them. */
        TELEPORTED,
        /** The server refused the grab. */
        REFUSED
    }

    public static final Type<ClimbPayload> TYPE = new Type<>(MovementOfArrakis.id("climb"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClimbPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                buf.writeEnum(p.kind);
                buf.writeByte(p.plan.dir());
                buf.writeDouble(p.plan.face());
                buf.writeDouble(p.plan.lateral());
                buf.writeDouble(p.plan.topY());
                buf.writeDouble(p.plan.startX());
                buf.writeDouble(p.plan.startY());
                buf.writeDouble(p.plan.startZ());
                buf.writeFloat(p.rise);
                buf.writeFloat(p.lead);
                buf.writeFloat(p.slow);
                buf.writeFloat(p.time);
                buf.writeFloat(p.pullStart);
                buf.writeBoolean(p.air != null);
                if (p.air != null) {
                    buf.writeBoolean(p.air.over());
                    buf.writeDouble(p.air.vUp());
                    buf.writeDouble(p.air.vGap());
                    buf.writeDouble(p.air.vLateral());
                    buf.writeDouble(p.air.dip());
                }
            },
            buf -> new ClimbPayload(buf.readVarInt(), buf.readEnum(Kind.class),
                    new ClimbPlan(buf.readByte(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                            buf.readDouble(), buf.readDouble(), buf.readDouble()),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readBoolean()
                            ? new ClimbTimeline.Air(buf.readBoolean(), buf.readDouble(), buf.readDouble(),
                                    buf.readDouble(), buf.readDouble())
                            : null));

    @Override
    public Type<ClimbPayload> type() {
        return TYPE;
    }
}
