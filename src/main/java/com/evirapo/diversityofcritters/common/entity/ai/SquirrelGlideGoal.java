package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.SquirrelEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class SquirrelGlideGoal extends Goal {

    private final SquirrelEntity squirrel;

    private int glideTicks = 0;

    private static final int MAX_GLIDE_TICKS = 3000;
    private static final double GLIDE_FORWARD_SPEED = 0.18D;
    private static final double GLIDE_SINK_SPEED = -0.08D;
    private static final float MAX_TURN_PER_TICK = 4.0F;

    public SquirrelGlideGoal(SquirrelEntity squirrel) {
        this.squirrel = squirrel;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean canUse() {
        if (squirrel.level().isClientSide()) return false;

        if (squirrel.isGliding()) return true;

        if (squirrel.isNewborn() || squirrel.isSleeping() || squirrel.isOrderedToSit()) return false;
        if (squirrel.onGround() || squirrel.isClimbing() || squirrel.isMantling()) return false;
        if (squirrel.isInWater() || squirrel.isInWaterOrBubble()) return false;
        if (squirrel.isInPostGlideCooldown()) return false;
        if (squirrel.isInPostCrestCooldown()) return false;
        if (squirrel.hasAdjacentClimbableBlock()) return false;
        if (squirrel.getDeltaMovement().y > -0.05D) return false;

        return squirrel.distanceToGround(SquirrelEntity.GLIDE_MIN_AIR + 1) >= SquirrelEntity.GLIDE_MIN_AIR;
    }

    @Override
    public boolean canContinueToUse() {
        return squirrel.isGliding()
                && !squirrel.onGround()
                && !squirrel.isInWaterOrBubble()
                && !squirrel.horizontalCollision
                && this.glideTicks < MAX_GLIDE_TICKS;
    }

    @Override
    public void start() {
        this.glideTicks = 0;
        if (!squirrel.isGliding()) {
            squirrel.tryStartGlide();
        }
    }

    @Override
    public void tick() {
        this.glideTicks++;

        float targetYaw = squirrel.getYRot();

        Path path = squirrel.getNavigation().getPath();
        if (path != null && !path.isDone()) {
            BlockPos target = path.getTarget();
            double dx = target.getX() + 0.5D - squirrel.getX();
            double dz = target.getZ() + 0.5D - squirrel.getZ();
            if (dx * dx + dz * dz > 1.0D) {
                targetYaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
            }
        }

        float newYaw = Mth.approachDegrees(squirrel.getYRot(), targetYaw, MAX_TURN_PER_TICK);
        squirrel.setYRot(newYaw);
        squirrel.setYBodyRot(newYaw);
        squirrel.setYHeadRot(newYaw);

        float yawRad = (float) Math.toRadians(newYaw);
        double fx = -Math.sin(yawRad) * GLIDE_FORWARD_SPEED;
        double fz =  Math.cos(yawRad) * GLIDE_FORWARD_SPEED;
        squirrel.setDeltaMovement(fx, GLIDE_SINK_SPEED, fz);

        squirrel.fallDistance = 0.0F;
    }

    @Override
    public void stop() {
        squirrel.setGliding(false);

        Vec3 motion = squirrel.getDeltaMovement();
        squirrel.setDeltaMovement(0.0D, motion.y, 0.0D);

        squirrel.getNavigation().recomputePath();

        this.glideTicks = 0;
    }
}
