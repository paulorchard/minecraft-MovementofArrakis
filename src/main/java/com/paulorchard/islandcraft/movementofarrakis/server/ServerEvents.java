package com.paulorchard.islandcraft.movementofarrakis.server;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.net.ClimbPayload;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = MovementOfArrakis.MOD_ID)
public final class ServerEvents {
    private ServerEvents() {}

    @SubscribeEvent
    static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("arrakis-movement")
                .then(Commands.literal("debug").executes(ctx -> {
                    boolean on = ServerClimbs.toggleDebug(ctx.getSource().getPlayerOrException());
                    ctx.getSource().sendSuccess(() -> Component.literal("Arrakis movement debug " + (on ? "on" : "off")), false);
                    return 1;
                }))
                .then(Commands.literal("slow")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("factor", FloatArgumentType.floatArg(0.05F, 1.0F)).executes(ctx -> {
                            float factor = FloatArgumentType.getFloat(ctx, "factor");
                            ServerClimbs.setSlow(ctx.getSource().getServer(), factor);
                            ctx.getSource().sendSuccess(() -> Component.literal("Arrakis movement speed " + factor), true);
                            return 1;
                        }))));
    }

    @SubscribeEvent
    static void playerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) ServerClimbs.playerTick(player);
    }

    @SubscribeEvent
    static void serverTick(ServerTickEvent.Post event) {
        ServerClimbs.serverTick(event.getServer());
    }

    /** LOWEST: halve what is left after everyone else has had their say. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void damaging(LivingDamageEvent.Pre event) {
        ServerClimbs.catchDamage(event);
    }

    /** Any damage lets go, except the price of the catch itself. */
    @SubscribeEvent
    static void damaged(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !ServerClimbs.isPayingCatch(player)) {
            ServerClimbs.release(player, ClimbPayload.Kind.RELEASED, "took damage");
        }
    }

    @SubscribeEvent
    static void died(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerClimbs.release(player, ClimbPayload.Kind.RELEASED, "died");
        }
    }

    @SubscribeEvent
    static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerClimbs.release(player, ClimbPayload.Kind.TELEPORTED, "changed dimension");
        }
    }

    @SubscribeEvent
    static void loggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ServerClimbs.sendSettings(player);
    }

    @SubscribeEvent
    static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ServerClimbs.drop(player);
    }

    @SubscribeEvent
    static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof ServerPlayer target) {
            ServerClimbs.startTracking(watcher, target);
        }
    }

    @SubscribeEvent
    static void stopping(ServerStoppingEvent event) {
        event.getServer().getPlayerList().getPlayers().forEach(ServerClimbs::drop);
    }

    @SubscribeEvent
    static void stopped(ServerStoppedEvent event) {
        ServerClimbs.reset();
    }
}
