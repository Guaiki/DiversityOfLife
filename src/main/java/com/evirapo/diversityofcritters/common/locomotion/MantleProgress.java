package com.evirapo.diversityofcritters.common.locomotion;

public final class MantleProgress {

    static final double STANDING = 1.0e-3;
    static final double ON_TOP = 1.0 - 1.0e-3;

    public MantlePhase phase = MantlePhase.NONE;
    public float t;
    public float h;

    public static MantleProgress of(double y, double startY, double lipY, double ticks, double forward,
                                    double bodyHalfWidth, MantleProfile profile, MantleProgress out) {
        return of(y, startY, lipY, ticks, forward, bodyHalfWidth, profile, false, out);
    }

    public static MantleProgress of(double y, double startY, double lipY, double ticks, double forward,
                                    double bodyHalfWidth, MantleProfile profile, boolean fromClimb,
                                    MantleProgress out) {
        final double rise = lipY - startY;
        final double h = rise > 1.0e-6 ? clamp01((y - startY) / rise) : 1.0;
        out.h = (float) h;

        if (h >= ON_TOP) {
            out.phase = MantlePhase.RECOVER;
            out.t = (float) clamp01((forward + bodyHalfWidth) / profile.recoverDistance);
        } else if (h >= profile.crestStart) {
            out.phase = MantlePhase.CREST;
            out.t = (float) ((h - profile.crestStart) / (1.0 - profile.crestStart));
        } else if (!fromClimb && h <= STANDING && ticks < profile.reachTicks) {
            out.phase = MantlePhase.REACH;
            out.t = (float) clamp01(ticks / profile.reachTicks);
        } else {
            out.phase = MantlePhase.RISE;
            out.t = (float) (h / profile.crestStart);
        }
        return out;
    }

    public static final float CLIMB_PITCH = 90.0f;

    public static float pitchDegrees(MantlePhase phase, float t, MantleProfile profile) {
        return pitchDegrees(phase, t, profile, false);
    }

    public static float pitchDegrees(MantlePhase phase, float t, MantleProfile profile, boolean fromClimb) {
        final float s = smoothstep(t);
        return switch (phase) {
            case NONE -> 0.0f;
            case REACH -> lerp(easeOut(t), 0.0f, profile.reachPitch);
            case RISE -> lerp(s, fromClimb ? CLIMB_PITCH : profile.reachPitch, profile.risePitch);
            case CREST -> lerp(s, profile.risePitch, profile.crestPitch);
            case RECOVER -> lerp(s, profile.crestPitch, 0.0f);
        };
    }

    public static float archDegrees(MantlePhase phase, float t, MantleProfile profile) {
        return archDegrees(phase, t, profile, false);
    }

    public static float archDegrees(MantlePhase phase, float t, MantleProfile profile, boolean fromClimb) {
        final float s = smoothstep(t);
        return switch (phase) {
            case NONE -> 0.0f;
            case REACH -> lerp(easeOut(t), 0.0f, -profile.rearArchDegrees);
            case RISE -> fromClimb ? lerp(s, 0.0f, -profile.rearArchDegrees) : -profile.rearArchDegrees;
            case CREST -> lerp(s, -profile.rearArchDegrees, profile.archDegrees);
            case RECOVER -> lerp(s, profile.archDegrees, 0.0f);
        };
    }

    public static float easeOut(float x) {
        final float t = x < 0.0f ? 0.0f : Math.min(x, 1.0f);
        final float u = 1.0f - t;
        return 1.0f - u * u;
    }

    public static float smoothstep(float x) {
        final float t = x < 0.0f ? 0.0f : Math.min(x, 1.0f);
        return t * t * (3.0f - 2.0f * t);
    }

    private static float lerp(float t, float from, float to) {
        return from + (to - from) * t;
    }

    private static double clamp01(double x) {
        return x < 0.0 ? 0.0 : Math.min(x, 1.0);
    }
}
