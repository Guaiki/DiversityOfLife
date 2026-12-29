package com.evirapo.diversityofcritters.common.spawn;

import com.evirapo.diversityofcritters.common.damage.DOCDamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public final class WildDeathRules {

    @Nullable
    public static PopulationEvent classify(DamageSource source, @Nullable Player lastHurtByPlayer) {
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) return null;

        if (source.is(DOCDamageTypes.STARVATION)) return PopulationEvent.STARVATION;
        if (source.is(DOCDamageTypes.HYPOTHERMIA) || source.is(DOCDamageTypes.HEATSTROKE)) {
            return PopulationEvent.TEMPERATURE_DEATH;
        }
        if (source.is(DOCDamageTypes.HUMIDITY)) return PopulationEvent.HUMIDITY_DEATH;
        if (source.is(DOCDamageTypes.DEHYDRATION)) return null;

        if (lastHurtByPlayer != null && !lastHurtByPlayer.isCreative() && !lastHurtByPlayer.isSpectator()) {
            return PopulationEvent.PLAYER_KILL;
        }

        return null;
    }

    private WildDeathRules() {}
}
