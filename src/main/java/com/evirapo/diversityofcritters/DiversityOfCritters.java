package com.evirapo.diversityofcritters;

import com.evirapo.diversityofcritters.client.menu.DOCMenuTypes;
import com.evirapo.diversityofcritters.common.gamerule.DOCGameRules;
import com.evirapo.diversityofcritters.client.screen.AirConditionerScreen;
import com.evirapo.diversityofcritters.client.screen.BowlScreen;
import com.evirapo.diversityofcritters.client.screen.DigBoxScreen;
import com.evirapo.diversityofcritters.client.screen.HumidifierScreen;
import com.evirapo.diversityofcritters.common.block.DOCBlockEntities;
import com.evirapo.diversityofcritters.common.config.DOCConfig;
import com.evirapo.diversityofcritters.common.block.DOCBlocks;
import com.evirapo.diversityofcritters.common.entity.DOCEntities;
import com.evirapo.diversityofcritters.common.entity.custom.BearCuscusEntity;
import com.evirapo.diversityofcritters.common.entity.custom.CivetEntity;
import com.evirapo.diversityofcritters.common.entity.custom.SifakaEntity;
import com.evirapo.diversityofcritters.common.entity.custom.SquirrelEntity;
import com.evirapo.diversityofcritters.common.item.DOCItems;
import com.evirapo.diversityofcritters.misc.creative.DOCEntitiesCreativeTab;
import com.evirapo.diversityofcritters.network.DOCNetworkHandler;
import com.mojang.logging.LogUtils;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;



@Mod(DiversityOfCritters.MODID)
public class DiversityOfCritters {
    public static final String MODID = "diversityofcritters";
    private static final Logger LOGGER = LogUtils.getLogger();

    public DiversityOfCritters() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        DOCConfig.register(modEventBus);
        DOCGameRules.register();

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::clientSetup);

        DOCItems.register(modEventBus);
        DOCEntities.register(modEventBus);
        DOCBlocks.register(modEventBus);
        DOCBlockEntities.register(modEventBus);
        DOCMenuTypes.register(modEventBus);
        DOCEntitiesCreativeTab.register(modEventBus);

        MinecraftForge.EVENT_BUS.register(this);

    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        DOCNetworkHandler.init();

        SpawnPlacements.register(DOCEntities.CIVET.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CivetEntity::checkCivetSpawnRules);
        SpawnPlacements.register(DOCEntities.SIFAKA.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SifakaEntity::checkSifakaSpawnRules);
        SpawnPlacements.register(DOCEntities.SQUIRREL.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SquirrelEntity::checkSquirrelSpawnRules);
        SpawnPlacements.register(DOCEntities.BEAR_CUSCUS.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BearCuscusEntity::checkBearCuscusSpawnRules);

    }

    private void clientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(DOCMenuTypes.BOWL.get(), BowlScreen::new);
            MenuScreens.register(DOCMenuTypes.DIG_BOX_MENU.get(), DigBoxScreen::new);
            MenuScreens.register(DOCMenuTypes.AIR_CONDITIONER_MENU.get(), AirConditionerScreen::new);
            MenuScreens.register(DOCMenuTypes.HUMIDIFIER_MENU.get(), HumidifierScreen::new);
        });
    }

}
