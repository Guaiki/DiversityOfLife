package com.evirapo.diversityofcritters.common.locomotion;

public final class MantleMotion {

    public static final double PIN_GAP = 0.01;
    public static final double MAX_PIN_SPEED = 0.1;

    public double along;
    public double up;
    public boolean holdsVertical;
    public boolean done;

    public static MantleMotion plan(MantleProgress progress, double y, double startY, double lipY,
                                    double pastFace, double halfWidth, boolean hop, MantleProfile profile,
                                    MantleMotion out) {
        return plan(progress, y, startY, lipY, pastFace, halfWidth, hop, false, profile, out);
    }

    public static final double CLIMB_RISE_SPEED = 0.16;

    public static MantleMotion plan(MantleProgress progress, double y, double startY, double lipY,
                                    double pastFace, double halfWidth, boolean hop, boolean fromClimb,
                                    MantleProfile profile, MantleMotion out) {
        final double rise = Math.max(lipY - startY, 0.0);
        final double pinned = -(halfWidth + PIN_GAP);
        final double toPin = clamp(pinned - pastFace, MAX_PIN_SPEED);
        final double toLip = Math.max(lipY - y, 0.0);
        out.done = false;

        switch (progress.phase) {
            case REACH -> {
                out.along = toPin;
                out.up = 0.0;
                out.holdsVertical = false;
            }
            case RISE -> {
                double speed = rise * profile.crestStart / profile.riseTicks;
                if (hop && progress.t >= profile.hopFrom) {
                    speed *= profile.hopBoost;
                }
                if (fromClimb) {
                    speed = Math.max(speed, CLIMB_RISE_SPEED);
                }
                out.along = toPin;
                out.up = Math.min(speed, toLip);
                out.holdsVertical = true;
            }
            case CREST -> {
                out.along = toPin;
                out.up = Math.min(rise * (1.0 - profile.crestStart) / profile.crestTicks, toLip);
                out.holdsVertical = true;
            }
            case RECOVER -> {
                out.along = profile.recoverDistance / profile.recoverTicks;
                out.up = 0.0;
                out.holdsVertical = false;
                out.done = progress.t >= 1.0f;
            }
            default -> {
                out.along = 0.0;
                out.up = 0.0;
                out.holdsVertical = false;
                out.done = true;
            }
        }
        return out;
    }

    public double upAt(float timeScale, double y, double lipY) {
        final double toLip = Math.max(lipY - y, 0.0);
        return this.up >= toLip - 1.0e-9 ? toLip : this.up * timeScale;
    }

    public static boolean needsHop(double lipHeight, float growthScale, MantleProfile profile) {
        return lipHeight > profile.reach * growthScale;
    }

    public static final float COMPLETE_ABOVE = 0.8f;

    public static boolean completesWhenInterrupted(float h) {
        return h > COMPLETE_ABOVE;
    }

    private static double clamp(double value, double limit) {
        return Math.max(-limit, Math.min(limit, value));
    }
}
