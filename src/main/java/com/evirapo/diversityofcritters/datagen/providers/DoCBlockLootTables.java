package com.evirapo.diversityofcritters.datagen.providers;

import com.evirapo.diversityofcritters.common.block.DOCBlocks;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyNbtFunction;
import net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraftforge.registries.RegistryObject;

import java.util.Set;

public class DoCBlockLootTables extends BlockLootSubProvider {

    public DoCBlockLootTables() {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags());
    }

    @Override
    protected void generate() {
        this.dropSelf(DOCBlocks.DIG_BOX.get());
        this.dropSelf(DOCBlocks.AIR_CONDITIONER.get());
        this.dropSelf(DOCBlocks.HUMIDIFIER.get());
        this.dropSelf(DOCBlocks.WATERHOLE.get());
        this.add(DOCBlocks.CORPSE.get(), noDrop());

        this.add(DOCBlocks.BOWL.get(), this::createBowlDrop);
    }

    private LootTable.Builder createBowlDrop(Block block) {
        return LootTable.lootTable().withPool(this.applyExplosionCondition(block,
                LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(block)
                                .apply(CopyNbtFunction.copyData(ContextNbtProvider.BLOCK_ENTITY)
                                        .copy("Items", "BlockEntityTag.Items")
                                        .copy("WaterCharges", "BlockEntityTag.WaterCharges")))));
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return DOCBlocks.BLOCKS.getEntries().stream().map(RegistryObject::get)::iterator;
    }
}
