package com.paulorchard.islandcraft.movementofarrakis.client;

import com.paulorchard.islandcraft.movementofarrakis.ClimbWorld;
import com.paulorchard.islandcraft.movementofarrakis.MovementConfig;
import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.api.ClimbMove;
import com.paulorchard.islandcraft.movementofarrakis.api.ClimbMoveEvent;
import com.paulorchard.islandcraft.movementofarrakis.core.ClimbPlan;
import com.paulorchard.islandcraft.movementofarrakis.core.ClimbTimeline;
import com.paulorchard.islandcraft.movementofarrakis.core.Clips;
import com.paulorchard.islandcraft.movementofarrakis.core.LedgeCheck;
import com.paulorchard.islandcraft.movementofarrakis.core.PullGate;
import com.paulorchard.islandcraft.movementofarrakis.net.ActionPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.ClimbPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.GrabPayload;
import com.paulorchard.islandcraft.movementofarrakis.net.SettingsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/** Predicts and drives the local player's climb, and plays the climbs of other players. */
@EventBusSubscriber(modid = MovementOfArrakis.MOD_ID, value = Dist.CLIENT)
public final class ClientClimbs {
    private static final Map<Integer, ClientClimb> OTHERS = new HashMap<>();
    private static @Nullable ClientClimb own;
    /** The player object the own climb belongs to; respawn and dimension change replace it. */
    private static @Nullable LocalPlayer owner;

    private static float slow = 1.0F;
    private static boolean debug;
    private static boolean jumpWasDown;
    private static boolean sneakWasDown;
    /** The jump key stays swallowed until released, so a held press does nothing more. */
    private static boolean swallowJump;

    private ClientClimbs() {}

    static @Nullable ClientClimb climbOf(int entityId) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.getId() == entityId) return owner == player ? own : null;
        return OTHERS.get(entityId);
    }

    /** The local player's climb while it is running, else null. */
    static @Nullable ClientClimb ownClimb() {
        return own != null && owner == Minecraft.getInstance().player ? own : null;
    }

    static boolean isOwnClimbing(Player player) {
        return own != null && owner == player;
    }

    /**
     * HIGH, so that a mod which blocks ordinary jumps by editing the input at NORMAL or lower runs after
     * this has seen the press.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void input(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) return;
        Input keys = event.getInput().keyPresses;
        boolean jumpPressed = keys.jump() && !jumpWasDown;
        boolean sneakPressed = keys.shift() && !sneakWasDown;
        jumpWasDown = keys.jump();
        sneakWasDown = keys.shift();
        if (!keys.jump()) swallowJump = false;
        if (own != null && owner != player) {
            clearOwn();
            FirstPersonView.clear();
        }

        if (own == null) {
            if (jumpPressed) tryGrab(player);
        } else if (sneakPressed && !own.timeline.direct()) {
            ClientPacketDistributor.sendToServer(new ActionPayload(false));
            release(player);
            swallowJump = keys.jump();
        } else if (jumpPressed && own.pullStart < 0) {
            own.pullQueued = true;
        }

        if (own != null) {
            event.getInput().keyPresses = Input.EMPTY;
        } else if (swallowJump) {
            event.getInput().keyPresses = new Input(keys.forward(), keys.backward(), keys.left(), keys.right(),
                    false, keys.shift(), keys.sprint());
        }
    }

    private static void tryGrab(LocalPlayer player) {
        int dir = ClimbPlan.dirFromYaw(player.getYRot());
        double x = player.getX(), y = player.getY(), z = player.getZ();
        LedgeCheck.Result result = ClimbWorld.check(player, x, y, z, dir);
        String refusal = ClimbWorld.stateRefusal(player);
        if (refusal == null && !player.onGround()) refusal = "not on the ground";
        if (refusal == null && !result.ok()) refusal = result.fail().text;
        float lead = refusal == null ? MovementConfig.directLead(result.height()) : -1;
        // Last gate. A refused press is left alone, so it jumps as it would with no ledge there.
        if (refusal == null && !allowed(player, lead >= 0 ? ClimbMove.DIRECT_CLIMB : ClimbMove.GRAB)) {
            refusal = "refused by another mod";
        }

        if (debug && result.fail() != LedgeCheck.Fail.NO_WALL) {
            String height = Double.isNaN(result.height()) ? "" : String.format(Locale.ROOT, " (height %.3f)", result.height());
            String outcome = refusal != null ? "no grab: " + refusal : lead >= 0 ? "grab: direct climb" : "grab: hang";
            say(player, outcome + height);
        }
        if (refusal != null) return;

        ClientClimb c = new ClientClimb(new ClimbTimeline(result.plan(), Clips.get(),
                MovementConfig.RISE_SECONDS.get().floatValue(), lead), slow, 0);
        if (c.timeline.direct()) c.pullStart = 0; // already on the way up: no second press
        own = c;
        owner = player;
        swallowJump = true;
        ClimbWorld.hold(player, result.plan().yaw());
        ClientPacketDistributor.sendToServer(new GrabPayload(x, y, z, dir));
    }

    private static boolean allowed(LocalPlayer player, ClimbMove move) {
        return !NeoForge.EVENT_BUS.post(new ClimbMoveEvent.Check(player, move)).isCanceled();
    }

    private static void say(Player player, String line) {
        MovementOfArrakis.LOGGER.info("[debug] {}", line);
        player.sendSystemMessage(Component.literal("[arrakis-movement] " + line));
    }

    /** Runs at the end of the player's own tick, before the position is sent to the server. */
    @SubscribeEvent
    static void playerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || own == null || player != owner) return;
        ClientClimb c = own;
        if (!player.isAlive() || player.isSpectator() || player.getAbilities().flying || player.isPassenger()) {
            release(player);
            return;
        }
        double rise = c.timeline.rise();
        // Pressed during the rise: start exactly as the hang is reached. Pressed in the hang: start now.
        PullGate.Outcome pull = PullGate.decide(c.pullQueued, c.pullStart >= 0, c.time(c.ticks + 1), rise,
                () -> {
                    // Something may have been placed on top since the grab.
                    ClimbTimeline.Frame end = c.timeline.sample(c.timeline.endTime(rise), rise);
                    return ClimbWorld.fits(player, new Vec3(end.x(), end.y(), end.z()));
                },
                () -> allowed(player, ClimbMove.PULL_UP));
        switch (pull) {
            case START -> {
                c.pullStart = Math.max(rise, c.time(c.ticks));
                ClientPacketDistributor.sendToServer(new ActionPayload(true));
            }
            case NO_ROOM, REFUSED -> {
                c.pullQueued = false; // keep hanging
                if (debug) say(player, pull == PullGate.Outcome.NO_ROOM
                        ? "no pull-up: no room to stand on top" : "no pull-up: refused by another mod");
            }
            case WAIT -> {}
        }
        c.ticks++;
        // One tick past the end, so the last interpolated frames are still posed.
        if (c.pullStart >= 0 && c.time(c.ticks - 1) >= c.timeline.endTime(c.pullStart)) {
            ClimbTimeline.Frame end = c.timeline.sample(c.timeline.endTime(c.pullStart), c.pullStart);
            player.setPos(end.x(), end.y(), end.z());
            clearOwn();
            FirstPersonView.fadeOut(); // nothing left to fade unless the settings were changed
            ClimbWorld.letGo(player);
            player.setOnGround(true);
            return;
        }
        ClimbTimeline.Frame frame = c.timeline.sample(c.time(c.ticks), c.pullStart);
        ClimbWorld.hold(player, c.timeline.plan().yaw());
        player.setPos(frame.x(), frame.y(), frame.z());
    }

    private static void release(LocalPlayer player) {
        if (own == null) return;
        ClimbPlan plan = own.timeline.plan();
        clearOwn();
        if (player.isAlive()) FirstPersonView.fadeOut();
        else FirstPersonView.clear();
        ClimbWorld.moveClear(player, plan);
        ClimbWorld.letGo(player);
    }

    private static void clearOwn() {
        own = null;
        owner = null;
    }

    static void onClimb(ClimbPayload msg, IPayloadContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        if (msg.entityId() == player.getId()) {
            if (own == null || owner != player) return; // we predict our own climb; late messages are ignored
            switch (msg.kind()) {
                case RELEASED -> release(player);
                case TELEPORTED -> {
                    clearOwn();
                    FirstPersonView.clear();
                    ClimbWorld.letGo(player);
                }
                case REFUSED -> {
                    clearOwn();
                    FirstPersonView.fadeOut();
                    ClimbWorld.letGo(player);
                    player.setPos(msg.plan().startX(), msg.plan().startY(), msg.plan().startZ());
                    if (debug) say(player, "the server refused the grab");
                }
                case STATE, FINISHED -> {}
            }
            return;
        }
        switch (msg.kind()) {
            case STATE -> {
                ClientClimb c = OTHERS.get(msg.entityId());
                if (c == null || !c.timeline.plan().equals(msg.plan())) {
                    c = new ClientClimb(new ClimbTimeline(msg.plan(), Clips.get(), msg.rise(), msg.lead()),
                            msg.slow(), msg.time());
                    c.pullStart = msg.pullStart(); // may already be pulling if we started watching late
                    OTHERS.put(msg.entityId(), c);
                } else if (msg.pullStart() >= 0 && c.pullStart < 0) {
                    // Restart the local clock at the pull-up, so it plays from its first key.
                    c.offset = msg.pullStart();
                    c.ticks = 0;
                    c.pullStart = msg.pullStart();
                }
            }
            case FINISHED -> {
                ClientClimb c = OTHERS.get(msg.entityId());
                if (c != null) c.finishedTicks = 0;
            }
            case RELEASED, TELEPORTED, REFUSED -> OTHERS.remove(msg.entityId());
        }
    }

    static void onSettings(SettingsPayload msg, IPayloadContext ctx) {
        slow = msg.slow();
        debug = msg.debug();
    }

    @SubscribeEvent
    static void clientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        Iterator<Map.Entry<Integer, ClientClimb>> it = OTHERS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, ClientClimb> e = it.next();
            ClientClimb c = e.getValue();
            c.ticks++;
            if (c.finishedTicks >= 0) c.finishedTicks++;
            // Hold the end position a moment while the entity's own interpolation catches up.
            boolean done = c.pullStart >= 0 && c.time(c.ticks - 10) >= c.timeline.endTime(c.pullStart);
            if (done || c.finishedTicks > 40 || mc.level.getEntity(e.getKey()) == null) it.remove();
        }
    }

    @SubscribeEvent
    static void renderHand(RenderHandEvent event) {
        if (own != null && ClientConfig.hands().hidesVanillaHands()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void loggedIn(ClientPlayerNetworkEvent.LoggingIn event) {
        ClientConfig.report();
    }

    @SubscribeEvent
    static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clearOwn();
        FirstPersonView.clear();
        OTHERS.clear();
        slow = 1.0F;
        debug = false;
        swallowJump = false;
    }
}
