package com.evirapo.diversityofcritters.common.spawn;

import com.evirapo.diversityofcritters.common.config.DOCServerConfig;

public final class SpawnBonusFormula {

    public static double multiplier(int population) {
        return PopulationMath.multiplier(population,
                DOCServerConfig.population().basePopulation(),
                DOCServerConfig.globals().maxBonus());
    }

    public static double bonus(int population) {
        return multiplier(population) - 1.0D;
    }

    public static double finalChance(double chanceBase, int population) {
        return PopulationMath.finalChance(chanceBase, multiplier(population));
    }

    public static String bonusLabel(int population) {
        return String.format("%+d%%", Math.round(bonus(population) * 100.0D));
    }

    private SpawnBonusFormula() {}
}
