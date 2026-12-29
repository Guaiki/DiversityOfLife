package com.evirapo.diversityofcritters.client.locomotion;

import com.evirapo.diversityofcritters.client.locomotion.math.Spring;

public final class StanceTracker {

    static final float ENVELOPE_RELAX = 0.5f;
    static final float MIN_CYCLE = 0.5f;
    static final float LIFTED_AT = 0.3f;
    static final float SWING_SPEED = 20.0f;
    static final float STILL_SPEED = 1.0f;
    static final float STILL_TIME = 0.4f;
    static final float ENTER_STANCE = 0.6f;
    static final float LEAVE_STANCE = 0.4f;
    static final float WEIGHT_RATE = 15.0f;

    private StanceTracker() {
    }

    public static float update(LocomotionState.LegState leg, float soleHeight, float dt) {
        if (dt <= 0.0f) {
            return leg.plantWeight;
        }

        if (!leg.stanceSeeded) {
            leg.envelopeLow = soleHeight;
            leg.envelopeHigh = soleHeight;
            leg.lastSoleHeight = soleHeight;
            leg.stillSeconds = 0.0f;
            leg.plantWeight = leg.contactOverride >= 0.0f ? leg.contactOverride : 1.0f;
            leg.stanceSeeded = true;
            return leg.plantWeight;
        }

        final float relax = Spring.blendFactor(ENVELOPE_RELAX, dt);
        leg.envelopeLow = Math.min(leg.envelopeLow + (soleHeight - leg.envelopeLow) * relax, soleHeight);
        leg.envelopeHigh = Math.max(leg.envelopeHigh + (soleHeight - leg.envelopeHigh) * relax, soleHeight);

        final float cycle = leg.envelopeHigh - leg.envelopeLow;
        float lifted = cycle < MIN_CYCLE ? 0.0f : (soleHeight - leg.envelopeLow) / cycle;

        final float risingSpeed = (soleHeight - leg.lastSoleHeight) / dt;
        leg.lastSoleHeight = soleHeight;
        leg.stillSeconds = Math.abs(risingSpeed) < STILL_SPEED ? leg.stillSeconds + dt : 0.0f;
        lifted *= 1.0f - smoothstep(leg.stillSeconds / STILL_TIME);

        final float lowEnough = 1.0f - smoothstep(lifted / LIFTED_AT);
        final float slowEnough = 1.0f - clamp01(risingSpeed / SWING_SPEED);
        float stance = lowEnough * slowEnough;
        if (leg.contactOverride >= 0.0f) {
            stance = leg.contactOverride;
        }

        final float threshold = leg.plantWeight > 0.5f ? LEAVE_STANCE : ENTER_STANCE;
        final float target = stance > threshold ? stance : 0.0f;
        leg.plantWeight += (target - leg.plantWeight) * Spring.blendFactor(WEIGHT_RATE, dt);
        return leg.plantWeight;
    }

    private static float clamp01(float x) {
        return x < 0.0f ? 0.0f : Math.min(x, 1.0f);
    }

    private static float smoothstep(float x) {
        final float t = clamp01(x);
        return t * t * (3.0f - 2.0f * t);
    }
}
