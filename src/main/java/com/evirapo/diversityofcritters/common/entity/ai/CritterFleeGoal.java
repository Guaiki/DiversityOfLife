package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class CritterFleeGoal extends Goal {

    private static final int REPATH_INTERVAL = 10;
    private static final int RETRY_INTERVAL = 2;
    private static final int FLEE_DIST_HORIZONTAL = 16;
    private static final int FLEE_DIST_VERTICAL = 7;

    private final DiverseCritter mob;
    private int repathCooldown;

    public CritterFleeGoal(DiverseCritter mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return this.mob.sensor().isFleeing();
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
        this.repathCooldown = 0;
        this.repath();
    }

    @Override
    public void tick() {
        if (--this.repathCooldown <= 0) {
            this.repath();
        }
    }

    @Override
    public void stop() {
        this.mob.getNavigation().stop();
    }

    private void repath() {
        LivingEntity threat = this.mob.sensor().nearestThreat();
        if (threat == null) {
            this.repathCooldown = REPATH_INTERVAL;
            return;
        }

        Vec3 away = DefaultRandomPos.getPosAway(
                this.mob, FLEE_DIST_HORIZONTAL, FLEE_DIST_VERTICAL, threat.position());
        boolean routed = away != null
                && this.mob.getNavigation().moveTo(away.x, away.y, away.z, this.mob.fleeSpeed());
        this.repathCooldown = routed ? REPATH_INTERVAL : RETRY_INTERVAL;
    }
}
