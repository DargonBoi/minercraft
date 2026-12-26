package com.dargonboi.krasyrum.util.item;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBuildingBlocks;
import com.dargonboi.krasyrum.item.ModFoods;
import com.dargonboi.krasyrum.item.ModIngots;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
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

    private static final String[] KRASYRUM_BLOCKS_ORDER = {
            // 1. Base & Volcanic Stones
            "krasyrum_stone",
            "krasyrum_cobblestone",
            "weathered_ashstone",
            "volcanic_slate",
            "spore_crusted_slate",
            "karst_slate",
            "frost_crusted_slate",
            "amber_veined_slate",
            "mirror_slate",
            "thermal_ice",
            "packed_thermal_ice",
            "pressurized_thermal_ice",
            "krasyrum_magma",
            "sulfur_crusted_reibedite",
            "overgrown_krasyrum_stone",
            "withered_overgrown_reibedite",
            "crimson_forest_loam",
            "mycelial_root_soil",
            "mycelial_peat",
            "krasyrum_sand",
            "thermal_silt",
            "obsidian_block",
            // 2. Mineral Stones, Crystals & Crusts
            "marble",
            "weathered_alabaster",
            "travertine",
            "acid_sinter",
            "waterfall_mist_travertine",
            "mineral_tufa",
            "selenite_block",
            "selenite_cluster",
            "prismatic_crystal_block",
            "prismatic_crystal_cluster",
            "thermal_ice_spike",
            "thermal_ice_crystal",
            "small_thermal_ice_crystal",
            "alabaster_spike",
            "slate_spike",
            "volcanic_slate_titanium_ore",
            "frost_slate_titanium_ore",
            "alabaster_titanium_ore",
            "spore_slate_titanium_ore",
            "volcanic_slate_ruby_ore",
            "alabaster_ruby_ore",
            "spore_slate_ruby_ore",
            "volcanic_slate_red_nanitarium_ore",
            "frost_slate_red_nanitarium_ore",
            "volcanic_slate_blue_nanitarium_ore",
            "frost_slate_blue_nanitarium_ore",
            "spore_slate_blue_nanitarium_ore",
            "volcanic_slate_tungsten_ore",
            "frost_slate_tungsten_ore",
            "mirror_slate_veranium_ore",
            "alabaster_veranium_ore",
            "volcanic_slate_veranium_ore",
            "spore_slate_therium_ore",
            "volcanic_slate_therium_ore",
            "mirror_slate_therium_ore",
            "ochre_microbial_crust",
            "rust_microbial_crust",
            // 3. Hydrothermal & Functional Blocks
            "geyser",
            "fumarole",
            "hydrothermal_vent",
            "tungsten_crucible",
            // 4. Wood, Fungal Structures & Vegetation
            "calcified_log",
            "darkwood_log",
            "amber_sap_root",
            "darkwood_leaves",
            "darkwood_sapling",
            "karst_leaves",
            "karst_sapling",
            "fungal_stem",
            "red_fungal_cap",
            "orange_fungal_cap",
            "teal_fungal_cap",
            "luminous_gills",
            "amber_polypore_cap",
            "amber_polypore_gills",
            "luminous_spore_pod",
            "steam_moss",
            "karst_moss",
            "karst_moss_carpet",
            "pale_cavern_lichen",
            "karst_fern",
            "fen_fern",
            "crimson_bracken",
            "karst_blossom",
            "drip_root_vine",
            "mycelial_curtain",
            "abyssal_glow_vine",
            "crimson_lantern_vine",
            "amber_sap_tendril",
            "hollow_root_bush",
            "cinder_reeds",
            "vent_tube_worms",
            "thermal_seagrass",
            "ash_kelp",
            "abyssal_kelp",
            "bioluminescent_fan",
            "dusk_kelp",
            "submerged_spore_bulb",
            "sunken_lantern_bulb",
            "dusk_lily_pad",
            "ember_lily_pad",
            "red_krasyrum_mushroom",
            "red_krasyrum_mushroom_clump",
            "orange_krasyrum_mushroom",
            "orange_krasyrum_mushroom_clump",
            "teal_mushroom",
            "dusk_cap",
            "bark_shelf_fungus",
            "dark_fungus",
            "dark_fungus_clump"
    };

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> KRASYRUM_BLOCKS = CREATIVE_MODE_TABS.register("krasyrum_blocks",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.krasyrum_blocks"))
                    .icon(() -> new ItemStack(Krasyrum.BLOCKMAP.get("travertine").get()))
                    .displayItems((parameters, output) -> {
                        for (String blockId : KRASYRUM_BLOCKS_ORDER) {
                            DeferredBlock<? extends Block> holder = Krasyrum.BLOCKMAP.get(blockId);
                            if (holder != null && holder.isBound()) {
                                output.accept(holder.get());
                            }
                            if ("selenite_cluster".equals(blockId)) {
                                output.accept(ModIngots.SELENITE_SHARD.get());
                            }
                            if ("prismatic_crystal_cluster".equals(blockId)) {
                                output.accept(ModIngots.PRISMATIC_SHARD.get());
                            }
                        }
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> KRASYRUM_BUILDING_BLOCKS = CREATIVE_MODE_TABS.register("krasyrum_building_blocks",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.krasyrum_building_blocks"))
                    .icon(() -> new ItemStack(Krasyrum.BLOCKMAP.get("reibedite_bricks").get()))
                    .displayItems((parameters, output) -> {
                        for (DeferredBlock<? extends Block> block : ModBuildingBlocks.BUILDING_TAB_BLOCKS) {
                            output.accept(block.get());
                        }
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> KRASYRUM_MATERIALS = CREATIVE_MODE_TABS.register("krasyrum_materials",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.krasyrum_materials"))
                    .icon(() -> new ItemStack(Krasyrum.ITEMMAP.get("blue_nanitarium_ingot").get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModIngots.BOILING_WATER_BUCKET.get());
                        output.accept(ModIngots.ACID_BUCKET.get());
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
                        output.accept(ModFoods.MUSHROOM_SKEWER.get());
                        output.accept(ModFoods.CHARRED_MUSHROOM_SKEWER.get());
                        output.accept(ModFoods.SPOREFEN_MEDLEY_STEW.get());
                        output.accept(ModFoods.GLOWING_FUNGAL_BROTH.get());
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
