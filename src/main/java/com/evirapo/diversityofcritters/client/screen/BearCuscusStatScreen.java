package com.evirapo.diversityofcritters.client.screen;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.client.menu.DOCStatsMenu;
import net.minecraft.world.entity.player.Inventory;

public class BearCuscusStatScreen extends CivetStatScreen {

    public BearCuscusStatScreen(DOCStatsMenu container, Inventory inventory, DiverseCritter critter) {
        super(container, inventory, critter);
    }

    @Override
    protected String speciesTitle() {
        return "The Bear Cuscus";
    }

    @Override
    protected String scientificName() {
        return "Ailurops ursinus";
    }

    @Override
    protected String morphName() {
        return "Brown (0)";
    }
}
