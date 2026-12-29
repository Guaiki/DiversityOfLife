package com.evirapo.diversityofcritters.client.locomotion;

import com.evirapo.diversityofcritters.common.locomotion.ILocomotionSubject;
import com.mojang.logging.LogUtils;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.slf4j.Logger;

@OnlyIn(Dist.CLIENT)
public abstract class LocomotionRig<T extends LivingEntity & ILocomotionSubject> {

    protected static final Logger LOGGER = LogUtils.getLogger();

    private static final double STILL_BLOCKS = 1.0e-4;

    private boolean disabled;
    private boolean nonFiniteReported;

    protected abstract void solve(T entity, LocomotionState state, float partialTick, float dt);

    protected void prepareState(LocomotionState state) {
    }

    public final void apply(T entity, float partialTick) {
        if (this.disabled) {
            return;
        }

        final LocomotionState state = LocomotionStateCache.of(entity);
        state.rigName = this.getClass().getSimpleName();
        this.prepareState(state);

        final boolean firstPass = state.beginFrame(LocomotionClock.frame(), LocomotionClock.frameNanos());
        final float dt = state.frameSeconds;

        final double y = entity.getY();
        double verticalMove = 0.0;
        if (firstPass) {
            verticalMove = Math.abs(y - state.lastEntityY);
            if (state.initialised && verticalMove > LocomotionState.TELEPORT_BLOCKS) {
                state.reset();
            }
            state.lastEntityY = y;
        }

        final float gateTarget = this.isActive(entity) ? 1.0f : 0.0f;
        if (state.initialised) {
            state.gate.update(gateTarget, dt);
        } else {
            state.gate.snap(gateTarget);
        }

        if (entity.onGround()) {
            state.airborneSeconds = 0.0f;
        } else if (firstPass && verticalMove > STILL_BLOCKS) {
            state.airborneSeconds += dt;
        }

        state.bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);

        this.solve(entity, state, partialTick, dt);
        state.initialised = true;
    }

    protected boolean isActive(T entity) {
        return !LocomotionDebugFlags.bypass()
                && !entity.isLocomotionSuspended()
                && entity.level().getEntity(entity.getId()) == entity;
    }

    public final float mantleCycleHold(T entity) {
        final LocomotionState state = LocomotionStateCache.peek(entity);
        return state == null ? 0.0f
                : Mth.clamp(state.mantleAuthority.value(), 0.0f, 1.0f) * Mth.clamp(state.mantleCycleHold, 0.0f, 1.0f);
    }

    protected final void disable(String reason) {
        if (!this.disabled) {
            this.disabled = true;
            LOGGER.warn("[Locomotion] {} disabled: {}", this.getClass().getSimpleName(), reason);
        }
    }

    public final boolean isDisabled() {
        return this.disabled;
    }

    protected final boolean finite(float value, String what) {
        if (Float.isFinite(value)) {
            return true;
        }
        if (!this.nonFiniteReported) {
            this.nonFiniteReported = true;
            LOGGER.warn("[Locomotion] {} produced a non-finite {}; leaving the pose uncorrected",
                    this.getClass().getSimpleName(), what);
        }
        return false;
    }
}
