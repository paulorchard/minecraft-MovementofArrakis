package com.paulorchard.islandcraft.movementofarrakis.server;

import com.paulorchard.islandcraft.movementofarrakis.ClimbWorld;
import com.paulorchard.islandcraft.movementofarrakis.MovementConfig;
import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.api.ClimbMove;
import com.paulorchard.islandcraft.movementofarrakis.api.ClimbMoveEvent;
import com.paulorchard.islandcraft.movementofarrakis.core.ClimbPlan;
import com.paulorchard.islandcraft.movementofarrakis.core.ClimbTimeline;
import com.paulorchard.islandcraft.movementofarrakis.core.Clips;
import com.paulorchard.islandcraft.movementofarrakis.core.LedgeCheck;
import com.paulorchard.islandcraft.movementofarrakis.net.ActionPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.ClimbPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.GrabPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.SettingsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server half of a climb. The client moves its own player along the path; the server decides whether
 * the climb may happen, suspends collision so those moves are accepted, and decides when it ends.
 */
public final class ServerClimbs {
    private static final int PULL_GRACE_TICKS = 100;
    private static final int RELEASE_MIN_TICKS = 5;
    private static final int RELEASE_MAX_TICKS = 20;

    private static final class Climb {
        ClimbTimeline timeline;
        ServerLevel level;
        BlockPos lip;
        List<AABB> lipShape;
        AABB envelope;
        Vec3 end;
        float slow;
        int ticks;
        int pullTick = -1;
        float pullStart = -1;

        float time() {
            return ticks * 0.05F * slow;
        }
    }

    private static final Map<UUID, Climb> CLIMBS = new HashMap<>();
    /** Players who just let go: collision stays off briefly so moves already in flight are not corrected. */
    private static final Map<UUID, Integer> RELEASING = new HashMap<>();
    private static final Set<UUID> DEBUG = new HashSet<>();
    private static float slow = 1.0F;

    private ServerClimbs() {}

    public static void onGrab(GrabPayload msg, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player) || CLIMBS.containsKey(player.getUUID())) return;
        int dir = Math.floorMod(msg.dir(), 4);
        String refusal = ClimbWorld.stateRefusal(player);
        LedgeCheck.Result result = null;
        if (refusal == null && !(player.position().distanceToSqr(msg.x(), msg.y(), msg.z()) <= 2.25)) {
            refusal = "start position too far from the server's";
        }
        if (refusal == null && !ClimbWorld.standsOnSomething(player, msg.x(), msg.y(), msg.z())) {
            refusal = "not on the ground";
        }
        if (refusal == null) {
            result = ClimbWorld.check(player, msg.x(), msg.y(), msg.z(), dir);
            if (!result.ok()) refusal = result.fail().text;
        }
        float lead = -1;
        ClimbMove move = ClimbMove.GRAB;
        if (refusal == null) {
            lead = MovementConfig.directLead(result.height());
            if (lead >= 0) move = ClimbMove.DIRECT_CLIMB;
            if (!allowed(player, move)) refusal = "refused by another mod"; // last gate
        }
        String name = player.getPlainTextName();
        if (refusal != null) {
            MovementOfArrakis.LOGGER.info("Grab refused for {}: {}", name, refusal);
            ClimbPlan none = new ClimbPlan(dir, 0, 0, 0, msg.x(), msg.y(), msg.z());
            PacketDistributor.sendToPlayer(player,
                    new ClimbPayload(player.getId(), ClimbPayload.Kind.REFUSED, none, 0, -1, 1, 0, -1));
            return;
        }

        ClimbPlan plan = result.plan();
        Climb c = new Climb();
        c.timeline = new ClimbTimeline(plan, Clips.get(), MovementConfig.RISE_SECONDS.get().floatValue(), lead);
        if (c.timeline.direct()) {
            // A direct climb is a pull-up from the first tick.
            c.pullTick = 0;
            c.pullStart = 0;
        }
        c.level = player.level();
        c.lip = ClimbWorld.lipPos(c.level, plan);
        c.lipShape = ClimbWorld.shapeAt(c.level, c.lip);
        c.slow = slow;
        c.envelope = envelope(c.timeline);
        double endPullStart = c.timeline.direct() ? 0 : c.timeline.rise();
        ClimbTimeline.Frame end = c.timeline.sample(c.timeline.endTime(endPullStart), endPullStart);
        c.end = new Vec3(end.x(), end.y(), end.z());
        RELEASING.remove(player.getUUID());
        CLIMBS.put(player.getUUID(), c);
        ClimbWorld.hold(player, plan.yaw());
        broadcast(player, c, ClimbPayload.Kind.STATE);
        MovementOfArrakis.LOGGER.info("Grab accepted for {}: {}, ledge {} high at {}", name,
                c.timeline.direct() ? "direct climb" : "hang",
                String.format(Locale.ROOT, "%.3f", result.height()), c.lip.toShortString());
        NeoForge.EVENT_BUS.post(new ClimbMoveEvent.Performed(player, move));
    }

    /** Asks other mods; with debug on, tells the player when one of them says no. */
    private static boolean allowed(ServerPlayer player, ClimbMove move) {
        if (!NeoForge.EVENT_BUS.post(new ClimbMoveEvent.Check(player, move)).isCanceled()) return true;
        if (DEBUG.contains(player.getUUID())) {
            player.sendSystemMessage(Component.literal("[arrakis-movement] server: another mod refused " + move));
        }
        return false;
    }

    public static boolean isClimbing(ServerPlayer player) {
        return CLIMBS.containsKey(player.getUUID());
    }

    public static void onAction(ActionPayload msg, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;
        Climb c = CLIMBS.get(player.getUUID());
        if (c == null) return;
        if (!msg.pull()) {
            if (c.timeline.direct()) return; // sneak does not interrupt a direct climb
            release(player, ClimbPayload.Kind.RELEASED, "let go");
        } else if (c.pullTick < 0 && !ClimbWorld.fits(player, c.end)) {
            release(player, ClimbPayload.Kind.RELEASED, "no room to stand on top any more");
        } else if (c.pullTick < 0 && !allowed(player, ClimbMove.PULL_UP)) {
            // The client asks first, so this is only reached if the two sides disagree.
            release(player, ClimbPayload.Kind.RELEASED, "pull-up refused by another mod");
        } else if (c.pullTick < 0) {
            c.pullTick = c.ticks;
            c.pullStart = Math.max((float) c.timeline.rise(), c.time());
            broadcast(player, c, ClimbPayload.Kind.STATE);
            MovementOfArrakis.LOGGER.info("Pull-up started for {}", player.getPlainTextName());
            NeoForge.EVENT_BUS.post(new ClimbMoveEvent.Performed(player, ClimbMove.PULL_UP));
        }
    }

    /** Where the path can take the player, with some slack. Anything outside is not a climb. */
    private static AABB envelope(ClimbTimeline t) {
        ClimbPlan p = t.plan();
        AABB box = new AABB(p.startX(), p.startY(), p.startZ(), p.startX(), p.startY(), p.startZ());
        double pullStart = t.direct() ? 0 : t.rise();
        for (double s = 0; s <= t.endTime(pullStart); s += 0.02) {
            ClimbTimeline.Frame f = t.sample(s, s >= pullStart ? pullStart : -1);
            box = box.minmax(new AABB(f.x(), f.y(), f.z(), f.x(), f.y(), f.z()));
        }
        return box.inflate(0.5);
    }

    /** End of each player tick, after vanilla has reset noPhysics and pose. */
    static void playerTick(ServerPlayer player) {
        Climb c = CLIMBS.get(player.getUUID());
        if (c != null) {
            ClimbWorld.hold(player, c.timeline.plan().yaw());
            player.connection.resetFlyingTicks();
        } else if (RELEASING.containsKey(player.getUUID())) {
            player.noPhysics = true;
            player.resetFallDistance();
        }
    }

    /** End of the server tick: positions are the ones the client sent. */
    static void serverTick(MinecraftServer server) {
        for (UUID id : new ArrayList<>(RELEASING.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            int ticks = RELEASING.merge(id, 1, Integer::sum);
            if (player == null) {
                RELEASING.remove(id);
            } else if (ticks >= RELEASE_MAX_TICKS || ticks >= RELEASE_MIN_TICKS && ClimbWorld.fits(player, player.position())) {
                RELEASING.remove(id);
                player.noPhysics = player.isSpectator();
            }
        }
        for (UUID id : new ArrayList<>(CLIMBS.keySet())) {
            Climb c = CLIMBS.get(id);
            if (c == null) continue;
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                CLIMBS.remove(id);
                continue;
            }
            c.ticks++;
            if (!player.isAlive()) {
                release(player, ClimbPayload.Kind.RELEASED, "died");
            } else if (player.level() != c.level) {
                release(player, ClimbPayload.Kind.TELEPORTED, "changed dimension");
            } else if (player.isSpectator() || player.getAbilities().flying || player.isPassenger()) {
                release(player, ClimbPayload.Kind.RELEASED, "spectator, flying or riding");
            } else if (!c.level.isLoaded(c.lip) || !ClimbWorld.shapeAt(c.level, c.lip).equals(c.lipShape)) {
                release(player, ClimbPayload.Kind.RELEASED, "lip block removed or changed shape");
            } else if (c.pullTick >= 0 && player.position().distanceToSqr(c.end) < 0.0025) {
                finish(player, c);
            } else if (c.pullTick >= 0
                    && c.ticks - c.pullTick > c.timeline.clips().pull().dur() * 20 / c.slow + PULL_GRACE_TICKS) {
                release(player, ClimbPayload.Kind.RELEASED, "pull-up timed out");
            } else if (!c.envelope.contains(player.position())) {
                // teleport() runs our mixin, which ends the climb.
                MovementOfArrakis.LOGGER.warn("{} left the climb path at {}", player.getPlainTextName(), player.position());
                ClimbPlan p = c.timeline.plan();
                player.connection.teleport(p.startX(), p.startY(), p.startZ(), player.getYRot(), player.getXRot());
            }
        }
    }

    private static void finish(ServerPlayer player, Climb c) {
        CLIMBS.remove(player.getUUID());
        ClimbWorld.letGo(player);
        player.setOnGround(true);
        broadcast(player, c, ClimbPayload.Kind.FINISHED);
        MovementOfArrakis.LOGGER.info("{} finished for {}", c.timeline.direct() ? "Direct climb" : "Pull-up",
                player.getPlainTextName());
    }

    static void release(ServerPlayer player, ClimbPayload.Kind kind, String why) {
        Climb c = CLIMBS.remove(player.getUUID());
        if (c == null) return;
        ClimbWorld.letGo(player);
        if (kind == ClimbPayload.Kind.RELEASED && player.isAlive()) {
            RELEASING.put(player.getUUID(), 0);
            player.noPhysics = true;
        }
        broadcast(player, c, kind);
        MovementOfArrakis.LOGGER.info("{} released from ledge: {}", player.getPlainTextName(), why);
    }

    /** Called by the teleport mixin. */
    public static void teleported(ServerPlayer player) {
        release(player, ClimbPayload.Kind.TELEPORTED, "teleported");
    }

    private static ClimbPayload payload(ServerPlayer player, Climb c, ClimbPayload.Kind kind) {
        return new ClimbPayload(player.getId(), kind, c.timeline.plan(), (float) c.timeline.rise(), (float) c.timeline.lead(), c.slow,
                c.time(), c.pullStart);
    }

    private static void broadcast(ServerPlayer player, Climb c, ClimbPayload.Kind kind) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload(player, c, kind));
    }

    static void startTracking(ServerPlayer watcher, ServerPlayer target) {
        Climb c = CLIMBS.get(target.getUUID());
        if (c != null) PacketDistributor.sendToPlayer(watcher, payload(target, c, ClimbPayload.Kind.STATE));
    }

    /** Logout or server stop: never save a player inside the lip. */
    static void drop(ServerPlayer player) {
        Climb c = CLIMBS.remove(player.getUUID());
        if (c != null) {
            ClimbWorld.moveClear(player, c.timeline.plan());
            ClimbWorld.letGo(player);
            broadcast(player, c, ClimbPayload.Kind.RELEASED);
        }
        RELEASING.remove(player.getUUID());
    }

    static void reset() {
        CLIMBS.clear();
        RELEASING.clear();
        DEBUG.clear();
        slow = 1.0F;
    }

    static void sendSettings(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SettingsPayload(slow, DEBUG.contains(player.getUUID())));
    }

    static boolean toggleDebug(ServerPlayer player) {
        boolean on = DEBUG.add(player.getUUID());
        if (!on) DEBUG.remove(player.getUUID());
        sendSettings(player);
        return on;
    }

    static void setSlow(MinecraftServer server, float factor) {
        slow = factor;
        server.getPlayerList().getPlayers().forEach(ServerClimbs::sendSettings);
    }
}
