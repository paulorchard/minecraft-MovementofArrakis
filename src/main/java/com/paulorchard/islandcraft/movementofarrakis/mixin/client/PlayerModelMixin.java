package com.paulorchard.islandcraft.movementofarrakis.mixin.client;

import com.paulorchard.islandcraft.movementofarrakis.client.ClimbRender;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Other animation mods may pose at the end of this method; priority 2000 runs this after them, so ours wins. */
@Mixin(value = PlayerModel.class, priority = 2000)
public abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("RETURN"))
    private void arrakisMovement$pose(AvatarRenderState state, CallbackInfo ci) {
        ClimbRender.applyFinal((PlayerModel) (Object) this, state);
    }
}
