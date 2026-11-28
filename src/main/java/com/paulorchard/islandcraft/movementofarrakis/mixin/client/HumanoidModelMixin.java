package com.paulorchard.islandcraft.movementofarrakis.mixin.client;

import com.paulorchard.islandcraft.movementofarrakis.client.ClimbRender;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Covers armour models. The high priority puts this after other mods' hooks at the same point. */
@Mixin(value = HumanoidModel.class, priority = 2000)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("RETURN"))
    private void arrakisMovement$pose(HumanoidRenderState state, CallbackInfo ci) {
        ClimbRender.applyModel((HumanoidModel<?>) (Object) this, state);
    }
}
