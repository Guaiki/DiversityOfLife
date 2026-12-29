package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter.SleepState;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

public class SleepBehaviorGoal extends Goal {

    private static final int NIGHT_START = 13000;
    private static final int NIGHT_END = 23000;

    private static final int OPEN_SPREAD = 300;
    private static final int CLOSE_SPREAD = 450;
    private static final int ROUSE_SPREAD = 450;
    private static final long SALT_OPEN = 0x5EEDL;
    private static final long SALT_CLOSE = 0xDA7AL;

    private static final int SETTLE_SPREAD = 300;

    private static final int MIN_SLEEP_TICKS = 2400;
    private static final int MAX_SLEEP_TICKS = 6000;

    private static final int MIN_AWAKE_TICKS = 600;
    private static final int MAX_AWAKE_TICKS = 1800;

    private static final int FORCED_WAKE_COOLDOWN = 600;

    private final DiverseCritter entity;

    private int phaseUntilTick;

    private int sleepUntilTick;
    private int noSleepUntilTick;

    private int settleUntilTick;
    private boolean settleArmed;

    private int rouseEarly;

    private boolean scheduleForced;
    private boolean forcedWake;

    private boolean sedatedRun;

    public SleepBehaviorGoal(DiverseCritter entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.entity.getSleepState() != SleepState.AWAKE) {
            return true;
        }

        if (this.entity.isSedated()) {
            return !this.entity.isInWater();
        }

        if (this.entity.consumeScheduleChanged()) {
            this.scheduleForced = true;
            this.noSleepUntilTick = 0;
            this.settleArmed = false;
        }

        if (this.entity.hasUrgentNeed()) {
            return false;
        }

        if (this.scheduleForced && this.inNaturalSleepPeriod()) {
            this.scheduleForced = false;
            this.settleArmed = false;
            return true;
        }

        if (!this.inSleepWindow()) {
            this.settleArmed = false;
            return false;
        }
        if (!this.settleArmed) {
            this.settleUntilTick = this.entity.tickCount + this.entity.getRandom().nextInt(SETTLE_SPREAD);
            this.settleArmed = true;
        }
        if (this.entity.tickCount < this.noSleepUntilTick) {
            return false;
        }
        if (this.entity.sensor().isEnabled()
                && this.entity.sensor().ticksSinceThreat() < this.entity.reSleepCooldownTicks()) {
            return false;
        }
        if (entity.isInWater() || entity.isVehicle() || entity.isAttacking()
                || entity.isCleaning() || entity.isOrderedToSit()) {
            return false;
        }
        if (this.entity.tickCount < this.settleUntilTick) {
            return false;
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (entity.getSleepState() == SleepState.AWAKENING) {
            return this.entity.tickCount < this.phaseUntilTick;
        }

        if (this.entity.isSedated()) {
            this.sedatedRun = true;
        }
        if (this.sedatedRun) {
            if (!this.entity.isSedated()) {
                this.startWaking(false);
            } else if (this.entity.isInWater()) {
                this.startWaking(true);
            }
            return true;
        }

        if (entity.hurtTime > 0 || entity.isInWater() || entity.sensor().hasThreat() || entity.hasUrgentNeed()) {
            this.startWaking(true);
            return true;
        }

        if (this.entity.tickCount >= this.sleepUntilTick || !this.canKeepSleeping()) {
            this.startWaking(false);
            return true;
        }

        return true;
    }

    @Override
    public void start() {
        entity.getNavigation().stop();
        this.forcedWake = false;
        this.sedatedRun = this.entity.isSedated();
        this.sleepUntilTick = this.entity.tickCount + this.randomBetween(MIN_SLEEP_TICKS, MAX_SLEEP_TICKS);
        this.rouseEarly = this.entity.getRandom().nextInt(ROUSE_SPREAD);

        SleepState restored = entity.getSleepState();
        if (restored == SleepState.AWAKE) {
            entity.setSleepState(SleepState.PREPARING);
            this.phaseUntilTick = this.entity.tickCount + entity.getPreparingSleepDuration();
        } else {
            this.phaseUntilTick = this.entity.tickCount + (restored == SleepState.AWAKENING
                    ? entity.getAwakeningDuration()
                    : entity.getPreparingSleepDuration());
        }
    }

    @Override
    public void stop() {
        entity.setSleepState(SleepState.AWAKE);
        this.noSleepUntilTick = this.entity.tickCount + (this.forcedWake
                ? FORCED_WAKE_COOLDOWN
                : this.randomBetween(MIN_AWAKE_TICKS, MAX_AWAKE_TICKS));
        this.forcedWake = false;
        this.sedatedRun = false;
    }

    @Override
    public void tick() {
        switch (entity.getSleepState()) {
            case PREPARING -> {
                if (this.entity.tickCount >= this.phaseUntilTick) {
                    entity.setSleepState(SleepState.SLEEPING);
                }
            }
            case SLEEPING -> entity.getNavigation().stop();
            default -> { }
        }
    }

    private void startWaking(boolean forced) {
        if (entity.getSleepState() != SleepState.AWAKENING) {
            entity.setSleepState(SleepState.AWAKENING);
            this.phaseUntilTick = this.entity.tickCount + entity.getAwakeningDuration();
            this.forcedWake = forced;
        }
    }

    private boolean inSleepWindow() {
        return this.betweenOpenAndClose(this.windowOpen(), this.windowClose());
    }

    private boolean canKeepSleeping() {
        long rawOpen = entity.isDiurnal() ? NIGHT_START : NIGHT_END;
        return this.betweenOpenAndClose(rawOpen, this.windowClose() - this.rouseEarly);
    }

    private boolean betweenOpenAndClose(long open, long close) {
        long time = entity.level().getDayTime() % 24000L;
        return entity.isDiurnal() ? (time >= open && time < close) : (time >= open || time < close);
    }

    private boolean inNaturalSleepPeriod() {
        long time = entity.level().getDayTime() % 24000L;
        boolean night = time >= NIGHT_START && time < NIGHT_END;
        return entity.isDiurnal() == night;
    }

    private long windowOpen() {
        return (entity.isDiurnal() ? NIGHT_START : NIGHT_END) + this.inwardOffset(SALT_OPEN, OPEN_SPREAD);
    }

    private long windowClose() {
        return (entity.isDiurnal() ? NIGHT_END : NIGHT_START) - this.inwardOffset(SALT_CLOSE, CLOSE_SPREAD);
    }

    private int randomBetween(int min, int max) {
        return min + this.entity.getRandom().nextInt(max - min + 1);
    }

    private int inwardOffset(long salt, int spread) {
        long bits = entity.getUUID().getLeastSignificantBits() ^ salt;
        return (int) Math.floorMod(bits, (long) spread);
    }
}
