package com.paulorchard.islandcraft.movementofarrakis.net;

import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client has started the pull-up ({@code pull} true), or let go. */
public record ActionPayload(boolean pull) implements CustomPacketPayload {
    public static final Type<ActionPayload> TYPE = new Type<>(MovementOfArrakis.id("action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeBoolean(p.pull),
            buf -> new ActionPayload(buf.readBoolean()));

    @Override
    public Type<ActionPayload> type() {
        return TYPE;
    }
}
