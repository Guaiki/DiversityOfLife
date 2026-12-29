package com.evirapo.diversityofcritters.common.guidebook;

public enum ConservationTier {
    EX, EW, CR, EN, VU, NT, LC, DD;

    public int dotX() {
        return 164 + this.ordinal() * 14;
    }

    public static ConservationTier forWildPopulation(int population, int basePopulation, int endangeredThreshold) {
        if (population <= 0) return EW;
        if (population < endangeredThreshold) return population * 2 <= endangeredThreshold ? CR : EN;
        if (population < basePopulation) return population * 4 < basePopulation * 3 ? VU : NT;
        return LC;
    }
}
