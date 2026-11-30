package com.paulorchard.islandcraft.movementofarrakis.client;

import com.paulorchard.islandcraft.movementofarrakis.core.ClimbTimeline;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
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
        // Except on the local player's first tick of a catch, where vanilla's own interpolation from the
        // last position to the catch point is the way there.
        boolean arriving = c.ticks == 0 && c.timeline.air() != null && c == ClientClimbs.ownClimb();
        if (!arriving) {
            state.x = frame.x();
            state.y = frame.y();
            state.z = frame.z();
        }
        if (c.poseDone(state.partialTick)) return;

        state.setRenderData(ClimbRender.FRAME, frame);
        float faceYaw = c.timeline.plan().yaw();
        if (frame.blend() >= 0) {
            // Blending in (start of a rise, or a direct climb's lead-in): the vanilla pose is the starting
            // point, so keep the head looking where it was, relative to the squared body.
            state.yRot = Mth.wrapDegrees(state.yRot + state.bodyRot - faceYaw);
        } else {
            state.yRot = 0;
            state.attackTime = 0;
            state.walkAnimationSpeed = 0;
        }
        state.bodyRot = faceYaw;
        state.isCrouching = false;
        state.isFallFlying = false;
        state.swimAmount = 0;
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
