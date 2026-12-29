package com.evirapo.diversityofcritters.client.guidebook;

import com.evirapo.diversityofcritters.common.guidebook.ConservationTier;

import java.util.Map;
import java.util.Set;

public record GuidebookState(Set<String> discovered, Map<String, ConservationTier> worldTiers, boolean tracksDiscovery) {

    public boolean isDiscovered(String entityId) {
        return !this.tracksDiscovery || this.discovered.contains(entityId);
    }
}
