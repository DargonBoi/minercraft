package com.dargonboi.krasyrum.item;

import com.dargonboi.krasyrum.charm.CharmHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Equipable Krasyrum charm item. Shift-right-click equips into an open charm slot
 * (or swaps out slot 2) without opening any GUI.
 */
public class CharmItem extends Item {

    public CharmItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            boolean equipped = CharmHelper.equipFromHand(serverPlayer, hand);
            return equipped ? InteractionResult.SUCCESS_SERVER : InteractionResult.FAIL;
        }
        return InteractionResult.SUCCESS;
    }
}
