package com.paulorchard.islandcraft.movementofarrakis.net;

import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client asks to grab: where its feet were and which way it faced. The server redoes the whole check. */
public record GrabPayload(double x, double y, double z, int dir) implements CustomPacketPayload {
    public static final Type<GrabPayload> TYPE = new Type<>(MovementOfArrakis.id("grab"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GrabPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeDouble(p.x);
                buf.writeDouble(p.y);
                buf.writeDouble(p.z);
                buf.writeByte(p.dir);
            },
            buf -> new GrabPayload(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readByte()));

    @Override
    public Type<GrabPayload> type() {
        return TYPE;
    }
}
