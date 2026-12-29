package com.evirapo.diversityofcritters.common.temperature;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AirConditionerManager {

    public record Area(TemperatureTier tier, int radius) {}

    private static final Map<ResourceKey<Level>, Map<BlockPos, Area>> AREAS = new ConcurrentHashMap<>();

    public static void add(Level level, BlockPos pos, TemperatureTier tier, int radius) {
        AREAS.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>())
                .put(pos.immutable(), new Area(tier, radius));
    }

    public static void remove(Level level, BlockPos pos) {
        Map<BlockPos, Area> map = AREAS.get(level.dimension());
        if (map != null) map.remove(pos);
    }

    public static boolean isProtectedFromMelt(Level level, BlockPos pos) {
        TemperatureTier tier = getOverride(level, pos);
        return tier != null && tier.ordinal() <= TemperatureTier.COLD.ordinal();
    }

    @Nullable
    public static TemperatureTier getOverride(Level level, BlockPos pos) {
        Map<BlockPos, Area> map = AREAS.get(level.dimension());
        if (map == null || map.isEmpty()) return null;

        TemperatureTier best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (Map.Entry<BlockPos, Area> entry : map.entrySet()) {
            Area area = entry.getValue();
            double distSq = entry.getKey().distSqr(pos);
            double radius = area.radius();
            if (distSq <= radius * radius && distSq < bestDistSq) {
                bestDistSq = distSq;
                best = area.tier();
            }
        }
        return best;
    }

    public static List<BlockPos> centersWithin(Level level, BlockPos pos, int range) {
        Map<BlockPos, Area> map = AREAS.get(level.dimension());
        if (map == null || map.isEmpty()) return List.of();
        List<BlockPos> centers = new ArrayList<>();
        double rangeSq = (double) range * range;
        for (BlockPos center : map.keySet()) {
            if (center.distSqr(pos) <= rangeSq) centers.add(center);
        }
        return centers;
    }
}
