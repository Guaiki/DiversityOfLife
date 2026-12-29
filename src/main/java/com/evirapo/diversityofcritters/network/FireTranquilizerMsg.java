package com.evirapo.diversityofcritters.network;

import com.evirapo.diversityofcritters.common.item.custom.TranquilizerRifleItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class FireTranquilizerMsg {

    public static void encode(FireTranquilizerMsg msg, FriendlyByteBuf buf) {
    }

    public static FireTranquilizerMsg decode(FriendlyByteBuf buf) {
        return new FireTranquilizerMsg();
    }

    public static void handle(FireTranquilizerMsg msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        var ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            var player = ctx.getSender();
            if (player != null) {
                TranquilizerRifleItem.fire(player);
            }
        });
        ctx.setPacketHandled(true);
    }
}
