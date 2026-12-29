package com.evirapo.diversityofcritters.common.entity.custom.base;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

public interface IDiggingCritter {

    boolean isDigging();

    void setDigging(boolean digging);

    @Nullable BlockPos getDigTarget();

    void setDigTarget(@Nullable BlockPos pos);
}
