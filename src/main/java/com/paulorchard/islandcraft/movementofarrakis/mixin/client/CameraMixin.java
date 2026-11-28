package com.paulorchard.islandcraft.movementofarrakis.mixin.client;

import com.paulorchard.islandcraft.movementofarrakis.client.FirstPersonView;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The climb's camera pull-back. No NeoForge event moves a first-person camera. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    private Vec3 position;

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Inject(method = "alignWithEntity(F)V", at = @At("RETURN"))
    private void arrakisMovement$pullBack(float partialTicks, CallbackInfo ci) {
        Vec3 moved = FirstPersonView.pullBack((Camera) (Object) this, this.position);
        if (moved != this.position) setPosition(moved);
    }
}
