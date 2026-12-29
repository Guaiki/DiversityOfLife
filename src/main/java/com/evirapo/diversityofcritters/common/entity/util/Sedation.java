package com.evirapo.diversityofcritters.common.entity.util;

public final class Sedation {

    public static final int DROWSY_TICKS = 600;
    public static final int SEDATED_TICKS = 1200;
    public static final int COOLDOWN_TICKS = 6000;

    public enum DoseResult { ACCEPTED, ON_COOLDOWN }

    private int drowsyTicks;
    private int sedatedTicks;
    private int cooldownTicks;

    public DoseResult dose() {
        if (this.cooldownTicks > 0) return DoseResult.ON_COOLDOWN;
        this.drowsyTicks = DROWSY_TICKS;
        this.sedatedTicks = 0;
        this.cooldownTicks = COOLDOWN_TICKS;
        return DoseResult.ACCEPTED;
    }

    public void tick() {
        if (this.cooldownTicks > 0) this.cooldownTicks--;
        if (this.drowsyTicks > 0) {
            if (--this.drowsyTicks == 0) this.sedatedTicks = SEDATED_TICKS;
        } else if (this.sedatedTicks > 0) {
            this.sedatedTicks--;
        }
    }

    public boolean isDrowsy() { return this.drowsyTicks > 0; }
    public boolean isSedated() { return this.sedatedTicks > 0; }
    public int drowsyTicks() { return this.drowsyTicks; }
    public int sedatedTicks() { return this.sedatedTicks; }
    public int cooldownTicks() { return this.cooldownTicks; }

    public void restore(int drowsy, int sedated, int cooldown) {
        this.drowsyTicks = Math.max(0, drowsy);
        this.sedatedTicks = Math.max(0, sedated);
        this.cooldownTicks = Math.max(0, cooldown);
    }
}
