package com.evirapo.diversityofcritters.common.spawn;

public enum SpawnRejectReason {

    PASSED("passed", true),
    BYPASS_EXPLICIT("explicit spawn, not gated", true),

    DISABLED("species disabled in config", false),
    WRONG_DIMENSION("not the overworld", false),
    Y_OUT_OF_RANGE("Y out of configured range", false),
    TOO_BRIGHT("block light too high", false),
    SKY_REQUIRED("needs open sky", false),
    SKY_FORBIDDEN("needs cover, sky is open", false),
    NO_VALID_GROUND("ground block not spawnable", false),
    NO_TREES_NEARBY("no trees nearby", false),
    GROUP_LIMIT("too many nearby already", false),
    CHANCE_ROLL_FAILED("lost the spawn chance roll", false);

    private final String description;
    private final boolean allowed;

    SpawnRejectReason(String description, boolean allowed) {
        this.description = description;
        this.allowed = allowed;
    }

    public String description() {
        return this.description;
    }

    public boolean allowed() {
        return this.allowed;
    }
}
