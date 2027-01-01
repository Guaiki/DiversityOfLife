package com.evirapo.diversityofcritters.gametest;

import com.evirapo.diversityofcritters.DiversityOfCritters;
import com.evirapo.diversityofcritters.common.entity.DOCEntities;
import com.evirapo.diversityofcritters.common.entity.custom.CivetEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(DiversityOfCritters.MODID)
@PrefixGameTestTemplate(false)
public final class MovementGameTests {

    private static final String ARENA = "mantle_arena";
    private static final String BATCH = "movement";
    private static final int TIMEOUT = 400;
    private static final int NEWBORN_TIMEOUT = 1000;
    private static final int NEWBORN_AGE = -190000;
    private static final double ARRIVED = 1.2;

    private MovementGameTests() {
    }

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x <= 11; x++) {
            for (int z = 0; z <= 11; z++) {
                helper.setBlock(x, 1, z, Blocks.STONE);
                boolean edge = x == 0 || x == 11 || z == 0 || z == 11;
                for (int y = 2; y <= 5; y++) {
                    helper.setBlock(x, y, z, edge ? Blocks.BARRIER : Blocks.AIR);
                }
            }
        }
    }

    private static CivetEntity civet(GameTestHelper helper, Vec3 at) {
        CivetEntity civet = helper.spawn(DOCEntities.CIVET.get(), at);
        civet.goalSelector.removeAllGoals(goal -> true);
        civet.targetSelector.removeAllGoals(goal -> true);
        civet.setPersistenceRequired();
        return civet;
    }

    private static void walkTo(GameTestHelper helper, CivetEntity civet, Vec3 target) {
        Vec3 goal = helper.absoluteVec(target);
        helper.onEachTick(() -> {
            if (civet.getNavigation().isDone() && civet.position().distanceTo(goal) > ARRIVED) {
                civet.getNavigation().moveTo(goal.x, goal.y, goal.z, 1.0D);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(civet.position().distanceTo(goal) <= ARRIVED, "waiting for it to arrive");
            civet.discard();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = TIMEOUT, batch = BATCH)
    public static void aCivetNeverEndsInsideTheBlockNextToItsLedge(GameTestHelper helper) {
        floor(helper);
        for (int x = 1; x <= 10; x++) {
            helper.setBlock(x, 2, 7, Blocks.STONE);
            if (x != 4) helper.setBlock(x, 3, 7, Blocks.STONE);
        }
        CivetEntity civet = civet(helper, new Vec3(4.93, 2, 6.6));
        helper.onEachTick(() -> {
            if (civet.isInWall()) helper.fail("the civet is inside a block at " + civet.position());
        });
        walkTo(helper, civet, new Vec3(4.5, 2, 9.5));
    }

    @GameTest(template = ARENA, timeoutTicks = NEWBORN_TIMEOUT, batch = BATCH)
    public static void aNewbornWalksAroundABlockItCannotClimb(GameTestHelper helper) {
        floor(helper);
        for (int x = 1; x <= 7; x++) {
            helper.setBlock(x, 2, 6, Blocks.STONE);
        }
        CivetEntity civet = civet(helper, new Vec3(6.5, 2, 4.5));
        civet.setAge(NEWBORN_AGE);
        walkTo(helper, civet, new Vec3(6.5, 2, 8.5));
    }

    @GameTest(template = ARENA, timeoutTicks = TIMEOUT, batch = BATCH)
    public static void aCivetThatMakesNoProgressTakesAnotherRoute(GameTestHelper helper) {
        floor(helper);
        CivetEntity civet = civet(helper, new Vec3(5.5, 2, 2.5));
        BlockPos goal = helper.absolutePos(new BlockPos(5, 2, 9));
        BlockPos ahead = helper.absolutePos(new BlockPos(5, 2, 3));
        Vec3 held = civet.position();

        helper.runAfterDelay(5, () -> {
            civet.getNavigation().moveTo(goal.getX() + 0.5, goal.getY(), goal.getZ() + 0.5, 1.0D);
            helper.assertTrue(crosses(civet, ahead), "setup: the route does not go straight ahead");
        });
        helper.onEachTick(() -> {
            if (helper.getTick() > 5) civet.setPos(held);
        });
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(civet.getNavigation().isInProgress(), "it gave up although there is a way around");
            helper.assertFalse(crosses(civet, ahead), "it insists on the route it cannot walk");
            civet.discard();
            helper.succeed();
        });
    }

    private static boolean crosses(CivetEntity civet, BlockPos pos) {
        Path path = civet.getNavigation().getPath();
        if (path == null) return false;
        for (int i = 0; i < path.getNodeCount(); i++) {
            if (path.getNodePos(i).equals(pos)) return true;
        }
        return false;
    }

    @GameTest(template = ARENA, timeoutTicks = TIMEOUT, batch = BATCH)
    public static void aPushedCivetDoesNotWalkBackward(GameTestHelper helper) {
        floor(helper);
        CivetEntity civet = civet(helper, new Vec3(5.5, 2, 5.5));
        Vec3 start = civet.position();
        helper.onEachTick(() -> {
            if (helper.getTick() < 10) return;
            Vec3 ahead = Vec3.directionFromRotation(0.0F, civet.getYRot());
            civet.push(-ahead.x * 0.05, 0.0D, -ahead.z * 0.05);
            if (civet.isMoving()) helper.fail("it plays the walk while something else moves it");
            if (civet.position().subtract(start).dot(ahead) < -0.1) helper.fail("it was driven backward");
        });
        helper.runAfterDelay(30, () -> {
            civet.discard();
            helper.succeed();
        });
    }
}
