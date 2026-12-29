package com.evirapo.diversityofcritters.common.event;

import com.evirapo.diversityofcritters.DiversityOfCritters;
import com.evirapo.diversityofcritters.common.command.CivetDebugCommand;
import com.evirapo.diversityofcritters.common.command.WarinessDebugCommand;
import com.evirapo.diversityofcritters.common.command.FamilyDebugCommand;
import com.evirapo.diversityofcritters.common.command.SetNeedsCommand;
import com.evirapo.diversityofcritters.common.command.SetPregnancyCommand;
import com.evirapo.diversityofcritters.common.command.SpawnDebugCommand;
import com.evirapo.diversityofcritters.common.command.LivestockDebugCommand;
import com.evirapo.diversityofcritters.common.command.CorpseDebugCommand;
import com.evirapo.diversityofcritters.common.spawn.WildPopulation;
import com.evirapo.diversityofcritters.common.spawn.SpawnRuleEngine;
import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Mod.EventBusSubscriber(modid = DiversityOfCritters.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DOCForgeEvents {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static ScheduledExecutorService watchdogExecutor;
    private static ScheduledFuture<?> watchdogTask;
    private static Thread serverThread;
    private static StackTraceElement[] lastStack;
    private static int sameStackCount = 0;

    @SubscribeEvent
    public static void onCommandsRegister(RegisterCommandsEvent event) {
        SetPregnancyCommand.register(event.getDispatcher());
        SetNeedsCommand.register(event.getDispatcher());
        CivetDebugCommand.register(event.getDispatcher());
        WarinessDebugCommand.register(event.getDispatcher());
        FamilyDebugCommand.register(event.getDispatcher());
        SpawnDebugCommand.register(event.getDispatcher());
        LivestockDebugCommand.register(event.getDispatcher());
        CorpseDebugCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getGameTime() % 100L != 0L) return;

        WildPopulation.get(level.getServer()).sampleDay(level.getDayTime() / 24000L);
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        WildPopulation.get(event.getServer());

        serverThread = Thread.currentThread();

        watchdogExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "CivetWatchdog");
            t.setDaemon(true);
            return t;
        });

        watchdogTask = watchdogExecutor.scheduleAtFixedRate(() -> {
            try {
                if (serverThread == null) return;

                StackTraceElement[] stack = serverThread.getStackTrace();
                if (stack.length == 0) return;

                boolean stuck = false;
                if (lastStack != null && lastStack.length >= 3 && stack.length >= 3) {
                    stuck = stack[0].equals(lastStack[0])
                            && stack[1].equals(lastStack[1])
                            && stack[2].equals(lastStack[2]);
                }

                if (stuck) {
                    sameStackCount++;
                } else {
                    sameStackCount = 0;
                }

                lastStack = stack;
            } catch (Exception e) {
            }
        }, 500, 200, TimeUnit.MILLISECONDS);

    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        WildPopulation.resetCache();
        SpawnRuleEngine.clearChanceOverrides();

        if (watchdogTask != null) watchdogTask.cancel(false);
        if (watchdogExecutor != null) watchdogExecutor.shutdownNow();
    }
}
