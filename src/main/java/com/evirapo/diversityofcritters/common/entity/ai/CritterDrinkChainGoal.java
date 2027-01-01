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

    private static final float STAND_REACH = 0.3F;
    private static final double ON_THE_BANK = 0.6D;
    private static final double EDGE_GAP = 0.05D;
    private static final double WALK_SPEED = 1.2D;
    private static final double LAST_STRETCH_SPEED = 0.6D;
    private static final int LAST_STRETCH_TICKS = 60;
    private static final double BLOCKED_REACH = 2.0D;
    private static final Direction[] HORIZONTALS = {
            Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private @Nullable BlockPos waterPos;
    private @Nullable BlockPos standPos;
    private int lastStretchTicks;

    private static final int HOLE_SCAN_RETRY_TICKS = 160;
    private long nextHoleScanTick;

    public CritterDrinkChainGoal(DiverseCritter critter) {
        super(critter, "drink_enter", "drink_loop", "drink_exit");
        repeat(2, 3);
        chance(0.3F);
        cooldown(100, 200);
        approach(STAND_REACH, WALK_SPEED);
    }

    @Override
    protected boolean shouldStart() {
        if (mob.isNewborn() || !mob.isThirsty()) return false;
        this.waterPos = findWater();
        this.standPos = this.waterPos == null ? null : landNextTo(this.waterPos);
        if (this.standPos == null) return false;
        this.lastStretchTicks = 0;
        approach(STAND_REACH, WALK_SPEED);
        Path path = mob.getNavigation().createPath(this.standPos, 0);
        return path != null && path.canReach();
    }

    @Override
    protected boolean shouldContinue() {
        return this.waterPos != null && !mob.isInWater();
    }

    @Override
    protected @Nullable Vec3 approachTarget() {
        BlockPos target = this.lastStretchTicks > 0 ? this.waterPos : this.standPos;
        return target == null ? null : Vec3.atBottomCenterOf(target);
    }

    @Override
    protected void tickActivity() {
        if (this.waterPos == null) return;
        if (phase() == Phase.APPROACH) {
            this.walkToTheEdge();
            return;
        }
        double dx = this.waterPos.getX() + 0.5D - mob.getX();
        double dz = this.waterPos.getZ() + 0.5D - mob.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        mob.setYRot(yaw);
        mob.yHeadRot = yaw;
        mob.yBodyRot = yaw;
        mob.getLookControl().setLookAt(this.waterPos.getX() + 0.5D, mob.getEyeY(), this.waterPos.getZ() + 0.5D);
    }

    private void walkToTheEdge() {
        if (this.lastStretchTicks == 0) {
            if (this.standPos == null
                    || mob.position().distanceTo(Vec3.atBottomCenterOf(this.standPos)) > ON_THE_BANK) return;
            mob.getNavigation().moveTo(this.waterPos.getX() + 0.5D, this.waterPos.getY(),
                    this.waterPos.getZ() + 0.5D, LAST_STRETCH_SPEED);
        }
        this.lastStretchTicks++;
        double reach = this.lastStretchTicks > LAST_STRETCH_TICKS
                ? BLOCKED_REACH : 0.5D + mob.getBbWidth() / 2.0D + EDGE_GAP;
        approach((float) Math.hypot(reach, mob.getY() - this.waterPos.getY()), LAST_STRETCH_SPEED);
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
        if (interrupted) cooldown(10, 20);
        else cooldown(100, 200);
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
