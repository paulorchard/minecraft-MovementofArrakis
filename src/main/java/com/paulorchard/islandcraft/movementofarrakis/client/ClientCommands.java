package com.paulorchard.islandcraft.movementofarrakis.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.core.HandsMode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/**
 * {@code /arrakis-movement hands [mode]}, handled by the client. NeoForge passes the other subcommands of
 * the same root on to the server.
 */
@EventBusSubscriber(modid = MovementOfArrakis.MOD_ID, value = Dist.CLIENT)
public final class ClientCommands {
    private ClientCommands() {}

    @SubscribeEvent
    static void register(RegisterClientCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> hands = Commands.literal("hands").executes(ctx -> {
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "First-person hands: " + ClientConfig.hands().describe(ClientConfig.firstPersonModel())), false);
            return 1;
        });
        for (HandsMode mode : HandsMode.values()) {
            hands.then(Commands.literal(mode.name()).executes(ctx -> {
                ClientConfig.setHands(mode);
                String line = mode.describe(ClientConfig.firstPersonModel());
                MovementOfArrakis.LOGGER.info("First-person hands set to {}", line);
                ctx.getSource().sendSuccess(() -> Component.literal("First-person hands: " + line), false);
                return 1;
            }));
        }
        event.getDispatcher().register(Commands.literal("arrakis-movement").then(hands));
    }
}
