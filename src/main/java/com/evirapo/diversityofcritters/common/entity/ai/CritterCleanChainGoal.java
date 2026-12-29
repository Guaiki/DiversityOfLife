package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import net.darkblade.deluxelib.entity.ai.goal.PhasedActivityGoal;

public class CritterCleanChainGoal extends PhasedActivityGoal<DiverseCritter> {

    public CritterCleanChainGoal(DiverseCritter critter) {
        super(critter, "clean_enter", "clean_loop", "clean_exit");
        repeat(6, 8);
        chance(0.005F);
        cooldown(200, 400);
    }

    @Override
    protected boolean shouldStart() {
        return mob.hasLowHygiene() && this.notBusy() && !mob.isNewborn();
    }

    @Override
    protected boolean shouldContinue() {
        return this.notBusy();
    }

    private boolean notBusy() {
        return mob.getSleepState() == DiverseCritter.SleepState.AWAKE
                && !mob.isAttacking()
                && !mob.isOrderedToSit()
                && !mob.isIdleLocked()
                && !mob.isDoingSpecialActivity();
    }

    @Override
    protected void onActivityStart() {
        mob.setCleaning(true);
    }

    @Override
    protected void onActivityDone(boolean interrupted) {
        mob.setCleaning(false);
        if (!interrupted) {
            mob.setHygiene(mob.maxHygiene());
        }
    }
}
