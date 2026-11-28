package com.paulorchard.islandcraft.movementofarrakis.client;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.core.ArmSetting;
import com.paulorchard.islandcraft.movementofarrakis.core.HandsMode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

import java.util.Locale;

/**
 * {@code /arrakis-movement hands} and {@code arms}, handled by the client. NeoForge passes the other
 * subcommands of the same root on to the server.
 */
@EventBusSubscriber(modid = MovementOfArrakis.MOD_ID, value = Dist.CLIENT)
public final class ClientCommands {
    private ClientCommands() {}

    @SubscribeEvent
    static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("arrakis-movement").then(hands()).then(arms()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> hands() {
        LiteralArgumentBuilder<CommandSourceStack> hands = Commands.literal("hands").executes(ctx -> {
            say(ctx.getSource(), "First-person hands: " + ClientConfig.hands());
            return 1;
        });
        for (HandsMode mode : HandsMode.values()) {
            hands.then(Commands.literal(mode.name()).executes(ctx -> {
                ClientConfig.setHands(mode);
                MovementOfArrakis.LOGGER.info("First-person hands set to {}", mode);
                say(ctx.getSource(), "First-person hands: " + mode);
                return 1;
            }));
        }
        return hands;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> arms() {
        LiteralArgumentBuilder<CommandSourceStack> arms = Commands.literal("arms").executes(ctx -> {
            for (ArmSetting s : ArmSetting.values()) say(ctx.getSource(), line(s) + " - " + s.comment);
            return 1;
        });
        arms.then(Commands.literal("reset").executes(ctx -> {
            ClientConfig.resetArms();
            MovementOfArrakis.LOGGER.info("First-person arm settings reset to defaults");
            say(ctx.getSource(), "Arm settings reset to defaults");
            return 1;
        }));
        for (ArmSetting s : ArmSetting.values()) {
            arms.then(Commands.literal(s.name())
                    .executes(ctx -> {
                        say(ctx.getSource(), line(s) + " - " + s.comment);
                        return 1;
                    })
                    .then(Commands.argument("value", DoubleArgumentType.doubleArg(s.min, s.max)).executes(ctx -> {
                        ClientConfig.setArm(s, DoubleArgumentType.getDouble(ctx, "value"));
                        MovementOfArrakis.LOGGER.info("First-person arm setting {}", line(s));
                        say(ctx.getSource(), line(s));
                        return 1;
                    })));
        }
        return arms;
    }

    private static String line(ArmSetting s) {
        return String.format(Locale.ROOT, "%s = %.3f (default %.3f, %.2f to %.2f)",
                s.name(), ClientConfig.arm(s), s.def, s.min, s.max);
    }

    private static void say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
    }
}
