package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import net.darkblade.deluxelib.entity.ai.goal.PhasedActivityGoal;
import net.minecraft.world.entity.LivingEntity;

public class CritterOrderedSitGoal extends PhasedActivityGoal<DiverseCritter> {

    private static final double OWNER_HELP_RANGE_SQR = 144.0D;

    public CritterOrderedSitGoal(DiverseCritter critter) {
        super(critter, "ordered_sit_enter", "ordered_sit_loop", "ordered_sit_exit");
        repeatIndefinitely();
    }

    @Override
    protected boolean shouldStart() {
        if (!mob.isTame() || mob.isInWaterOrBubble() || !mob.onGround() || !mob.isOrderedToSit()) {
            return false;
        }
        LivingEntity owner = mob.getOwner();
        return owner == null
                || mob.distanceToSqr(owner) >= OWNER_HELP_RANGE_SQR
                || owner.getLastHurtByMob() == null;
    }

    @Override
    protected boolean shouldContinue() {
        return mob.isOrderedToSit();
    }

    @Override
    protected void onActivityStart() {
        mob.setInSittingPose(true);
    }

    @Override
    protected void onActivityDone(boolean interrupted) {
        mob.setInSittingPose(false);
    }
}
