package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.entity.util.Reachability;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

public class FindCryingBabyGoal extends Goal {
    private final DiverseCritter parent;
    private final double speedModifier;
    private final double searchRange;
    private final Reachability.Unreachable unreachable = new Reachability.Unreachable();
    private DiverseCritter targetBaby;
    private int feedTimer;

    private static final int FEEDING_DURATION = 60;

    public FindCryingBabyGoal(DiverseCritter parent, double speed, double range) {
        this.parent = parent;
        this.speedModifier = speed;
        this.searchRange = range;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (parent.isBaby() || parent.isSleeping() || parent.isOrderedToSit()
                || parent.isPassenger() || parent.getIsMale()) {
            return false;
        }

        List<DiverseCritter> newborns = parent.level().getEntitiesOfClass(
                DiverseCritter.class,
                parent.getBoundingBox().inflate(DiverseCritter.CAREGIVER_RANGE),
                entity -> entity.getType() == parent.getType() && entity.isNewborn());

        boolean hasWard = false;
        List<DiverseCritter> ownCryingChildren = new ArrayList<>();
        List<DiverseCritter> cryingOrphans = new ArrayList<>();

        for (DiverseCritter baby : newborns) {
            if (parent.getUUID().equals(baby.getCaregiver())) {
                hasWard = true;
                if (baby.isCrying()) ownCryingChildren.add(baby);
            } else if (baby.isOrphan() && baby.isCrying()
                    && parent.distanceTo(baby) <= this.searchRange) {
                cryingOrphans.add(baby);
            }
        }

        this.targetBaby = nearestReachable(hasWard ? ownCryingChildren : cryingOrphans);
        return this.targetBaby != null;
    }

    private DiverseCritter nearestReachable(List<DiverseCritter> babies) {
        if (babies.isEmpty()) return null;
        BlockPos pos = Reachability.nearestReachable(parent, babies.stream().map(DiverseCritter::blockPosition).toList(),
                Function.identity(), 1, pathRange(), unreachable);
        for (DiverseCritter baby : babies) {
            if (baby.blockPosition().equals(pos)) return baby;
        }
        return null;
    }

    private float pathRange() {
        return (float) this.searchRange * 2.0F;
    }

    @Override
    public boolean canContinueToUse() {
        if (targetBaby == null || !targetBaby.isAlive() || !targetBaby.isCrying()) return false;
        if (this.feedTimer >= FEEDING_DURATION + 10) return false;

        UUID caregiver = targetBaby.getCaregiver();
        return caregiver == null || parent.getUUID().equals(caregiver);
    }

    @Override
    public void start() {
        this.feedTimer = 0;
        this.parent.getNavigation().moveTo(this.targetBaby, this.speedModifier);
    }

    @Override
    public void stop() {
        this.targetBaby = null;
        this.feedTimer = 0;
        this.parent.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (targetBaby == null) return;

        this.parent.getLookControl().setLookAt(targetBaby, 30.0F, 30.0F);

        double distSqr = this.parent.distanceToSqr(targetBaby);

        if (distSqr <= 5.0D) {
            this.parent.getNavigation().stop();
            this.feedTimer++;

            if (this.feedTimer >= FEEDING_DURATION) {
                performNursing();
            }
        } else {
            this.feedTimer = 0;
            if (this.parent.getNavigation().isDone()
                    && Reachability.repath(parent, targetBaby.blockPosition(), 1, pathRange(), this.speedModifier)
                    == Reachability.Repath.UNREACHABLE) {
                this.targetBaby = null;
            }
        }
    }

    private void performNursing() {
        targetBaby.setCaregiver(parent.getUUID());

        targetBaby.setHunger(targetBaby.maxHunger());
        targetBaby.setThirst(targetBaby.maxThirst());
        targetBaby.setCrying(false);

        Level level = parent.level();
        level.broadcastEntityEvent(targetBaby, (byte) 7);
        parent.playSound(SoundEvents.CAT_PURR, 1.0F, 1.0F);

    }
}
