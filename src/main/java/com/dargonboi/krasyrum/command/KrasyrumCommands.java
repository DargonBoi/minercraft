package com.dargonboi.krasyrum.command;

import com.dargonboi.krasyrum.charm.CharmHelper;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * Registers /krasyrum charms commands so Survival players can inspect or remove charms anytime.
 */
public final class KrasyrumCommands {

    private KrasyrumCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("krasyrum")
                        .then(Commands.literal("charms")
                                .executes(ctx -> listCharms(ctx.getSource()))
                                .then(Commands.literal("list")
                                        .executes(ctx -> listCharms(ctx.getSource())))
                                .then(Commands.literal("unequip")
                                        .then(Commands.literal("1")
                                                .executes(ctx -> unequip(ctx.getSource(), 1)))
                                        .then(Commands.literal("2")
                                                .executes(ctx -> unequip(ctx.getSource(), 2)))
                                        .then(Commands.literal("all")
                                                .executes(ctx -> unequip(ctx.getSource(), 3))))
                        )
        );
    }

    private static int listCharms(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return 0;
        }
        source.sendSuccess(() -> CharmHelper.formatSlotsActionbar(CharmHelper.getSlots(player)), false);
        return 1;
    }

    private static int unequip(CommandSourceStack source, int mode) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return 0;
        }
        return CharmHelper.unequip(player, mode);
    }
}
