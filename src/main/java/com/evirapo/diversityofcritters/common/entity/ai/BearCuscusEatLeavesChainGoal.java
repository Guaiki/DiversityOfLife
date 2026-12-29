package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.BearCuscusEntity;
import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.entity.util.Reachability;
import net.darkblade.deluxelib.entity.ai.goal.PhasedActivityGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class BearCuscusEatLeavesChainGoal extends PhasedActivityGoal<DiverseCritter> {

    private static final int SCAN_INTERVAL_TICKS = 20;
    private static final int VERTICAL_RADIUS = 3;
    private static final float REACH = 1.25F;
    private static final double ARRIVED_DIST_SQ = 2.0D * 2.0D;
    private static final int FED_COOLDOWN = 200;
    private static final int RETRY_COOLDOWN = 20;

    private final BearCuscusEntity cuscus;
    private final int searchRadius;
    private final Reachability.Unreachable unreachable = new Reachability.Unreachable();
    private @Nullable BlockPos leavesPos;
    private @Nullable BlockPos standPos;
    private long lastScanTime = -999L;

    public BearCuscusEatLeavesChainGoal(BearCuscusEntity cuscus, double speed, int searchRadius) {
        super(cuscus, "eat_enter", "eat_loop", "eat_exit");
        this.cuscus = cuscus;
        this.searchRadius = searchRadius;
        repeat(3, 4);
        approach(REACH, speed);
    }

    @Override
    protected boolean shouldStart() {
        if (mob.isNewborn() || !mob.isHungry() && !mob.isEnrichmentNeeded()) return false;
        if (mob.isOrderedToSit() || mob.getSleepState() != DiverseCritter.SleepState.AWAKE) return false;
        if (mob.isPerformingActivity()) return false;

        long now = mob.level().getGameTime();
        if (now - this.lastScanTime < SCAN_INTERVAL_TICKS) return false;
        this.lastScanTime = now;

        this.leavesPos = Reachability.nearestReachable(mob, findLeaves(), this::standNextTo, 0,
                this.searchRadius * 2.0F, this.unreachable);
        this.standPos = this.leavesPos == null ? null : standNextTo(this.leavesPos);
        return this.standPos != null;
    }

    @Override
    protected boolean shouldContinue() {
        return this.leavesPos != null && isLeaves(this.leavesPos);
    }

    @Override
    protected @Nullable Vec3 approachTarget() {
        if (this.standPos == null) return null;
        Vec3 foot = Vec3.atBottomCenterOf(this.leavesPos.atY(this.standPos.getY()));
        boolean arrived = mob.getNavigation().isDone() && mob.distanceToSqr(foot) <= ARRIVED_DIST_SQ;
        return arrived ? mob.position() : foot;
    }

    @Override
    protected void tickActivity() {
        if (this.leavesPos == null || phase() == Phase.APPROACH) return;
        Vec3 leaves = Vec3.atCenterOf(this.leavesPos);
        float yaw = (float) (Mth.atan2(leaves.z - mob.getZ(), leaves.x - mob.getX()) * Mth.RAD_TO_DEG) - 90.0F;
        mob.setYRot(yaw);
        mob.yHeadRot = yaw;
        mob.yBodyRot = yaw;
        mob.getLookControl().setLookAt(leaves.x, leaves.y, leaves.z);
    }

    @Override
    protected void onActivityStart() {
        if (this.leavesPos != null) {
            this.cuscus.onStartEatingItem(new ItemStack(mob.level().getBlockState(this.leavesPos).getBlock()));
        }
    }

    @Override
    protected void onActivityDone(boolean interrupted) {
        this.cuscus.onStopEatingItem();
        int cooldown = interrupted ? RETRY_COOLDOWN : FED_COOLDOWN;
        cooldown(cooldown, cooldown);
        if (!interrupted) {
            mob.onAteFood();
            mob.setEnrichment(mob.maxEnrichment());
        }
        this.leavesPos = null;
        this.standPos = null;
    }

    private List<BlockPos> findLeaves() {
        BlockPos origin = mob.blockPosition();
        int r = this.searchRadius;
        List<BlockPos> leaves = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, -VERTICAL_RADIUS, -r),
                origin.offset(r, VERTICAL_RADIUS, r))) {
            if (isLeaves(pos)) leaves.add(pos.immutable());
        }
        return leaves;
    }

    private @Nullable BlockPos standNextTo(BlockPos leaves) {
        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos side = leaves.relative(direction);
            for (BlockPos spot : new BlockPos[]{side, side.below()}) {
                if (!canStandAt(spot)) continue;
                double distSq = mob.distanceToSqr(Vec3.atBottomCenterOf(spot));
                if (distSq < bestDistSq) {
                    bestDistSq = distSq;
                    best = spot;
                }
            }
        }
        return best;
    }

    private boolean canStandAt(BlockPos spot) {
        BlockPos below = spot.below();
        return mob.level().getBlockState(spot).getCollisionShape(mob.level(), spot).isEmpty()
                && mob.level().getFluidState(spot).isEmpty()
                && mob.level().getBlockState(below).isFaceSturdy(mob.level(), below, Direction.UP);
    }

    private boolean isLeaves(BlockPos pos) {
        return mob.level().getBlockState(pos).is(BlockTags.LEAVES);
    }
}
