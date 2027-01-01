package com.evirapo.diversityofcritters.gametest;

import com.evirapo.diversityofcritters.DiversityOfCritters;
import com.evirapo.diversityofcritters.common.block.DOCBlocks;
import com.evirapo.diversityofcritters.common.entity.DOCEntities;
import com.evirapo.diversityofcritters.common.entity.custom.BearCuscusEntity;
import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter.SleepState;
import com.evirapo.diversityofcritters.common.entity.util.Reachability;
import com.evirapo.diversityofcritters.common.item.DOCItems;
import com.evirapo.diversityofcritters.client.menu.DOCStatsMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(DiversityOfCritters.MODID)
@PrefixGameTestTemplate(false)
public final class BearCuscusGameTests {

    private static final String ARENA = "mantle_arena";
    private static final int NOON = 6000;
    private static final int MIDNIGHT = 18000;
    private static final BlockState LEAVES =
            Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);

    private static final List<String> NAMES = List.of(
            "idle", "walk", "run", "swim",
            "sleep_enter", "sleep_loop", "sleep_exit",
            "ordered_sit_enter", "ordered_sit_loop", "ordered_sit_exit",
            "drink_loop",
            "clean_enter", "clean_loop", "clean_exit",
            "eat_enter", "eat_loop", "eat_exit",
            "stretch_loop", "sniff_left_loop", "sniff_right_loop",
            "idle_sit_enter", "idle_sit_loop", "idle_sit_exit",
            "idle_stand_up_enter", "idle_stand_up_loop", "idle_stand_up_exit");

    private BearCuscusGameTests() {
    }

    private static void walledFloor(GameTestHelper helper) {
        for (int x = 1; x <= 10; x++) {
            for (int z = 1; z <= 10; z++) {
                helper.setBlock(x, 1, z, Blocks.STONE);
                helper.setBlock(x, 2, z, Blocks.STONE);
                boolean edge = x == 1 || x == 10 || z == 1 || z == 10;
                helper.setBlock(x, 3, z, edge ? Blocks.STONE : Blocks.AIR);
                helper.setBlock(x, 4, z, edge ? Blocks.STONE : Blocks.AIR);
                for (int y = 5; y <= 7 && edge; y++) helper.setBlock(x, y, z, Blocks.BARRIER);
                helper.setBlock(x, 8, z, Blocks.BARRIER);
            }
        }
    }

    private static BearCuscusEntity cuscusAt(GameTestHelper helper, int dayTime) {
        walledFloor(helper);
        helper.setDayTime(dayTime);
        return helper.spawn(DOCEntities.BEAR_CUSCUS.get(), new Vec3(3.5, 3, 3.5));
    }

    @GameTest(template = ARENA)
    public static void everyBearCuscusAnimationIsRegistered(GameTestHelper helper) {
        BearCuscusEntity cuscus = cuscusAt(helper, NOON);
        for (String name : NAMES) {
            try {
                cuscus.animator().getByName(name);
            } catch (RuntimeException e) {
                helper.fail("the bear cuscus has no animation '" + name + "'");
            }
        }
        cuscus.discard();
        helper.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 3000, batch = "bear_cuscus_sleep")
    public static void aBearCuscusSleepsAtNightAndStaysAwakeByDay(GameTestHelper helper) {
        BearCuscusEntity cuscus = cuscusAt(helper, MIDNIGHT);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(cuscus.getSleepState() == SleepState.SLEEPING,
                        "waiting for it to sleep at night"))
                .thenExecute(() -> helper.setDayTime(NOON))
                .thenWaitUntil(() -> helper.assertTrue(cuscus.getSleepState() == SleepState.AWAKE,
                        "waiting for it to wake up by day"))
                .thenExecuteFor(700, () -> helper.assertTrue(cuscus.getSleepState() == SleepState.AWAKE,
                        "it fell asleep by day"))
                .thenExecute(cuscus::discard)
                .thenSucceed();
    }

    private static void eatsLeaves(GameTestHelper helper, BlockPos leaves) {
        BearCuscusEntity cuscus = cuscusAt(helper, NOON);
        if (leaves.getY() > 3) helper.setBlock(leaves.below(), Blocks.JUNGLE_LOG);
        helper.setBlock(leaves, LEAVES);
        cuscus.setHunger(cuscus.maxHunger() / 4);
        cuscus.setEnrichment(cuscus.maxEnrichment() / 4);
        helper.succeedWhen(() -> {
            helper.assertTrue(cuscus.getHunger() > cuscus.maxHunger() * 9 / 10, "waiting for it to eat");
            helper.assertTrue(cuscus.getEnrichment() > cuscus.maxEnrichment() * 9 / 10, "eating leaves gave no enrichment");
            helper.assertBlockPresent(Blocks.JUNGLE_LEAVES, leaves);
            cuscus.discard();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 600, batch = "bear_cuscus_leaves_ground")
    public static void aHungryBearCuscusEatsLeavesOnTheGround(GameTestHelper helper) {
        eatsLeaves(helper, new BlockPos(7, 3, 7));
    }

    @GameTest(template = ARENA, timeoutTicks = 600, batch = "bear_cuscus_leaves_low")
    public static void aHungryBearCuscusEatsLeavesOneBlockUp(GameTestHelper helper) {
        eatsLeaves(helper, new BlockPos(7, 4, 7));
    }

    @GameTest(template = ARENA, timeoutTicks = 600, batch = "bear_cuscus_leaves_high")
    public static void aHungryBearCuscusIgnoresLeavesOverhead(GameTestHelper helper) {
        BearCuscusEntity cuscus = cuscusAt(helper, NOON);
        for (int x = 3; x <= 8; x++) {
            for (int z = 3; z <= 8; z++) {
                helper.setBlock(new BlockPos(x, 6, z), LEAVES);
            }
        }
        cuscus.setHunger(cuscus.maxHunger() / 4);
        helper.startSequence()
                .thenExecuteFor(400, () -> {
                    helper.assertFalse(cuscus.isEatingPlant(), "it ate leaves it cannot reach");
                    helper.assertTrue(cuscus.getHunger() <= cuscus.maxHunger() / 4, "it got fed out of nowhere");
                })
                .thenExecute(cuscus::discard)
                .thenSucceed();
    }

    @GameTest(template = ARENA, timeoutTicks = 200, batch = "bear_cuscus_wall")
    public static void aBearCuscusDoesNotPathOverALogWall(GameTestHelper helper) {
        BearCuscusEntity cuscus = cuscusAt(helper, NOON);
        for (int x = 2; x <= 9; x++) {
            helper.setBlock(x, 3, 6, Blocks.OAK_LOG);
            helper.setBlock(x, 4, 6, Blocks.OAK_LOG);
        }
        BlockPos behind = new BlockPos(5, 3, 8);
        BlockPos before = new BlockPos(7, 3, 3);
        helper.setBlock(behind, DOCBlocks.BOWL.get());
        helper.succeedWhen(() -> {
            helper.assertTrue(cuscus.onGround(), "waiting for it to land");
            helper.assertTrue(Reachability.canReach(cuscus, helper.absolutePos(before), 1, 32.0F),
                    "it found no way across open floor");
            helper.assertFalse(Reachability.canReach(cuscus, helper.absolutePos(behind), 1, 32.0F),
                    "it found a way over the log wall");
            helper.assertFalse(cuscus.canClimb(), "it says it can climb");
            cuscus.discard();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 200, batch = "bear_cuscus_newborn")
    public static void aNewbornBearCuscusPlaysTheAdultClips(GameTestHelper helper) {
        BearCuscusEntity cuscus = cuscusAt(helper, NOON);
        cuscus.setAge(-DiverseCritter.TOTAL_GROWTH_TIME);
        helper.succeedWhen(() -> {
            helper.assertTrue(cuscus.isNewborn(), "waiting for it to be a newborn");
            helper.assertTrue(cuscus.growthScale() == 0.4F, "newborn scale: " + cuscus.growthScale());
            helper.assertTrue(cuscus.animator().isPlaying("idle") || cuscus.animator().isPlaying("walk"),
                    "the newborn plays neither idle nor walk");
            cuscus.discard();
        });
    }

    @GameTest(template = ARENA, batch = "bear_cuscus_player")
    public static void theIdentityCardOpensTheStatsMenu(GameTestHelper helper) {
        BearCuscusEntity cuscus = cuscusAt(helper, NOON);
        Player player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DOCItems.ZOO_BOOK.get()));
        cuscus.mobInteract(player, InteractionHand.MAIN_HAND);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        boolean opened = player.containerMenu instanceof DOCStatsMenu;
        player.closeContainer();
        helper.assertTrue(opened, "the card did not open the stats menu");
        cuscus.discard();
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "bear_cuscus_player")
    public static void aBearCuscusIsTamedWithItsFood(GameTestHelper helper) {
        BearCuscusEntity cuscus = cuscusAt(helper, NOON);
        Player player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.JUNGLE_LEAVES, 16));
        for (int i = 0; i < 5 && !cuscus.isTame(); i++) {
            cuscus.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        int left = player.getMainHandItem().getCount();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(cuscus.isTame(), "five feedings did not tame it");
        helper.assertTrue(player.getUUID().equals(cuscus.getOwnerUUID()), "it belongs to someone else");
        helper.assertTrue(left >= 11 && left <= 13, "leaves left: " + left);
        cuscus.discard();
        helper.succeed();
    }
}
