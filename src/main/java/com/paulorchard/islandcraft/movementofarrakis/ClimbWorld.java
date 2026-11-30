package com.paulorchard.islandcraft.movementofarrakis;

import com.paulorchard.islandcraft.movementofarrakis.core.Box;
import com.paulorchard.islandcraft.movementofarrakis.core.ClimbPlan;
import com.paulorchard.islandcraft.movementofarrakis.core.LedgeCheck;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** What both sides need from the Minecraft world and player. */
public final class ClimbWorld {
    private ClimbWorld() {}

    public static LedgeCheck.Result check(Player player, double x, double y, double z, int dir) {
        return LedgeCheck.check(boxes(player), x, y, z, dir, MovementConfig.ledgeParams());
    }

    /** The block collision boxes this player would meet. */
    public static LedgeCheck.Boxes boxes(Player player) {
        Level level = player.level();
        return area -> {
            List<Box> out = new ArrayList<>();
            AABB query = new AABB(area.minX(), area.minY(), area.minZ(), area.maxX(), area.maxY(), area.maxZ());
            for (VoxelShape shape : level.getBlockCollisions(player, query)) {
                for (AABB b : shape.toAabbs()) out.add(new Box(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ));
            }
            return out;
        };
    }

    /** Why this player may not grab right now, or null. */
    public static @Nullable String stateRefusal(Player p) {
        if (!MovementConfig.ENABLED.get()) return "ledge grabbing is disabled";
        if (!p.isAlive() || p.isSleeping()) return "dead or asleep";
        if (p.isSpectator()) return "spectator";
        if (p.getAbilities().flying) return "flying";
        if (p.isPassenger()) return "riding";
        if (p.isSwimming()) return "swimming";
        if (p.isInWater() || p.isInLava() || p.isInFluidType()) return "in a fluid";
        if (p.isFallFlying()) return "gliding";
        if (p.onClimbable()) return "on a climbable block";
        return null;
    }

    public static boolean standsOnSomething(Player p, double x, double y, double z) {
        AABB box = p.getDimensions(Pose.STANDING).makeBoundingBox(x, y, z);
        return !p.level().noCollision(p, new AABB(box.minX, y - 0.0625, box.minZ, box.maxX, y, box.maxZ));
    }

    /** The block that provides the ledge top (the one below it for shapes taller than a block, such as walls). */
    public static BlockPos lipPos(Level level, ClimbPlan plan) {
        BlockPos pos = BlockPos.containing(plan.x(-0.02, plan.lateral()), plan.topY() - 0.001, plan.z(-0.02, plan.lateral()));
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() ? pos.below() : pos;
    }

    public static List<AABB> shapeAt(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).toAabbs();
    }

    /** Holds the player for the scripted move: no collision, standing pose, body square to the wall. */
    public static void hold(Player p, float yaw) {
        p.noPhysics = true;
        p.setForcedPose(Pose.STANDING);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
        p.setOnGround(false);
        p.setSprinting(false);
        p.yBodyRot = yaw;
        p.yBodyRotO = yaw;
    }

    public static void letGo(Player p) {
        p.noPhysics = p.isSpectator();
        p.setForcedPose(null);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
    }

    public static boolean fits(Player p, Vec3 pos) {
        return p.level().noCollision(p, p.getDimensions(Pose.STANDING).makeBoundingBox(pos).deflate(1.0E-5));
    }

    /**
     * The hang overlaps the lip (gap 0.26 against a half-width of 0.3). Before collision returns, move
     * the player to the nearest place on the path that is clear.
     */
    public static void moveClear(Player p, ClimbPlan plan) {
        Vec3 pos = p.position();
        if (fits(p, pos)) return;
        double clearGap = 0.301;
        Vec3 out = new Vec3(
                ClimbPlan.stepX(plan.dir()) != 0 ? plan.x(clearGap, 0) : pos.x,
                pos.y,
                ClimbPlan.stepZ(plan.dir()) != 0 ? plan.z(clearGap, 0) : pos.z);
        if (!fits(p, out)) {
            out = new Vec3(plan.x(-0.55, plan.lateral()), plan.topY(), plan.z(-0.55, plan.lateral()));
            if (!fits(p, out)) out = new Vec3(plan.startX(), plan.startY(), plan.startZ());
        }
        p.setPos(out.x, out.y, out.z);
    }
}
