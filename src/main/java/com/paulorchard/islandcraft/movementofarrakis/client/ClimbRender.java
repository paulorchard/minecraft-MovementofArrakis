package com.paulorchard.islandcraft.movementofarrakis.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.core.Pose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.context.ContextKey;

/** The pose carried on a render state, and how it is applied. Used by the client mixins. */
public final class ClimbRender {
    /** Hip height: 12 model pixels, at the player model's 0.9375 scale. */
    private static final float PIVOT = 12.0F / 16.0F * 0.9375F;

    static final ContextKey<double[]> POSE = new ContextKey<>(MovementOfArrakis.id("climb_pose"));

    private ClimbRender() {}

    /** Replaces the vanilla (and any other mod's) pose. Outer skin layers are children of these parts. */
    public static void applyModel(HumanoidModel<?> model, EntityRenderState state) {
        double[] pose = state.getRenderData(POSE);
        if (pose == null) return;
        set(model.head, pose, Pose.HEAD);
        set(model.body, pose, Pose.BODY);
        set(model.rightArm, pose, Pose.RIGHT_ARM);
        set(model.leftArm, pose, Pose.LEFT_ARM);
        set(model.rightLeg, pose, Pose.RIGHT_LEG);
        set(model.leftLeg, pose, Pose.LEFT_LEG);
    }

    private static void set(ModelPart part, double[] pose, int at) {
        part.resetPose();
        part.setRotation(
                (float) Math.toRadians(pose[at]),
                (float) Math.toRadians(pose[at + 1]),
                (float) Math.toRadians(pose[at + 2]));
    }

    /** Called with the stack already turned to the body yaw, where the model faces -Z. */
    public static void applyLean(EntityRenderState state, PoseStack poseStack) {
        double[] pose = state.getRenderData(POSE);
        if (pose == null) return;
        poseStack.translate(0.0F, PIVOT, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees((float) -pose[Pose.LEAN]));
        poseStack.translate(0.0F, -PIVOT, 0.0F);
    }
}
