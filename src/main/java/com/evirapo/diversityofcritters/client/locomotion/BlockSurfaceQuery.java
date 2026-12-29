package com.evirapo.diversityofcritters.client.locomotion;

import com.evirapo.diversityofcritters.common.locomotion.BlockSpans;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;

public final class BlockSurfaceQuery implements SurfaceQuery {

    public static final double SCAN_ABOVE = 1.0;
    public static final int SCAN_DEPTH = 16;
    public static final double OVERHANG_CLEARANCE = 0.25;

    @FunctionalInterface
    interface ShapeReader {
        boolean read(int x, int y, int z, double inX, double inZ, double[] span);
    }

    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private final double[] span = new double[2];
    private final ShapeReader blocks = this::readBlock;
    private BlockGetter level;

    public BlockSurfaceQuery with(BlockGetter level) {
        this.level = level;
        return this;
    }

    @Override
    public double surfaceY(double x, double z, double footY) {
        return scan(this.blocks, this.span, x, z, footY);
    }

    static double scan(ShapeReader reader, double[] span, double x, double z, double footY) {
        final int blockX = Mth.floor(x);
        final int blockZ = Mth.floor(z);
        final double inX = x - blockX;
        final double inZ = z - blockZ;

        final int startY = Mth.floor(footY + SCAN_ABOVE);
        for (int y = startY; y >= startY - SCAN_DEPTH; y--) {
            if (reader.read(blockX, y, blockZ, inX, inZ, span) && y + span[0] <= footY + OVERHANG_CLEARANCE) {
                return y + span[1];
            }
        }
        return startY - SCAN_DEPTH;
    }

    private boolean readBlock(int x, int y, int z, double inX, double inZ, double[] span) {
        return BlockSpans.read(this.level, this.cursor, x, y, z, inX, inZ, span);
    }
}
