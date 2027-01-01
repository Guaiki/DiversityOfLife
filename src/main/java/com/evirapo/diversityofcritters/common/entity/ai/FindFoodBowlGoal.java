package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.entity.util.BowlFeedingHelper;
import com.evirapo.diversityofcritters.common.entity.util.Reachability;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Function;

public class FindFoodBowlGoal extends Goal {

    private final DiverseCritter critter;
    private final int searchRadius;
    private final BowlApproach approach;

    private BlockPos bowlPos;
    private int eatTimer = 0;
    private int cooldown = 0;
    private static final int EAT_INTERVAL = 40;

    private long lastScanTime = -999;

    private final Reachability.Unreachable unreachable = new Reachability.Unreachable();
    private static final int SCAN_INTERVAL_TICKS = 20;

    public FindFoodBowlGoal(DiverseCritter critter, double speed, int searchRadius) {
        this.critter = critter;
        this.searchRadius = searchRadius;
        this.approach = new BowlApproach(critter, speed, pathRange());
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) { cooldown--; return false; }
        if (critter.isNewborn()) return false;
        if (critter.level().isClientSide()) return false;
        if (!critter.isHungry()) return false;

        long now = critter.level().getGameTime();
        if (now - lastScanTime < SCAN_INTERVAL_TICKS) return false;
        lastScanTime = now;

        bowlPos = Reachability.nearestReachable(critter, findFoodBowls(), Function.identity(), 1, pathRange(), unreachable);
        return bowlPos != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (critter.level().isClientSide()) return false;
        if (bowlPos == null) return false;
        boolean hasFood = BowlFeedingHelper.hasFoodFor(critter, (Level) critter.level(), bowlPos);
        if (!hasFood) return false;
        return critter.getHunger() < critter.maxHunger();
    }

    @Override
    public void start() {
        eatTimer = 0;
        critter.setIsDrinking(false);
        if (bowlPos != null) approach.start(bowlPos);
    }

    private float pathRange() {
        return this.searchRadius * 2.0F;
    }

    @Override
    public void stop() {
        eatTimer = 0;
        critter.setIsDrinking(false);
        bowlPos = null;
        critter.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (bowlPos == null) return;

        BowlApproach.Step step = approach.tick(bowlPos);
        Vec3 bowlCenter = Vec3.atBottomCenterOf(bowlPos);

        if (step != BowlApproach.Step.ARRIVED) {
            critter.setIsDrinking(false);
            if (step == BowlApproach.Step.UNREACHABLE) {
                unreachable.add(bowlPos, critter.level().getGameTime());
                this.cooldown = 100;
                this.stop();
            }
            return;
        }

        critter.setIsDrinking(true);
        critter.getNavigation().stop();
        Vec3 dm = critter.getDeltaMovement();
        critter.setDeltaMovement(0, dm.y, 0);
        critter.getLookControl().setLookAt(bowlCenter.x, bowlPos.getY() + 0.1D, bowlCenter.z);

        eatTimer++;
        boolean hasFood = BowlFeedingHelper.hasFoodFor(critter, (Level) critter.level(), bowlPos);
        if (!hasFood) {
            critter.setIsDrinking(false);
            this.cooldown = 100;
            this.stop();
            return;
        }
        if (eatTimer % EAT_INTERVAL == 0) {
            boolean ate = BowlFeedingHelper.consumeFoodFor(critter, (Level) critter.level(), bowlPos);
            if (!ate || critter.getHunger() >= critter.maxHunger()) this.stop();
        }
    }

    @Nullable
    public BlockPos getBowlPos() { return this.bowlPos; }

    private List<BlockPos> findFoodBowls() {
        Level level = (Level) critter.level();
        BlockPos origin = critter.blockPosition();
        List<BlockPos> bowls = new ArrayList<>();

        int r = this.searchRadius;
        int vy = Math.min(r, 6);

        for (BlockPos pos : BlockPos.betweenClosed(
                origin.offset(-r, -vy, -r),
                origin.offset(r,   vy,  r))) {
            if (BowlFeedingHelper.hasFoodFor(critter, level, pos)) {
                bowls.add(pos.immutable());
            }
        }
        return bowls;
    }
}
