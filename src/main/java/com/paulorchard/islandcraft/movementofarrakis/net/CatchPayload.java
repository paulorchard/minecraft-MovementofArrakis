package com.paulorchard.islandcraft.movementofarrakis.net;

import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client asks to catch a ledge from the air: the point of the catch, the facing, which kind, and the movement
 * of the last tick. Sent before that tick's position, so the server still holds the one before. It carries no
 * fall distance: the server uses its own.
 */
public record CatchPayload(double x, double y, double z, int dir, boolean over,
                           double vx, double vy, double vz) implements CustomPacketPayload {
    public static final Type<CatchPayload> TYPE = new Type<>(MovementOfArrakis.id("catch"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CatchPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeDouble(p.x);
                buf.writeDouble(p.y);
                buf.writeDouble(p.z);
                buf.writeByte(p.dir);
                buf.writeBoolean(p.over);
                buf.writeDouble(p.vx);
                buf.writeDouble(p.vy);
                buf.writeDouble(p.vz);
            },
            buf -> new CatchPayload(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readByte(),
                    buf.readBoolean(), buf.readDouble(), buf.readDouble(), buf.readDouble()));

    @Override
    public Type<CatchPayload> type() {
        return TYPE;
    }
}
