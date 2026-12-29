package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import net.darkblade.deluxelib.entity.ai.goal.PhasedActivityGoal;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CritterEatItemChainGoal extends PhasedActivityGoal<DiverseCritter> {

    private static final double REACH = 1.2D;
    private static final int SEARCH_RADIUS_XZ = 32;
    private static final int SEARCH_RADIUS_Y = 8;

    private final TagKey<Item> foodTag;
    private @Nullable ItemEntity targetItem;

    public CritterEatItemChainGoal(DiverseCritter critter, TagKey<Item> foodTag) {
        super(critter, "eat_enter", "eat_loop", "eat_exit");
        this.foodTag = foodTag;
        repeat(6, 6);
        cooldown(100, 100);
        approach((float) REACH, 1.1D);
    }

    @Override
    protected boolean shouldStart() {
        if (mob.isNewborn() || !mob.isHungry()) return false;
        if (mob.isOrderedToSit() || mob.getSleepState() != DiverseCritter.SleepState.AWAKE) return false;
        if (mob.isDoingSpecialActivity()) return false;

        this.targetItem = findFoodItem();
        return this.targetItem != null;
    }

    @Override
    protected boolean shouldContinue() {
        if (phase() != Phase.APPROACH) {
            return true;
        }
        return this.targetItem != null
                && this.targetItem.isAlive()
                && !this.targetItem.getItem().isEmpty();
    }

    @Override
    protected @Nullable Vec3 approachTarget() {
        return this.targetItem == null ? null : this.targetItem.position();
    }

    @Override
    protected boolean faceTarget() {
        return true;
    }

    @Override
    protected void onActivityStart() {
        if (this.targetItem == null) {
            return;
        }
        ItemStack bite = this.targetItem.getItem().copy();
        bite.setCount(1);
        this.targetItem.getItem().shrink(1);
        if (this.targetItem.getItem().isEmpty()) {
            this.targetItem.discard();
        }
        this.targetItem = null;
        mob.onStartEatingItem(bite);
    }

    @Override
    protected void onActivityDone(boolean interrupted) {
        mob.onStopEatingItem();
        if (!interrupted) {
            mob.onAteFood();
        }
        this.targetItem = null;
    }

    private @Nullable ItemEntity findFoodItem() {
        List<? extends ItemEntity> items = mob.level().getEntitiesOfClass(
                ItemEntity.class,
                mob.getBoundingBox().inflate(SEARCH_RADIUS_XZ, SEARCH_RADIUS_Y, SEARCH_RADIUS_XZ),
                e -> e.isAlive() && e.getItem().is(this.foodTag));
        return items.isEmpty() ? null : items.get(0);
    }
}
