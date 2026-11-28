package com.paulorchard.islandcraft.movementofarrakis.mixin;

import com.paulorchard.islandcraft.movementofarrakis.server.ServerClimbs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

/** Server teleports go through here; a teleport ends the climb before the position packet is sent. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Shadow
    public ServerPlayer player;

    @Inject(method = "teleport(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;)V", at = @At("HEAD"))
    private void arrakisMovement$teleport(PositionMoveRotation destination, Set<Relative> relatives, CallbackInfo ci) {
        ServerClimbs.teleported(this.player);
    }
}
