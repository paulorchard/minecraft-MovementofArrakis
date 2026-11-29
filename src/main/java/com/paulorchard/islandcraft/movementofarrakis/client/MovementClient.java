package com.paulorchard.islandcraft.movementofarrakis.client;

import com.paulorchard.islandcraft.movementofarrakis.ClimbState;
import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.core.HandsMode;
import com.paulorchard.islandcraft.movementofarrakis.net.ClimbPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.SettingsPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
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
        modBus.addListener(ArmRenderer::bake);
        ClimbState.clientQuery(ClientClimbs::isOwnClimbing);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(MovementClient::otherMods));
    }

    private static void otherMods() {
        if (ModList.get().isLoaded("punchy")) {
            PunchyCompat.register(() -> ClientClimbs.ownClimb() != null);
        }
        if (ModList.get().isLoaded("firstperson")) {
            FirstPersonModelCompat.register(
                    () -> ClientClimbs.ownClimb() != null && ClientConfig.hands() == HandsMode.arms);
        }
    }
}
