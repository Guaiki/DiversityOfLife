package com.evirapo.diversityofcritters.client.locomotion.mantle;

import com.evirapo.diversityofcritters.common.locomotion.MantlePhase;
import com.evirapo.diversityofcritters.common.locomotion.MantleProfile;
import com.evirapo.diversityofcritters.common.locomotion.MantleProgress;

public final class GripPlanner {

    public static final double FACE_GAP = 0.02;

    private GripPlanner() {
    }

    public static final class Hand {
        public double height;
        public double depth;
        public float anchorWeight;
        public float swingWeight;

        void set(double height, double depth, float anchorWeight, float swingWeight) {
            this.height = height;
            this.depth = depth;
            this.anchorWeight = anchorWeight;
            this.swingWeight = swingWeight;
        }
    }

    public static void plan(MantlePhase phase, float t, double lipHeight, MantleProfile profile,
                            Hand first, Hand second) {
        plan(phase, t, lipHeight, profile, false, first, second);
    }

    public static void plan(MantlePhase phase, float t, double lipHeight, MantleProfile profile, boolean fromClimb,
                            Hand first, Hand second) {
        final float s = MantleProgress.smoothstep(t);
        if (fromClimb && phase == MantlePhase.RISE) {
            first.set(lipHeight, profile.lipInset, 1.0f, 0.0f);
            second.set(lipHeight, profile.lipInset, 1.0f, 0.0f);
            return;
        }
        switch (phase) {
            case REACH -> {
                final float u0 = half(t, 0);
                final float u1 = half(t, 1);
                first.set(lipHeight * profile.firstGripLow, -FACE_GAP, MantleProgress.smoothstep(u0), arc(u0));
                second.set(lipHeight * profile.firstGripHigh, -FACE_GAP, MantleProgress.smoothstep(u1), arc(u1));
            }
            case RISE -> climb(t, lipHeight, profile, first, second);
            case CREST -> {
                ontoTop(first, half(t, 0), lipHeight, profile);
                ontoTop(second, half(t, 1), lipHeight, profile);
            }
            case RECOVER -> {
                first.set(lipHeight, profile.plantDepth, 1.0f - s, 0.0f);
                second.set(lipHeight, profile.plantDepth, 1.0f - s, 0.0f);
            }
            default -> {
                first.set(0.0, 0.0, 0.0f, 0.0f);
                second.set(0.0, 0.0, 0.0f, 0.0f);
            }
        }
    }

    static float half(float t, int which) {
        return Math.max(0.0f, Math.min(t * 2.0f - which, 1.0f));
    }

    private static float arc(float u) {
        return u <= 0.0f || u >= 1.0f ? 0.0f : (float) Math.sin(Math.PI * u);
    }

    private static void ontoTop(Hand hand, float u, double lipHeight, MantleProfile profile) {
        final float s = MantleProgress.smoothstep(u);
        final float bulge = arc(u);
        hand.set(lipHeight + profile.swingOut * 0.5 * bulge, lerp(s, profile.lipInset, profile.plantDepth), 1.0f, bulge);
    }

    public static void planHind(MantlePhase phase, float t, double lipHeight, double firstDepth,
                                double secondDepth, double approach, double firstFace, double secondFace,
                                MantleProfile profile, Hand first, Hand second) {
        switch (phase) {
            case REACH -> {
                approachStep(first, firstDepth, approach, half(t, 0), profile);
                approachStep(second, secondDepth, approach, half(t, 1), profile);
                return;
            }
            default -> {
            }
        }
        firstDepth = Math.min(firstDepth + approach, -FACE_GAP);
        secondDepth = Math.min(secondDepth + approach, -FACE_GAP);
        switch (phase) {
            case RISE -> {
                final int swings = 2 * profile.hindSteps;
                if (swings == 0) {
                    first.set(0.0, stepDepth(firstDepth, 0, profile), 1.0f, 0.0f);
                    second.set(0.0, stepDepth(secondDepth, 0, profile), 1.0f, 0.0f);
                    return;
                }
                final float scaled = Math.max(0.0f, Math.min(t, 1.0f)) * swings;
                final int swing = Math.min((int) scaled, swings - 1);
                final float u = scaled - swing;
                final int firstDone = (swing + 1) / 2;
                final int secondDone = swing / 2;
                if (swing % 2 == 0) {
                    step(first, firstDepth, firstDone, u, profile);
                    second.set(0.0, stepDepth(secondDepth, secondDone, profile), 1.0f, 0.0f);
                } else {
                    first.set(0.0, stepDepth(firstDepth, firstDone, profile), 1.0f, 0.0f);
                    step(second, secondDepth, secondDone, u, profile);
                }
            }
            case CREST -> {
                final double firstGround = stepDepth(firstDepth, profile.hindSteps, profile);
                final double secondGround = stepDepth(secondDepth, profile.hindSteps, profile);
                final float half = HIND_SCRAMBLE_END * 0.5f;
                final float u0 = Math.min(t / half, 1.0f);
                final float u1 = Math.max(0.0f, Math.min((t - half) / half, 1.0f));
                if (u0 < 1.0f) {
                    scramble(first, firstGround, firstFace, u0, profile);
                } else {
                    first.set(firstFace, -FACE_GAP, 1.0f, 0.0f);
                }
                if (u1 <= 0.0f) {
                    second.set(0.0, secondGround, 1.0f, 0.0f);
                } else if (u1 < 1.0f) {
                    scramble(second, secondGround, secondFace, u1, profile);
                } else {
                    second.set(secondFace, -FACE_GAP, 1.0f, 0.0f);
                }
            }
            case RECOVER -> {
                final float hold = 1.0f - MantleProgress.smoothstep((t - HIND_ONTO_TOP) / (1.0f - HIND_ONTO_TOP));
                ontoTopFromFace(first, Math.min(t / (HIND_ONTO_TOP * 0.5f), 1.0f), firstFace, lipHeight, hold, profile);
                ontoTopFromFace(second, Math.max(0.0f, Math.min((t - HIND_ONTO_TOP * 0.5f) / (HIND_ONTO_TOP * 0.5f), 1.0f)),
                        secondFace, lipHeight, hold, profile);
            }
            default -> {
                first.set(0.0, 0.0, 0.0f, 0.0f);
                second.set(0.0, 0.0, 0.0f, 0.0f);
            }
        }
    }

    static final float HIND_SCRAMBLE_END = 0.6f;

    static final float HIND_ONTO_TOP = 0.6f;

    private static void ontoTopFromFace(Hand hand, float u, double faceHeight, double lipHeight, float weight,
                                        MantleProfile profile) {
        final float rise = MantleProgress.smoothstep(u / OVER_LIP_AT);
        final float across = MantleProgress.smoothstep((u - OVER_LIP_AT) / (1.0f - OVER_LIP_AT));
        final float bulge = arc(u);
        final double height = lerp(rise, faceHeight, lipHeight);
        final double depth = lerp(across, -FACE_GAP, profile.lipInset) - profile.hindStepLift * bulge;
        hand.set(height, depth, weight, bulge);
    }

    private static void approachStep(Hand hand, double start, double approach, float u, MantleProfile profile) {
        final float s = MantleProgress.smoothstep(u);
        final float bulge = approach > 1.0e-6 ? arc(u) : 0.0f;
        final double depth = Math.min(lerp(s, start, start + approach), -FACE_GAP);
        hand.set(profile.hindStepLift * bulge, depth, 1.0f, bulge);
    }

    static double stepDepth(double start, int steps, MantleProfile profile) {
        return Math.min(start + steps * profile.hindStepLength, -FACE_GAP);
    }

    private static void step(Hand hand, double start, int done, float u, MantleProfile profile) {
        final float s = MantleProgress.smoothstep(u);
        final float bulge = arc(u);
        final double depth = lerp(s, stepDepth(start, done, profile), stepDepth(start, done + 1, profile));
        hand.set(profile.hindStepLift * bulge, depth, 1.0f, bulge);
    }

    private static void scramble(Hand hand, double groundDepth, double faceHeight, float u, MantleProfile profile) {
        final float s = MantleProgress.smoothstep(u);
        final float bulge = arc(u);
        final double depth = lerp(s, groundDepth, -FACE_GAP) - profile.hindStepLift * bulge;
        hand.set(lerp(s, 0.0, faceHeight), depth, 1.0f, bulge);
    }

    private static void climb(float t, double lipHeight, MantleProfile profile, Hand first, Hand second) {
        final int perHand = profile.gripsPerHand;
        final int swings = 2 * perHand;
        final float scaled = Math.max(0.0f, Math.min(t, 1.0f)) * swings;
        final int swing = Math.min((int) scaled, swings - 1);
        final float u = scaled - swing;
        final boolean firstMoves = swing % 2 == 0;
        final int firstDone = (swing + 1) / 2;
        final int secondDone = swing / 2;

        final double firstStart = lipHeight * profile.firstGripLow;
        final double secondStart = lipHeight * profile.firstGripHigh;
        if (firstMoves) {
            swingBetween(first, firstStart, firstDone, perHand, u, lipHeight, profile);
            hold(second, secondStart, secondDone, perHand, lipHeight, profile);
        } else {
            hold(first, firstStart, firstDone, perHand, lipHeight, profile);
            swingBetween(second, secondStart, secondDone, perHand, u, lipHeight, profile);
        }
    }

    private static void hold(Hand hand, double start, int grip, int perHand, double lipHeight, MantleProfile profile) {
        hand.set(gripHeight(start, grip, perHand, lipHeight), gripDepth(grip, perHand, profile), 1.0f, 0.0f);
    }

    private static void swingBetween(Hand hand, double start, int from, int perHand, float u,
                                     double lipHeight, MantleProfile profile) {
        final boolean ontoLip = from + 1 >= perHand;
        final float rise = MantleProgress.smoothstep(ontoLip ? u / OVER_LIP_AT : u);
        final float across = ontoLip ? MantleProgress.smoothstep((u - OVER_LIP_AT) / (1.0f - OVER_LIP_AT)) : rise;
        final float bulge = arc(u);
        final double height = lerp(rise, gripHeight(start, from, perHand, lipHeight),
                gripHeight(start, from + 1, perHand, lipHeight));
        final double depth = lerp(across, gripDepth(from, perHand, profile), gripDepth(from + 1, perHand, profile))
                - profile.swingOut * bulge;
        hand.set(height, depth, 1.0f, bulge);
    }

    static final float OVER_LIP_AT = 0.7f;

    static double gripHeight(double start, int i, int perHand, double lipHeight) {
        return lerp((double) i / perHand, start, lipHeight);
    }

    static double gripDepth(int i, int perHand, MantleProfile profile) {
        return i >= perHand ? profile.lipInset : -FACE_GAP;
    }

    private static double lerp(double t, double from, double to) {
        return from + (to - from) * t;
    }
}
