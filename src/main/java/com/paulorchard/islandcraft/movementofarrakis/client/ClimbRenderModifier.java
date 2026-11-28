package com.paulorchard.islandcraft.movementofarrakis.client;

import com.paulorchard.islandcraft.movementofarrakis.core.ClimbTimeline;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;

/** Runs after vanilla has filled the render state. */
final class ClimbRenderModifier extends AvatarRenderStateModifier {
    @Override
    public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
        ClientClimb c = ClientClimbs.climbOf(avatar.getId());
        if (c == null) return;
        ClimbTimeline.Frame frame = c.renderFrame(state.partialTick);
        // Draw on the path at render time, so position and pose stay together for other players too.
        state.x = frame.x();
        state.y = frame.y();
        state.z = frame.z();
        if (c.poseDone(state.partialTick)) return;

        state.setRenderData(ClimbRender.POSE, frame.pose());
        state.bodyRot = c.timeline.plan().yaw();
        state.yRot = 0;
        state.isCrouching = false;
        state.isFallFlying = false;
        state.swimAmount = 0;
        state.attackTime = 0;
        state.walkAnimationSpeed = 0;
        state.capeFlap = 0;
        state.capeLean = 0;
        state.capeLean2 = 0;
        // Items would stick out of the raised hands, so they are not drawn.
        state.rightHandItemState.clear();
        state.leftHandItemState.clear();
        state.rightHandItemStack = ItemStack.EMPTY;
        state.leftHandItemStack = ItemStack.EMPTY;
        state.rightArmPose = HumanoidModel.ArmPose.EMPTY;
        state.leftArmPose = HumanoidModel.ArmPose.EMPTY;
    }
}
