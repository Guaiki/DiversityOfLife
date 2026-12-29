package com.evirapo.diversityofcritters.common.entity.util;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.mojang.logging.LogUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public final class ThreatSensor {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final int SCAN_INTERVAL = 5;

    private static final int THREAT_MEMORY = 20;

    private static final int RING_POINTS = 48;

    public enum State { CALM, ALERT, FLEE }

    private final DiverseCritter mob;

    private State state = State.CALM;
    private int dwellTicksLeft;
    private int fleeTicks;
    private int lastThreatTick = -1_000_000;
    private boolean loggedRadiusWarning;

    private @Nullable LivingEntity scanNearest;
    private double scanNearestDistSq = Double.MAX_VALUE;
    private boolean scanInner;
    private boolean scanSprinting;

    private @Nullable LivingEntity nearest;
    private double nearestDistSq = Double.MAX_VALUE;
    private boolean anyInner;
    private boolean anyOuter;
    private boolean anySprinting;
    private boolean allCrouching;

    public ThreatSensor(DiverseCritter mob) {
        this.mob = mob;
    }

    public void tick() {
        if (!this.isEnabled()) {
            this.reset();
            return;
        }
        if (this.mob.tickCount % SCAN_INTERVAL == 0) {
            this.scan();
        }
        if (this.mob.tickCount - this.lastThreatTick > THREAT_MEMORY) {
            this.forgetThreats();
        }

        this.advance();
        this.mob.setAlert(this.state == State.ALERT);
        this.mob.setFleeing(this.state == State.FLEE);
    }

    public boolean isEnabled() {
        return !this.mob.level().isClientSide()
                && this.mob.isAlive()
                && this.mob.isWary()
                && !this.mob.isTame()
                && !this.mob.isNewborn();
    }

    private void reset() {
        if (this.state != State.CALM) {
            this.state = State.CALM;
            this.mob.setAlert(false);
            this.mob.setFleeing(false);
        }
        this.forgetThreats();
        this.dwellTicksLeft = 0;
        this.fleeTicks = 0;
    }

    private void scan() {
        this.scanInner = false;
        this.scanSprinting = false;
        this.scanNearest = null;
        this.scanNearestDistSq = Double.MAX_VALUE;

        boolean sawAny = false;
        boolean everyoneCrouching = true;

        for (Player player : this.mob.level().getEntitiesOfClass(
                Player.class, this.mob.getBoundingBox().inflate(this.mob.outerThreatRadius()))) {
            if (!this.mob.isThreat(player)) continue;
            if (!this.mob.getSensing().hasLineOfSight(player)) continue;

            if (!this.consider(player, false)) continue;
            sawAny = true;
            if (!player.isCrouching()) everyoneCrouching = false;
        }

        LivingEntity attacker = this.mob.getLastHurtByMob();
        if (attacker != null && attacker.isAlive()) {
            this.consider(attacker, true);
            sawAny = true;
            everyoneCrouching = false;
        }

        if (!sawAny) {
            return;
        }

        this.nearest = this.scanNearest;
        this.nearestDistSq = this.scanNearestDistSq;
        this.anyInner = this.scanInner;
        this.anySprinting = this.scanSprinting;
        this.anyOuter = true;
        this.allCrouching = everyoneCrouching;
        this.lastThreatTick = this.mob.tickCount;
    }

    private void forgetThreats() {
        this.nearest = null;
        this.nearestDistSq = Double.MAX_VALUE;
        this.anyInner = false;
        this.anyOuter = false;
        this.anySprinting = false;
        this.allCrouching = false;
    }

    private boolean consider(LivingEntity threat, boolean ignoreRadius) {
        double distSq = this.mob.distanceToSqr(threat);
        double outer = this.mob.outerThreatRadius();
        if (!ignoreRadius && distSq > outer * outer) {
            return false;
        }

        if (distSq < this.scanNearestDistSq) {
            this.scanNearestDistSq = distSq;
            this.scanNearest = threat;
        }
        double inner = this.mob.innerThreatRadius();
        if (ignoreRadius || distSq <= inner * inner) {
            this.scanInner = true;
        }
        if (threat.isSprinting()) {
            this.scanSprinting = true;
        }
        return true;
    }

    private void advance() {
        switch (this.state) {
            case CALM -> {
                if (this.anyInner || this.anySprinting) this.enterFlee();
                else if (this.anyOuter) this.enterAlert();
            }
            case ALERT -> {
                if (!this.anyOuter) {
                    this.state = State.CALM;
                    this.dwellTicksLeft = 0;
                } else if (this.anyInner || this.anySprinting) {
                    this.enterFlee();
                } else if (!this.allCrouching && --this.dwellTicksLeft <= 0) {
                    this.enterFlee();
                }
            }
            case FLEE -> {
                double safe = this.effectiveSafeDistance();
                boolean clear = this.nearest == null || this.nearestDistSq > safe * safe;
                if (clear || ++this.fleeTicks >= this.mob.maxFleeTicks()) {
                    this.state = State.CALM;
                    this.fleeTicks = 0;
                }
            }
        }
    }

    private void enterAlert() {
        this.state = State.ALERT;
        this.dwellTicksLeft = this.mob.alertDwellTicks();
    }

    private void enterFlee() {
        this.state = State.FLEE;
        this.fleeTicks = 0;
        this.dwellTicksLeft = 0;
    }

    private double effectiveSafeDistance() {
        double safe = this.mob.safeDistance();
        double outer = this.mob.outerThreatRadius();
        if (safe > outer) return safe;

        if (!this.loggedRadiusWarning) {
            this.loggedRadiusWarning = true;
            LOGGER.error("{}: safeDistance ({}) debe ser mayor que outerThreatRadius ({}). "
                            + "Se clampa a {} para evitar el bucle huida-alerta-huida.",
                    this.mob.getType().getDescriptionId(), safe, outer, outer * 1.5D);
        }
        return outer * 1.5D;
    }

    public State state() { return this.state; }

    public boolean isAlerted() { return this.state == State.ALERT; }

    public boolean isFleeing() { return this.state == State.FLEE; }

    public boolean hasThreat() { return this.isEnabled() && this.anyOuter; }

    public int lastThreatTick() { return this.lastThreatTick; }

    public int ticksSinceThreat() {
        return this.anyOuter ? 0 : this.mob.tickCount - this.lastThreatTick;
    }

    public @Nullable LivingEntity nearestThreat() { return this.nearest; }

    public double nearestDistance() {
        return this.nearest == null ? -1.0D : Math.sqrt(this.nearestDistSq);
    }

    public int dwellTicksLeft() { return this.dwellTicksLeft; }

    public boolean isTimerFrozen() { return this.allCrouching; }

    public void spawnDebugRings(ServerLevel level) {
        this.ring(level, this.mob.innerThreatRadius(), true);
        this.ring(level, this.mob.outerThreatRadius(), false);
    }

    private void ring(ServerLevel level, double radius, boolean inner) {
        for (int i = 0; i < RING_POINTS; i++) {
            double angle = (Math.PI * 2.0D / RING_POINTS) * i;
            level.sendParticles(
                    inner ? ParticleTypes.FLAME : ParticleTypes.HAPPY_VILLAGER,
                    this.mob.getX() + Math.cos(angle) * radius,
                    this.mob.getY() + 0.2D,
                    this.mob.getZ() + Math.sin(angle) * radius,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }
}
