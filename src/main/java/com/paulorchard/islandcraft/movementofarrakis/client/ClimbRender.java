package com.paulorchard.islandcraft.movementofarrakis.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.core.ClimbTimeline;
import com.paulorchard.islandcraft.movementofarrakis.core.Pose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.context.ContextKey;
import org.jspecify.annotations.Nullable;

/** The pose carried on a render state, and how it is applied. Used by the client mixins. */
public final class ClimbRender {
    /** Hip height: 12 model pixels, at the player model's 0.9375 scale. */
    private static final float PIVOT = 12.0F / 16.0F * 0.9375F;

    static final ContextKey<ClimbTimeline.Frame> FRAME = new ContextKey<>(MovementOfArrakis.id("climb_frame"));

    /*
     * The pose the model had from vanilla alone, kept for a direct climb's lead-in. Filled at the end of
     * HumanoidModel.setupAnim, before other mods pose at the end of PlayerModel.setupAnim, so that their
     * poses (a ladder pose, since this player may report climbing) never leak into the blend.
     */
    private static final float[] VANILLA = new float[18];
    private static @Nullable HumanoidModel<?> vanillaOwner;

    private ClimbRender() {}

    /** Call at the end of HumanoidModel.setupAnim. */
    public static void applyBase(HumanoidModel<?> model, EntityRenderState state) {
        ClimbTimeline.Frame frame = state.getRenderData(FRAME);
        if (frame == null) return;
        if (frame.blend() >= 0) {
            ModelPart[] parts = parts(model);
            for (int i = 0; i < parts.length; i++) {
                VANILLA[i * 3] = parts[i].xRot;
                VANILLA[i * 3 + 1] = parts[i].yRot;
                VANILLA[i * 3 + 2] = parts[i].zRot;
            }
            vanillaOwner = model;
        }
        apply(model, frame);
    }

    /** Call at the end of PlayerModel.setupAnim: replaces whatever was posed since {@link #applyBase}. */
    public static void applyFinal(HumanoidModel<?> model, EntityRenderState state) {
        ClimbTimeline.Frame frame = state.getRenderData(FRAME);
        if (frame != null) apply(model, frame);
    }

    /** Sets absolute rotations. Outer skin layers are children of these parts. */
    private static void apply(HumanoidModel<?> model, ClimbTimeline.Frame frame) {
        ModelPart[] parts = parts(model);
        double[] pose = frame.pose();
        boolean blending = frame.blend() >= 0 && vanillaOwner == model;
        for (int i = 0; i < parts.length; i++) {
            float[] rot = new float[3];
            for (int a = 0; a < 3; a++) {
                int channel = Pose.HEAD + i * 3 + a;
                double radians = Math.toRadians(pose[channel]);
                if (blending) {
                    radians = Pose.approach(VANILLA[i * 3 + a], radians,
                            Math.toRadians(frame.arrival()[channel]), frame.blend());
                }
                rot[a] = (float) radians;
            }
            parts[i].resetPose();
            parts[i].setRotation(rot[0], rot[1], rot[2]);
        }
    }

    /** In the order of the pose channels. */
    private static ModelPart[] parts(HumanoidModel<?> m) {
        return new ModelPart[] {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
    }

    /** Called with the stack already turned to the body yaw, where the model faces -Z. */
    public static void applyLean(EntityRenderState state, PoseStack poseStack) {
        ClimbTimeline.Frame frame = state.getRenderData(FRAME);
        if (frame == null) return;
        poseStack.translate(0.0F, PIVOT, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees((float) -frame.pose()[Pose.LEAN]));
        poseStack.translate(0.0F, -PIVOT, 0.0F);
    }
}
