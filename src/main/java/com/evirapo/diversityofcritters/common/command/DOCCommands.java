package com.evirapo.diversityofcritters.common.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public final class DOCCommands {

    private DOCCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("doc")
                .requires(source -> source.hasPermission(2))
                .then(SetNeedsCommand.node())
                .then(SetPregnancyCommand.node())
                .then(SpawnDebugCommand.node())
                .then(LivestockDebugCommand.node())
                .then(CorpseDebugCommand.node())
                .then(Commands.literal("debug")
                        .then(CivetDebugCommand.node())
                        .then(MantleDebugCommand.node())
                        .then(FamilyDebugCommand.node())
                        .then(WarinessDebugCommand.node())));
    }
}
