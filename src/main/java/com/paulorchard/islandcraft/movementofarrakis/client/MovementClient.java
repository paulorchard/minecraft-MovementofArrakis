package com.paulorchard.islandcraft.movementofarrakis.client;

import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.net.ClimbPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.SettingsPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

@Mod(value = MovementOfArrakis.MOD_ID, dist = Dist.CLIENT)
public final class MovementClient {
    public MovementClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        modBus.addListener((RegisterClientPayloadHandlersEvent event) -> {
            event.register(ClimbPayload.TYPE, ClientClimbs::onClimb);
            event.register(SettingsPayload.TYPE, ClientClimbs::onSettings);
        });
        modBus.addListener((RegisterRenderStateModifiersEvent event) ->
                event.registerAvatarEntityModifier(new ClimbRenderModifier()));
    }
}
