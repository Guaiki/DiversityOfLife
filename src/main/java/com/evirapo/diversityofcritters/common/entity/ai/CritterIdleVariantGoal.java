package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter.IdleVariant;
import net.darkblade.deluxelib.entity.ai.goal.PhasedActivityGoal;
import org.jetbrains.annotations.NotNull;

public class CritterIdleVariantGoal extends PhasedActivityGoal<DiverseCritter> {

    private IdleVariant picked = IdleVariant.NONE;

    public CritterIdleVariantGoal(DiverseCritter critter) {
        super(critter, "idle_sit_enter", "idle_sit_loop", "idle_sit_exit");
        chance(0.02F);
        cooldown(200, 400);
    }

    @Override
    protected boolean shouldStart() {
        if (mob.isNewborn() || !mob.isAlive() || !mob.onGround()) return false;
        if (mob.getSleepState() != DiverseCritter.SleepState.AWAKE) return false;
        if (mob.isInWaterOrBubble() || mob.isAttacking()) return false;
        if (mob.isPerformingActivity()) return false;
        if (mob.getTarget() != null || !mob.getNavigation().isDone()) return false;

        this.picked = mob.getRandom().nextBoolean() ? IdleVariant.SIT : IdleVariant.STAND_UP;
        return true;
    }

    @Override
    protected boolean shouldContinue() {
        return mob.getTarget() == null
                && mob.getLastHurtByMob() == null
                && mob.onGround()
                && !mob.isInWater()
                && mob.getSleepState() == DiverseCritter.SleepState.AWAKE;
    }

    @Override
    protected String @NotNull [] chooseChain() {
        if (this.picked == IdleVariant.STAND_UP) {
            repeat(4, 4);
            return new String[]{"idle_stand_up_enter", "idle_stand_up_loop", "idle_stand_up_exit"};
        }
        repeat(1, 1);
        return new String[]{"idle_sit_enter", "idle_sit_loop", "idle_sit_exit"};
    }

    @Override
    protected void onActivityStart() {
        mob.setIdleVariant(this.picked);
    }

    @Override
    protected void onActivityDone(boolean interrupted) {
        if (mob.getIdleVariant() == this.picked) {
            mob.setIdleVariant(IdleVariant.NONE);
        }
        this.picked = IdleVariant.NONE;
    }
}
