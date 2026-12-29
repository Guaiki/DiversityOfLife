package com.evirapo.diversityofcritters.client.locomotion.math;

public final class SupportFilter {

    public static final float MIN_PLANT = 0.05f;

    public static final float FADE_BAND = 0.5f;

    private SupportFilter() {
    }

    public static int reference(float[] lifts, float[] plants, int count) {
        int best = -1;
        float bestMagnitude = Float.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            if (plants[i] <= MIN_PLANT) {
                continue;
            }
            final float magnitude = Math.abs(lifts[i]);
            if (magnitude < bestMagnitude) {
                bestMagnitude = magnitude;
                best = i;
            }
        }
        return best;
    }

    public static float reachEnvelope(float hipDx, float hipDz, float sinMaxPitch, float sinMaxRoll,
                                      float tiltEfficiency, float stretchRange) {
        final float tilt = Math.abs(hipDz * sinMaxPitch) + Math.abs(hipDx * sinMaxRoll);
        return tiltEfficiency * tilt + stretchRange;
    }

    public static float fade(float excess, float limit) {
        if (excess <= limit) {
            return 1.0f;
        }
        final float band = limit * FADE_BAND;
        if (band <= 0.0f) {
            return 0.0f;
        }
        return Math.max(0.0f, 1.0f - (excess - limit) / band);
    }

    public static float support(float terrainExcess, float envelope, float strideExcess, float strideTolerance) {
        return Math.min(fade(terrainExcess, envelope), fade(strideExcess, strideTolerance));
    }
}
