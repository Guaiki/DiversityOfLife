package com.evirapo.diversityofcritters.client.locomotion;

import com.evirapo.diversityofcritters.DiversityOfCritters;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = DiversityOfCritters.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class LocomotionClock {

    private static long frame;
    private static long frameNanos = System.nanoTime();

    private LocomotionClock() {
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            frame++;
            frameNanos = System.nanoTime();
        }
    }

    public static long frame() {
        return frame;
    }

    public static long frameNanos() {
        return frameNanos;
    }
}
