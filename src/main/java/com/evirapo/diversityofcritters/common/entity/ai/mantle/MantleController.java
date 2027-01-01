package com.evirapo.diversityofcritters.common.entity.ai.mantle;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.locomotion.LedgeSample;
import com.evirapo.diversityofcritters.common.locomotion.LedgeSampler;
import com.evirapo.diversityofcritters.common.locomotion.MantleMotion;
import com.evirapo.diversityofcritters.common.locomotion.MantlePhase;
import com.evirapo.diversityofcritters.common.locomotion.MantleProfile;
import com.evirapo.diversityofcritters.common.locomotion.MantleProgress;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.slf4j.Logger;

public final class MantleController {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final double PATH_NODE_RANGE_SQR = 1.5D * 1.5D;
    private static final int LIP_CHECK_INTERVAL = 4;
    private static final double LIP_TOLERANCE = 0.0625;
    private static final double COMPLETE_ONTO_TOP = 0.05;
    private static final double FIT_TOLERANCE = 1.0e-3;
    private static final double MAX_RETREAT = 0.1;

    public static final float MIN_TIME_SCALE = 0.05f;
    public static final float MAX_TIME_SCALE = 1.0f;
    private static volatile float debugTimeScale = 1.0f;

    public static float debugTimeScale() {
        return debugTimeScale;
    }

    public static float setDebugTimeScale(float scale) {
        debugTimeScale = Mth.clamp(scale, MIN_TIME_SCALE, MAX_TIME_SCALE);
        return debugTimeScale;
    }

    private final DiverseCritter critter;
    private final MantleProfile profile;
    private MantleProfile lipProfile;
    private final LedgeSample sample = new LedgeSample();
    private final LedgeSample stepSample = new LedgeSample();
    private long blockedTick = Long.MIN_VALUE;
    private Direction blockedToward = Direction.NORTH;
    private final MantleProgress progress = new MantleProgress();
    private final MantleMotion motion = new MantleMotion();
    private final BlockPos.MutableBlockPos lip = new BlockPos.MutableBlockPos();

    private boolean active;
    private long probedTick = Long.MIN_VALUE;
    private long misalignedTick = Long.MIN_VALUE;
    private boolean fromPath;
    private boolean fromClimb;
    private boolean holdsGravity;
    private boolean hop;
    private float timeScale = 1.0f;
    private long startTick;
    private double startY;
    private double lipY;
    private double wallCoord;
    private Direction facing = Direction.SOUTH;

    public MantleController(DiverseCritter critter, MantleProfile profile) {
        this.critter = critter;
        this.profile = profile;
        this.lipProfile = profile;
    }

    // -----------------------------------------------------------------------
    // STATE
    // -----------------------------------------------------------------------
    public MantleProfile profile() {
        return this.profile;
    }

    public boolean isActive() {
        return this.active;
    }

    public boolean holdsGravity() {
        return this.holdsGravity;
    }

    public LedgeSample lastSample() {
        return this.sample;
    }

    // -----------------------------------------------------------------------
    // START
    // -----------------------------------------------------------------------
    public boolean tryStart(float headingYaw, boolean fromPath) {
        if (this.active || !this.canMantle()) {
            return false;
        }
        LedgeSampler.sample(this.critter.level(), this.critter.position(), headingYaw,
                this.critter.getBbWidth() * 0.5f, this.critter.getBbHeight(), this.profile, this.sample);
        this.probedTick = this.critter.level().getGameTime();
        final LedgeSample s = this.sample;
        if (!s.found || s.continuesUp || s.confidence < this.profile.minConfidence) {
            return false;
        }
        if (this.pastFace(s.facing, s.wallCoord) + this.critter.getBbWidth() * 0.5 > MAX_RETREAT) {
            return false;
        }
        if (!this.fitsOnTop(s.facing, s.wallCoord, s.lipY)) {
            this.misalignedTick = this.probedTick;
            return false;
        }
        this.start(s, fromPath, false);
        return true;
    }

    public boolean tryStartFromClimb(float wallYaw) {
        if (this.active || this.critter.isNewborn() || this.critter.hurtTime > 0 || this.critter.isInWaterOrBubble()) {
            return false;
        }
        LedgeSampler.sample(this.critter.level(), this.critter.position(), wallYaw,
                this.critter.getBbWidth() * 0.5f, this.critter.getBbHeight(), this.profile, this.sample);
        this.probedTick = this.critter.level().getGameTime();
        final LedgeSample s = this.sample;
        if (!s.found || s.continuesUp || s.confidence < this.profile.minConfidence
                || s.lipHeight > this.climbCrestHeight() || !this.fitsOnTop(s.facing, s.wallCoord, s.lipY)) {
            return false;
        }
        this.start(s, false, true);
        return true;
    }

    public double climbCrestHeight() {
        return Math.min(this.profile.maxMantleHeight, this.profile.reach * this.critter.growthScale());
    }

    private void start(LedgeSample s, boolean fromPath, boolean fromClimb) {
        this.active = true;
        this.fromPath = fromPath;
        this.fromClimb = fromClimb;
        this.startTick = this.critter.level().getGameTime();
        this.startY = this.critter.getY() + (fromClimb ? this.profile.climbLift * this.critter.growthScale() : 0.0);
        this.lipY = s.lipY;
        this.wallCoord = s.wallCoord;
        this.facing = s.facing;
        this.lip.set(s.lipX, s.lipBlockY, s.lipZ);
        this.lipProfile = fromClimb ? this.profile : this.profile.forLip(s.lipHeight);
        this.hop = !fromClimb && MantleMotion.needsHop(s.lipHeight, this.critter.growthScale(), this.profile);
        this.timeScale = debugTimeScale;

        this.critter.setMaxUpStep(0.0f);
        this.critter.setMantleData(this.lip.immutable(), this.facing, (int) this.startTick,
                (float) this.startY, (float) this.lipY, this.timeScale, fromClimb);
        this.lockRotation();
        LOGGER.debug("[Mantle] {} starts at {} facing {}, lip +{}{}{}", this.critter, this.lip, this.facing,
                String.format("%.2f", s.lipHeight), this.hop ? ", with a hop" : "", fromClimb ? ", from a climb" : "");
    }

    public boolean tryStartFromPath() {
        if (this.active || this.critter.isNewborn()) {
            return false;
        }
        final Path path = this.critter.getNavigation().getPath();
        if (path == null || path.isDone() || path.getNextNodeIndex() >= path.getNodeCount()) {
            return false;
        }
        final Node next = path.getNode(path.getNextNodeIndex());
        if (next.y != Mth.floor(this.critter.getY() + 0.01D) + 1) {
            return false;
        }
        final double dx = next.x + 0.5D - this.critter.getX();
        final double dz = next.z + 0.5D - this.critter.getZ();
        final boolean near = dx * dx + dz * dz <= PATH_NODE_RANGE_SQR;
        final boolean ranInto = this.critter.level().getGameTime() - this.blockedTick <= 1
                && dx * this.blockedToward.getStepX() + dz * this.blockedToward.getStepZ() > 0.0D;
        if (ranInto) {
            LOGGER.debug("[Mantle] {} ran into a ledge {} on its way up (next node {} away)", this.critter,
                    this.blockedToward, String.format("%.2f", Math.sqrt(dx * dx + dz * dz)));
            return this.tryStart(this.blockedToward.toYRot(), true);
        }
        if (!near) {
            return false;
        }
        final float headingYaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        if (this.tryStart(headingYaw, true)) {
            return true;
        }
        final LedgeSample s = this.sample;
        if (this.probedTick == this.critter.level().getGameTime()
                && s.found && !s.continuesUp && s.confidence < this.profile.minConfidence) {
            return this.tryStart(s.facing.toYRot(), true);
        }
        return false;
    }

    // -----------------------------------------------------------------------
    // PATH QUERIES
    // -----------------------------------------------------------------------
    public boolean shouldJumpInstead() {
        final LedgeSample s = this.sample;
        final boolean jump = !this.active
                && this.probedTick == this.critter.level().getGameTime()
                && this.misalignedTick != this.probedTick
                && s.hasWall()
                && !s.continuesUp
                && (s.found || s.lipHeight > this.critter.maxUpStep())
                && s.lipHeight <= this.profile.maxMantleHeight;
        if (jump) {
            LOGGER.debug("[Mantle] {} jumps instead: {}, confidence {}, lip +{}", this.critter, s.reason,
                    String.format("%.2f", s.confidence), String.format("%.2f", s.lipHeight));
        }
        return jump;
    }

    public double ledgeInTheWay(double dx, double dz) {
        double lowest = Double.POSITIVE_INFINITY;
        Direction toward = null;
        if (Math.abs(dx) > MOVING) {
            final Direction d = dx > 0.0 ? Direction.EAST : Direction.WEST;
            final double h = this.ledgeAlong(d);
            if (h < lowest) {
                lowest = h;
                toward = d;
            }
        }
        if (Math.abs(dz) > MOVING) {
            final Direction d = dz > 0.0 ? Direction.SOUTH : Direction.NORTH;
            final double h = this.ledgeAlong(d);
            if (h < lowest) {
                lowest = h;
                toward = d;
            }
        }
        if (toward != null) {
            this.blockedTick = this.critter.level().getGameTime();
            this.blockedToward = toward;
        }
        return lowest;
    }

    private static final double MOVING = 1.0e-4;

    private double ledgeAlong(Direction direction) {
        LedgeSampler.sample(this.critter.level(), this.critter.position(), direction.toYRot(),
                this.critter.getBbWidth() * 0.5f, this.critter.getBbHeight(), this.profile, this.stepSample);
        return this.stepSample.found ? this.stepSample.lipHeight : Double.POSITIVE_INFINITY;
    }

    // -----------------------------------------------------------------------
    // TICK
    // -----------------------------------------------------------------------
    public boolean tick() {
        if (!this.active) {
            this.releaseStrayGravity();
            return false;
        }
        final long ticks = this.critter.level().getGameTime() - this.startTick;
        final double mantleTicks = ticks * (double) this.timeScale;
        final double pastFace = this.pastFace();
        MantleProgress.of(this.critter.getY(), this.startY, this.lipY, mantleTicks, pastFace,
                this.critter.getBbWidth() * 0.5, this.lipProfile, this.fromClimb, this.progress);

        final String exit = this.exitReason(ticks, mantleTicks);
        if (exit != null) {
            this.interrupt(exit);
            return false;
        }

        MantleMotion.plan(this.progress, this.critter.getY(), this.startY, this.lipY, pastFace,
                this.critter.getBbWidth() * 0.5, this.hop, this.fromClimb, this.lipProfile, this.motion);
        if (this.motion.done) {
            this.end("done");
            return false;
        }

        this.lockRotation();
        this.critter.setSpeed(0.0f);
        this.critter.setXxa(0.0f);
        this.critter.setZza(0.0f);

        this.holdGravity(this.motion.holdsVertical);
        final Vec3 current = this.critter.getDeltaMovement();
        final double along = this.motion.along * this.timeScale;
        final double vy = this.motion.holdsVertical
                ? this.motion.upAt(this.timeScale, this.critter.getY(), this.lipY) : current.y;
        this.critter.setDeltaMovement(this.facing.getStepX() * along, vy, this.facing.getStepZ() * along);
        return true;
    }

    // -----------------------------------------------------------------------
    // END
    // -----------------------------------------------------------------------
    public void cancel(String reason) {
        if (this.active) {
            this.interrupt(reason);
        }
    }

    private void interrupt(String reason) {
        if (MantleMotion.completesWhenInterrupted(this.progress.h)
                && this.fitsOnTop(this.facing, this.wallCoord, this.lipY)) {
            final double along = this.landingAlong(this.facing, this.wallCoord);
            if (this.facing.getStepX() != 0) {
                this.critter.setPos(along, this.lipY, this.critter.getZ());
            } else {
                this.critter.setPos(this.critter.getX(), this.lipY, along);
            }
            this.end(reason + ", completed");
        } else {
            this.end(reason + ", let go");
        }
    }

    private void end(String reason) {
        this.active = false;
        this.holdGravity(false);
        this.critter.clearMantleData();
        if (this.fromClimb) {
            this.critter.getNavigation().recomputePath();
        }
        LOGGER.debug("[Mantle] {} ends: {}", this.critter, reason);
    }

    private String exitReason(long ticks, double mantleTicks) {
        if (this.critter.isRemoved()) {
            return "removed";
        }
        if (mantleTicks > this.lipProfile.maxTicks) {
            return "timed out";
        }
        if (this.critter.hurtTime > 0) {
            return "hurt";
        }
        if (this.critter.isInWaterOrBubble()) {
            return "in water";
        }
        if (this.critter.isClimbing()) {
            return "climbing";
        }
        if (this.critter.isLocomotionSuspended()) {
            return "busy";
        }
        if (this.fromPath && this.progress.phase == MantlePhase.REACH && this.critter.getNavigation().isDone()) {
            return "path given up";
        }
        if (ticks % LIP_CHECK_INTERVAL == 0 && !this.lipStillThere()) {
            return "lip changed";
        }
        return null;
    }

    // -----------------------------------------------------------------------
    // CHECKS & GRAVITY
    // -----------------------------------------------------------------------
    private boolean canMantle() {
        return this.critter.onGround()
                && !this.critter.isClimbing()
                && this.critter.hurtTime == 0
                && !this.critter.isInWaterOrBubble()
                && !this.critter.isLocomotionSuspended();
    }

    private boolean lipStillThere() {
        final BlockState state = this.critter.level().getBlockState(this.lip);
        final VoxelShape shape = state.getCollisionShape(this.critter.level(), this.lip);
        return !shape.isEmpty()
                && Math.abs(this.lip.getY() + shape.max(Direction.Axis.Y) - this.lipY) <= LIP_TOLERANCE;
    }

    private double landingAlong(Direction toward, double wall) {
        return wall + (toward.getStepX() + toward.getStepZ()) * (this.critter.getBbWidth() * 0.5 + COMPLETE_ONTO_TOP);
    }

    private boolean fitsOnTop(Direction toward, double wall, double top) {
        final double along = this.landingAlong(toward, wall);
        final double dx = toward.getStepX() != 0 ? along - this.critter.getX() : 0.0;
        final double dz = toward.getStepZ() != 0 ? along - this.critter.getZ() : 0.0;
        return this.critter.level().noCollision(this.critter,
                this.critter.getBoundingBox().move(dx, top - this.critter.getY(), dz).deflate(FIT_TOLERANCE));
    }

    private double pastFace() {
        return this.pastFace(this.facing, this.wallCoord);
    }

    private double pastFace(Direction toward, double wall) {
        return toward.getStepX() != 0
                ? toward.getStepX() * (this.critter.getX() - wall)
                : toward.getStepZ() * (this.critter.getZ() - wall);
    }

    private void lockRotation() {
        final float yaw = this.facing.toYRot();
        this.critter.setYRot(yaw);
        this.critter.yRotO = yaw;
        this.critter.setYBodyRot(yaw);
        this.critter.yBodyRotO = yaw;
        this.critter.setYHeadRot(yaw);
    }

    private void holdGravity(boolean hold) {
        if (hold && !this.holdsGravity) {
            if (this.critter.isNoGravity()) {
                return;
            }
            this.critter.setNoGravity(true);
            this.holdsGravity = true;
        } else if (!hold && this.holdsGravity) {
            this.critter.setNoGravity(false);
            this.holdsGravity = false;
        }
    }

    private void releaseStrayGravity() {
        if (this.holdsGravity) {
            LOGGER.warn("[Mantle] {} had gravity held with no mantle running; restoring it", this.critter);
            this.holdGravity(false);
        }
        if (this.critter.isMantling()) {
            this.critter.clearMantleData();
        }
    }
}
