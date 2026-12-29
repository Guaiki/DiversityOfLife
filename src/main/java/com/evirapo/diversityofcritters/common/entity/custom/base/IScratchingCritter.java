package com.evirapo.diversityofcritters.common.entity.custom.base;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

public interface IScratchingCritter {

    boolean isScratching();

    void setScratching(boolean scratching);

    @Nullable BlockPos getScratchTarget();

    void setScratchTarget(@Nullable BlockPos pos);
}
