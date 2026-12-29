package com.evirapo.diversityofcritters.client.guidebook;

import org.jetbrains.annotations.Nullable;

public record PageTurn(@Nullable BookPage from, int direction, long startMillis) {

    public static final long DURATION_MS = 650L;
    public static final float FOCAL = 550.0F;

    public float progress(long nowMillis) {
        float p = (nowMillis - this.startMillis) / (float) DURATION_MS;
        return Math.max(0.0F, Math.min(1.0F, p));
    }

    public boolean done(long nowMillis) {
        return nowMillis - this.startMillis >= DURATION_MS;
    }

    public boolean forward() {
        return this.direction > 0;
    }

    public float angle(long nowMillis) {
        float e = ease(progress(nowMillis));
        return (float) Math.PI * (forward() ? e : 1.0F - e);
    }

    public static float ease(float p) {
        return (1.0F - (float) Math.cos(Math.PI * p)) / 2.0F;
    }

    public static float heightScale(float d, float angle) {
        return FOCAL / (FOCAL - d * (float) Math.sin(angle));
    }

    public static float projectedX(float d, float angle) {
        return d * (float) Math.cos(angle) * heightScale(d, angle);
    }

    public static boolean showsBack(float progress) {
        return progress >= 0.5F;
    }
}
