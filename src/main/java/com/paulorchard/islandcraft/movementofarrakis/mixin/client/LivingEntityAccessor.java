package com.paulorchard.islandcraft.movementofarrakis.mixin.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Optional;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("lastClimbablePos")
    Optional<BlockPos> arrakisMovement$getLastClimbablePos();

    @Accessor("lastClimbablePos")
    void arrakisMovement$setLastClimbablePos(Optional<BlockPos> pos);
}
