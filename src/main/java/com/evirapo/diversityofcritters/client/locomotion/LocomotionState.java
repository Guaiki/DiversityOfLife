package com.evirapo.diversityofcritters.client.locomotion;

import com.evirapo.diversityofcritters.client.locomotion.math.DampedFollower;
import com.evirapo.diversityofcritters.client.locomotion.math.Spring;
import com.evirapo.diversityofcritters.common.locomotion.MantleProgress;

public final class LocomotionState {

    public static final double TELEPORT_BLOCKS = 3.0;
    public static final float FALLING_AFTER_SECONDS = 0.25f;
    public static final float MAX_FRAME_SECONDS = 0.1f;

    public final Spring gate = new Spring(0.2f);
    public final Spring pelvisPitch = new Spring(0.18f);
    public final Spring pelvisRoll = new Spring(0.18f);
    public final Spring pelvisDrop = new Spring(0.12f);

    public final Spring mantleAuthority = new Spring(0.2f);
    public float mantlePitch;
    public float mantleTuck;
    public float mantleApproach;
    public float mantleCycleHold;
    public float mantleArch;
    public float mantleLock;
    public float mantleBodyDrop;
    public boolean mantleActive;
    public long mantleStartTick;
    public double mantleStartY;
    public boolean mantleOwnsAnchors;
    public final MantleProgress mantleProgress = new MantleProgress();

    public boolean initialised;
    public double lastEntityY;
    public float airborneSeconds;
    public float bodyYaw;

    private long frame = -1;
    private long frameNanos;
    public float frameSeconds;

    private LegState[] legs = new LegState[0];

    public String rigName = "?";
    public float debugAuthority;
    public float debugUnitsPerBlock;
    public boolean debugPivotValid;
    public double debugPivotX;
    public double debugPivotY;
    public double debugPivotZ;

    public LegState[] ensureLegs(int count) {
        if (this.legs.length != count) {
            this.legs = new LegState[count];
            for (int i = 0; i < count; i++) {
                this.legs[i] = new LegState();
            }
            this.initialised = false;
        }
        return this.legs;
    }

    public LegState[] legs() {
        return this.legs;
    }

    private SpineState[] spine = new SpineState[0];

    public SpineState[] ensureSpine(int count) {
        if (this.spine.length != count) {
            this.spine = new SpineState[count];
            for (int i = 0; i < count; i++) {
                this.spine[i] = new SpineState();
            }
        }
        return this.spine;
    }

    public SpineState[] spine() {
        return this.spine;
    }

    public static final class SpineState {
        public final DampedFollower pitch = new DampedFollower(0.1f, 0.5f);
        public final DampedFollower roll = new DampedFollower(0.1f, 0.5f);
        public final DampedFollower yaw = new DampedFollower(0.1f, 0.5f);
        public boolean seeded;
        public float debugTrailYaw;
    }

    public boolean beginFrame(long frame, long nanos) {
        if (frame == this.frame) {
            this.frameSeconds = 0.0f;
            return false;
        }
        final boolean seen = this.frame >= 0;
        this.frame = frame;
        this.frameSeconds = seen ? Math.min((nanos - this.frameNanos) * 1.0e-9f, MAX_FRAME_SECONDS) : 0.0f;
        this.frameSeconds = Math.max(this.frameSeconds, 0.0f);
        this.frameNanos = nanos;
        return true;
    }

    public boolean falling() {
        return this.airborneSeconds > FALLING_AFTER_SECONDS;
    }

    public void reset() {
        this.initialised = false;
        this.airborneSeconds = 0.0f;
        for (LegState leg : this.legs) {
            leg.reset();
        }
        for (SpineState s : this.spine) {
            s.seeded = false;
        }
    }

    public static final class LegState {

        public static final float NO_OVERRIDE = -1.0f;

        public float plantWeight;
        public float contactWeight;
        public float support = 1.0f;
        public float contactOverride = NO_OVERRIDE;

        public boolean stanceSeeded;
        public float envelopeLow;
        public float envelopeHigh;
        public float lastSoleHeight;
        public float stillSeconds;

        public double soleX;
        public double soleY;
        public double soleZ;
        public double groundY;
        public final GroundProbe.Reading ground = new GroundProbe.Reading();

        public double anchorX;
        public double anchorY;
        public double anchorZ;
        public float anchorWeight;
        public float anchorShortfall;
        public final Spring mantleAnchorX = new Spring(0.05f);
        public final Spring mantleAnchorY = new Spring(0.05f);
        public final Spring mantleAnchorZ = new Spring(0.05f);
        public float mantleWeight;
        public boolean mantleHipValid;
        public double mantleHipX;
        public double mantleHipY;
        public double mantleHipZ;
        public double mantleBaseX;
        public double mantleBaseY;
        public double mantleBaseZ;
        public boolean debugPinned;

        public final Spring footLift = new Spring(0.08f);
        public final Spring bodyLift = new Spring(0.08f);

        public String name = "?";
        public float debugLift;
        public float debugResidual;
        public float debugStretch;
        public double debugCorrectedSoleX;
        public double debugCorrectedSoleY;
        public double debugCorrectedSoleZ;

        public void reset() {
            this.plantWeight = 0.0f;
            this.contactWeight = 0.0f;
            this.support = 1.0f;
            this.contactOverride = NO_OVERRIDE;
            this.anchorWeight = 0.0f;
            this.anchorShortfall = 0.0f;
            this.mantleWeight = 0.0f;
            this.debugPinned = false;
            this.stanceSeeded = false;
            this.stillSeconds = 0.0f;
            this.footLift.snap(0.0f);
            this.bodyLift.snap(0.0f);
        }
    }
}
