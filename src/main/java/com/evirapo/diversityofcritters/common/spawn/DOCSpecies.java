package com.evirapo.diversityofcritters.common.spawn;

import com.evirapo.diversityofcritters.common.config.DOCServerConfig;
import com.evirapo.diversityofcritters.common.config.SpeciesSpawnSettings.Snapshot;
import com.evirapo.diversityofcritters.common.entity.DOCEntities;
import com.evirapo.diversityofcritters.common.entity.custom.BearCuscusEntity;
import com.evirapo.diversityofcritters.common.entity.custom.CivetEntity;
import com.evirapo.diversityofcritters.common.entity.custom.SifakaEntity;
import com.evirapo.diversityofcritters.common.entity.custom.SquirrelEntity;
import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

public enum DOCSpecies {

    CIVET("civet", "Banded Palm Civet", DOCEntities.CIVET, CivetEntity.class),
    SIFAKA("sifaka", "Verreaux's Sifaka", DOCEntities.SIFAKA, SifakaEntity.class),
    SQUIRREL("squirrel", "Red and White Giant Flying Squirrel", DOCEntities.SQUIRREL, SquirrelEntity.class),
    BEAR_CUSCUS("bear_cuscus", "Bear Cuscus", DOCEntities.BEAR_CUSCUS, BearCuscusEntity.class);

    private final String key;
    private final String displayName;
    private final RegistryObject<? extends EntityType<? extends DiverseCritter>> type;
    private final Class<? extends DiverseCritter> entityClass;

    DOCSpecies(String key,
               String displayName,
               RegistryObject<? extends EntityType<? extends DiverseCritter>> type,
               Class<? extends DiverseCritter> entityClass) {
        this.key = key;
        this.displayName = displayName;
        this.type = type;
        this.entityClass = entityClass;
    }

    public String key() {
        return this.key;
    }

    public String displayName() {
        return this.displayName;
    }

    public EntityType<? extends DiverseCritter> entityType() {
        return this.type.get();
    }

    public Class<? extends DiverseCritter> entityClass() {
        return this.entityClass;
    }

    public Snapshot settings() {
        return DOCServerConfig.forSpecies(this.key);
    }

    @Nullable
    public static DOCSpecies byKey(String key) {
        for (DOCSpecies species : values()) {
            if (species.key.equalsIgnoreCase(key)) return species;
        }
        return null;
    }

    @Nullable
    public static DOCSpecies of(@Nullable Entity entity) {
        if (entity == null) return null;
        return of(entity.getType());
    }

    @Nullable
    public static DOCSpecies of(@Nullable EntityType<?> type) {
        if (type == null) return null;
        for (DOCSpecies species : values()) {
            if (species.type.isPresent() && species.type.get() == type) return species;
        }
        return null;
    }
}
