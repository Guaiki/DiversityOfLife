package com.evirapo.diversityofcritters.common.config;

public record EcosystemSettings(int smallThirstFromFood, int largeThirstFromFood,
                                int comfortSearchRadius, int comfortScanCooldownTicks,
                                boolean livestockEnabled, int livestockCap, int livestockCapRadius,
                                int livestockBreedIntervalSeconds,
                                int corpsePortions, int corpseRotSeconds) {

    public static final EcosystemSettings DEFAULTS =
            new EcosystemSettings(50, 15, 24, 100, true, 6, 32, 600, 3, 600);
}
