package com.paulorchard.islandcraft.movementofarrakis.server;

import com.paulorchard.islandcraft.movementofarrakis.ClimbWorld;
import com.paulorchard.islandcraft.movementofarrakis.MovementConfig;
import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.api.ClimbMove;
import com.paulorchard.islandcraft.movementofarrakis.api.ClimbMoveEvent;
import com.paulorchard.islandcraft.movementofarrakis.core.AirCatch;
import com.paulorchard.islandcraft.movementofarrakis.core.Box;
import com.paulorchard.islandcraft.movementofarrakis.core.CatchDamage;
import com.paulorchard.islandcraft.movementofarrakis.core.ClimbPlan;
import com.paulorchard.islandcraft.movementofarrakis.core.ClimbTimeline;
import com.paulorchard.islandcraft.movementofarrakis.core.Clips;
import com.paulorchard.islandcraft.movementofarrakis.core.LedgeCheck;
import com.paulorchard.islandcraft.movementofarrakis.net.ActionPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.CatchPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.ClimbPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.GrabPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.SettingsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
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
    /** Slack on a claimed position, before allowing for speed. */
    private static final double TOLERANCE = 1.5;
    private static final int PATH_TICKS = 6;
    /** A little more than the fastest fall, in blocks per tick. */
    private static final double MAX_SPEED = 4.5;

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
        /** A catch into a hang that has not been paid for yet, or null. */
        @Nullable Debt debt;

        float time() {
            return ticks * 0.05F * slow;
        }
    }

    /** @param what the catch, for the log line */
    private record Debt(ServerPlayer player, double fall, String what) {}

    private static final Map<UUID, Climb> CLIMBS = new HashMap<>();
    /** Players who just let go: collision stays off briefly so moves already in flight are not corrected. */
    private static final Map<UUID, Integer> RELEASING = new HashMap<>();
    /** Debts of climbs that ended before the hands reached the lip; paid at the end of the server tick. */
    private static final List<Debt> DUE = new ArrayList<>();
    /** Where each player has been over the last few ticks. */
    private static final Map<UUID, Deque<Vec3>> PATHS = new HashMap<>();
    private static final Set<UUID> DEBUG = new HashSet<>();
    private static float slow = 1.0F;
    /** The player whose catch damage is being dealt right now. */
    private static @Nullable ServerPlayer paying;
    private static float paid;

    private ServerClimbs() {}

    public static void onGrab(GrabPayload msg, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player) || CLIMBS.containsKey(player.getUUID())) return;
        int dir = Math.floorMod(msg.dir(), 4);
        String refusal = ClimbWorld.stateRefusal(player);
        LedgeCheck.Result result = null;
        if (refusal == null && !(player.position().distanceToSqr(msg.x(), msg.y(), msg.z()) <= TOLERANCE * TOLERANCE)) {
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
            sendRefused(player, dir, msg.x(), msg.y(), msg.z());
            return;
        }

        Climb c = start(player, new ClimbTimeline(result.plan(), Clips.get(),
                MovementConfig.RISE_SECONDS.get().floatValue(), lead));
        broadcast(player, c, ClimbPayload.Kind.STATE);
        MovementOfArrakis.LOGGER.info("Grab accepted for {}: {}, ledge {} high at {}", name,
                c.timeline.direct() ? "direct climb" : "hang", number(result.height()), c.lip.toShortString());
        NeoForge.EVENT_BUS.post(new ClimbMoveEvent.Performed(player, move));
    }

    /** A catch from the air. Everything that matters is worked out from the server's own state. */
    public static void onCatch(CatchPayload msg, IPayloadContext ctx) {
        if (ctx.player() instanceof ServerPlayer player) tryCatch(player, msg);
    }

    private static void tryCatch(ServerPlayer player, CatchPayload msg) {
        int dir = Math.floorMod(msg.dir(), 4);
        Vec3 here = player.position();
        Vec3 point = new Vec3(msg.x(), msg.y(), msg.z());
        String refusal = CLIMBS.containsKey(player.getUUID()) ? "already climbing" : null;
        if (refusal == null && !MovementConfig.AIR_CATCH.get()) refusal = "air catching is disabled";
        if (refusal == null) refusal = ClimbWorld.stateRefusal(player);
        if (refusal == null && (player.onGround() || ClimbWorld.standsOnSomething(player, here.x, here.y, here.z))) {
            refusal = "not in the air";
        }
        if (refusal == null && !onPath(player, here, point)) refusal = "catch point too far from the server's path";

        // The point lies on the stretch from where the server has the player, so this is the way they move.
        boolean rising = point.y > here.y + 1.0E-6 && player.getKnownMovement().y > -0.1;
        double fall = player.fallDistance + Math.max(0, here.y - point.y);
        AirCatch.Hit hit = null;
        if (refusal == null) {
            AirCatch.Rules rules = MovementConfig.airRules();
            // For going over, look only at that band, with a little slack on the distance fallen.
            if (msg.over()) {
                rules = new AirCatch.Rules(rules.hangMin(), -1, -1, rules.overMaxFall() + 0.1, rules.reach());
            }
            AirCatch.Result result = AirCatch.at(ClimbWorld.boxes(player), point.x, point.y, point.z, dir, rising,
                    fall, rules, top -> false);
            hit = result.hit();
            if (hit == null) refusal = result.refusal() != null ? result.refusal() : "no ledge there";
            else if (msg.over() != (hit.type() == AirCatch.Type.OVER)) refusal = "a different kind of catch";
        }
        ClimbMove move = msg.over() ? ClimbMove.DIRECT_CLIMB : ClimbMove.GRAB;
        if (refusal == null && !allowed(player, move)) refusal = "refused by another mod";

        String name = player.getPlainTextName();
        if (refusal != null) {
            MovementOfArrakis.LOGGER.info("Catch refused for {}: {}", name, refusal);
            if (DEBUG.contains(player.getUUID())) say(player, "server refused the catch: " + refusal);
            Vec3 velocity = player.getKnownMovement();
            sendRefused(player, dir, point.x, point.y, point.z);
            // Put the client back where the server has it, still moving. The moves it has sent along its own
            // path are then ignored, and the fall distance stays as it is.
            player.connection.teleport(new PositionMoveRotation(player.position(), velocity, 0, 0),
                    EnumSet.of(Relative.Y_ROT, Relative.X_ROT));
            return;
        }

        ClimbPlan plan = hit.plan();
        ClimbTimeline.Air air = ClimbTimeline.Air.of(plan, msg.over(), speed(msg.vx()), speed(msg.vy()),
                speed(msg.vz()), hit.dip());
        Climb c = start(player, new ClimbTimeline(plan, Clips.get(),
                MovementConfig.CATCH_SECONDS.get().floatValue(), -1, air));
        String what = String.format(Locale.ROOT, "%s catch, h %.2f, fallen %.2f",
                hit.type().name().toLowerCase(Locale.ROOT), hit.height(), fall);
        if (msg.over()) report(player, what, 0);
        else c.debt = new Debt(player, fall, what);
        broadcast(player, c, ClimbPayload.Kind.STATE);
        MovementOfArrakis.LOGGER.info("Catch accepted for {}: {} at {}", name, what, c.lip.toShortString());
        NeoForge.EVENT_BUS.post(new ClimbMoveEvent.Performed(player, move));
    }

    private static double speed(double v) {
        return Double.isFinite(v) ? Math.max(-MAX_SPEED, Math.min(MAX_SPEED, v)) : 0;
    }

    /** Whether a claimed point is plausible, allowing more the faster the player has been moving. */
    private static boolean onPath(ServerPlayer player, Vec3 here, Vec3 point) {
        Vec3 known = player.getKnownMovement();
        double across = known.horizontalDistance(), down = Math.max(0, -known.y);
        Vec3 previous = null;
        for (Vec3 p : PATHS.getOrDefault(player.getUUID(), new ArrayDeque<>())) {
            if (previous != null) {
                across = Math.max(across, p.subtract(previous).horizontalDistance());
                down = Math.max(down, previous.y - p.y);
            }
            previous = p;
        }
        across = Math.min(across, MAX_SPEED);
        down = Math.min(down, MAX_SPEED);
        // Written so that a position that is not a number fails.
        return point.subtract(here).horizontalDistance() <= TOLERANCE + across
                && point.y - here.y <= TOLERANCE
                && here.y - point.y <= TOLERANCE + down;
    }

    private static Climb start(ServerPlayer player, ClimbTimeline timeline) {
        ClimbPlan plan = timeline.plan();
        Climb c = new Climb();
        c.timeline = timeline;
        if (timeline.direct()) {
            // A climb without a hang is a pull-up from the first tick.
            c.pullTick = 0;
            c.pullStart = 0;
        }
        c.level = player.level();
        c.lip = ClimbWorld.lipPos(c.level, plan);
        c.lipShape = ClimbWorld.shapeAt(c.level, c.lip);
        c.slow = slow;
        // From the air the server's position may still be behind the start of the path.
        c.envelope = envelope(timeline).minmax(new AABB(player.position(), player.position()).inflate(0.5));
        double endPullStart = timeline.direct() ? 0 : timeline.rise();
        ClimbTimeline.Frame end = timeline.sample(timeline.endTime(endPullStart), endPullStart);
        c.end = new Vec3(end.x(), end.y(), end.z());
        RELEASING.remove(player.getUUID());
        CLIMBS.put(player.getUUID(), c);
        ClimbWorld.hold(player, plan.yaw());
        return c;
    }

    private static void sendRefused(ServerPlayer player, int dir, double x, double y, double z) {
        ClimbPlan none = new ClimbPlan(dir, 0, 0, 0, x, y, z);
        PacketDistributor.sendToPlayer(player,
                new ClimbPayload(player.getId(), ClimbPayload.Kind.REFUSED, none, 0, -1, 1, 0, -1, null));
    }

    /** Asks other mods; with debug on, tells the player when one of them says no. */
    private static boolean allowed(ServerPlayer player, ClimbMove move) {
        if (!NeoForge.EVENT_BUS.post(new ClimbMoveEvent.Check(player, move)).isCanceled()) return true;
        if (DEBUG.contains(player.getUUID())) say(player, "server: another mod refused " + move);
        return false;
    }

    /** Takes the damage a catch owes, through vanilla's fall damage. */
    private static void pay(Debt debt) {
        ServerPlayer player = debt.player();
        if (!player.isAlive()) return;
        paid = 0;
        if (CatchDamage.costs(debt.fall(), MovementConfig.FREE_CATCH_DISTANCE.get())) {
            paying = player;
            try {
                player.causeFallDamage(debt.fall(), 1.0F, player.damageSources().fall());
            } finally {
                paying = null;
            }
        }
        report(player, debt.what(), paid);
    }

    /** After armour, enchantments, effects and other mods; before absorption. */
    static void catchDamage(LivingDamageEvent.Pre event) {
        if (paying == null || event.getEntity() != paying || !event.getSource().is(DamageTypes.FALL)) return;
        paid = CatchDamage.of(event.getNewDamage(), paying.getHealth() + paying.getAbsorptionAmount(),
                MovementConfig.CATCH_DAMAGE_FACTOR.get());
        event.setNewDamage(paid);
    }

    static boolean isPayingCatch(ServerPlayer player) {
        return paying == player;
    }

    private static void report(ServerPlayer player, String what, float damage) {
        String line = what + ", damage " + number(damage);
        MovementOfArrakis.LOGGER.info("{}: {}", player.getPlainTextName(), line);
        if (DEBUG.contains(player.getUUID())) say(player, line);
    }

    private static void say(ServerPlayer player, String line) {
        player.sendSystemMessage(Component.literal("[arrakis-movement] " + line));
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }

    public static boolean isClimbing(ServerPlayer player) {
        return CLIMBS.containsKey(player.getUUID());
    }

    public static void onAction(ActionPayload msg, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;
        Climb c = CLIMBS.get(player.getUUID());
        if (c == null) return;
        if (!msg.pull()) {
            if (c.timeline.direct()) return; // sneak does not interrupt a climb without a hang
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
        Box b = t.bounds();
        return new AABB(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()).inflate(0.5);
    }

    /** End of each player tick, after vanilla has reset noPhysics and pose. */
    static void playerTick(ServerPlayer player) {
        Deque<Vec3> path = PATHS.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        path.addLast(player.position());
        if (path.size() > PATH_TICKS) path.removeFirst();

        Climb c = CLIMBS.get(player.getUUID());
        if (c != null) {
            ClimbWorld.hold(player, c.timeline.plan().yaw());
            player.connection.resetFlyingTicks();
        } else if (RELEASING.containsKey(player.getUUID())) {
            // The fall distance is left alone: letting go of a high ledge starts an ordinary fall.
            player.noPhysics = true;
        }
    }

    /** End of the server tick: positions are the ones the client sent. */
    static void serverTick(MinecraftServer server) {
        if (!DUE.isEmpty()) {
            List<Debt> due = new ArrayList<>(DUE);
            DUE.clear();
            due.forEach(ServerClimbs::pay);
        }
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
            if (c.debt != null && c.time() >= (float) c.timeline.rise()) {
                // The hands are on the lip. This may kill.
                Debt debt = c.debt;
                c.debt = null;
                pay(debt);
                if (CLIMBS.get(id) != c) continue;
            }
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
        String what = c.timeline.over() ? "Climb over" : c.timeline.direct() ? "Direct climb" : "Pull-up";
        MovementOfArrakis.LOGGER.info("{} finished for {}", what, player.getPlainTextName());
    }

    static void release(ServerPlayer player, ClimbPayload.Kind kind, String why) {
        Climb c = CLIMBS.remove(player.getUUID());
        if (c == null) return;
        ClimbWorld.letGo(player);
        if (kind == ClimbPayload.Kind.RELEASED && player.isAlive()) {
            RELEASING.put(player.getUUID(), 0);
            player.noPhysics = true;
        }
        // Letting go never dodges a catch. Paid at the end of the tick: this may be inside a damage or
        // teleport call.
        if (c.debt != null) DUE.add(c.debt);
        broadcast(player, c, kind);
        MovementOfArrakis.LOGGER.info("{} released from ledge: {}", player.getPlainTextName(), why);
    }

    /** Called by the teleport mixin. */
    public static void teleported(ServerPlayer player) {
        release(player, ClimbPayload.Kind.TELEPORTED, "teleported");
    }

    private static ClimbPayload payload(ServerPlayer player, Climb c, ClimbPayload.Kind kind) {
        return new ClimbPayload(player.getId(), kind, c.timeline.plan(), (float) c.timeline.rise(),
                (float) c.timeline.lead(), c.slow, c.time(), c.pullStart, c.timeline.air());
    }

    private static void broadcast(ServerPlayer player, Climb c, ClimbPayload.Kind kind) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload(player, c, kind));
    }

    static void startTracking(ServerPlayer watcher, ServerPlayer target) {
        Climb c = CLIMBS.get(target.getUUID());
        if (c != null) PacketDistributor.sendToPlayer(watcher, payload(target, c, ClimbPayload.Kind.STATE));
    }

    /** Logout or server stop: never save a player inside the lip, or with a catch unpaid. */
    static void drop(ServerPlayer player) {
        Climb c = CLIMBS.remove(player.getUUID());
        if (c != null) {
            ClimbWorld.moveClear(player, c.timeline.plan());
            ClimbWorld.letGo(player);
            broadcast(player, c, ClimbPayload.Kind.RELEASED);
            if (c.debt != null) pay(c.debt);
        }
        for (Debt debt : new ArrayList<>(DUE)) {
            if (debt.player() == player) {
                DUE.remove(debt);
                pay(debt);
            }
        }
        RELEASING.remove(player.getUUID());
        PATHS.remove(player.getUUID());
    }

    static void reset() {
        CLIMBS.clear();
        RELEASING.clear();
        DUE.clear();
        PATHS.clear();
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
