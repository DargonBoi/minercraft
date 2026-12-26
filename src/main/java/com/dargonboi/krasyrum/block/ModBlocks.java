package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.fluid.ModFluids;
import com.dargonboi.krasyrum.util.block.BlockRegisters;
import com.dargonboi.krasyrum.util.item.ModCreativeTab;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.GlowLichenBlock;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.MagmaBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public class ModBlocks {

    private static final FoodProperties RED_MUSHROOM_FOOD = new FoodProperties.Builder()
            .nutrition(6)
            .saturationModifier(0.75F)
            .build();

    private static final Consumable RED_MUSHROOM_CONSUMABLE = Consumables.defaultFood()
            .consumeSeconds(1.2F)
            .build();

    public static final DeferredBlock<MycelialCurtainHeadBlock> MYCELIAL_CURTAIN = Krasyrum.BLOCKS.registerBlock(
            "mycelial_curtain",
            props -> new MycelialCurtainHeadBlock(props.mapColor(MapColor.COLOR_CYAN).instabreak().noOcclusion().noCollision().sound(SoundType.WEEPING_VINES).lightLevel(state -> 8).pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ))
    );
    public static final DeferredBlock<MycelialCurtainBodyBlock> MYCELIAL_CURTAIN_PLANT = Krasyrum.BLOCKS.registerBlock(
            "mycelial_curtain_plant",
            props -> new MycelialCurtainBodyBlock(props.mapColor(MapColor.COLOR_CYAN).instabreak().noOcclusion().noCollision().sound(SoundType.WEEPING_VINES).lightLevel(state -> 8).pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ))
    );
    public static final DeferredBlock<CrimsonLanternVineHeadBlock> CRIMSON_LANTERN_VINE = Krasyrum.BLOCKS.registerBlock(
            "crimson_lantern_vine",
            props -> new CrimsonLanternVineHeadBlock(props.mapColor(MapColor.COLOR_RED).instabreak().noOcclusion().noCollision().sound(SoundType.WEEPING_VINES).lightLevel(state -> 12).pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ))
    );
    public static final DeferredBlock<CrimsonLanternVineBodyBlock> CRIMSON_LANTERN_VINE_PLANT = Krasyrum.BLOCKS.registerBlock(
            "crimson_lantern_vine_plant",
            props -> new CrimsonLanternVineBodyBlock(props.mapColor(MapColor.COLOR_RED).instabreak().noOcclusion().noCollision().sound(SoundType.WEEPING_VINES).lightLevel(state -> 5).pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ))
    );
    public static final DeferredBlock<AbyssalGlowVineHeadBlock> ABYSSAL_GLOW_VINE = Krasyrum.BLOCKS.registerBlock(
            "abyssal_glow_vine",
            props -> new AbyssalGlowVineHeadBlock(props.mapColor(MapColor.COLOR_CYAN).instabreak().noOcclusion().noCollision().sound(SoundType.WEEPING_VINES).lightLevel(state -> 11).pushReaction(PushReaction.DESTROY))
    );
    public static final DeferredBlock<AbyssalGlowVineBodyBlock> ABYSSAL_GLOW_VINE_PLANT = Krasyrum.BLOCKS.registerBlock(
            "abyssal_glow_vine_plant",
            props -> new AbyssalGlowVineBodyBlock(props.mapColor(MapColor.COLOR_CYAN).instabreak().noOcclusion().noCollision().sound(SoundType.WEEPING_VINES).lightLevel(state -> 6).pushReaction(PushReaction.DESTROY))
    );
    public static final DeferredBlock<AbyssalKelpBlock> ABYSSAL_KELP = Krasyrum.BLOCKS.registerBlock(
            "abyssal_kelp",
            props -> new AbyssalKelpBlock(props.mapColor(MapColor.COLOR_CYAN).instabreak().randomTicks().noOcclusion().noCollision().sound(SoundType.WET_GRASS).lightLevel(state -> 10).pushReaction(PushReaction.DESTROY))
    );
    public static final DeferredBlock<AbyssalKelpPlantBlock> ABYSSAL_KELP_PLANT = Krasyrum.BLOCKS.registerBlock(
            "abyssal_kelp_plant",
            props -> new AbyssalKelpPlantBlock(props.mapColor(MapColor.COLOR_CYAN).instabreak().noOcclusion().noCollision().sound(SoundType.WET_GRASS).lightLevel(state -> 7).pushReaction(PushReaction.DESTROY))
    );
    public static final DeferredBlock<AmberSapTendrilHeadBlock> AMBER_SAP_TENDRIL = Krasyrum.BLOCKS.registerBlock(
            "amber_sap_tendril",
            props -> new AmberSapTendrilHeadBlock(props.mapColor(MapColor.COLOR_ORANGE).instabreak().noOcclusion().noCollision().sound(SoundType.WEEPING_VINES).lightLevel(state -> 10).pushReaction(PushReaction.DESTROY))
    );
    public static final DeferredBlock<AmberSapTendrilBodyBlock> AMBER_SAP_TENDRIL_PLANT = Krasyrum.BLOCKS.registerBlock(
            "amber_sap_tendril_plant",
            props -> new AmberSapTendrilBodyBlock(props.mapColor(MapColor.COLOR_BROWN).instabreak().noOcclusion().noCollision().sound(SoundType.WEEPING_VINES).lightLevel(state -> 4).pushReaction(PushReaction.DESTROY))
    );
    public static final DeferredBlock<DuskLilyPadBlock> DUSK_LILY_PAD = Krasyrum.BLOCKS.registerBlock(
            "dusk_lily_pad",
            props -> new DuskLilyPadBlock(props.mapColor(MapColor.COLOR_BROWN).instabreak().sound(SoundType.LILY_PAD).noOcclusion().pushReaction(PushReaction.DESTROY))
    );
    public static final DeferredBlock<EmberLilyPadBlock> EMBER_LILY_PAD = Krasyrum.BLOCKS.registerBlock(
            "ember_lily_pad",
            props -> new EmberLilyPadBlock(props.mapColor(MapColor.COLOR_ORANGE).instabreak().sound(SoundType.LILY_PAD).noOcclusion().lightLevel(state -> 7).pushReaction(PushReaction.DESTROY))
    );

    public static final DeferredBlock<LiquidBlock> BOILING_WATER_BLOCK = Krasyrum.BLOCKS.registerBlock("boiling_water_block",
            props -> new LiquidBlock(ModFluids.SOURCE_BOILING_WATER.get(), props),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.WATER));

    public static final DeferredBlock<LiquidBlock> SULFURIC_ACID_BLOCK = Krasyrum.BLOCKS.registerBlock("sulfuric_acid_block",
            props -> new LiquidBlock(ModFluids.SOURCE_SULFURIC_ACID.get(), props),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).lightLevel(state -> 3));

    public static final DeferredBlock<KrasyrumMushroomBlock> RED_KRASYRUM_MUSHROOM =
            registerMushroom("red_krasyrum_mushroom", MapColor.COLOR_RED, true);

    public static final DeferredBlock<KrasyrumMushroomClumpBlock> RED_KRASYRUM_MUSHROOM_CLUMP =
            registerMushroomClump("red_krasyrum_mushroom_clump", RED_KRASYRUM_MUSHROOM, MapColor.COLOR_RED, true);

    public static final DeferredBlock<KrasyrumMushroomBlock> ORANGE_KRASYRUM_MUSHROOM =
            registerMushroom("orange_krasyrum_mushroom", MapColor.COLOR_ORANGE, false);

    public static final DeferredBlock<KrasyrumMushroomClumpBlock> ORANGE_KRASYRUM_MUSHROOM_CLUMP =
            registerMushroomClump("orange_krasyrum_mushroom_clump", ORANGE_KRASYRUM_MUSHROOM, MapColor.COLOR_ORANGE, false);

    private static final TreeGrower DARKWOOD_GROWER = new TreeGrower(
            "krasyrum:darkwood",
            java.util.Optional.empty(),
            java.util.Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, Identifier.fromNamespaceAndPath(Krasyrum.MODID, "darkwood_tree"))),
            java.util.Optional.empty()
    );

    private static final TreeGrower KARST_GROWER = new TreeGrower(
            "krasyrum:karst",
            java.util.Optional.empty(),
            java.util.Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, Identifier.fromNamespaceAndPath(Krasyrum.MODID, "karst_oasis_tree"))),
            java.util.Optional.empty()
    );

    public static DeferredBlock<SaplingBlock> DARKWOOD_SAPLING;
    public static DeferredBlock<SaplingBlock> KARST_SAPLING;
    public static DeferredBlock<TungstenCrucibleBlock> TUNGSTEN_CRUCIBLE;
    public static DeferredBlock<Block> KRASYRUM_PORTAL_FRAME;
    public static DeferredBlock<KrasyrumPortalBlock> KRASYRUM_PORTAL;

    private static DeferredBlock<KrasyrumMushroomBlock> registerMushroom(String name, MapColor color, boolean edible) {
        DeferredBlock<KrasyrumMushroomBlock> block = Krasyrum.BLOCKS.registerBlock(name,
                props -> new KrasyrumMushroomBlock(props.mapColor(color).strength(0.3F).sound(SoundType.FUNGUS).noOcclusion()));
        registerMushroomItem(name, block, edible);
        return block;
    }

    private static DeferredBlock<KrasyrumMushroomClumpBlock> registerMushroomClump(
            String name, DeferredBlock<KrasyrumMushroomBlock> singleBlock, MapColor color, boolean edible
    ) {
        DeferredBlock<KrasyrumMushroomClumpBlock> block = Krasyrum.BLOCKS.registerBlock(name,
                props -> new KrasyrumMushroomClumpBlock(props.mapColor(color).strength(0.45F).sound(SoundType.FUNGUS).noOcclusion(), singleBlock));
        registerMushroomItem(name, block, edible);
        return block;
    }

    private static void registerMushroomItem(String name, DeferredBlock<? extends Block> block, boolean edible) {
        Krasyrum.BLOCKMAP.put(name, block);

        DeferredItem<BlockItem> item = Krasyrum.ITEMS.registerItem(name, props -> {
            Item.Properties itemProps = props.useBlockDescriptionPrefix();
            if (edible) {
                itemProps = itemProps.food(RED_MUSHROOM_FOOD, RED_MUSHROOM_CONSUMABLE);
            }
            return new BlockItem(block.get(), itemProps);
        });
        if (edible) {
            ModCreativeTab.FOOD_TAB_ITEMS.add(item);
        }
    }

    public static void register() {
        BlockRegisters.registerBlock("krasyrum_stone", props -> new Block(props.mapColor(MapColor.COLOR_GRAY).strength(20f, 1200f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("krasyrum_cobblestone", props -> new Block(props.mapColor(MapColor.COLOR_GRAY).strength(20f, 1200f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("weathered_ashstone", props -> new Block(props.mapColor(MapColor.TERRACOTTA_GRAY).strength(14f, 1000f).sound(SoundType.TUFF).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("volcanic_slate", props -> new Block(props.mapColor(MapColor.COLOR_BLUE).strength(22f, 1200f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("krasyrum_magma", props -> new MagmaBlock(props.mapColor(MapColor.COLOR_GRAY).strength(20f, 1200f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops().lightLevel(state -> 5)));
        BlockRegisters.registerBlock("overgrown_krasyrum_stone", props -> new Block(props.mapColor(MapColor.COLOR_GRAY).strength(20f, 1200f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("withered_overgrown_reibedite", props -> new Block(props.mapColor(MapColor.COLOR_BROWN).strength(20f, 1200f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));

        BlockRegisters.registerBlock("krasyrum_sand", props -> new ColoredFallingBlock(new ColorRGBA(0x6C6A64), props.mapColor(MapColor.COLOR_GRAY).strength(0.7f).sound(SoundType.SAND)));
        BlockRegisters.registerBlock("thermal_silt", props -> new Block(props.mapColor(MapColor.COLOR_BLUE).strength(1.2f, 4.0f).sound(SoundType.MUD).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("marble", props -> new Block(props.mapColor(MapColor.QUARTZ).strength(3.0f, 8.0f).sound(SoundType.CALCITE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("obsidian_block", props -> new Block(props.mapColor(MapColor.COLOR_BLACK).strength(25f, 1200f).sound(SoundType.STONE).requiresCorrectToolForDrops()));

        // Geothermal palette & interactive vents
        BlockRegisters.registerBlock("travertine", props -> new Block(props.mapColor(MapColor.SAND).strength(2.5f, 6.0f).sound(SoundType.CALCITE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("acid_sinter", props -> new Block(props.mapColor(MapColor.COLOR_YELLOW).strength(2.2f, 5.5f).sound(SoundType.CALCITE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("sulfur_crusted_reibedite", props -> new Block(props.mapColor(MapColor.COLOR_YELLOW).strength(16f, 1200f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("ochre_microbial_crust", props -> new Block(props.mapColor(MapColor.TERRACOTTA_YELLOW).strength(2.0f, 5.0f).sound(SoundType.CALCITE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("rust_microbial_crust", props -> new Block(props.mapColor(MapColor.TERRACOTTA_ORANGE).strength(2.0f, 5.0f).sound(SoundType.CALCITE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("fumarole", props -> new FumaroleBlock(props.mapColor(MapColor.COLOR_GRAY).strength(10f, 800f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops().lightLevel(state -> 2)));
        BlockRegisters.registerBlock("geyser", props -> new GeyserBlock(props.mapColor(MapColor.COLOR_GRAY).strength(8.0f, 600f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops().lightLevel(state -> state.getValue(GeyserBlock.ERUPTING) ? 8 : 2)));
        BlockRegisters.registerBlock("hydrothermal_vent", props -> new HydrothermalVentBlock(props.mapColor(MapColor.COLOR_GRAY).strength(10f, 800f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> 4)));

        // Geothermal flora & calcified wood
        BlockRegisters.registerBlock("calcified_log", props -> new StrippablePillarBlock(props.mapColor(MapColor.QUARTZ).strength(2.5f, 4.0f).sound(SoundType.WOOD).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("steam_moss", props -> new SteamMossBlock(props.mapColor(MapColor.COLOR_LIGHT_GREEN).strength(0.2f).sound(SoundType.MOSS_CARPET).noOcclusion().noCollision().pushReaction(PushReaction.DESTROY)));
        BlockRegisters.registerBlock("cinder_reeds", props -> new CinderReedsBlock(props.mapColor(MapColor.TERRACOTTA_RED).instabreak().randomTicks().sound(SoundType.GRASS).noOcclusion().noCollision().pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));
        BlockRegisters.registerBlock("vent_tube_worms", props -> new VentTubeWormsBlock(props.mapColor(MapColor.TERRACOTTA_RED).strength(0.3f).sound(SoundType.CORAL_BLOCK).noOcclusion().noCollision().pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));
        BlockRegisters.registerBlock("thermal_seagrass", props -> new ThermalSeagrassBlock(props.mapColor(MapColor.COLOR_CYAN).instabreak().sound(SoundType.WET_GRASS).noOcclusion().noCollision().pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));
        BlockRegisters.registerBlock("ash_kelp", props -> new AshKelpBlock(props.mapColor(MapColor.COLOR_GRAY).instabreak().sound(SoundType.WET_GRASS).noOcclusion().noCollision().pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));

        BlockRegisters.registerBlock("dark_fungus", props -> new FungusBlock(props.mapColor(MapColor.COLOR_BLACK).strength(1, 5).sound(SoundType.FUNGUS).requiresCorrectToolForDrops().noOcclusion()));
        BlockRegisters.registerBlock("dark_fungus_clump", props -> new FungusGroupBlock(props.mapColor(MapColor.COLOR_BLACK).strength(1, 5).sound(SoundType.FUNGUS).requiresCorrectToolForDrops().noOcclusion()));

        // Alabaster Karst stones, crystals & cavern flora
        BlockRegisters.registerBlock("weathered_alabaster", props -> new Block(props.mapColor(MapColor.QUARTZ).strength(2.5f, 6.0f).sound(SoundType.CALCITE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("karst_slate", props -> new Block(props.mapColor(MapColor.COLOR_BLUE).strength(20f, 1200f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("selenite_block", props -> new Block(props.mapColor(MapColor.ICE).strength(2.0f, 5.0f).sound(SoundType.AMETHYST).requiresCorrectToolForDrops().lightLevel(state -> 11)));
        BlockRegisters.registerBlock("selenite_cluster", props -> new AmethystClusterBlock(7.0F, 3.0F, props.mapColor(MapColor.ICE).forceSolidOn().noOcclusion().sound(SoundType.AMETHYST_CLUSTER).strength(1.5F).lightLevel(state -> 10).pushReaction(PushReaction.DESTROY)));
        BlockRegisters.registerBlock("waterfall_mist_travertine", props -> new WaterfallMistBlock(props.mapColor(MapColor.SAND).strength(2.5f, 6.0f).sound(SoundType.CALCITE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("pale_cavern_lichen", props -> new GlowLichenBlock(props.mapColor(MapColor.COLOR_LIGHT_GRAY).replaceable().noCollision().strength(0.2F).sound(SoundType.GLOW_LICHEN).lightLevel(GlowLichenBlock.emission(3)).ignitedByLava().pushReaction(PushReaction.DESTROY)));
        BlockRegisters.registerBlock("karst_fern", props -> new KarstFernBlock(props.mapColor(MapColor.COLOR_CYAN).instabreak().noOcclusion().noCollision().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));
        BlockRegisters.registerBlock("karst_moss", props -> new Block(props.mapColor(MapColor.COLOR_GREEN).strength(0.35f, 1.0f).sound(SoundType.MOSS)));
        BlockRegisters.registerBlock("karst_moss_carpet", props -> new CarpetBlock(props.mapColor(MapColor.COLOR_GREEN).strength(0.15f).sound(SoundType.MOSS_CARPET).noOcclusion().pushReaction(PushReaction.DESTROY)));
        BlockRegisters.registerBlock("karst_leaves", props -> new UntintedParticleLeavesBlock(0.015f, ParticleTypes.SPORE_BLOSSOM_AIR, props.mapColor(MapColor.COLOR_GREEN).strength(0.2f).sound(SoundType.GRASS).noOcclusion().ignitedByLava().pushReaction(PushReaction.DESTROY)));
        BlockRegisters.registerBlock("karst_blossom", props -> new KarstFernBlock(props.mapColor(MapColor.COLOR_YELLOW).instabreak().noOcclusion().noCollision().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));
        BlockRegisters.registerBlock("drip_root_vine", props -> new DripRootVineBlock(props.mapColor(MapColor.QUARTZ).instabreak().noOcclusion().noCollision().sound(SoundType.HANGING_ROOTS).pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));

        // Sunken Sporefen wetland ground, fungal caps/stems & glowing flora
        BlockRegisters.registerBlock("mycelial_peat", props -> new Block(props.mapColor(MapColor.COLOR_BROWN).strength(0.6f, 0.8f).sound(SoundType.MUD)));
        BlockRegisters.registerBlock("spore_crusted_slate", props -> new Block(props.mapColor(MapColor.COLOR_PURPLE).strength(3.5f, 6.0f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("fungal_stem", props -> new StrippablePillarBlock(props.mapColor(MapColor.SAND).strength(1.5f, 2.0f).sound(SoundType.STEM)));
        BlockRegisters.registerBlock("red_fungal_cap", props -> new Block(props.mapColor(MapColor.COLOR_RED).strength(0.35f).sound(SoundType.WART_BLOCK).ignitedByLava()));
        BlockRegisters.registerBlock("orange_fungal_cap", props -> new Block(props.mapColor(MapColor.COLOR_ORANGE).strength(0.35f).sound(SoundType.WART_BLOCK).ignitedByLava()));
        BlockRegisters.registerBlock("teal_fungal_cap", props -> new Block(props.mapColor(MapColor.COLOR_CYAN).strength(0.35f).sound(SoundType.WART_BLOCK).lightLevel(state -> 7).ignitedByLava()));
        BlockRegisters.registerBlock("luminous_gills", props -> new Block(props.mapColor(MapColor.GLOW_LICHEN).strength(0.4f).sound(SoundType.SHROOMLIGHT).lightLevel(state -> 9)));
        BlockRegisters.registerBlock("luminous_spore_pod", props -> new LuminousSporePodBlock(props.mapColor(MapColor.GOLD).strength(0.3f).noOcclusion().sound(SoundType.SHROOMLIGHT).lightLevel(state -> 13).pushReaction(PushReaction.DESTROY)));
        Krasyrum.BLOCKMAP.put("mycelial_curtain", MYCELIAL_CURTAIN);
        Krasyrum.BLOCKMAP.put("mycelial_curtain_plant", MYCELIAL_CURTAIN_PLANT);
        BlockRegisters.registerBlockItem("mycelial_curtain", MYCELIAL_CURTAIN);
        BlockRegisters.registerBlock("teal_mushroom", props -> new KrasyrumMushroomBlock(props.mapColor(MapColor.COLOR_CYAN).instabreak().noOcclusion().noCollision().sound(SoundType.FUNGUS).lightLevel(state -> 6).pushReaction(PushReaction.DESTROY)));
        BlockRegisters.registerBlock("fen_fern", props -> new KarstFernBlock(props.mapColor(MapColor.COLOR_CYAN).instabreak().noOcclusion().noCollision().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));
        BlockRegisters.registerBlock("submerged_spore_bulb", props -> new SubmergedSporeBulbBlock(props.mapColor(MapColor.COLOR_CYAN).instabreak().noOcclusion().noCollision().sound(SoundType.WET_GRASS).lightLevel(state -> 8).pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));

        // Dark Forest loam, hanging lantern vines & undergrowth flora
        BlockRegisters.registerBlock("crimson_forest_loam", props -> new Block(props.mapColor(MapColor.COLOR_BROWN).strength(0.65f, 1.0f).sound(SoundType.MOSS)));
        Krasyrum.BLOCKMAP.put("crimson_lantern_vine", CRIMSON_LANTERN_VINE);
        Krasyrum.BLOCKMAP.put("crimson_lantern_vine_plant", CRIMSON_LANTERN_VINE_PLANT);
        BlockRegisters.registerBlockItem("crimson_lantern_vine", CRIMSON_LANTERN_VINE);
        BlockRegisters.registerBlock("crimson_bracken", props -> new KarstFernBlock(props.mapColor(MapColor.COLOR_RED).instabreak().noOcclusion().noCollision().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));
        BlockRegisters.registerBlock("dusk_cap", props -> new KrasyrumMushroomBlock(props.mapColor(MapColor.COLOR_ORANGE).instabreak().noOcclusion().noCollision().sound(SoundType.FUNGUS).lightLevel(state -> 5).pushReaction(PushReaction.DESTROY)));
        BlockRegisters.registerBlock("bark_shelf_fungus", props -> new BarkShelfFungusBlock(props.mapColor(MapColor.SAND).strength(0.35f).noOcclusion().sound(SoundType.FUNGUS).lightLevel(state -> 7).pushReaction(PushReaction.DESTROY)));
        BlockRegisters.registerBlock("dusk_kelp", props -> new AshKelpBlock(props.mapColor(MapColor.COLOR_BROWN).instabreak().sound(SoundType.WET_GRASS).noOcclusion().noCollision().pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));
        BlockRegisters.registerBlock("sunken_lantern_bulb", props -> new SubmergedSporeBulbBlock(props.mapColor(MapColor.GOLD).instabreak().sound(SoundType.WET_GRASS).noOcclusion().noCollision().lightLevel(state -> 8).pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));
        Krasyrum.BLOCKMAP.put("dusk_lily_pad", DUSK_LILY_PAD);
        Krasyrum.ITEMS.registerItem("dusk_lily_pad", props -> new PlaceOnWaterBlockItem(DUSK_LILY_PAD.get(), props.useBlockDescriptionPrefix()));
        Krasyrum.BLOCKMAP.put("ember_lily_pad", EMBER_LILY_PAD);
        Krasyrum.ITEMS.registerItem("ember_lily_pad", props -> new PlaceOnWaterBlockItem(EMBER_LILY_PAD.get(), props.useBlockDescriptionPrefix()));

        // Cathedral underground exotic blocks
        BlockRegisters.registerBlock("frost_crusted_slate", props -> new Block(props.mapColor(MapColor.COLOR_BLUE).strength(20f, 1200f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("thermal_ice", props -> new TranslucentThermalIceBlock(props.mapColor(MapColor.ICE).strength(1.2f, 2.0f).friction(0.98f).sound(SoundType.GLASS).noOcclusion().lightLevel(state -> 2).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("packed_thermal_ice", props -> new ThermalIceBlock(props.mapColor(MapColor.ICE).strength(1.6f, 2.5f).friction(0.98f).sound(SoundType.GLASS).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("pressurized_thermal_ice", props -> new ThermalIceBlock(props.mapColor(MapColor.ICE).strength(2.4f, 4.0f).friction(0.989f).sound(SoundType.GLASS).lightLevel(state -> 4).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("thermal_ice_crystal", props -> new ThermalIceCrystalBlock(7.0F, 3.0F, props.mapColor(MapColor.ICE).forceSolidOn().noOcclusion().sound(SoundType.AMETHYST_CLUSTER).strength(1.5F).lightLevel(state -> 6).requiresCorrectToolForDrops().pushReaction(PushReaction.DESTROY)));
        BlockRegisters.registerBlock("small_thermal_ice_crystal", props -> new ThermalIceCrystalBlock(4.0F, 3.0F, props.mapColor(MapColor.ICE).forceSolidOn().noOcclusion().sound(SoundType.AMETHYST_CLUSTER).strength(1.0F).lightLevel(state -> 3).requiresCorrectToolForDrops().pushReaction(PushReaction.DESTROY)));
        BlockRegisters.registerBlock("mineral_tufa", props -> new Block(props.mapColor(MapColor.COLOR_LIGHT_GRAY).strength(2.0f, 5.0f).sound(SoundType.CALCITE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("bioluminescent_fan", props -> new BioluminescentFanBlock(6.0F, 3.0F, props.mapColor(MapColor.COLOR_CYAN).forceSolidOn().noOcclusion().noCollision().sound(SoundType.CORAL_BLOCK).strength(0.3F).lightLevel(state -> 9).pushReaction(PushReaction.DESTROY)));
        Krasyrum.BLOCKMAP.put("abyssal_glow_vine", ABYSSAL_GLOW_VINE);
        Krasyrum.BLOCKMAP.put("abyssal_glow_vine_plant", ABYSSAL_GLOW_VINE_PLANT);
        BlockRegisters.registerBlockItem("abyssal_glow_vine", ABYSSAL_GLOW_VINE);
        Krasyrum.BLOCKMAP.put("abyssal_kelp", ABYSSAL_KELP);
        Krasyrum.BLOCKMAP.put("abyssal_kelp_plant", ABYSSAL_KELP_PLANT);
        BlockRegisters.registerBlockItem("abyssal_kelp", ABYSSAL_KELP);
        BlockRegisters.registerBlock("amber_sap_root", props -> new Block(props.mapColor(MapColor.TERRACOTTA_BROWN).strength(2.2f, 3.0f).sound(SoundType.WOOD).lightLevel(state -> 8)));
        BlockRegisters.registerBlock("mycelial_root_soil", props -> new MycelialRootSoilBlock(props.mapColor(MapColor.COLOR_BROWN).strength(0.75f, 1.0f).sound(SoundType.ROOTED_DIRT).lightLevel(state -> 2)));
        BlockRegisters.registerBlock("hollow_root_bush", props -> new HollowRootBushBlock(props.mapColor(MapColor.COLOR_GREEN).instabreak().noOcclusion().noCollision().sound(SoundType.GRASS).lightLevel(state -> 4).pushReaction(PushReaction.DESTROY)));
        BlockRegisters.registerBlock("amber_polypore_cap", props -> new Block(props.mapColor(MapColor.COLOR_ORANGE).strength(1.0f, 1.5f).sound(SoundType.FUNGUS).lightLevel(state -> 3)));
        BlockRegisters.registerBlock("amber_polypore_gills", props -> new Block(props.mapColor(MapColor.GOLD).strength(0.7f, 1.0f).sound(SoundType.SHROOMLIGHT).lightLevel(state -> 10)));
        Krasyrum.BLOCKMAP.put("amber_sap_tendril", AMBER_SAP_TENDRIL);
        Krasyrum.BLOCKMAP.put("amber_sap_tendril_plant", AMBER_SAP_TENDRIL_PLANT);
        BlockRegisters.registerBlockItem("amber_sap_tendril", AMBER_SAP_TENDRIL);
        BlockRegisters.registerBlock("amber_veined_slate", props -> new Block(props.mapColor(MapColor.TERRACOTTA_ORANGE).strength(22f, 1200f).sound(SoundType.BASALT).lightLevel(state -> 4).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("mirror_slate", props -> new Block(props.mapColor(MapColor.COLOR_BLUE).strength(24f, 1200f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("prismatic_crystal_block", props -> new Block(props.mapColor(MapColor.COLOR_PURPLE).strength(2.2f, 6.0f).sound(SoundType.AMETHYST).lightLevel(state -> 10).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("prismatic_crystal_cluster", props -> new AmethystClusterBlock(7.0F, 3.0F, props.mapColor(MapColor.COLOR_PURPLE).forceSolidOn().noOcclusion().sound(SoundType.AMETHYST_CLUSTER).strength(1.5F).lightLevel(state -> 11).pushReaction(PushReaction.DESTROY)));

        // Pointed cave spikes (fluid-logged capable)
        BlockRegisters.registerBlock("thermal_ice_spike", props -> new ThermalIceSpikeBlock(props.mapColor(MapColor.ICE).strength(0.8f, 1.5f).sound(SoundType.GLASS).noOcclusion().lightLevel(state -> 2).pushReaction(PushReaction.DESTROY)));
        BlockRegisters.registerBlock("alabaster_spike", props -> new CaveSpikeBlock(props.mapColor(MapColor.QUARTZ).strength(1.5f, 3.0f).sound(SoundType.CALCITE).noOcclusion().requiresCorrectToolForDrops().pushReaction(PushReaction.DESTROY)));
        BlockRegisters.registerBlock("slate_spike", props -> new CaveSpikeBlock(props.mapColor(MapColor.COLOR_BLUE).strength(2.0f, 4.0f).sound(SoundType.BASALT).noOcclusion().requiresCorrectToolForDrops().pushReaction(PushReaction.DESTROY)));

        // Cave host-stone ore variants (read-only extracted veins)
        BlockRegisters.registerBlock("volcanic_slate_titanium_ore", props -> new Block(props.mapColor(MapColor.COLOR_BLUE).strength(20f, 1200f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("frost_slate_titanium_ore", props -> new Block(props.mapColor(MapColor.COLOR_BLUE).strength(20f, 1200f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("alabaster_titanium_ore", props -> new Block(props.mapColor(MapColor.QUARTZ).strength(3.5f, 8.0f).sound(SoundType.CALCITE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("spore_slate_titanium_ore", props -> new Block(props.mapColor(MapColor.COLOR_PURPLE).strength(4.0f, 8.0f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));

        BlockRegisters.registerBlock("volcanic_slate_ruby_ore", props -> new Block(props.mapColor(MapColor.COLOR_BLUE).strength(22f, 1200f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("alabaster_ruby_ore", props -> new Block(props.mapColor(MapColor.QUARTZ).strength(3.5f, 8.0f).sound(SoundType.CALCITE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("spore_slate_ruby_ore", props -> new Block(props.mapColor(MapColor.COLOR_PURPLE).strength(4.0f, 8.0f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));

        BlockRegisters.registerBlock("volcanic_slate_red_nanitarium_ore", props -> new Block(props.mapColor(MapColor.COLOR_RED).strength(22f, 1200f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("frost_slate_red_nanitarium_ore", props -> new Block(props.mapColor(MapColor.COLOR_RED).strength(22f, 1200f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));

        BlockRegisters.registerBlock("volcanic_slate_blue_nanitarium_ore", props -> new Block(props.mapColor(MapColor.COLOR_BLUE).strength(22f, 1200f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("frost_slate_blue_nanitarium_ore", props -> new Block(props.mapColor(MapColor.COLOR_BLUE).strength(22f, 1200f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("spore_slate_blue_nanitarium_ore", props -> new Block(props.mapColor(MapColor.COLOR_PURPLE).strength(4.5f, 8.0f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));

        BlockRegisters.registerBlock("volcanic_slate_tungsten_ore", props -> new Block(props.mapColor(MapColor.COLOR_GRAY).strength(24f, 1200f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("frost_slate_tungsten_ore", props -> new Block(props.mapColor(MapColor.COLOR_GRAY).strength(24f, 1200f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));

        BlockRegisters.registerBlock("mirror_slate_veranium_ore", props -> new Block(props.mapColor(MapColor.COLOR_CYAN).strength(24f, 1200f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("alabaster_veranium_ore", props -> new Block(props.mapColor(MapColor.QUARTZ).strength(5.0f, 10.0f).sound(SoundType.CALCITE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("volcanic_slate_veranium_ore", props -> new Block(props.mapColor(MapColor.COLOR_CYAN).strength(22f, 1200f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));

        BlockRegisters.registerBlock("spore_slate_therium_ore", props -> new Block(props.mapColor(MapColor.COLOR_PURPLE).strength(5.0f, 10.0f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("volcanic_slate_therium_ore", props -> new Block(props.mapColor(MapColor.COLOR_CYAN).strength(22f, 1200f).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("mirror_slate_therium_ore", props -> new Block(props.mapColor(MapColor.COLOR_CYAN).strength(24f, 1200f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));

        DARKWOOD_SAPLING = BlockRegisters.registerBlock("darkwood_sapling",
                props -> new SaplingBlock(DARKWOOD_GROWER, props.mapColor(MapColor.COLOR_BLUE).noCollision().randomTicks().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)));
        KARST_SAPLING = BlockRegisters.registerBlock("karst_sapling",
                props -> new SaplingBlock(KARST_GROWER, props.mapColor(MapColor.COLOR_GREEN).noCollision().randomTicks().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)));

        TUNGSTEN_CRUCIBLE = BlockRegisters.registerBlock("tungsten_crucible",
                props -> new TungstenCrucibleBlock(props.mapColor(MapColor.COLOR_GRAY).strength(10f, 800f).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> state.getValue(TungstenCrucibleBlock.LIT) ? 12 : 0)));

        KRASYRUM_PORTAL_FRAME = BlockRegisters.registerBlock("krasyrum_portal_frame",
                props -> new Block(props.mapColor(MapColor.COLOR_PURPLE).strength(45f, 1200f).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()));
        KRASYRUM_PORTAL = Krasyrum.BLOCKS.registerBlock("krasyrum_portal",
                props -> new KrasyrumPortalBlock(props.mapColor(MapColor.COLOR_ORANGE).noCollision().noOcclusion().strength(-1.0F).sound(SoundType.GLASS).lightLevel(state -> 11).pushReaction(PushReaction.BLOCK).noLootTable()));
        Krasyrum.BLOCKMAP.put("krasyrum_portal", KRASYRUM_PORTAL);

        ModBuildingBlocks.register();
        ModBuildingBlocks.BUILDING_TAB_BLOCKS.add(KRASYRUM_PORTAL_FRAME);
    }
}
