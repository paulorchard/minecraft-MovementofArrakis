package com.paulorchard.islandcraft.movementofarrakis.mixin.client;

import com.paulorchard.islandcraft.movementofarrakis.client.ClientClimbs;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shows empty, raised hands during a climb. Only the renderer's own copy of "what is visible" changes; the
 * inventory is not touched. Afterwards vanilla's swap animation brings the real item back.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Shadow
    private ItemStack mainHandItem;
    @Shadow
    private ItemStack offHandItem;
    @Shadow
    private float mainHandHeight;
    @Shadow
    private float oMainHandHeight;
    @Shadow
    private float offHandHeight;
    @Shadow
    private float oOffHandHeight;

    @Inject(method = "tick()V", at = @At("RETURN"))
    private void arrakisMovement$emptyHands(CallbackInfo ci) {
        if (!ClientClimbs.showsEmptyHands()) return;
        this.mainHandItem = ItemStack.EMPTY;
        this.offHandItem = ItemStack.EMPTY;
        this.mainHandHeight = 1.0F;
        this.oMainHandHeight = 1.0F;
        this.offHandHeight = 1.0F;
        this.oOffHandHeight = 1.0F;
    }
}
