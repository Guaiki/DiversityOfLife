package com.evirapo.diversityofcritters.common.entity.ai;

import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.animal.Animal;

import java.util.EnumSet;

public class CritterFollowParentGoal extends FollowParentGoal {

    public CritterFollowParentGoal(Animal animal, double speed) {
        super(animal, speed);
        this.setFlags(EnumSet.of(Flag.MOVE));
    }
}
