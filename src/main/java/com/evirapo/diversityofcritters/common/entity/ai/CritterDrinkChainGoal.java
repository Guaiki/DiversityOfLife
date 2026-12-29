package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import net.darkblade.deluxelib.entity.ai.goal.PhasedActivityGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import com.evirapo.diversityofcritters.common.entity.util.DrinkSources;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class CritterDrinkChainGoal extends PhasedActivityGoal<DiverseCritter> {

    private static final double MAX_DRINK_DIST_SQ = 1.2D;
    private static final Direction[] HORIZONTALS = {
            Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private @Nullable BlockPos waterPos;
    private @Nullable BlockPos standPos;

    private static final int HOLE_SCAN_RETRY_TICKS = 160;
    private long nextHoleScanTick;

    public CritterDrinkChainGoal(DiverseCritter critter) {
        super(critter, "drink_enter", "drink_loop", "drink_exit");
        repeat(2, 3);
        chance(0.3F);
        cooldown(100, 200);
        approach((float) Math.sqrt(MAX_DRINK_DIST_SQ), 1.2D);
    }

    @Override
    protected boolean shouldStart() {
        if (mob.isNewborn() || !mob.isThirsty()) return false;
        this.waterPos = findWater();
        this.standPos = this.waterPos == null ? null : landNextTo(this.waterPos);
        if (this.standPos == null) return false;
        Path path = mob.getNavigation().createPath(this.standPos, 0);
        return path != null && path.canReach();
    }

    @Override
    protected boolean shouldContinue() {
        return this.waterPos != null && !mob.isInWater();
    }

    @Override
    protected @Nullable Vec3 approachTarget() {
        return this.standPos == null ? null : Vec3.atBottomCenterOf(this.standPos);
    }

    @Override
    protected void tickActivity() {
        if (this.waterPos == null || phase() == Phase.APPROACH) return;
        double dx = this.waterPos.getX() + 0.5D - mob.getX();
        double dz = this.waterPos.getZ() + 0.5D - mob.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        mob.setYRot(yaw);
        mob.yHeadRot = yaw;
        mob.yBodyRot = yaw;
        mob.getLookControl().setLookAt(this.waterPos.getX() + 0.5D, mob.getEyeY(), this.waterPos.getZ() + 0.5D);
    }

    @Override
    protected void onActivityStart() {
        mob.setIsDrinking(true);
        mob.setDrinkPos(this.waterPos);
    }

    @Override
    protected void onLoopCycle() {
        mob.setThirst(mob.maxThirst());
        mob.gameEvent(GameEvent.BLOCK_ACTIVATE);
        mob.playSound(SoundEvents.GENERIC_SWIM, 0.7F, 0.5F + mob.getRandom().nextFloat());
    }

    @Override
    protected void onActivityDone(boolean interrupted) {
        mob.setIsDrinking(false);
        mob.setDrinkPos(null);
        this.waterPos = null;
        this.standPos = null;
    }

    private @Nullable BlockPos findWater() {
        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;
        RandomSource random = mob.getRandom();
        int range = 24;

        for (int i = 0; i < 30; i++) {
            BlockPos p = mob.blockPosition().offset(
                    random.nextInt(range) - range / 2,
                    random.nextInt(8) - 4,
                    random.nextInt(range) - range / 2);
            while (mob.level().isEmptyBlock(p) && p.getY() > mob.level().getMinBuildHeight()) {
                p = p.below();
            }
            if (landNextTo(p) != null) {
                double d = mob.blockPosition().distSqr(p);
                if (d < bestDistSq) {
                    bestDistSq = d;
                    best = p.immutable();
                }
            }
        }
        if (best == null && mob.level().getGameTime() >= nextHoleScanTick) {
            best = DrinkSources.nearestDrinkableBlock(mob.level(), mob.blockPosition(), range / 2, 4,
                    hole -> landNextTo(hole) != null);
            if (best == null) nextHoleScanTick = mob.level().getGameTime() + HOLE_SCAN_RETRY_TICKS;
        }
        return best;
    }

    private @Nullable BlockPos landNextTo(BlockPos pos) {
        if (!DrinkSources.isDrinkable(mob.level(), pos)) return null;
        for (Direction dir : HORIZONTALS) {
            BlockPos side = pos.relative(dir);
            if (canStandAt(side)) return side;
            if (canStandAt(side.above())) return side.above();
        }
        return null;
    }

    private boolean canStandAt(BlockPos feet) {
        Level level = mob.level();
        BlockPos head = feet.above();
        BlockPos ground = feet.below();
        return level.getFluidState(feet).isEmpty()
                && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getFluidState(head).isEmpty()
                && level.getBlockState(head).getCollisionShape(level, head).isEmpty()
                && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP);
    }
}
