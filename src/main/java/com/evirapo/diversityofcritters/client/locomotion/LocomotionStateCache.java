package com.evirapo.diversityofcritters.client.locomotion;

import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

@OnlyIn(Dist.CLIENT)
public final class LocomotionStateCache {

    private static final Map<Entity, LocomotionState> STATES = new WeakHashMap<>();

    private LocomotionStateCache() {
    }

    public static LocomotionState of(Entity entity) {
        return STATES.computeIfAbsent(entity, e -> new LocomotionState());
    }

    public static @Nullable LocomotionState peek(Entity entity) {
        return STATES.get(entity);
    }

    public static void forEach(BiConsumer<Entity, LocomotionState> action) {
        STATES.forEach(action);
    }
}
