package com.evirapo.diversityofcritters.mixin;

import com.evirapo.diversityofcritters.common.item.custom.TranquilizerRifleItem;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerScopingMixin {

    @Inject(method = "isScoping", at = @At("HEAD"), cancellable = true)
    private void doc$scopeWithRifle(CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player) (Object) this;
        if (self.isUsingItem() && self.getUseItem().getItem() instanceof TranquilizerRifleItem) {
            cir.setReturnValue(true);
        }
    }
}
