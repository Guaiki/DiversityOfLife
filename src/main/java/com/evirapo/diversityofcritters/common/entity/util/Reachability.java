package com.evirapo.diversityofcritters.common.entity.util;

import com.evirapo.diversityofcritters.common.entity.ai.CritterNavigation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class Reachability {

    public static final int MAX_PATH_CHECKS = 3;

    private Reachability() {
    }

    public static boolean canPathNow(Mob mob) {
        return !(mob.getNavigation() instanceof CritterNavigation nav) || nav.canPathNow();
    }

    public static boolean canReach(Mob mob, BlockPos target, int accuracy, float range) {
        Path path = mob.getNavigation() instanceof CritterNavigation nav
                ? nav.findPathWithin(target, accuracy, range)
                : mob.getNavigation().createPath(target, accuracy);
        return path != null && path.canReach();
    }

    public enum Repath {
        MOVING,
        WAIT,
        UNREACHABLE
    }

    public static Repath repath(Mob mob, BlockPos target, int accuracy, float range, double speed) {
        if (!canPathNow(mob)) return Repath.WAIT;
        PathNavigation navigation = mob.getNavigation();
        Path path;
        if (navigation instanceof CritterNavigation nav) {
            path = nav.createPathWithin(target, accuracy, range);
        } else {
            navigation.stop();
            path = navigation.createPath(target, accuracy);
        }
        if (path == null || !path.canReach()) return Repath.UNREACHABLE;
        navigation.moveTo(path, speed);
        return Repath.MOVING;
    }

    public static @Nullable BlockPos nearestReachable(Mob mob, Collection<BlockPos> candidates,
                                                      Function<BlockPos, BlockPos> pathTarget,
                                                      int accuracy, float range, Unreachable unreachable) {
        if (!canPathNow(mob)) return null;

        long now = mob.level().getGameTime();
        BlockPos origin = mob.blockPosition();
        List<BlockPos> sorted = new ArrayList<>(candidates);
        sorted.sort(Comparator.comparingDouble(origin::distSqr));

        int checks = 0;
        for (BlockPos candidate : sorted) {
            if (checks >= MAX_PATH_CHECKS) break;
            if (unreachable.contains(candidate, now)) continue;
            BlockPos target = pathTarget.apply(candidate);
            if (target == null) continue;
            checks++;
            if (canReach(mob, target, accuracy, range)) return candidate;
            unreachable.add(candidate, now);
        }
        return null;
    }

    public static final class Unreachable {

        public static final int FORGET_AFTER_TICKS = 200;

        private final Map<BlockPos, Long> forgetAt = new HashMap<>();

        public boolean contains(BlockPos pos, long now) {
            this.forgetAt.values().removeIf(tick -> tick <= now);
            return this.forgetAt.containsKey(pos);
        }

        public void add(BlockPos pos, long now) {
            this.forgetAt.put(pos.immutable(), now + FORGET_AFTER_TICKS);
        }
    }
}
