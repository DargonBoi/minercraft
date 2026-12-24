package com.dargonboi.krasyrum.util.item;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.item.ModFoods;
import com.dargonboi.krasyrum.item.ModIngots;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

public class ModCreativeTab {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Krasyrum.MODID);

    public static final List<DeferredHolder<Item, ? extends Item>> MATERIAL_TAB_ITEMS = new ArrayList<>();
    public static final List<DeferredHolder<Item, ? extends Item>> FOOD_TAB_ITEMS = new ArrayList<>();
    public static final List<DeferredHolder<Item, ? extends Item>> TOOLS_ARMOR_TAB_ITEMS = new ArrayList<>();

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> KRASYRUM_MATERIALS = CREATIVE_MODE_TABS.register("krasyrum_materials",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.krasyrum_materials"))
                    .icon(() -> new ItemStack(Krasyrum.ITEMMAP.get("blue_nanitarium_ingot").get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModIngots.BOILING_WATER_BUCKET.get());
                        for (DeferredHolder<Item, ? extends Item> item : MATERIAL_TAB_ITEMS) {
                            output.accept(item.get());
                        }
                        for (DeferredHolder<Item, ? extends Item> item : Krasyrum.OREITEMMAP.values()) {
                            output.accept(item.get());
                        }
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> KRASYRUM_FOODS = CREATIVE_MODE_TABS.register("krasyrum_foods",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.krasyrum_foods"))
                    .icon(() -> new ItemStack(ModFoods.BLUE_NANITARIUM_APPLE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModFoods.BLUE_NANITARIUM_APPLE.get());
                        output.accept(ModFoods.RED_NANITARIUM_APPLE.get());
                        output.accept(ModFoods.HASTEY_APPLE.get());
                        for (DeferredHolder<Item, ? extends Item> item : FOOD_TAB_ITEMS) {
                            output.accept(item.get());
                        }
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> KRASYRUM_TOOLS_ARMOR = CREATIVE_MODE_TABS.register("krasyrum_tools_armor",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.krasyrum_tools_armor"))
                    .icon(() -> new ItemStack(Krasyrum.ARMORMAP.get("blue_nanitarium_chestplate").get()))
                    .displayItems((parameters, output) -> {
                        for (DeferredHolder<Item, ? extends Item> item : TOOLS_ARMOR_TAB_ITEMS) {
                            output.accept(item.get());
                        }
                    })
                    .build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
