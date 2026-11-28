package com.paulorchard.islandcraft.movementofarrakis.net;

import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The command settings: playback speed (everyone) and debug lines (per player). */
public record SettingsPayload(float slow, boolean debug) implements CustomPacketPayload {
    public static final Type<SettingsPayload> TYPE = new Type<>(MovementOfArrakis.id("settings"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SettingsPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeFloat(p.slow);
                buf.writeBoolean(p.debug);
            },
            buf -> new SettingsPayload(buf.readFloat(), buf.readBoolean()));

    @Override
    public Type<SettingsPayload> type() {
        return TYPE;
    }
}
