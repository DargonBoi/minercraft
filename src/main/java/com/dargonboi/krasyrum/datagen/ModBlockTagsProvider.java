package com.dargonboi.krasyrum.datagen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.block.ModBuildingBlocks;
import com.dargonboi.krasyrum.block.ModBuildingBlocks.StoneSet;
import com.dargonboi.krasyrum.block.ModBuildingBlocks.WoodSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.BlockTagsProvider;

import java.util.concurrent.CompletableFuture;

public class ModBlockTagsProvider extends BlockTagsProvider {

    public static final TagKey<Block> DARKWOOD_LOGS = blockTag("darkwood_logs");
    public static final TagKey<Block> CALCIFIED_LOGS = blockTag("calcified_logs");
    public static final TagKey<Block> FUNGAL_STEMS = blockTag("fungal_stems");
    public static final TagKey<Block> THERMAL_ICE = blockTag("thermal_ice");
    public static final TagKey<Block> ROOT_BLOCKS = blockTag("root_blocks");
    public static final TagKey<Block> NEOFORGE_NEEDS_NETHERITE_TOOL =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("neoforge", "needs_netherite_tool"));

    public ModBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, lookupProvider, Krasyrum.MODID);
    }

    private static TagKey<Block> blockTag(String name) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Krasyrum.MODID, name));
    }

    private static Block block(String id) {
        return Krasyrum.BLOCKMAP.get(id).get();
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Wood & Fungal Families
        for (WoodSet w : ModBuildingBlocks.WOOD_SETS) {
            TagKey<Block> logTag = switch (w.family()) {
                case "darkwood" -> DARKWOOD_LOGS;
                case "calcified" -> CALCIFIED_LOGS;
                default -> FUNGAL_STEMS;
            };
            tag(logTag).add(w.log().get(), w.strippedLog().get(), w.wood().get(), w.strippedWood().get());
            tag(BlockTags.LOGS).addTag(logTag);
            if (!w.isFungal()) {
                tag(BlockTags.LOGS_THAT_BURN).addTag(logTag);
            }

            tag(BlockTags.PLANKS).add(w.planks().get());
            tag(BlockTags.WOODEN_STAIRS).add(w.stairs().get());
            tag(BlockTags.STAIRS).add(w.stairs().get());
            tag(BlockTags.WOODEN_SLABS).add(w.slab().get());
            tag(BlockTags.SLABS).add(w.slab().get());
            tag(BlockTags.WOODEN_FENCES).add(w.fence().get());
            tag(BlockTags.FENCES).add(w.fence().get());
            tag(BlockTags.FENCE_GATES).add(w.fenceGate().get());
            tag(BlockTags.WOODEN_DOORS).add(w.door().get());
            tag(BlockTags.DOORS).add(w.door().get());
            tag(BlockTags.WOODEN_TRAPDOORS).add(w.trapdoor().get());
            tag(BlockTags.TRAPDOORS).add(w.trapdoor().get());
            tag(BlockTags.WOODEN_BUTTONS).add(w.button().get());
            tag(BlockTags.BUTTONS).add(w.button().get());
            tag(BlockTags.WOODEN_PRESSURE_PLATES).add(w.pressurePlate().get());
            tag(BlockTags.PRESSURE_PLATES).add(w.pressurePlate().get());

            tag(BlockTags.MINEABLE_WITH_AXE).add(
                    w.log().get(), w.strippedLog().get(), w.wood().get(), w.strippedWood().get(),
                    w.planks().get(), w.stairs().get(), w.slab().get(),
                    w.fence().get(), w.fenceGate().get(), w.door().get(), w.trapdoor().get(),
                    w.button().get(), w.pressurePlate().get()
            );
        }

        // Stone & Mineral Masonry Families
        for (StoneSet s : ModBuildingBlocks.STONE_SETS) {
            tag(BlockTags.STAIRS).add(s.baseStairs().get(), s.polishedStairs().get(), s.brickStairs().get());
            tag(BlockTags.SLABS).add(s.baseSlab().get(), s.polishedSlab().get(), s.brickSlab().get());
            tag(BlockTags.WALLS).add(s.baseWall().get(), s.polishedWall().get(), s.brickWall().get());
            tag(BlockTags.MINEABLE_WITH_PICKAXE).add(
                    s.baseStairs().get(), s.baseSlab().get(), s.baseWall().get(),
                    s.polished().get(), s.polishedStairs().get(), s.polishedSlab().get(), s.polishedWall().get(),
                    s.bricks().get(), s.brickStairs().get(), s.brickSlab().get(), s.brickWall().get(),
                    s.chiseled().get()
            );
            if (s.cobbleStairs() != null) {
                tag(BlockTags.STAIRS).add(s.cobbleStairs().get());
                tag(BlockTags.SLABS).add(s.cobbleSlab().get());
                tag(BlockTags.WALLS).add(s.cobbleWall().get());
                tag(BlockTags.MINEABLE_WITH_PICKAXE).add(s.cobbleStairs().get(), s.cobbleSlab().get(), s.cobbleWall().get());
            }
            if (s.crackedBricks() != null) {
                tag(BlockTags.MINEABLE_WITH_PICKAXE).add(s.crackedBricks().get());
            }
            if (s.pillar() != null) {
                tag(BlockTags.MINEABLE_WITH_PICKAXE).add(s.pillar().get());
            }
        }

        // Thermal Ice Masonry
        tag(BlockTags.STAIRS).add(ModBuildingBlocks.THERMAL_ICE_BRICK_STAIRS.get());
        tag(BlockTags.SLABS).add(ModBuildingBlocks.THERMAL_ICE_BRICK_SLAB.get());
        tag(BlockTags.WALLS).add(ModBuildingBlocks.THERMAL_ICE_BRICK_WALL.get());
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(
                ModBuildingBlocks.THERMAL_ICE_BRICKS.get(),
                ModBuildingBlocks.THERMAL_ICE_BRICK_STAIRS.get(),
                ModBuildingBlocks.THERMAL_ICE_BRICK_SLAB.get(),
                ModBuildingBlocks.THERMAL_ICE_BRICK_WALL.get(),
                ModBuildingBlocks.CHISELED_THERMAL_ICE.get()
        );

        // Lighting (pickaxe)
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(
                ModBuildingBlocks.PRISMATIC_CRYSTAL_LAMP.get(),
                ModBuildingBlocks.SELENITE_LAMP.get(),
                ModBuildingBlocks.SPORE_LANTERN.get(),
                ModBuildingBlocks.EMBER_LANTERN.get()
        );

        // Merge ALL existing mineable/pickaxe entries + fix missing existing ones
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(
                block("deepslate_blue_nanitarium_ore"),
                block("raw_blue_nanitarium_block"),
                block("blue_nanitarium_block"),
                block("red_nanitarium_ore"),
                block("raw_red_nanitarium_block"),
                block("red_nanitarium_block"),
                block("raw_veranium_block"),
                block("veranium_ore"),
                block("veranium_block"),
                block("therium_ore"),
                block("kyranium_block"),
                block("raw_titanium_block"),
                block("titanium_ore"),
                block("deepslate_titanium_ore"),
                block("titanium_block"),
                block("ruby_ore"),
                block("deepslate_ruby_ore"),
                block("ruby_block"),
                block("marble"),
                block("obsidian_block"),
                block("krasyrum_portal_frame"),
                block("geyser"),
                block("hydrothermal_vent"),
                block("tungsten_crucible"),
                block("krasyrum_stone"),
                block("krasyrum_cobblestone"),
                block("weathered_ashstone"),
                block("volcanic_slate"),
                block("krasyrum_magma"),
                block("overgrown_krasyrum_stone"),
                block("withered_overgrown_reibedite"),
                block("travertine"),
                block("acid_sinter"),
                block("sulfur_crusted_reibedite"),
                block("ochre_microbial_crust"),
                block("rust_microbial_crust"),
                block("fumarole"),
                block("weathered_alabaster"),
                block("karst_slate"),
                block("selenite_block"),
                block("selenite_cluster"),
                block("waterfall_mist_travertine"),
                block("mineral_tufa"),
                block("spore_crusted_slate"),
                block("frost_crusted_slate"),
                block("thermal_ice"),
                block("packed_thermal_ice"),
                block("pressurized_thermal_ice"),
                block("thermal_ice_crystal"),
                block("small_thermal_ice_crystal"),
                block("amber_veined_slate"),
                block("mirror_slate"),
                block("prismatic_crystal_block"),
                block("prismatic_crystal_cluster"),
                block("thermal_ice_spike"),
                block("alabaster_spike"),
                block("slate_spike"),
                block("volcanic_slate_titanium_ore"),
                block("frost_slate_titanium_ore"),
                block("alabaster_titanium_ore"),
                block("spore_slate_titanium_ore"),
                block("volcanic_slate_ruby_ore"),
                block("alabaster_ruby_ore"),
                block("spore_slate_ruby_ore"),
                block("volcanic_slate_red_nanitarium_ore"),
                block("frost_slate_red_nanitarium_ore"),
                block("volcanic_slate_blue_nanitarium_ore"),
                block("frost_slate_blue_nanitarium_ore"),
                block("spore_slate_blue_nanitarium_ore"),
                block("tungsten_block"),
                block("raw_tungsten_block"),
                block("therium_block"),
                block("raw_therium_block"),
                block("tungsten_crucible"),
                block("tungsten_ore"),
                block("volcanic_slate_tungsten_ore"),
                block("frost_slate_tungsten_ore"),
                block("mirror_slate_veranium_ore"),
                block("alabaster_veranium_ore"),
                block("volcanic_slate_veranium_ore"),
                block("spore_slate_therium_ore"),
                block("volcanic_slate_therium_ore"),
                block("mirror_slate_therium_ore")
        );

        // Merge ALL existing mineable/shovel entries + packed_mycelial_peat + thermal_silt
        tag(BlockTags.MINEABLE_WITH_SHOVEL).add(
                block("krasyrum_sand"),
                block("thermal_silt"),
                block("mycelial_peat"),
                block("mycelial_root_soil"),
                block("crimson_forest_loam"),
                ModBuildingBlocks.PACKED_MYCELIAL_PEAT.get()
        );

        // Merge ALL existing mineable/hoe entries + steam_moss_carpet + darkwood_leaves
        tag(BlockTags.MINEABLE_WITH_HOE).add(
                block("karst_moss"),
                block("karst_moss_carpet"),
                block("steam_moss"),
                ModBuildingBlocks.STEAM_MOSS_CARPET.get(),
                block("karst_leaves"),
                block("darkwood_leaves"),
                block("red_fungal_cap"),
                block("orange_fungal_cap"),
                block("teal_fungal_cap"),
                block("luminous_gills"),
                block("luminous_spore_pod"),
                block("mycelial_curtain"),
                block("mycelial_curtain_plant"),
                block("abyssal_glow_vine"),
                block("abyssal_glow_vine_plant"),
                block("abyssal_kelp"),
                block("abyssal_kelp_plant"),
                block("bioluminescent_fan"),
                block("hollow_root_bush"),
                block("amber_sap_tendril"),
                block("amber_sap_tendril_plant"),
                block("crimson_lantern_vine"),
                block("crimson_lantern_vine_plant"),
                block("bark_shelf_fungus"),
                block("dusk_lily_pad"),
                block("ember_lily_pad"),
                block("dusk_kelp"),
                block("sunken_lantern_bulb"),
                block("dark_fungus"),
                block("dark_fungus_clump")
        );

        // Saplings
        tag(BlockTags.SAPLINGS).add(
                ModBlocks.DARKWOOD_SAPLING.get(),
                ModBlocks.KARST_SAPLING.get()
        );

        // Tool Tier Tags (merged + all cave host-stone ore variants fixed!)
        tag(BlockTags.NEEDS_STONE_TOOL).add(
                block("raw_titanium_block"),
                block("titanium_block"),
                block("ruby_block"),
                block("raw_blue_nanitarium_block"),
                block("raw_red_nanitarium_block"),
                block("raw_veranium_block"),
                block("red_nanitarium_block"),
                block("blue_nanitarium_block"),
                block("veranium_block")
        );

        tag(BlockTags.NEEDS_IRON_TOOL).add(
                block("titanium_ore"),
                block("deepslate_titanium_ore"),
                block("volcanic_slate_titanium_ore"),
                block("frost_slate_titanium_ore"),
                block("alabaster_titanium_ore"),
                block("spore_slate_titanium_ore"),
                block("ruby_ore"),
                block("deepslate_ruby_ore"),
                block("volcanic_slate_ruby_ore"),
                block("alabaster_ruby_ore"),
                block("spore_slate_ruby_ore"),
                block("geyser"),
                block("sulfur_crusted_reibedite"),
                block("fumarole")
        );

        tag(BlockTags.NEEDS_DIAMOND_TOOL).add(
                block("obsidian_block"),
                block("krasyrum_portal_frame"),
                block("tungsten_block"),
                block("raw_tungsten_block"),
                block("therium_block"),
                block("raw_therium_block"),
                block("tungsten_crucible")
        );

        tag(NEOFORGE_NEEDS_NETHERITE_TOOL).add(
                block("deepslate_blue_nanitarium_ore"),
                block("volcanic_slate_blue_nanitarium_ore"),
                block("frost_slate_blue_nanitarium_ore"),
                block("spore_slate_blue_nanitarium_ore"),
                block("red_nanitarium_ore"),
                block("volcanic_slate_red_nanitarium_ore"),
                block("frost_slate_red_nanitarium_ore"),
                block("veranium_ore"),
                block("mirror_slate_veranium_ore"),
                block("alabaster_veranium_ore"),
                block("volcanic_slate_veranium_ore"),
                block("therium_ore"),
                block("spore_slate_therium_ore"),
                block("volcanic_slate_therium_ore"),
                block("mirror_slate_therium_ore"),
                block("tungsten_ore"),
                block("volcanic_slate_tungsten_ore"),
                block("frost_slate_tungsten_ore"),
                block("kyranium_block")
        );

        // #c:ores tags (merged + tungsten/veranium/therium)
        TagKey<Block> cOres = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));
        TagKey<Block> cOresTitanium = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores/titanium"));
        TagKey<Block> cOresRuby = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores/ruby"));
        TagKey<Block> cOresRedNan = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores/red_nanitarium"));
        TagKey<Block> cOresBlueNan = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores/blue_nanitarium"));
        TagKey<Block> cOresTungsten = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores/tungsten"));
        TagKey<Block> cOresVeranium = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores/veranium"));
        TagKey<Block> cOresTherium = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores/therium"));

        tag(cOresTungsten).add(
                block("tungsten_ore"),
                block("volcanic_slate_tungsten_ore"),
                block("frost_slate_tungsten_ore")
        );
        tag(cOresVeranium).add(
                block("veranium_ore"),
                block("mirror_slate_veranium_ore"),
                block("alabaster_veranium_ore"),
                block("volcanic_slate_veranium_ore")
        );
        tag(cOresTherium).add(
                block("therium_ore"),
                block("spore_slate_therium_ore"),
                block("volcanic_slate_therium_ore"),
                block("mirror_slate_therium_ore")
        );
        tag(cOres).addTags(cOresTitanium, cOresRuby, cOresRedNan, cOresBlueNan, cOresTungsten, cOresVeranium, cOresTherium);

        // #krasyrum:thermal_ice (High-pressure Hot Ice tiers accepted by Stage 1 Thermal Shock & spikes)
        tag(THERMAL_ICE).add(
                block("thermal_ice"),
                block("packed_thermal_ice"),
                block("pressurized_thermal_ice")
        );

        // Climbable hanging glow vines
        tag(BlockTags.CLIMBABLE).add(
                ModBlocks.ABYSSAL_GLOW_VINE.get(),
                ModBlocks.ABYSSAL_GLOW_VINE_PLANT.get(),
                ModBlocks.AMBER_SAP_TENDRIL.get(),
                ModBlocks.AMBER_SAP_TENDRIL_PLANT.get()
        );

        // #krasyrum:root_blocks (Living root blocks accepting hollow_root_bush & bark_shelf_fungus)
        tag(ROOT_BLOCKS).add(
                block("darkwood_log"),
                block("darkwood_wood"),
                block("amber_sap_root")
        );

        tag(BlockTags.MINEABLE_WITH_AXE).add(
                block("amber_sap_root"),
                block("amber_polypore_cap"),
                block("amber_polypore_gills")
        );
    }
}
