package com.evirapo.diversityofcritters.client.locomotion.math;

public final class Spring {

    static final float HALF_LIFE_TO_OMEGA = 1.678347f;

    private static final float INSTANT = 1.0e-5f;

    private float omega;
    private float value;
    private float velocity;

    public Spring(float halfLifeSeconds) {
        this.setHalfLife(halfLifeSeconds);
    }

    public void setHalfLife(float halfLifeSeconds) {
        this.omega = halfLifeSeconds <= INSTANT ? Float.POSITIVE_INFINITY : HALF_LIFE_TO_OMEGA / halfLifeSeconds;
    }

    public void snap(float newValue) {
        this.value = newValue;
        this.velocity = 0.0f;
    }

    public float value() {
        return this.value;
    }

    public float velocity() {
        return this.velocity;
    }

    public float update(float target, float dt) {
        if (dt <= 0.0f) {
            return this.value;
        }
        if (Float.isInfinite(this.omega)) {
            this.snap(target);
            return this.value;
        }

        final float c1 = this.value - target;
        final float c2 = this.velocity + this.omega * c1;
        final float decay = (float) Math.exp(-this.omega * dt);

        this.value = target + (c1 + c2 * dt) * decay;
        this.velocity = (this.velocity - this.omega * c2 * dt) * decay;
        return this.value;
    }

    public static float blendFactor(float rate, float dt) {
        return dt <= 0.0f ? 0.0f : 1.0f - (float) Math.exp(-rate * dt);
    }
}
