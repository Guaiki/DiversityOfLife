package com.evirapo.diversityofcritters.common.locomotion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BlockSpans {

    private BlockSpans() {
    }

    public static boolean read(BlockGetter level, BlockPos.MutableBlockPos cursor,
                               int x, int y, int z, double inX, double inZ, double[] span) {
        cursor.set(x, y, z);
        final BlockState state = level.getBlockState(cursor);
        if (state.isAir()) {
            return false;
        }
        final VoxelShape shape = state.getCollisionShape(level, cursor);
        if (shape.isEmpty()) {
            return false;
        }
        final double bottom = shape.min(Direction.Axis.Y, inZ, inX);
        final double top = shape.max(Direction.Axis.Y, inZ, inX);
        if (!Double.isFinite(bottom) || !Double.isFinite(top)) {
            return false;
        }
        span[0] = bottom;
        span[1] = top;
        return true;
    }
}
