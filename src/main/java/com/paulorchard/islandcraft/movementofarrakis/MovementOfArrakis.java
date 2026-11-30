package com.paulorchard.islandcraft.movementofarrakis;

import com.paulorchard.islandcraft.movementofarrakis.core.Clips;
import com.paulorchard.islandcraft.movementofarrakis.net.ActionPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.CatchPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.ClimbPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.GrabPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.SettingsPayload;
import com.paulorchard.islandcraft.movementofarrakis.server.ServerClimbs;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(MovementOfArrakis.MOD_ID)
public final class MovementOfArrakis {
    public static final String MOD_ID = "islandcraft_movementofarrakis";
    public static final Logger LOGGER = LoggerFactory.getLogger("ArrakisMovement");

    public MovementOfArrakis(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, MovementConfig.SPEC);
        modBus.addListener(MovementOfArrakis::registerPayloads);
        // Server configs are loaded by now and not yet sent to any client.
        NeoForge.EVENT_BUS.addListener((ServerStartingEvent event) -> MovementConfig.upgrade());
        Clips clips = Clips.get(); // fail at start-up, not at the first grab, if the clip file is broken
        LOGGER.info("Loaded clips: rise {}s, hang {}s, pull-up {}s, direct {}s",
                clips.rise().dur(), clips.hang().dur(), clips.pull().dur(), clips.direct().dur());
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    /** Client-bound handlers are registered by the client entry point. */
    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("3");
        registrar.playToServer(GrabPayload.TYPE, GrabPayload.CODEC, ServerClimbs::onGrab);
        registrar.playToServer(CatchPayload.TYPE, CatchPayload.CODEC, ServerClimbs::onCatch);
        registrar.playToServer(ActionPayload.TYPE, ActionPayload.CODEC, ServerClimbs::onAction);
        registrar.playToClient(ClimbPayload.TYPE, ClimbPayload.CODEC);
        registrar.playToClient(SettingsPayload.TYPE, SettingsPayload.CODEC);
    }
}
