package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.entity.custom.base.IScratchingCritter;
import com.evirapo.diversityofcritters.common.entity.util.CritterClaims;
import com.evirapo.diversityofcritters.common.entity.util.Reachability;
import net.darkblade.deluxelib.entity.ai.goal.PhasedActivityGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class CritterScratchLogChainGoal extends PhasedActivityGoal<DiverseCritter> {

    private static final Direction[] HORIZONTALS = {
            Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private static final float STAND_REACH = 0.8F;

    private final IScratchingCritter scratcher;
    private final int searchRadius;

    private @Nullable BlockPos logPos;

    private long lastScanTime = -999;
    private static final int SCAN_INTERVAL_TICKS = 20;
    private final Reachability.Unreachable unreachable = new Reachability.Unreachable();
    private @Nullable BlockPos standPos;

    public <E extends DiverseCritter & IScratchingCritter> CritterScratchLogChainGoal(
            E critter, double speed, int searchRadius) {
        super(critter, "scratch_enter", "scratch_loop", "scratch_exit");
        this.scratcher = critter;
        this.searchRadius = searchRadius;
        repeat(10, 10);
        cooldown(200, 400);
        approach(STAND_REACH, speed);
    }

    @Override
    protected boolean shouldStart() {
        if (mob.isNewborn() || !mob.isEnrichmentNeeded()) return false;
        if (mob.getSleepState() != DiverseCritter.SleepState.AWAKE) return false;
        if (mob.isAttacking() || mob.isOrderedToSit() || mob.isIdleLocked()) return false;
        if (mob.isDoingSpecialActivity()) return false;

        long now = mob.level().getGameTime();
        if (now - lastScanTime < SCAN_INTERVAL_TICKS) return false;
        lastScanTime = now;

        this.logPos = Reachability.nearestReachable(mob,
                findLogs(CritterClaims.scratchClaims(mob, searchRadius * 2.0D)),
                this::standNextTo, 0, searchRadius * 2.0F, unreachable);
        this.standPos = this.logPos == null ? null : standNextTo(this.logPos);
        if (this.standPos == null) return false;

        this.scratcher.setScratchTarget(this.logPos);
        return true;
    }

    @Override
    protected boolean shouldContinue() {
        return this.logPos != null && isValidLog(this.logPos) && mob.isEnrichmentNeeded();
    }

    @Override
    protected @Nullable Vec3 approachTarget() {
        return this.standPos == null ? null : Vec3.atBottomCenterOf(this.standPos);
    }

    @Override
    protected void tickActivity() {
        if (this.logPos == null || phase() == Phase.APPROACH) return;

        double dx = this.logPos.getX() + 0.5D - mob.getX();
        double dz = this.logPos.getZ() + 0.5D - mob.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        mob.setYRot(yaw);
        mob.yHeadRot = yaw;
        mob.yBodyRot = yaw;
        mob.getLookControl().setLookAt(
                this.logPos.getX() + 0.5D, this.logPos.getY() + 0.5D, this.logPos.getZ() + 0.5D);
    }

    @Override
    protected void onActivityStart() {
        if (this.standPos != null) {
            mob.setPos(this.standPos.getX() + 0.5D, mob.getY(), this.standPos.getZ() + 0.5D);
            mob.setDeltaMovement(Vec3.ZERO);
        }
        this.scratcher.setScratching(true);
    }

    @Override
    protected void onActivityDone(boolean interrupted) {
        this.scratcher.setScratching(false);
        if (!interrupted) {
            mob.setEnrichment(mob.maxEnrichment());
        }
        this.scratcher.setScratchTarget(null);
        this.logPos = null;
        this.standPos = null;
    }

    private List<BlockPos> findLogs(Set<BlockPos> claimed) {
        BlockPos origin = mob.blockPosition();
        List<BlockPos> logs = new ArrayList<>();

        for (int dx = -searchRadius; dx <= searchRadius; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                for (int dz = -searchRadius; dz <= searchRadius; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (claimed.contains(pos)) continue;
                    if (!isValidLog(pos) || standNextTo(pos) == null) continue;
                    logs.add(pos.immutable());
                }
            }
        }
        return logs;
    }

    private @Nullable BlockPos standNextTo(BlockPos log) {
        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;

        for (Direction dir : HORIZONTALS) {
            BlockPos side = log.relative(dir);
            BlockState at = mob.level().getBlockState(side);
            BlockState below = mob.level().getBlockState(side.below());

            boolean free = at.getCollisionShape(mob.level(), side).isEmpty();
            boolean floor = below.isFaceSturdy(mob.level(), side.below(), Direction.UP);
            if (!free || !floor) continue;

            double distSq = mob.distanceToSqr(side.getX() + 0.5D, side.getY(), side.getZ() + 0.5D);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = side.immutable();
            }
        }
        return best;
    }

    private boolean isValidLog(BlockPos pos) {
        return mob.level().getBlockState(pos).is(BlockTags.LOGS);
    }
}
