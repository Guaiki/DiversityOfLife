package com.evirapo.diversityofcritters.common.entity;

import com.evirapo.diversityofcritters.DiversityOfCritters;
import com.evirapo.diversityofcritters.common.entity.custom.BearCuscusEntity;
import com.evirapo.diversityofcritters.common.entity.custom.CivetEntity;
import com.evirapo.diversityofcritters.common.entity.custom.LionEntity;
import com.evirapo.diversityofcritters.common.entity.custom.SifakaEntity;
import com.evirapo.diversityofcritters.common.entity.custom.SquirrelEntity;
import com.evirapo.diversityofcritters.common.entity.custom.TranquilizerDartEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class DOCEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, DiversityOfCritters.MODID);

    public static final RegistryObject<EntityType<LionEntity>> LION =
            ENTITY_TYPES.register("lion",
                    () -> EntityType.Builder.of(LionEntity::new, MobCategory.CREATURE)
                            .sized(1f, 1f)
                            .build(new ResourceLocation(DiversityOfCritters.MODID, "lion").toString()));

    public static final RegistryObject<EntityType<CivetEntity>> CIVET =
            ENTITY_TYPES.register("civet",
                    () -> EntityType.Builder.of(CivetEntity::new, MobCategory.CREATURE)
                            .sized(0.75f, 0.4f)
                            .build(new ResourceLocation(DiversityOfCritters.MODID, "civet").toString()));

    public static final RegistryObject<EntityType<SquirrelEntity>> SQUIRREL =
            ENTITY_TYPES.register("squirrel",
                    () -> EntityType.Builder.of(SquirrelEntity::new, MobCategory.CREATURE)
                            .sized(0.7f, 0.45f)
                            .build(new ResourceLocation(DiversityOfCritters.MODID, "squirrel").toString()));

    public static final RegistryObject<EntityType<SifakaEntity>> SIFAKA =
            ENTITY_TYPES.register("sifaka",
                    () -> EntityType.Builder.of(SifakaEntity::new, MobCategory.CREATURE)
                            .sized(0.75f, 0.9f)
                            .build(new ResourceLocation(DiversityOfCritters.MODID, "sifaka").toString()));

    public static final RegistryObject<EntityType<BearCuscusEntity>> BEAR_CUSCUS =
            ENTITY_TYPES.register("bear_cuscus",
                    () -> EntityType.Builder.of(BearCuscusEntity::new, MobCategory.CREATURE)
                            .sized(0.7f, 0.65f)
                            .build(new ResourceLocation(DiversityOfCritters.MODID, "bear_cuscus").toString()));

    public static final RegistryObject<EntityType<TranquilizerDartEntity>> TRANQUILIZER_DART =
            ENTITY_TYPES.register("tranquilizer_dart",
                    () -> EntityType.Builder.<TranquilizerDartEntity>of(TranquilizerDartEntity::new, MobCategory.MISC)
                            .sized(0.25f, 0.25f)
                            .clientTrackingRange(4)
                            .updateInterval(10)
                            .build(new ResourceLocation(DiversityOfCritters.MODID, "tranquilizer_dart").toString()));

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }
}
