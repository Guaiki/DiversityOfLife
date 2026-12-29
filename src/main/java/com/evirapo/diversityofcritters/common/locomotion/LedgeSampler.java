package com.evirapo.diversityofcritters.common.locomotion;

import com.evirapo.diversityofcritters.misc.tags.DoCTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class LedgeSampler {

    public static final double STEP = 0.125;
    public static final double FLAT = 0.0625;
    public static final double MAX_HEADROOM = 2.0;
    public static final double LANE_SPREAD = 0.6;
    public static final double LIP_TOLERANCE = 0.0625;
    static final double HALF_STEP = 0.5 + LIP_TOLERANCE;
    static final double INSIDE = 1.0 / 32.0;
    static final int FACE_ITERATIONS = 8;

    private static final double COS_45 = Math.sqrt(0.5);

    private LedgeSampler() {
    }

    interface World {
        boolean span(int x, int y, int z, double inX, double inZ, double[] span);

        boolean isClimbable(int x, int y, int z);

        boolean isHazard(int x, int y, int z);

        boolean isStairs(int x, int y, int z);
    }

    public static void sample(BlockGetter level, Vec3 feet, float headingYawDeg,
                              float bodyHalfWidth, float bodyHeight, MantleProfile profile,
                              LedgeSample out) {
        final BlockWorld blocks = out.blocks.with(level);
        try {
            sample(blocks, feet.x, feet.y, feet.z, headingYawDeg, bodyHalfWidth, bodyHeight, profile, out);
        } finally {
            blocks.with(null);
        }
    }

    static void sample(World world, double feetX, double feetY, double feetZ, float headingYawDeg,
                       float bodyHalfWidth, float bodyHeight, MantleProfile profile, LedgeSample out) {
        out.clear();
        final double[] span = out.span;

        final Direction facing = Direction.fromYRot(headingYawDeg);
        final int ax = facing.getStepX();
        final int az = facing.getStepZ();
        out.facing = facing;

        final double yaw = Math.toRadians(headingYawDeg);
        final double alignment = Math.abs(-Math.sin(yaw) * ax + Math.cos(yaw) * az);
        final double squareness = Mth.clamp((alignment - COS_45) / (1.0 - COS_45), 0.0, 1.0);

        final int steps = (int) Math.floor((bodyHalfWidth + profile.probeDistance) / STEP + 1.0e-9);
        double clear = 0.0;
        double hit = -1.0;
        boolean stepped = false;
        for (int i = 1; i <= steps; i++) {
            final double d = i * STEP;
            final double rise = obstacleTop(world, span, feetX + ax * d, feetZ + az * d,
                    feetY, bodyHeight, profile) - feetY;
            if (rise >= profile.minMantleHeight) {
                hit = d;
                break;
            }
            if (rise > FLAT) {
                stepped = true;
            }
            clear = d;
        }
        if (hit < 0.0) {
            out.reason = stepped ? LedgeSample.Reason.STEPPED : LedgeSample.Reason.NO_WALL;
            return;
        }

        for (int i = 0; i < FACE_ITERATIONS; i++) {
            final double mid = (clear + hit) * 0.5;
            final double rise = obstacleTop(world, span, feetX + ax * mid, feetZ + az * mid,
                    feetY, bodyHeight, profile) - feetY;
            if (rise >= profile.minMantleHeight) {
                hit = mid;
            } else {
                clear = mid;
            }
        }
        out.wallCoord = ax != 0 ? feetX + ax * hit : feetZ + az * hit;

        final double lipDepth = hit + INSIDE;
        final double lipPointX = feetX + ax * lipDepth;
        final double lipPointZ = feetZ + az * lipDepth;
        out.lipY = obstacleTop(world, span, lipPointX, lipPointZ, feetY, bodyHeight, profile);
        out.lipBlockY = (int) span[2];
        out.lipX = Mth.floor(lipPointX);
        out.lipZ = Mth.floor(lipPointZ);
        out.lipHeight = out.lipY - feetY;

        final double landDepth = hit + bodyHalfWidth;
        out.topY = surfaceBelow(world, span, feetX + ax * landDepth, feetZ + az * landDepth, out.lipY + 0.5);

        final double laneOffset = bodyHalfWidth * LANE_SPREAD;
        int agreeing = 1;
        for (int side = -1; side <= 1; side += 2) {
            final double laneX = lipPointX - az * side * laneOffset;
            final double laneZ = lipPointZ + ax * side * laneOffset;
            final double laneTop = obstacleTop(world, span, laneX, laneZ, feetY, bodyHeight, profile);
            if (Math.abs(laneTop - out.lipY) <= LIP_TOLERANCE) {
                agreeing++;
            }
        }
        out.confidence = (float) (squareness * agreeing / 3.0);

        double headroom = MAX_HEADROOM;
        for (int depth = 0; depth < 2; depth++) {
            final double d = depth == 0 ? lipDepth : landDepth;
            for (int side = -1; side <= 1; side++) {
                final double x = feetX + ax * d - az * side * laneOffset;
                final double z = feetZ + az * d + ax * side * laneOffset;
                headroom = Math.min(headroom, clearance(world, span, x, z, out.lipY));
            }
        }
        out.headroom = headroom;

        final boolean onStairs = world.isStairs(Mth.floor(feetX), Mth.floor(feetY - INSIDE), Mth.floor(feetZ));
        final boolean risesAgain = world.isStairs(out.lipX, out.lipBlockY, out.lipZ)
                || onStairs && out.lipHeight <= HALF_STEP
                || risesAgain(world, span, feetX, feetZ, ax, az, hit, out.lipY, bodyHeight, profile);

        final int aboveReach = Mth.floor(Math.min(out.lipY, feetY + profile.maxMantleHeight) + 1.0e-3);
        out.continuesUp = world.isClimbable(out.lipX, aboveReach, out.lipZ);

        if (stepped) {
            out.reason = LedgeSample.Reason.STEPPED;
        } else if (out.lipHeight > profile.maxMantleHeight) {
            out.reason = LedgeSample.Reason.TOO_HIGH;
        } else if (headroom < bodyHeight) {
            out.reason = LedgeSample.Reason.NO_HEADROOM;
        } else if (risesAgain) {
            out.reason = LedgeSample.Reason.STEPPED;
        } else if (world.isHazard(out.lipX, out.lipBlockY + 1, out.lipZ)) {
            out.reason = LedgeSample.Reason.HAZARD;
        } else {
            out.reason = LedgeSample.Reason.NONE;
            out.found = true;
        }
    }

    static double obstacleTop(World world, double[] span, double x, double z,
                              double feetY, float bodyHeight, MantleProfile profile) {
        final int blockX = Mth.floor(x);
        final int blockZ = Mth.floor(z);
        final double inX = x - blockX;
        final double inZ = z - blockZ;

        final int first = Mth.floor(feetY);
        final int last = Mth.floor(feetY + profile.maxMantleHeight + bodyHeight) + 1;
        double top = feetY;
        int topBlock = first - 1;
        boolean inWall = false;
        for (int y = first; y <= last; y++) {
            if (!world.span(blockX, y, blockZ, inX, inZ, span)) {
                if (inWall) {
                    break;
                }
                continue;
            }
            final double bottom = y + span[0];
            final double spanTop = y + span[1];
            if (!inWall) {
                if (spanTop <= feetY + 1.0e-6 || bottom >= feetY + bodyHeight) {
                    continue;
                }
                inWall = true;
            } else if (bottom > top + 1.0e-6) {
                break;
            }
            if (spanTop > top) {
                top = spanTop;
                topBlock = y;
            }
        }
        span[2] = topBlock;
        return top;
    }

    static boolean risesAgain(World world, double[] span, double feetX, double feetZ, int ax, int az,
                              double face, double lipY, float bodyHeight, MantleProfile profile) {
        final double end = profile.recoverDistance - INSIDE;
        for (int i = 1; ; i++) {
            final double past = Math.min(i * STEP, end);
            final double d = face + past;
            if (obstacleTop(world, span, feetX + ax * d, feetZ + az * d, lipY, bodyHeight, profile) - lipY > FLAT) {
                return true;
            }
            if (past >= end) {
                return false;
            }
        }
    }

    static double surfaceBelow(World world, double[] span, double x, double z, double fromY) {
        final int blockX = Mth.floor(x);
        final int blockZ = Mth.floor(z);
        final double inX = x - blockX;
        final double inZ = z - blockZ;

        final int start = Mth.floor(fromY);
        for (int y = start; y >= start - 3; y--) {
            if (world.span(blockX, y, blockZ, inX, inZ, span) && y + span[0] <= fromY) {
                return y + span[1];
            }
        }
        return start - 3;
    }

    static double clearance(World world, double[] span, double x, double z, double floorY) {
        final int blockX = Mth.floor(x);
        final int blockZ = Mth.floor(z);
        final double inX = x - blockX;
        final double inZ = z - blockZ;

        double floor = floorY;
        final int last = Mth.floor(floorY + MAX_HEADROOM) + 1;
        for (int y = Mth.floor(floorY); y <= last; y++) {
            if (!world.span(blockX, y, blockZ, inX, inZ, span)) {
                continue;
            }
            final double bottom = y + span[0];
            final double top = y + span[1];
            if (top <= floor + 1.0e-6) {
                continue;
            }
            if (bottom <= floor + FLAT) {
                floor = top;
                continue;
            }
            return Math.min(bottom - floor, MAX_HEADROOM);
        }
        return MAX_HEADROOM;
    }

    static final class BlockWorld implements World {
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        private BlockGetter level;

        BlockWorld with(BlockGetter level) {
            this.level = level;
            return this;
        }

        @Override
        public boolean span(int x, int y, int z, double inX, double inZ, double[] span) {
            return BlockSpans.read(this.level, this.cursor, x, y, z, inX, inZ, span);
        }

        @Override
        public boolean isClimbable(int x, int y, int z) {
            return this.state(x, y, z).is(DoCTags.Blocks.CIVET_CLIMBABLE);
        }

        @Override
        public boolean isHazard(int x, int y, int z) {
            final BlockState state = this.state(x, y, z);
            return !state.getFluidState().isEmpty() || state.is(BlockTags.FIRE);
        }

        @Override
        public boolean isStairs(int x, int y, int z) {
            return this.state(x, y, z).is(BlockTags.STAIRS);
        }

        private BlockState state(int x, int y, int z) {
            return this.level.getBlockState(this.cursor.set(x, y, z));
        }
    }
}
