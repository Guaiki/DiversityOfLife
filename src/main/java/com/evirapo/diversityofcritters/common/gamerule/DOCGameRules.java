package com.evirapo.diversityofcritters.common.gamerule;

import net.minecraft.world.level.GameRules;

public final class DOCGameRules {

    public static final GameRules.Key<GameRules.BooleanValue> CRITTER_NEEDS =
            GameRules.register("doCritterNeeds", GameRules.Category.MOBS, GameRules.BooleanValue.create(true));

    public static final GameRules.Key<GameRules.BooleanValue> CRITTER_CLIMATE =
            GameRules.register("doCritterClimate", GameRules.Category.MOBS, GameRules.BooleanValue.create(true));

    public static void register() {}

    private DOCGameRules() {}
}
