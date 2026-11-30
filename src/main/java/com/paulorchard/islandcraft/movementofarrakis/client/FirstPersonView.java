package com.paulorchard.islandcraft.movementofarrakis.client;

import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.core.ArmMotion;
import com.paulorchard.islandcraft.movementofarrakis.core.ArmPlacement;
import com.paulorchard.islandcraft.movementofarrakis.core.ArmSetting;
import com.paulorchard.islandcraft.movementofarrakis.core.ClimbPlan;
import com.paulorchard.islandcraft.movementofarrakis.core.HandsMode;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jspecify.annotations.Nullable;

/**
 * What the first-person camera and arms do this frame. Worked out when the camera is set up, then used
 * for the camera's position and, later in the same frame, for drawing the arms. Draws nothing into the
 * player's real rotation or position, so targeting is unchanged.
 */
@EventBusSubscriber(modid = MovementOfArrakis.MOD_ID, value = Dist.CLIENT)
public final class FirstPersonView {
    private static final double FADE_SECONDS = 0.1;
    /** As vanilla's third-person camera: keep this far from blocks. */
    private static final double MARGIN = 0.1;

    /** The two arms to draw this frame, or null. */
    private static ArmPlacement @Nullable [] arms;

    // The camera effect as last applied, and the fade after a climb that ended early.
    private static double back;
    private static double dip;
    private static Vec3 backwards = Vec3.ZERO;
    private static long fadeStart = -1;

    private FirstPersonView() {}

    static ArmPlacement @Nullable [] arms() {
        return arms;
    }

    /** The climb ended: bring the camera home over a moment. */
    static void fadeOut() {
        arms = null;
        if (back != 0 || dip != 0) fadeStart = System.nanoTime();
    }

    /** Teleport, death, respawn, logout: no easing. */
    static void clear() {
        arms = null;
        back = 0;
        dip = 0;
        fadeStart = -1;
    }

    @SubscribeEvent
    static void cameraAngles(ViewportEvent.ComputeCameraAngles event) {
        arms = null;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        Camera camera = event.getCamera();
        if (player == null || camera.entity() != player || !mc.options.getCameraType().isFirstPerson()) return;

        float partial = (float) event.getPartialTick();
        double fade = 1;
        ClientClimb c = ClientClimbs.ownClimb();
        if (c != null && ClientConfig.hands() == HandsMode.arms) {
            fadeStart = -1;
            double t = c.time(c.ticks - 1 + partial);
            double lead = c.timeline.lead();
            double join = c.timeline.clips().pull().keyTime("Drive");
            ArmSetting.Source settings = ClientConfig::arm;
            double w;
            if (c.timeline.over()) {
                // The pull clip from its Crest key: the same view as a climb that has no lead-in.
                lead = 0;
                join = c.timeline.overFrom();
                w = ArmMotion.overWeight(t, join, settings);
            } else if (c.timeline.air() != null) {
                w = ArmMotion.catchWeight(t, c.pullStart, c.timeline.rise(), settings);
            } else {
                w = ArmMotion.weight(t, c.pullStart, c.timeline.rise(), lead, join, settings);
            }
            ClimbPlan plan = c.timeline.plan();
            back = settings.get(ArmSetting.camBack) * w;
            dip = ArmMotion.dip(t, c.pullStart, lead, join, settings);
            backwards = new Vec3(-ClimbPlan.stepX(plan.dir()), 0, -ClimbPlan.stepZ(plan.dir()));
            if (w > 0.001) {
                double x = Mth.lerp((double) partial, player.xo, player.getX());
                double y = Mth.lerp((double) partial, player.yo, player.getY());
                double z = Mth.lerp((double) partial, player.zo, player.getZ());
                arms = new ArmPlacement[] {
                        ArmPlacement.of(x, y, z, plan, w, 1, settings),
                        ArmPlacement.of(x, y, z, plan, w, -1, settings)
                };
            }
        } else if (fadeStart >= 0) {
            fade = 1 - ArmMotion.smooth((System.nanoTime() - fadeStart) / (FADE_SECONDS * 1.0E9));
            if (fade <= 0) {
                clear();
                return;
            }
        } else {
            back = 0;
            dip = 0;
            return;
        }
        float pitch = event.getPitch();
        // Never past straight down.
        event.setPitch(Math.max(pitch, Math.min(90.0F, pitch + (float) (dip * fade))));
    }

    /** The camera position with the pull-back applied, shortened if there is a block behind. */
    public static Vec3 pullBack(Camera camera, Vec3 position) {
        Minecraft mc = Minecraft.getInstance();
        if (back <= 0 || mc.player == null || mc.level == null || camera.entity() != mc.player
                || !mc.options.getCameraType().isFirstPerson()) {
            return position;
        }
        double wanted = back;
        if (fadeStart >= 0) {
            wanted *= 1 - ArmMotion.smooth((System.nanoTime() - fadeStart) / (FADE_SECONDS * 1.0E9));
        }
        if (wanted <= 0) return position;

        // Four rays at the corners of the near plane, each travelling straight back.
        Vec3 side = new Vec3(-backwards.z, 0, backwards.x);
        double allowed = wanted;
        for (int i = 0; i < 4; i++) {
            Vec3 from = position.add(side.scale((i & 1) == 0 ? -MARGIN : MARGIN))
                    .add(0, (i & 2) == 0 ? -MARGIN : MARGIN, 0);
            Vec3 to = from.add(backwards.scale(wanted + MARGIN));
            HitResult hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() != HitResult.Type.MISS) {
                allowed = Math.min(allowed, Math.max(0, hit.getLocation().distanceTo(from) - MARGIN));
            }
        }
        return position.add(backwards.scale(allowed));
    }
}
