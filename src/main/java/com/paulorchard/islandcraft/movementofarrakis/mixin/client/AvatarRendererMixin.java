package com.paulorchard.islandcraft.movementofarrakis.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paulorchard.islandcraft.movementofarrakis.client.ClimbRender;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tilts the whole model about the hips; layers (armour, cape, elytra) inherit it. */
@Mixin(value = AvatarRenderer.class, priority = 2000)
public abstract class AvatarRendererMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("RETURN"))
    private void arrakisMovement$lean(AvatarRenderState state, PoseStack poseStack, float bodyRot, float entityScale, CallbackInfo ci) {
        ClimbRender.applyLean(state, poseStack);
    }
}
