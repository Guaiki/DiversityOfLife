package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.entity.custom.base.IDiggingCritter;
import com.evirapo.diversityofcritters.common.entity.util.CritterClaims;
import com.evirapo.diversityofcritters.common.item.DOCItems;
import net.darkblade.deluxelib.entity.ai.goal.PhasedActivityGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

public class CritterDigDirtChainGoal extends PhasedActivityGoal<DiverseCritter> {

    private static final float MAX_DIG_DIST = 1.35F;

    private static final int SEARCH_RADIUS = 4;

    private final IDiggingCritter digger;
    private @Nullable BlockPos targetBlock;

    public <E extends DiverseCritter & IDiggingCritter> CritterDigDirtChainGoal(E critter) {
        super(critter, "dig_enter", "dig_loop", "dig_exit");
        this.digger = critter;
        repeat(8, 8);
        cooldown(200, 400);
        approach(MAX_DIG_DIST, 1.2D);
    }

    @Override
    protected boolean shouldStart() {
        if (mob.isNewborn() || !mob.isEnrichmentNeeded()) return false;
        if (mob.getSleepState() != DiverseCritter.SleepState.AWAKE) return false;
        if (mob.isAttacking() || mob.isOrderedToSit() || mob.isIdleLocked()) return false;
        if (mob.isDoingSpecialActivity()) return false;
        this.targetBlock = findDirtBlock(CritterClaims.digClaims(mob, SEARCH_RADIUS * 2));
        if (this.targetBlock == null) return false;

        if (mob.getNavigation().createPath(this.targetBlock.above(), 0) == null) return false;

        this.digger.setDigTarget(this.targetBlock);
        return true;
    }

    @Override
    protected boolean shouldContinue() {
        return this.targetBlock != null && isDiggable(this.targetBlock);
    }

    @Override
    protected @Nullable Vec3 approachTarget() {
        return this.targetBlock == null ? null : Vec3.atBottomCenterOf(this.targetBlock.above());
    }

    @Override
    protected void tickActivity() {
        if (this.targetBlock == null || phase() == Phase.APPROACH) return;
        mob.getLookControl().setLookAt(
                this.targetBlock.getX() + 0.5D, this.targetBlock.getY(), this.targetBlock.getZ() + 0.5D);
    }

    @Override
    protected void onActivityStart() {
        this.digger.setDigging(true);
    }

    @Override
    protected void onActivityDone(boolean interrupted) {
        this.digger.setDigging(false);
        if (!interrupted) {
            spawnWorms();
            mob.setEnrichment(mob.maxEnrichment());
        }
        this.digger.setDigTarget(null);
        this.targetBlock = null;
    }

    private void spawnWorms() {
        int count = mob.level().random.nextInt(2) + 1;
        for (int i = 0; i < count; i++) {
            ItemStack worm = new ItemStack(DOCItems.WORM.get());
            ItemEntity item = new ItemEntity(mob.level(), mob.getX(), mob.getY() + 0.3, mob.getZ(), worm);
            item.setDeltaMovement(mob.level().random.nextGaussian() * 0.05, 0.2,
                    mob.level().random.nextGaussian() * 0.05);
            mob.level().addFreshEntity(item);
        }
    }

    private @Nullable BlockPos findDirtBlock(Set<BlockPos> claimed) {
        BlockPos origin = mob.blockPosition();
        BlockPos min = origin.offset(-SEARCH_RADIUS, -1, -SEARCH_RADIUS);
        BlockPos max = origin.offset(SEARCH_RADIUS, 1, SEARCH_RADIUS);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (isDiggable(pos) && !claimed.contains(pos)) return pos.immutable();
        }
        return null;
    }

    private boolean isDiggable(BlockPos pos) {
        BlockState state = mob.level().getBlockState(pos);
        return (state.is(BlockTags.DIRT) || state.is(Blocks.GRASS_BLOCK))
                && mob.level().isEmptyBlock(pos.above());
    }
}
