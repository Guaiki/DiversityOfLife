package com.evirapo.diversityofcritters.common.entity.util;

import com.evirapo.diversityofcritters.misc.tags.DoCTags;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.LevelReader;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

public final class DrinkSources {

    private DrinkSources() {
    }

    public static boolean isDrinkable(LevelReader level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER) || level.getBlockState(pos).is(DoCTags.Blocks.DRINKABLE);
    }

    @Nullable
    public static BlockPos nearestDrinkableBlock(LevelReader level, BlockPos origin, int radius, int vertical,
                                                 Predicate<BlockPos> usable) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius, -vertical, -radius),
                origin.offset(radius, vertical, radius))) {
            if (level.getBlockState(pos).is(DoCTags.Blocks.DRINKABLE)) found.add(pos.immutable());
        }
        found.sort(Comparator.comparingDouble(origin::distSqr));
        for (BlockPos pos : found) {
            if (usable.test(pos)) return pos;
        }
        return null;
    }
}
