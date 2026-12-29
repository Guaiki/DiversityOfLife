package com.evirapo.diversityofcritters.misc.tags;

import com.evirapo.diversityofcritters.DiversityOfCritters;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.List;

public class DoCTags {

    public static class Items {

        public static final TagKey<Item> MEATS = create("meats");

        public static final TagKey<Item> SQUIRREL_FOOD = create("squirrel_food");

        public static final TagKey<Item> SIFAKA_FOOD = create("sifaka_food");

        public static final TagKey<Item> BEAR_CUSCUS_FOOD = create("bear_cuscus_food");

        private static TagKey<Item> create(String pName) {
            return TagKey.create(Registries.ITEM, new ResourceLocation(DiversityOfCritters.MODID, pName));
        }
    }

    public static class Blocks {

        public static final TagKey<Block> CIVET_CLIMBABLE = create("civet_climbable");

        public static final TagKey<Block> DRINKABLE = create("drinkable");

        public static final TagKey<Block> CRITTERS_SPAWNABLE_ON = create("critters_spawnable_on");

        private static TagKey<Block> create(String pName) {
            return TagKey.create(Registries.BLOCK, new ResourceLocation(DiversityOfCritters.MODID, pName));
        }
    }

    public static class EntityTypes {

        public static final TagKey<EntityType<?>> LIVESTOCK = create("livestock");

        public static final TagKey<EntityType<?>> SMALL_RODENT = create("category/small_rodent");
        public static final TagKey<EntityType<?>> SMALL_CARNIVORA = create("category/small_carnivora");
        public static final TagKey<EntityType<?>> SMALL_PRIMATE = create("category/small_primate");
        public static final TagKey<EntityType<?>> LAGOMORPH = create("category/lagomorph");
        public static final TagKey<EntityType<?>> SMALL_BIRD = create("category/small_bird");

        public static final List<TagKey<EntityType<?>>> CATEGORIES =
                List.of(SMALL_RODENT, SMALL_CARNIVORA, SMALL_PRIMATE, LAGOMORPH, SMALL_BIRD);

        @Nullable
        public static TagKey<EntityType<?>> categoryOf(EntityType<?> type) {
            for (TagKey<EntityType<?>> category : CATEGORIES) {
                if (type.is(category)) return category;
            }
            return null;
        }

        private static TagKey<EntityType<?>> create(String pName) {
            return TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(DiversityOfCritters.MODID, pName));
        }
    }

    public static class Biomes {

        public static final TagKey<Biome> CIVET_BIOMES = create("is_civet_biome");

        public static final TagKey<Biome> SIFAKA_BIOMES = create("is_sifaka_biome");

        public static final TagKey<Biome> SQUIRREL_BIOMES = create("is_squirrel_biome");

        public static final TagKey<Biome> BEAR_CUSCUS_BIOMES = create("is_bear_cuscus_biome");

        private static TagKey<Biome> create(String pName) {
            return TagKey.create(Registries.BIOME, new ResourceLocation(DiversityOfCritters.MODID, pName));
        }
    }

}
