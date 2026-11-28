package com.paulorchard.islandcraft.movementofarrakis.mixin.client;

import com.paulorchard.islandcraft.movementofarrakis.client.ClientClimbs;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While our own player is in a scripted climb, this client reports it as climbing so that ladder-hand
 * animations react. Server players are never matched.
 */
@Mixin(Player.class)
public abstract class PlayerClimbingMixin {
    @Inject(method = "onClimbable()Z", at = @At("HEAD"), cancellable = true)
    private void arrakisMovement$climbing(CallbackInfoReturnable<Boolean> cir) {
        if (ClientClimbs.reportsClimbing((Player) (Object) this)) cir.setReturnValue(true);
    }
}
