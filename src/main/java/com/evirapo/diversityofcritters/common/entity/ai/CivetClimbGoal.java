package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.CivetEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

public class CivetClimbGoal extends Goal {
    private final CivetEntity civet;

    private int hangTicksRemaining = 0;
    private int cooldown = 0;

    private static final int COOLDOWN_MIN = 600;
    private static final int COOLDOWN_MAX = 2400;
    private static final int HANG_DURATION_MIN = 60;
    private static final int HANG_DURATION_MAX = 160;

    public CivetClimbGoal(CivetEntity civet, double speed, int searchRadius) {
        this.civet = civet;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (civet.level().isClientSide() || civet.isNewborn()) return false;
        if (civet.isSleeping() || civet.isOrderedToSit()) return false;
        if (this.cooldown-- > 0) return false;

        return civet.isClimbingUp() && civet.getRandom().nextInt(60) == 0;
    }

    @Override
    public boolean canContinueToUse() {
        if (civet.isSleeping() || civet.isOrderedToSit()) return false;
        return this.hangTicksRemaining > 0;
    }

    @Override
    public void start() {
        this.hangTicksRemaining = HANG_DURATION_MIN
                + civet.getRandom().nextInt(HANG_DURATION_MAX - HANG_DURATION_MIN);
        civet.setClimbState(CivetEntity.CLIMB_HANG);
        civet.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (civet.getClimbState() != CivetEntity.CLIMB_HANG) {
            civet.setClimbState(CivetEntity.CLIMB_HANG);
        }
        civet.setDeltaMovement(0, 0, 0);
        this.hangTicksRemaining--;
    }

    @Override
    public void stop() {
        if (civet.isHanging()) {
            civet.setClimbState(CivetEntity.CLIMB_NONE);
        }
        civet.setEnrichment(civet.maxEnrichment());
        this.cooldown = COOLDOWN_MIN + civet.getRandom().nextInt(COOLDOWN_MAX - COOLDOWN_MIN);
    }
}
