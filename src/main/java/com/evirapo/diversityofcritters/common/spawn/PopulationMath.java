package com.evirapo.diversityofcritters.common.spawn;

public final class PopulationMath {

    public static final int HISTORY_DAYS = 7;

    public enum Crossing { NONE, BECAME_ENDANGERED, RECOVERED }

    public static int clamp(int population, int floor, int cap) {
        int effectiveFloor = Math.min(floor, cap);
        return Math.max(effectiveFloor, Math.min(cap, population));
    }

    public static double multiplier(int population, int basePopulation, double maxBonus) {
        if (basePopulation <= 0) return 1.0D;
        double raw = (double) population / basePopulation;
        return Math.max(0.0D, Math.min(1.0D + maxBonus, raw));
    }

    public static double finalChance(double chanceBase, double multiplier) {
        return Math.max(0.0D, Math.min(1.0D, chanceBase * multiplier));
    }

    public static int startingPopulation(int configured, int basePopulation, int floor, int cap) {
        return clamp(configured >= 0 ? configured : basePopulation, floor, cap);
    }

    public static int migrateV1(int releasedCount, int basePopulation, int floor, int cap) {
        return clamp(basePopulation + Math.max(0, releasedCount), floor, cap);
    }

    public static int[] pushSample(int[] history, int value) {
        int keep = Math.min(history.length, HISTORY_DAYS - 1);
        int[] next = new int[keep + 1];
        System.arraycopy(history, history.length - keep, next, 0, keep);
        next[keep] = value;
        return next;
    }

    public static int trend(int current, int[] history) {
        if (history.length == 0) return 0;
        return current - history[0];
    }

    public static Crossing crossing(int before, int after, int threshold) {
        boolean wasEndangered = before < threshold;
        boolean isEndangered = after < threshold;
        if (!wasEndangered && isEndangered) return Crossing.BECAME_ENDANGERED;
        if (wasEndangered && !isEndangered) return Crossing.RECOVERED;
        return Crossing.NONE;
    }

    public static int mateRollBound(int baseBound, double rate) {
        if (rate <= 0.0D) return 0;
        return Math.max(1, (int) Math.round(baseBound / rate));
    }

    public static int scaledCooldown(int baseTicks, double rate) {
        if (rate <= 0.0D) return baseTicks;
        return Math.max(1, (int) Math.round(baseTicks / rate));
    }

    private PopulationMath() {}
}
