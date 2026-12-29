package com.evirapo.diversityofcritters.common.event;

import com.evirapo.diversityofcritters.DiversityOfCritters;
import com.evirapo.diversityofcritters.common.config.DOCServerConfig;
import com.evirapo.diversityofcritters.common.entity.ai.LivestockSelfBreedGoal;
import com.evirapo.diversityofcritters.common.spawn.LivestockRules;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DiversityOfCritters.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LivestockEvents {

    private LivestockEvents() {
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (event.getEntity() instanceof Animal animal && LivestockRules.isLivestock(animal.getType())) {
            animal.goalSelector.addGoal(9, new LivestockSelfBreedGoal(animal));
        }
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (!DOCServerConfig.ecosystem().livestockEnabled()) return;
        MobSpawnType type = event.getSpawnType();
        if (type != MobSpawnType.NATURAL && type != MobSpawnType.CHUNK_GENERATION) return;
        if (!LivestockRules.isLivestock(event.getEntity().getType())) return;
        if (!(event.getLevel() instanceof Level level)) return;
        if (LivestockRules.isAtCap(level, event.getEntity().getType(), event.getEntity().blockPosition())) {
            event.setSpawnCancelled(true);
        }
    }
}
