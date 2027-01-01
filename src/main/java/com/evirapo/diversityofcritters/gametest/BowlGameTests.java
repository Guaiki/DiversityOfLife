package com.evirapo.diversityofcritters.gametest;

import com.evirapo.diversityofcritters.DiversityOfCritters;
import com.evirapo.diversityofcritters.common.block.DOCBlocks;
import com.evirapo.diversityofcritters.common.block.entity.BowlBlockEntity;
import com.evirapo.diversityofcritters.common.entity.DOCEntities;
import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(DiversityOfCritters.MODID)
@PrefixGameTestTemplate(false)
public final class BowlGameTests {

    private static final String ARENA = "mantle_arena";
    private static final String BATCH = "bowl_distance";
    private static final int TIMEOUT = 800;
    private static final BlockPos BOWL = new BlockPos(5, 2, 5);
    private static final double MOUTH_AT_THE_BOWL = 0.8;

    private BowlGameTests() {
    }

    private static void drinksAtTheBowl(GameTestHelper helper, EntityType<? extends DiverseCritter> type) {
        for (int x = 0; x <= 11; x++) {
            for (int z = 0; z <= 11; z++) {
                helper.setBlock(x, 1, z, Blocks.STONE);
                boolean edge = x == 0 || x == 11 || z == 0 || z == 11;
                for (int y = 2; y <= 5; y++) {
                    helper.setBlock(x, y, z, edge ? Blocks.BARRIER : Blocks.AIR);
                }
            }
        }
        helper.setBlock(BOWL, DOCBlocks.BOWL.get());
        ((BowlBlockEntity) helper.getBlockEntity(BOWL)).getInventory()
                .setItem(0, PotionUtils.setPotion(new ItemStack(Items.POTION, 4), Potions.WATER));
        DiverseCritter critter = helper.spawn(type, new Vec3(9.5, 2, 6.5));
        critter.setThirst(critter.maxThirst() / 4);
        Vec3 bowl = Vec3.atBottomCenterOf(helper.absolutePos(BOWL));

        helper.onEachTick(() -> {
            double distance = critter.position().subtract(bowl).horizontalDistance();
            if (critter.IsDrinking() && distance > MOUTH_AT_THE_BOWL) {
                helper.fail("it drinks from " + distance + " blocks away");
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(critter.getThirst() > critter.maxThirst() * 0.9, "waiting for it to drink");
            critter.discard();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = TIMEOUT, batch = BATCH)
    public static void aBearCuscusDrinksWithItsMouthAtTheBowl(GameTestHelper helper) {
        drinksAtTheBowl(helper, DOCEntities.BEAR_CUSCUS.get());
    }

    @GameTest(template = ARENA, timeoutTicks = TIMEOUT, batch = BATCH)
    public static void aCivetDrinksWithItsMouthAtTheBowl(GameTestHelper helper) {
        drinksAtTheBowl(helper, DOCEntities.CIVET.get());
    }

    @GameTest(template = ARENA, timeoutTicks = TIMEOUT, batch = BATCH)
    public static void aSquirrelDrinksWithItsMouthAtTheBowl(GameTestHelper helper) {
        drinksAtTheBowl(helper, DOCEntities.SQUIRREL.get());
    }

    @GameTest(template = ARENA, timeoutTicks = TIMEOUT, batch = BATCH)
    public static void aSifakaDrinksWithItsMouthAtTheBowl(GameTestHelper helper) {
        drinksAtTheBowl(helper, DOCEntities.SIFAKA.get());
    }
}
