package com.evirapo.diversityofcritters.common.locomotion;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;

public final class FootSupport {

    public static final double REACH_DOWN = 0.5 + 1.0 / 64.0;
    public static final double ROLL_DROP = 0.25;
    public static final int FALLS_WITH = 2;
    public static final double SLIDE_SPEED = 0.08;
    static final double RIM_INSET = 1.0e-3;
    static final double ON_TOP = 1.0e-3;

    public static final class Layout {
        public static final Layout CIVET = new Layout(
                new double[]{-2.0 / 32.0, 2.25 / 32.0, -2.25 / 32.0, 2.25 / 32.0},
                new double[]{6.5 / 32.0, 6.5 / 32.0, -6.5 / 32.0, -6.5 / 32.0});
        public static final Layout SQUIRREL = new Layout(
                new double[]{3.5 / 32.0, -3.5 / 32.0, 4.0 / 32.0, -4.0 / 32.0},
                new double[]{5.0 / 32.0, 5.0 / 32.0, -2.0 / 32.0, -2.0 / 32.0});

        final double[] left;
        final double[] ahead;

        public Layout(double[] left, double[] ahead) {
            if (left.length != ahead.length || left.length == 0 || left.length % 2 != 0) {
                throw new IllegalArgumentException("Bad foot layout: " + left.length + " by " + ahead.length);
            }
            this.left = left.clone();
            this.ahead = ahead.clone();
        }

        public int feet() {
            return this.left.length;
        }
    }

    interface World {
        boolean span(int x, int y, int z, double inX, double inZ, double[] span);

        boolean isStairs(int x, int y, int z);
    }

    private static final double[][] RIM = {
            {1, 1}, {1, -1}, {-1, 1}, {-1, -1}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}
    };

    private final Layout layout;
    private final double[] span = new double[3];
    private final double[] ground;
    private final BlockWorld blocks = new BlockWorld();

    public final boolean[] supported;
    public int unsupported;
    public double slideX;
    public double slideZ;

    public FootSupport(Layout layout) {
        this.layout = layout;
        this.supported = new boolean[layout.feet()];
        this.ground = new double[layout.feet()];
    }

    public boolean check(BlockGetter level, double x, double y, double z, float yawDeg, float growth,
                         float halfWidth) {
        final BlockWorld world = this.blocks.with(level);
        try {
            return this.check(world, x, y, z, yawDeg, growth, halfWidth);
        } finally {
            world.with(null);
        }
    }

    boolean check(World world, double x, double y, double z, float yawDeg, float growth, float halfWidth) {
        final double yaw = Math.toRadians(yawDeg);
        final double aheadX = -Math.sin(yaw);
        final double aheadZ = Math.cos(yaw);
        final double leftX = aheadZ;
        final double leftZ = -aheadX;

        boolean level = false;
        boolean stairs = false;
        for (int i = 0; i < this.ground.length; i++) {
            final double g = groundBelow(world, this.span, x + this.footX(i, leftX, aheadX, growth), y,
                    z + this.footZ(i, leftZ, aheadZ, growth), REACH_DOWN);
            this.ground[i] = g;
            level |= g >= y - ROLL_DROP;
            stairs |= !Double.isNaN(g) && this.span[2] > 0.0;
        }
        if (!stairs) {
            stairs = !Double.isNaN(groundBelow(world, this.span, x, y, z, REACH_DOWN)) && this.span[2] > 0.0;
        }

        double heldX = 0.0;
        double heldZ = 0.0;
        int held = 0;
        this.unsupported = 0;
        for (int i = 0; i < this.supported.length; i++) {
            final double partner = this.ground[i ^ 1];
            final boolean on = !Double.isNaN(this.ground[i])
                    && (stairs || level && !(partner - this.ground[i] > ROLL_DROP));
            this.supported[i] = on;
            if (on) {
                heldX += this.footX(i, leftX, aheadX, growth);
                heldZ += this.footZ(i, leftZ, aheadZ, growth);
                held++;
            } else {
                this.unsupported++;
            }
        }

        this.slideX = 0.0;
        this.slideZ = 0.0;
        if (this.unsupported < FALLS_WITH) {
            return false;
        }
        final double rim = halfWidth - RIM_INSET;
        for (double[] p : RIM) {
            final double offX = p[0] * rim;
            final double offZ = p[1] * rim;
            if (!Double.isNaN(groundBelow(world, this.span, x + offX, y, z + offZ, ROLL_DROP))) {
                heldX += offX;
                heldZ += offZ;
                held++;
            }
        }
        final double length = Math.sqrt(heldX * heldX + heldZ * heldZ);
        if (held == 0 || length < 1.0e-6) {
            return false;
        }
        this.slideX = -heldX / length;
        this.slideZ = -heldZ / length;
        return true;
    }

    private double footX(int i, double leftX, double aheadX, float growth) {
        return (leftX * this.layout.left[i] + aheadX * this.layout.ahead[i]) * growth;
    }

    private double footZ(int i, double leftZ, double aheadZ, float growth) {
        return (leftZ * this.layout.left[i] + aheadZ * this.layout.ahead[i]) * growth;
    }

    static double groundBelow(World world, double[] span, double x, double feetY, double z, double depth) {
        final int blockX = Mth.floor(x);
        final int blockZ = Mth.floor(z);
        final double inX = x - blockX;
        final double inZ = z - blockZ;
        final double lowest = feetY - depth;
        for (int y = Mth.floor(feetY + ON_TOP); y >= Mth.floor(lowest); y--) {
            if (!world.span(blockX, y, blockZ, inX, inZ, span)) {
                continue;
            }
            final double top = y + span[1];
            if (top <= feetY + ON_TOP) {
                if (top < lowest) {
                    return Double.NaN;
                }
                span[2] = world.isStairs(blockX, y, blockZ) ? 1.0 : 0.0;
                return top;
            }
        }
        return Double.NaN;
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
        public boolean isStairs(int x, int y, int z) {
            return this.level.getBlockState(this.cursor.set(x, y, z)).is(BlockTags.STAIRS);
        }
    }
}
