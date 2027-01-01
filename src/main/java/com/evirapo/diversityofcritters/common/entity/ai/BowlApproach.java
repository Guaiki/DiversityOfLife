package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.entity.util.BowlFeedingHelper;
import com.evirapo.diversityofcritters.common.entity.util.Reachability;
import net.minecraft.core.BlockPos;

final class BowlApproach {

    enum Step {
        MOVING,
        ARRIVED,
        UNREACHABLE
    }

    private static final double LAST_STRETCH_SPEED = 0.6D;

    private final DiverseCritter critter;
    private final double speed;
    private final float range;

    private boolean lastStretch;

    BowlApproach(DiverseCritter critter, double speed, float range) {
        this.critter = critter;
        this.speed = speed;
        this.range = range;
    }

    void start(BlockPos bowl) {
        this.lastStretch = false;
        this.walk(bowl, 1, this.speed);
    }

    Step tick(BlockPos bowl) {
        if (BowlFeedingHelper.isAtBowl(this.critter, bowl)) {
            this.lastStretch = false;
            return Step.ARRIVED;
        }
        if (this.critter.getNavigation().isInProgress() || !Reachability.canPathNow(this.critter)) return Step.MOVING;

        if (!BowlFeedingHelper.isWithinReach(this.critter, bowl)) {
            this.lastStretch = false;
            return this.walk(bowl, 1, this.speed) ? Step.MOVING : Step.UNREACHABLE;
        }
        if (this.lastStretch) return Step.ARRIVED;

        this.lastStretch = true;
        return this.walk(bowl, 0, LAST_STRETCH_SPEED) ? Step.MOVING : Step.ARRIVED;
    }

    private boolean walk(BlockPos bowl, int accuracy, double speed) {
        return Reachability.repath(this.critter, bowl, accuracy, this.range, speed)
                != Reachability.Repath.UNREACHABLE;
    }
}
