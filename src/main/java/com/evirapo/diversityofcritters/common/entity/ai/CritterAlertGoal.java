package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.EnumSet;
import java.util.NoSuchElementException;

public class CritterAlertGoal extends Goal {

    private static final Logger LOGGER = LogUtils.getLogger();

    private final DiverseCritter mob;

    private boolean clipMissing;

    public CritterAlertGoal(DiverseCritter mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return this.mob.sensor().isAlerted();
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.plant();
        this.playEnterClip();
    }

    private void playEnterClip() {
        if (this.clipMissing) return;
        try {
            this.mob.animator().play(this.mob.animator().getByName("alert_enter"));
        } catch (NoSuchElementException e) {
            this.clipMissing = true;
            LOGGER.error("{} tiene isWary() = true pero no ha registrado 'alert_enter' / 'alert_loop' "
                            + "en registerAnimations(). Se alerta sin pose.",
                    this.mob.getType().getDescriptionId());
        }
    }

    @Override
    public void tick() {
        this.plant();
        LivingEntity threat = this.mob.sensor().nearestThreat();
        if (threat != null) {
            this.mob.getLookControl().setLookAt(threat.getX(), threat.getEyeY(), threat.getZ());
        }
    }

    private void plant() {
        this.mob.getNavigation().stop();
        Vec3 velocity = this.mob.getDeltaMovement();
        this.mob.setDeltaMovement(0.0D, velocity.y, 0.0D);
    }
}
