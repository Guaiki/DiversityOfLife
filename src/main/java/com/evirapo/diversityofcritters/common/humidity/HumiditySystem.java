package com.evirapo.diversityofcritters.common.humidity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public class HumiditySystem {

    public static HumidityTier getEffectiveTier(Level level, BlockPos pos) {
        HumidityTier override = HumidifierManager.getOverride(level, pos);
        if (override != null) return override;
        return getBiomeTier(level, pos);
    }

    public static HumidityTier getBiomeTier(Level level, BlockPos pos) {
        float downfall = level.getBiome(pos).value().getModifiedClimateSettings().downfall();
        HumidityTier tier = HumidityTier.fromDownfall(downfall);

        if (level.isRainingAt(pos) && tier.ordinal() < HumidityTier.SATURATED.ordinal()) {
            tier = HumidityTier.byId(tier.ordinal() + 1);
        }
        return tier;
    }
}
