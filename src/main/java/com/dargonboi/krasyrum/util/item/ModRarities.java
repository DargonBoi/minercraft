package com.dargonboi.krasyrum.util.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.Rarity;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;

import java.util.function.UnaryOperator;

public class ModRarities {
    public static final EnumProxy<Rarity> INSANE_PROXY = new EnumProxy<>(
            Rarity.class,
            -1,
            "krasyrum:insane",
            (UnaryOperator<Style>) style -> style.withColor(ChatFormatting.GOLD)
    );

    public static Rarity insane() {
        return INSANE_PROXY.getValue();
    }
}
