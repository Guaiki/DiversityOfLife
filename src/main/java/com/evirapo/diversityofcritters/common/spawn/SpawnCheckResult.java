package com.evirapo.diversityofcritters.common.spawn;

import net.minecraft.core.BlockPos;

public record SpawnCheckResult(
        DOCSpecies species,
        SpawnRejectReason reason,
        double chanceBase,
        double bonus,
        double chanceFinal,
        int population,
        BlockPos pos,
        String detail
) {

    public boolean allowed() {
        return this.reason.allowed();
    }

    public static SpawnCheckResult of(DOCSpecies species, SpawnRejectReason reason, BlockPos pos, String detail) {
        return new SpawnCheckResult(species, reason, 0.0D, 0.0D, 0.0D, 0, pos.immutable(), detail);
    }
}
