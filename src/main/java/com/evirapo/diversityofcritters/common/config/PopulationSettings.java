package com.evirapo.diversityofcritters.common.config;

import com.evirapo.diversityofcritters.common.spawn.PopulationEvent;
import com.evirapo.diversityofcritters.common.spawn.PopulationMath;

import java.util.Map;

public record PopulationSettings(int basePopulation, int floor, int cap, int endangeredThreshold,
                                 double wildBreedingRate, Map<PopulationEvent, Integer> weights) {

    public int delta(PopulationEvent event) {
        return event.delta(this.weights.getOrDefault(event, 1));
    }

    public int clamp(int population) {
        return PopulationMath.clamp(population, this.floor, this.cap);
    }
}
