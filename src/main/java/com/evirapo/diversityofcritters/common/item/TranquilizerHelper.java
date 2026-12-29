package com.evirapo.diversityofcritters.common.item;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.entity.util.Sedation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

public final class TranquilizerHelper {

    private TranquilizerHelper() {}

    public static boolean dose(DiverseCritter critter, @Nullable Player feedbackTo) {
        Sedation.DoseResult result = critter.tryTranquilize();
        if (feedbackTo != null) {
            if (result == Sedation.DoseResult.ACCEPTED) {
                feedbackTo.displayClientMessage(Component.translatable(
                        "message.diversityofcritters.tranquilizer.drowsy", critter.getName()), true);
            } else {
                int seconds = (critter.tranquilizerCooldownTicks() + 19) / 20;
                feedbackTo.displayClientMessage(Component.translatable(
                        "message.diversityofcritters.tranquilizer.cooldown", critter.getName(),
                        String.format("%d:%02d", seconds / 60, seconds % 60)), true);
            }
        }
        return result == Sedation.DoseResult.ACCEPTED;
    }
}
