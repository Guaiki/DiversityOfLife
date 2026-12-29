package com.evirapo.diversityofcritters.common.spawn;

public enum PopulationEvent {

    TAME("tame", -1),
    RELEASE("release", +1),
    WILD_BIRTH("wildBirth", +1),
    STARVATION("starvation", -1),
    PLAYER_KILL("playerKill", -1),
    TEMPERATURE_DEATH("temperatureDeath", -1),
    HUMIDITY_DEATH("humidityDeath", -1);

    private final String configKey;
    private final int sign;

    PopulationEvent(String configKey, int sign) {
        this.configKey = configKey;
        this.sign = sign;
    }

    public String configKey() {
        return this.configKey;
    }

    public int sign() {
        return this.sign;
    }

    public int delta(int weight) {
        return this.sign * weight;
    }
}
