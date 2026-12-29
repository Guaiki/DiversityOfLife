package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter.IdleVariant;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class CritterIdleGestureGoal extends Goal {

    private record Gesture(IdleVariant variant, String clip, int weight) {}

    private final DiverseCritter mob;
    private final int cooldownTicks;
    private final int cooldownSpreadTicks;

    private final List<Gesture> gestures = new ArrayList<>();
    private int totalWeight;

    private Predicate<DiverseCritter> condition = critter -> true;

    private int nextAllowedTick;
    private @Nullable Gesture playing;

    public CritterIdleGestureGoal(@NotNull DiverseCritter mob, int cooldownTicks, int cooldownSpreadTicks) {
        this.mob = mob;
        this.cooldownTicks = cooldownTicks;
        this.cooldownSpreadTicks = Math.max(1, cooldownSpreadTicks);
    }

    public @NotNull CritterIdleGestureGoal add(@NotNull IdleVariant variant, @NotNull String name, int weight) {
        if (weight <= 0) {
            throw new IllegalArgumentException("el peso debe ser positivo, llegó " + weight + " para " + name);
        }
        this.gestures.add(new Gesture(variant, name + "_loop", weight));
        this.totalWeight += weight;
        return this;
    }

    public @NotNull CritterIdleGestureGoal condition(@NotNull Predicate<DiverseCritter> condition) {
        this.condition = condition;
        return this;
    }

    @Override
    public boolean canUse() {
        return !this.gestures.isEmpty()
                && this.mob.tickCount >= this.nextAllowedTick
                && !this.mob.isPerformingActivity()
                && this.atRest();
    }

    @Override
    public boolean canContinueToUse() {
        return this.playing != null
                && this.mob.animator().isPlaying(this.playing.clip())
                && this.atRest();
    }

    private boolean atRest() {
        return !this.mob.isMoving()
                && this.mob.onGround()
                && this.mob.getTarget() == null
                && this.mob.getLastHurtByMob() == null
                && this.mob.getSleepState() == DiverseCritter.SleepState.AWAKE
                && !this.mob.isInWaterOrBubble()
                && !this.mob.animator().isMovementLocked()
                && this.condition.test(this.mob);
    }

    @Override
    public void start() {
        this.playing = this.pick();
        this.nextAllowedTick = this.mob.tickCount + this.cooldownTicks
                + this.mob.getRandom().nextInt(this.cooldownSpreadTicks);
        this.mob.setIdleVariant(this.playing.variant());
        this.mob.animator().play(this.mob.animator().getByName(this.playing.clip()));
    }

    @Override
    public void stop() {
        if (this.playing != null && this.mob.animator().isPlaying(this.playing.clip())) {
            this.mob.animator().stop(this.mob.animator().getByName(this.playing.clip()));
        }
        if (this.playing != null && this.mob.getIdleVariant() == this.playing.variant()) {
            this.mob.setIdleVariant(IdleVariant.NONE);
        }
        this.playing = null;
    }

    private Gesture pick() {
        if (this.gestures.size() == 1) {
            return this.gestures.get(0);
        }
        int roll = this.mob.getRandom().nextInt(this.totalWeight);
        for (Gesture g : this.gestures) {
            roll -= g.weight();
            if (roll < 0) {
                return g;
            }
        }
        return this.gestures.get(this.gestures.size() - 1);
    }
}
