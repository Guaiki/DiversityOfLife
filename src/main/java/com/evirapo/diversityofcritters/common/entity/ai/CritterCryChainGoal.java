package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import net.darkblade.deluxelib.entity.ai.goal.PhasedActivityGoal;

public class CritterCryChainGoal extends PhasedActivityGoal<DiverseCritter> {

    public CritterCryChainGoal(DiverseCritter critter) {
        super(critter, "cry_enter", "cry_loop", "cry_exit");
        repeatIndefinitely();
    }

    @Override
    protected boolean shouldStart() {
        return mob.isNewborn() && mob.isCrying();
    }

    @Override
    protected boolean shouldContinue() {
        return mob.isNewborn() && mob.isCrying();
    }
}
