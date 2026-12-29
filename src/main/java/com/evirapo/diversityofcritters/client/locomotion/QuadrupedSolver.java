package com.evirapo.diversityofcritters.client.locomotion;

import com.evirapo.diversityofcritters.client.locomotion.math.PlaneFit;
import com.evirapo.diversityofcritters.client.locomotion.math.Spring;
import com.evirapo.diversityofcritters.client.locomotion.math.SupportFilter;
import com.evirapo.diversityofcritters.client.locomotion.math.TrimmedMean;
import org.joml.Matrix3f;
import org.joml.Vector3f;

public final class QuadrupedSolver {

    static final float CONTACT_DEPTH = 1.0f;
    static final float STANDING_WEIGHT = 0.4f;
    static final float DROP_RELEASE_SECONDS = 0.08f;
    static final float ACQUIRE_HALF_LIFE = 0.04f;
    static final float RELEASE_HALF_LIFE = 0.15f;
    static final float WEIGHT_RATE = 15.0f;
    static final float PITCH_HALF_LIFE = 0.18f;
    static final float MANTLE_PITCH_HALF_LIFE = 0.08f;
    static final float TILT_EFFICIENCY = 0.85f;

    final int legCount;
    final float maxPitch;
    final float maxRoll;
    final float stretchLimit;
    final float maxDrop;
    final float legLength;

    final float[] hipX;
    final float[] hipZ;
    final float[] soleUp;
    final float[] groundUp;

    final float[] weight;
    final float[] bodySample;
    final float[] bodyLift;
    private final float[] footLift;
    private final int[] order;
    private final PlaneFit.Plane plane = new PlaneFit.Plane();

    float mantleAuthority;
    float mantlePitch;
    boolean snap;

    float pitchTarget;
    float rollTarget;
    float dropTarget;
    float authority;

    public QuadrupedSolver(int legCount, float maxPitchRad, float maxRollRad, float stretchLimit,
                           float maxDropFraction, float legLength) {
        this.legCount = legCount;
        this.maxPitch = maxPitchRad;
        this.maxRoll = maxRollRad;
        this.stretchLimit = stretchLimit;
        this.maxDrop = maxDropFraction * legLength;
        this.legLength = legLength;
        this.hipX = new float[legCount];
        this.hipZ = new float[legCount];
        this.soleUp = new float[legCount];
        this.groundUp = new float[legCount];
        this.weight = new float[legCount];
        this.bodySample = new float[legCount];
        this.bodyLift = new float[legCount];
        this.footLift = new float[legCount];
        this.order = new int[legCount];
    }

    public void solve(LocomotionState state, float gate, float dt) {
        final LocomotionState.LegState[] legs = state.legs();
        final boolean smooth = state.initialised && !this.snap;
        final float follow = Spring.blendFactor(WEIGHT_RATE, dt);
        final float footLag = 1.0f - clamp01(this.mantleAuthority);

        for (int i = 0; i < this.legCount; i++) {
            final LocomotionState.LegState leg = legs[i];
            final float lift = this.groundUp[i] - this.soleUp[i];
            leg.debugLift = smoothFoot(leg.footLift, lift, dt, smooth, footLag);

            final float contact = state.falling() ? 0.0f : clamp01(leg.footLift.value() / CONTACT_DEPTH);
            leg.contactWeight = smooth ? leg.contactWeight + (contact - leg.contactWeight) * follow : contact;
            this.weight[i] = Math.max(leg.plantWeight, leg.contactWeight);
        }

        final int reference = SupportFilter.reference(this.footLifts(legs), this.weight, this.legCount);
        final float stretchRange = 2.0f * this.stretchLimit * this.legLength;
        for (int i = 0; i < this.legCount; i++) {
            final LocomotionState.LegState leg = legs[i];
            if (reference < 0) {
                this.bodySample[i] = this.groundUp[i] - this.soleUp[i];
                continue;
            }
            final float envelope = SupportFilter.reachEnvelope(
                    this.hipX[i] - this.hipX[reference], this.hipZ[i] - this.hipZ[reference],
                    (float) Math.sin(this.maxPitch), (float) Math.sin(this.maxRoll), TILT_EFFICIENCY, stretchRange);
            final float support = SupportFilter.support(
                    this.groundUp[reference] - this.groundUp[i], envelope,
                    this.soleUp[i] - this.soleUp[reference], stretchRange);
            leg.support = smooth ? leg.support + (support - leg.support) * follow : support;
            this.weight[i] *= leg.support;

            this.bodySample[i] = this.groundUp[i] - this.soleUp[reference];
        }
        for (int i = 0; i < this.legCount; i++) {
            this.bodyLift[i] = smoothFoot(legs[i].bodyLift, this.bodySample[i], dt, smooth, footLag);
        }

        PlaneFit.fit(this.hipX, this.hipZ, this.bodyLift, this.weight, this.legCount, this.plane);
        this.pitchTarget = clamp((float) Math.atan(this.plane.slopeZ), this.maxPitch);
        this.rollTarget = clamp((float) -Math.atan(this.plane.slopeX), this.maxRoll);
        final float consensus = TrimmedMean.of(this.bodyLift, this.weight, this.order, this.legCount);
        this.dropTarget = clamp(-consensus, this.maxDrop);

        float standing = 0.0f;
        for (int i = 0; i < this.legCount; i++) {
            standing += this.weight[i];
        }
        this.authority = gate * smoothstep(standing / STANDING_WEIGHT);
        final float grounded = 1.0f - smoothstep(state.airborneSeconds / DROP_RELEASE_SECONDS);

        float pitch = this.pitchTarget * this.authority;
        float roll = this.rollTarget * this.authority;
        float drop = this.dropTarget * this.authority * grounded;
        final float mantle = clamp01(this.mantleAuthority);
        if (mantle > 0.0f) {
            pitch += (this.mantlePitch * gate - pitch) * mantle;
            roll *= 1.0f - mantle;
            drop *= 1.0f - mantle;
        }
        state.pelvisPitch.setHalfLife(PITCH_HALF_LIFE + (MANTLE_PITCH_HALF_LIFE - PITCH_HALF_LIFE) * mantle);
        updateOrSnap(state.pelvisPitch, pitch, dt, smooth);
        updateOrSnap(state.pelvisRoll, roll, dt, smooth);
        updateOrSnap(state.pelvisDrop, drop, dt, smooth);
    }

    private float[] footLifts(LocomotionState.LegState[] legs) {
        for (int i = 0; i < this.legCount; i++) {
            this.footLift[i] = legs[i].footLift.value();
        }
        return this.footLift;
    }

    public static float appliedResidual(float residual, float footWeight, float gate) {
        return residual > 0.0f ? residual * gate : residual * footWeight * gate;
    }

    public float stretchFor(float residual) {
        return clamp(-residual / this.legLength, this.stretchLimit);
    }

    public static void hipShift(Matrix3f scratch, float xRot, float yRot, float zRot, float dPitch, float dRoll,
                                float hx, float hy, float hz, Vector3f out) {
        scratch.rotationZYX(zRot + dRoll, yRot, xRot + dPitch);
        scratch.transform(hx, hy, hz, out);
        final float afterX = out.x;
        final float afterY = out.y;
        final float afterZ = out.z;
        scratch.rotationZYX(zRot, yRot, xRot);
        scratch.transform(hx, hy, hz, out);
        out.set(afterX - out.x, afterY - out.y, afterZ - out.z);
    }

    private static float smoothFoot(Spring spring, float target, float dt, boolean smooth, float lag) {
        if (!smooth) {
            spring.snap(target);
            return target;
        }
        final float held = spring.value();
        final boolean acquiring = target * held < 0.0f || Math.abs(target) > Math.abs(held);
        spring.setHalfLife((acquiring ? ACQUIRE_HALF_LIFE : RELEASE_HALF_LIFE) * lag);
        return spring.update(target, dt);
    }

    private static void updateOrSnap(Spring spring, float target, float dt, boolean smooth) {
        if (smooth) {
            spring.update(target, dt);
        } else {
            spring.snap(target);
        }
    }

    static float clamp(float value, float limit) {
        return Math.max(-limit, Math.min(limit, value));
    }

    private static float clamp01(float x) {
        return x < 0.0f ? 0.0f : Math.min(x, 1.0f);
    }

    private static float smoothstep(float x) {
        final float t = clamp01(x);
        return t * t * (3.0f - 2.0f * t);
    }
}
