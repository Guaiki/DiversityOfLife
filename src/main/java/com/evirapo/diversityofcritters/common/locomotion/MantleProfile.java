package com.evirapo.diversityofcritters.common.locomotion;

public final class MantleProfile {

    public static final MantleProfile CIVET = builder().build();

    public static final MantleProfile SQUIRREL = builder().hop(0.95, 0.5, 3.0).climbPose(0.18, 0.15).build();

    public static final double FULL_LIP = 1.0;
    static final int LIP_STEPS = 32;

    public final double minMantleHeight;
    public final double maxMantleHeight;
    public final double probeDistance;

    public final int reachTicks;
    public final double crestStart;
    public final double recoverDistance;

    public final int riseTicks;
    public final int crestTicks;
    public final int recoverTicks;
    public final int maxTicks;
    public final float minConfidence;
    public final double reach;
    public final double hopFrom;
    public final double hopBoost;

    public final float reachPitch;
    public final float risePitch;
    public final float crestPitch;
    public final float archDegrees;
    public final float rearArchDegrees;
    public final double lipInset;
    public final double plantDepth;
    public final int gripsPerHand;
    public final double firstGripHigh;
    public final double firstGripLow;
    public final double swingOut;
    public final double crestTuck;
    public final int hindSteps;
    public final double hindStepLength;
    public final double hindStepLift;
    public final double hindFaceGrip;

    public final double climbLift;
    public final double climbTuck;

    private final MantleProfile base;
    private final MantleProfile[] byLip;

    private MantleProfile(Builder b) {
        if (!(b.minMantleHeight > 0.0 && b.maxMantleHeight >= b.minMantleHeight && b.probeDistance > 0.0)) {
            throw new IllegalArgumentException("Bad mantle heights: min " + b.minMantleHeight
                    + ", max " + b.maxMantleHeight + ", probe " + b.probeDistance);
        }
        if (!(b.reach > 0.0 && b.hopFrom >= 0.0 && b.hopFrom < 1.0 && b.hopBoost >= 1.0)) {
            throw new IllegalArgumentException("Bad mantle hop: reach " + b.reach + ", from " + b.hopFrom
                    + ", boost " + b.hopBoost);
        }
        if (!(b.hindSteps >= 0 && b.hindStepLength >= 0.0 && b.hindStepLift >= 0.0
                && b.hindFaceGrip >= 0.0 && b.hindFaceGrip <= 1.0)) {
            throw new IllegalArgumentException("Bad mantle hind steps: " + b.hindSteps + " of " + b.hindStepLength
                    + " lifting " + b.hindStepLift + ", face grip " + b.hindFaceGrip);
        }
        if (!(b.gripsPerHand > 0 && b.firstGripLow >= 0.0 && b.firstGripHigh <= 1.0 && b.swingOut >= 0.0)) {
            throw new IllegalArgumentException("Bad mantle grips: " + b.gripsPerHand + " per paw, first at "
                    + b.firstGripHigh + "/" + b.firstGripLow + ", swing out " + b.swingOut);
        }
        if (!(b.reachTicks > 0 && b.crestStart > 0.0 && b.crestStart < 1.0 && b.recoverDistance > 0.0
                && b.riseTicks > 0 && b.crestTicks > 0 && b.recoverTicks > 0
                && b.maxTicks > b.reachTicks + b.riseTicks + b.crestTicks + b.recoverTicks)) {
            throw new IllegalArgumentException("Bad mantle phases: reach " + b.reachTicks
                    + " ticks, crest at " + b.crestStart + ", recover " + b.recoverDistance
                    + ", rise/crest/recover " + b.riseTicks + "/" + b.crestTicks + "/" + b.recoverTicks
                    + " of max " + b.maxTicks);
        }
        this.minMantleHeight = b.minMantleHeight;
        this.maxMantleHeight = b.maxMantleHeight;
        this.probeDistance = b.probeDistance;
        this.reachTicks = b.reachTicks;
        this.crestStart = b.crestStart;
        this.recoverDistance = b.recoverDistance;
        this.riseTicks = b.riseTicks;
        this.crestTicks = b.crestTicks;
        this.recoverTicks = b.recoverTicks;
        this.maxTicks = b.maxTicks;
        this.minConfidence = b.minConfidence;
        this.reach = b.reach;
        this.hopFrom = b.hopFrom;
        this.hopBoost = b.hopBoost;
        this.reachPitch = b.reachPitch;
        this.risePitch = b.risePitch;
        this.crestPitch = b.crestPitch;
        this.archDegrees = b.archDegrees;
        this.rearArchDegrees = b.rearArchDegrees;
        this.lipInset = b.lipInset;
        this.plantDepth = b.plantDepth;
        this.gripsPerHand = b.gripsPerHand;
        this.firstGripHigh = b.firstGripHigh;
        this.firstGripLow = b.firstGripLow;
        this.swingOut = b.swingOut;
        this.crestTuck = b.crestTuck;
        this.hindSteps = b.hindSteps;
        this.hindStepLength = b.hindStepLength;
        this.hindStepLift = b.hindStepLift;
        this.hindFaceGrip = b.hindFaceGrip;
        this.climbLift = b.climbLift;
        this.climbTuck = b.climbTuck;
        this.base = b.base;
        this.byLip = b.base == null ? new MantleProfile[LIP_STEPS] : null;
    }

    // -----------------------------------------------------------------------
    // SCALING BY LIP HEIGHT
    // -----------------------------------------------------------------------
    public MantleProfile forLip(double lipHeight) {
        if (this.base != null) {
            return this.base.forLip(lipHeight);
        }
        final int step = (int) Math.round(Math.max(lipHeight, 0.0) / FULL_LIP * LIP_STEPS);
        if (step >= LIP_STEPS) {
            return this;
        }
        final int index = Math.max(step, 1);
        MantleProfile scaled = this.byLip[index];
        if (scaled == null) {
            scaled = this.scaled(index / (double) LIP_STEPS);
            this.byLip[index] = scaled;
        }
        return scaled;
    }

    public boolean isScaled() {
        return this.base != null;
    }

    private MantleProfile scaled(double share) {
        final float angle = (float) share;
        final double time = Math.sqrt(share);
        final Builder b = this.toBuilder();
        b.base = this;
        b.reachPitch *= angle;
        b.risePitch *= angle;
        b.crestPitch *= angle;
        b.archDegrees *= angle;
        b.rearArchDegrees *= angle;
        b.reachTicks = scaledTicks(this.reachTicks, time);
        b.riseTicks = scaledTicks(this.riseTicks, time);
        b.crestTicks = scaledTicks(this.crestTicks, time);
        return b.build();
    }

    private static int scaledTicks(int ticks, double share) {
        return Math.max((int) Math.round(ticks * share), 1);
    }

    private Builder toBuilder() {
        final Builder b = new Builder();
        b.minMantleHeight = this.minMantleHeight;
        b.maxMantleHeight = this.maxMantleHeight;
        b.probeDistance = this.probeDistance;
        b.reachTicks = this.reachTicks;
        b.crestStart = this.crestStart;
        b.recoverDistance = this.recoverDistance;
        b.riseTicks = this.riseTicks;
        b.crestTicks = this.crestTicks;
        b.recoverTicks = this.recoverTicks;
        b.maxTicks = this.maxTicks;
        b.minConfidence = this.minConfidence;
        b.reach = this.reach;
        b.hopFrom = this.hopFrom;
        b.hopBoost = this.hopBoost;
        b.reachPitch = this.reachPitch;
        b.risePitch = this.risePitch;
        b.crestPitch = this.crestPitch;
        b.archDegrees = this.archDegrees;
        b.rearArchDegrees = this.rearArchDegrees;
        b.lipInset = this.lipInset;
        b.plantDepth = this.plantDepth;
        b.gripsPerHand = this.gripsPerHand;
        b.firstGripHigh = this.firstGripHigh;
        b.firstGripLow = this.firstGripLow;
        b.swingOut = this.swingOut;
        b.crestTuck = this.crestTuck;
        b.hindSteps = this.hindSteps;
        b.hindStepLength = this.hindStepLength;
        b.hindStepLift = this.hindStepLift;
        b.hindFaceGrip = this.hindFaceGrip;
        b.climbLift = this.climbLift;
        b.climbTuck = this.climbTuck;
        return b;
    }

    // -----------------------------------------------------------------------
    // BUILDER
    // -----------------------------------------------------------------------
    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private double minMantleHeight = 0.45;
        private double maxMantleHeight = 1.0625;
        private double probeDistance = 0.5;
        private int reachTicks = 8;
        private double crestStart = 0.55;
        private double recoverDistance = 0.75;
        private int riseTicks = 10;
        private int crestTicks = 6;
        private int recoverTicks = 8;
        private int maxTicks = 40;
        private float minConfidence = 0.5f;
        private double reach = 1.09;
        private double hopFrom = 0.5;
        private double hopBoost = 3.0;
        private float reachPitch = 50.0f;
        private float risePitch = 80.0f;
        private float crestPitch = 20.0f;
        private float archDegrees = 25.0f;
        private float rearArchDegrees = 70.0f;
        private double lipInset = 0.06;
        private double plantDepth = 0.25;
        private int gripsPerHand = 1;
        private double firstGripHigh = 0.75;
        private double firstGripLow = 0.5;
        private double swingOut = 0.12;
        private double crestTuck = 0.2;
        private int hindSteps = 1;
        private double hindStepLength = 0.06;
        private double hindStepLift = 0.06;
        private double hindFaceGrip = 0.45;
        private double climbLift = 0.08;
        private double climbTuck = 0.30;
        private MantleProfile base;

        private Builder() {
        }

        public Builder heights(double min, double max) {
            this.minMantleHeight = min;
            this.maxMantleHeight = max;
            return this;
        }

        public Builder probeDistance(double blocks) {
            this.probeDistance = blocks;
            return this;
        }

        public Builder reachTicks(int ticks) {
            this.reachTicks = ticks;
            return this;
        }

        public Builder crestStart(double share) {
            this.crestStart = share;
            return this;
        }

        public Builder recoverDistance(double blocks) {
            this.recoverDistance = blocks;
            return this;
        }

        public Builder timing(int rise, int crest, int recover) {
            this.riseTicks = rise;
            this.crestTicks = crest;
            this.recoverTicks = recover;
            return this;
        }

        public Builder maxTicks(int ticks) {
            this.maxTicks = ticks;
            return this;
        }

        public Builder minConfidence(float confidence) {
            this.minConfidence = confidence;
            return this;
        }

        public Builder hop(double reach, double hopFrom, double hopBoost) {
            this.reach = reach;
            this.hopFrom = hopFrom;
            this.hopBoost = hopBoost;
            return this;
        }

        public Builder pitches(float reach, float rise, float crest) {
            this.reachPitch = reach;
            this.risePitch = rise;
            this.crestPitch = crest;
            return this;
        }

        public Builder arch(float crest, float rear) {
            this.archDegrees = crest;
            this.rearArchDegrees = rear;
            return this;
        }

        public Builder paws(double lipInset, double plantDepth) {
            this.lipInset = lipInset;
            this.plantDepth = plantDepth;
            return this;
        }

        public Builder grips(int perHand, double firstHigh, double firstLow, double swingOut) {
            this.gripsPerHand = perHand;
            this.firstGripHigh = firstHigh;
            this.firstGripLow = firstLow;
            this.swingOut = swingOut;
            return this;
        }

        public Builder hindSteps(int steps, double length, double lift, double faceGrip) {
            this.hindSteps = steps;
            this.hindStepLength = length;
            this.hindStepLift = lift;
            this.hindFaceGrip = faceGrip;
            return this;
        }

        public Builder crestTuck(double blocks) {
            this.crestTuck = blocks;
            return this;
        }

        public Builder climbPose(double lift, double tuck) {
            this.climbLift = lift;
            this.climbTuck = tuck;
            return this;
        }

        public MantleProfile build() {
            return new MantleProfile(this);
        }
    }
}
