package com.dargonboi.krasyrum;

import com.dargonboi.krasyrum.block.ModBlockEntities;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.block.ModBuildingBlocks;
import com.dargonboi.krasyrum.datagen.ModTrimDataProvider;
import com.dargonboi.krasyrum.fluid.ModFluidTypes;
import com.dargonboi.krasyrum.fluid.ModFluids;
import com.dargonboi.krasyrum.item.ModEffects;
import com.dargonboi.krasyrum.item.ModFoods;
import com.dargonboi.krasyrum.item.ModIngots;
import com.dargonboi.krasyrum.item.ModPotions;
import com.dargonboi.krasyrum.util.Material;
import com.dargonboi.krasyrum.util.ModAttachments;
import com.dargonboi.krasyrum.util.ModParticles;
import com.dargonboi.krasyrum.util.item.ModCreativeTab;
import com.dargonboi.krasyrum.util.item.ModRarities;
import com.dargonboi.krasyrum.util.world.feature.Tree;
import com.dargonboi.krasyrum.world.dimension.ModDimensions;
import com.dargonboi.krasyrum.world.portal.ModPoiTypes;
import com.dargonboi.krasyrum.world.feature.darkforest.AncientDarkForestTreeFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.BarkShelfFungusFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.CalcifiedDarkTreeFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.DarkForestBoulderFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.DarkForestCeilingRootFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.DarkForestFloorPatchFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.DarkForestLakeDecoratorFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.DarkForestLakeIsletFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.DarkForestUndergrowthFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.DrownedLanternTreeFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.FallenMushroomLogFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.WeepingLanternGladeFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.WeepingLanternGladeTests;
import com.dargonboi.krasyrum.world.feature.darkforest.DarkFungusFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.DarkwoodBushFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.DarkwoodTreeFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.FallenDarkwoodTree;
import com.dargonboi.krasyrum.world.feature.darkforest.SporewoodThicketCanopyFeature;
import com.dargonboi.krasyrum.world.feature.caves.CaveBasaltToothFeature;
import com.dargonboi.krasyrum.world.feature.caves.CaveCrystalSpeleothemFeature;
import com.dargonboi.krasyrum.world.feature.caves.CaveGiantRootFeature;
import com.dargonboi.krasyrum.world.feature.caves.CaveMyceliumGrottoFeature;
import com.dargonboi.krasyrum.world.feature.caves.CryoThermalCavernFeature;
import com.dargonboi.krasyrum.world.feature.caves.DrownedAbyssalAquiferFeature;
import com.dargonboi.krasyrum.world.feature.caves.PetrifiedRibVaultFeature;
import com.dargonboi.krasyrum.world.feature.caves.PrismaticGeodeRiftFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.SporewoodUnderwaterFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.AcidBasinFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.CalcifiedTreeFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.CoastalSeaStackFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.CoastalShorelineFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.FumaroleFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.HotspotMossPatchFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.HydrothermalVentFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.SubmergedMagmaFissureFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.UnderwaterFloraFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.WitheredOvergrownPatchFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.MineralRibFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.RockOutcropFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.StratifiedCragFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.VolcanicDikeFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.GeyserVentFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.HotSpringFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.KrasyrumMushroomFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.LavaPoolFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.MagmaFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.MiniVolcanoFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.TravertineTerraceFeature;
import com.dargonboi.krasyrum.world.feature.sporefen.GiantSporefenMushroomFeature;
import com.dargonboi.krasyrum.world.feature.sporefen.SporefenBogFloraFeature;
import com.dargonboi.krasyrum.world.feature.sporefen.SporefenBogPoolFeature;
import com.dargonboi.krasyrum.world.feature.sporefen.SporefenCeilingCurtainFeature;
import com.dargonboi.krasyrum.world.feature.sporefen.SporefenDriftwoodFeature;
import com.dargonboi.krasyrum.world.feature.sporefen.SporefenMossPatchFeature;
import com.dargonboi.krasyrum.world.feature.sporefen.SporefenShelfFungiFeature;
import com.dargonboi.krasyrum.world.feature.sporefen.SporefenUnderwaterFloraFeature;
import com.dargonboi.krasyrum.world.feature.karst.CavernLichenFeature;
import com.dargonboi.krasyrum.world.feature.karst.CavernWaterfallFeature;
import com.dargonboi.krasyrum.world.feature.karst.CeilingChandelierFeature;
import com.dargonboi.krasyrum.world.feature.karst.CenoteSinkholeFeature;
import com.dargonboi.krasyrum.world.feature.karst.DripRootVineFeature;
import com.dargonboi.krasyrum.world.feature.karst.FlowstoneCurtainFeature;
import com.dargonboi.krasyrum.world.feature.karst.KarstClutterFeature;
import com.dargonboi.krasyrum.world.feature.karst.KarstColumnFeature;
import com.dargonboi.krasyrum.world.feature.karst.KarstOasisTreeFeature;
import com.dargonboi.krasyrum.world.feature.karst.SeleniteGeodeFeature;
import com.dargonboi.krasyrum.world.feature.karst.SinterAmphitheaterFeature;
import com.dargonboi.krasyrum.world.feature.karst.VerdantPinnacleFeature;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

@Mod(Krasyrum.MODID)
public class Krasyrum {
    public static final String MODID = "krasyrum";

    // Maps for dynamic material lookups
    public static final Map<String, DeferredItem<Item>> ITEMMAP = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<Item>> ARMORMAP = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<Item>> TOOLMAP = new LinkedHashMap<>();
    public static final Map<String, ToolMaterial> TIERMAP = new HashMap<>();
    public static final Map<String, ArmorMaterial> ARMORMATERIALMAP = new HashMap<>();
    public static final Map<String, DeferredItem<? extends Item>> OREITEMMAP = new LinkedHashMap<>();
    public static final Map<String, DeferredBlock<Block>> OREBLOCKMAP = new LinkedHashMap<>();
    public static final Map<String, DeferredBlock<? extends Block>> BLOCKMAP = new LinkedHashMap<>();

    // Block Tags
    public static final TagKey<Block> DARKWOOD_LOGS = BlockTags.create(Identifier.fromNamespaceAndPath(MODID, "darkwood_logs"));

    // Deferred Registers
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MODID);
    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, MODID);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> WEEPING_LANTERN_GLADE_TEST =
            TEST_FUNCTIONS.register("weeping_lantern_glade_suite", () -> WeepingLanternGladeTests::runAll);

    // Features
    private static final DeferredHolder<Feature<?>, LavaPoolFeature> LAVA_POOL = FEATURES.register("lava_pool",
            () -> new LavaPoolFeature(NoneFeatureConfiguration.CODEC, 5));

    private static final DeferredHolder<Feature<?>, MiniVolcanoFeature> MINI_VOLCANO = FEATURES.register("mini_volcano",
            () -> new MiniVolcanoFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, HotSpringFeature> HOT_SPRING = FEATURES.register("hot_spring",
            () -> new HotSpringFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, AcidBasinFeature> ACID_BASIN = FEATURES.register("acid_basin",
            () -> new AcidBasinFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, GeyserVentFeature> GEYSER_VENT = FEATURES.register("geyser_vent",
            () -> new GeyserVentFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, FumaroleFeature> FUMAROLE_VENT = FEATURES.register("fumarole_vent",
            () -> new FumaroleFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, RockOutcropFeature> ROCK_OUTCROP = FEATURES.register("rock_outcrop",
            () -> new RockOutcropFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, CalcifiedTreeFeature> CALCIFIED_TREE = FEATURES.register("calcified_tree",
            () -> new CalcifiedTreeFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, HotspotMossPatchFeature> HOTSPOT_STEAM_MOSS = FEATURES.register("hotspot_steam_moss",
            () -> new HotspotMossPatchFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, WitheredOvergrownPatchFeature> WITHERED_OVERGROWN_PATCH = FEATURES.register("withered_overgrown_patch",
            () -> new WitheredOvergrownPatchFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, CoastalSeaStackFeature> COASTAL_SEA_STACK = FEATURES.register("coastal_sea_stack",
            () -> new CoastalSeaStackFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, CoastalShorelineFeature> COASTAL_SHORELINE = FEATURES.register("coastal_shoreline",
            () -> new CoastalShorelineFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, HydrothermalVentFeature> HYDROTHERMAL_VENT_CHIMNEY = FEATURES.register("hydrothermal_vent_chimney",
            () -> new HydrothermalVentFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, SubmergedMagmaFissureFeature> SUBMERGED_MAGMA_FISSURE = FEATURES.register("submerged_magma_fissure",
            () -> new SubmergedMagmaFissureFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, UnderwaterFloraFeature> UNDERWATER_FLORA = FEATURES.register("underwater_flora",
            () -> new UnderwaterFloraFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, StratifiedCragFeature> STRATIFIED_CRAG = FEATURES.register("stratified_crag",
            () -> new StratifiedCragFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, MineralRibFeature> MINERAL_RIB = FEATURES.register("mineral_rib",
            () -> new MineralRibFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, VolcanicDikeFeature> VOLCANIC_DIKE = FEATURES.register("volcanic_dike",
            () -> new VolcanicDikeFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, TravertineTerraceFeature> TRAVERTINE_TERRACE = FEATURES.register("travertine_terrace",
            () -> new TravertineTerraceFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, MagmaFeature> MAGMA = FEATURES.register("magma",
            () -> new MagmaFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, KrasyrumMushroomFeature> RED_KRASYRUM_MUSHROOM_FEATURE = FEATURES.register("red_krasyrum_mushroom",
            () -> new KrasyrumMushroomFeature(NoneFeatureConfiguration.CODEC, ModBlocks.RED_KRASYRUM_MUSHROOM, ModBlocks.RED_KRASYRUM_MUSHROOM_CLUMP, 4));

    private static final DeferredHolder<Feature<?>, KrasyrumMushroomFeature> ORANGE_KRASYRUM_MUSHROOM_FEATURE = FEATURES.register("orange_krasyrum_mushroom",
            () -> new KrasyrumMushroomFeature(NoneFeatureConfiguration.CODEC, ModBlocks.ORANGE_KRASYRUM_MUSHROOM, ModBlocks.ORANGE_KRASYRUM_MUSHROOM_CLUMP, 3));

    // Alabaster Karst features
    private static final DeferredHolder<Feature<?>, KarstColumnFeature> KARST_COLUMN = FEATURES.register("karst_column",
            () -> new KarstColumnFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, CenoteSinkholeFeature> CENOTE_SINKHOLE = FEATURES.register("cenote_sinkhole",
            () -> new CenoteSinkholeFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, SinterAmphitheaterFeature> SINTER_AMPHITHEATER = FEATURES.register("sinter_amphitheater",
            () -> new SinterAmphitheaterFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, SeleniteGeodeFeature> SELENITE_GEODE = FEATURES.register("selenite_geode",
            () -> new SeleniteGeodeFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, DripRootVineFeature> DRIP_ROOT_VINE_FEATURE = FEATURES.register("drip_root_vine",
            () -> new DripRootVineFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, CavernLichenFeature> CAVERN_LICHEN = FEATURES.register("cavern_lichen",
            () -> new CavernLichenFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, FlowstoneCurtainFeature> FLOWSTONE_CURTAIN = FEATURES.register("flowstone_curtain",
            () -> new FlowstoneCurtainFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, CavernWaterfallFeature> CAVERN_WATERFALL = FEATURES.register("cavern_waterfall",
            () -> new CavernWaterfallFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, CeilingChandelierFeature> CEILING_CHANDELIER = FEATURES.register("ceiling_chandelier",
            () -> new CeilingChandelierFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, KarstClutterFeature> KARST_CLUTTER = FEATURES.register("karst_clutter",
            () -> new KarstClutterFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, VerdantPinnacleFeature> VERDANT_PINNACLE = FEATURES.register("verdant_pinnacle",
            () -> new VerdantPinnacleFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, KarstOasisTreeFeature> KARST_OASIS_TREE = FEATURES.register("karst_oasis_tree",
            () -> new KarstOasisTreeFeature(NoneFeatureConfiguration.CODEC));

    // Sunken Sporefen landmarks & moss cushions
    private static final DeferredHolder<Feature<?>, SporefenMossPatchFeature> SPOREFEN_MOSS_PATCH = FEATURES.register("sporefen_moss_patch",
            () -> new SporefenMossPatchFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, SporefenBogPoolFeature> SPOREFEN_BOG_POOL = FEATURES.register("sporefen_bog_pool",
            () -> new SporefenBogPoolFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, SporefenShelfFungiFeature> SPOREFEN_SHELF_FUNGI = FEATURES.register("sporefen_shelf_fungi",
            () -> new SporefenShelfFungiFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, SporefenDriftwoodFeature> SPOREFEN_DRIFTWOOD = FEATURES.register("sporefen_driftwood",
            () -> new SporefenDriftwoodFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, GiantSporefenMushroomFeature> GIANT_SPOREFEN_MUSHROOM = FEATURES.register("giant_sporefen_mushroom",
            () -> new GiantSporefenMushroomFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, SporefenCeilingCurtainFeature> SPOREFEN_CEILING_CURTAIN = FEATURES.register("sporefen_ceiling_curtain",
            () -> new SporefenCeilingCurtainFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, SporefenBogFloraFeature> SPOREFEN_BOG_FLORA = FEATURES.register("sporefen_bog_flora",
            () -> new SporefenBogFloraFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, SporefenUnderwaterFloraFeature> SPOREFEN_UNDERWATER_FLORA = FEATURES.register("sporefen_underwater_flora",
            () -> new SporefenUnderwaterFloraFeature(NoneFeatureConfiguration.CODEC));

    private static final Tree DARKWOOD = new Tree("darkwood");
    private static final DeferredHolder<Feature<?>, DarkwoodTreeFeature> DARKWOOD_TREE = FEATURES.register("darkwood_tree",
            () -> new DarkwoodTreeFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, DarkwoodBushFeature> DARKWOOD_BUSH = FEATURES.register("darkwood_bush",
            () -> new DarkwoodBushFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, FallenDarkwoodTree<NoneFeatureConfiguration>> DARKWOOD_TREE_FALLEN = FEATURES.register("darkwood_tree_fallen",
            () -> new FallenDarkwoodTree<>(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, DarkFungusFeature> DARK_FUNGUS = FEATURES.register("dark_fungus",
            () -> new DarkFungusFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, DarkForestFloorPatchFeature> DARK_FOREST_FLOOR_PATCH = FEATURES.register("dark_forest_floor_patch",
            () -> new DarkForestFloorPatchFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, DarkForestBoulderFeature> DARK_FOREST_BOULDER = FEATURES.register("dark_forest_boulder",
            () -> new DarkForestBoulderFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, DarkForestUndergrowthFeature> DARK_FOREST_UNDERGROWTH = FEATURES.register("dark_forest_undergrowth",
            () -> new DarkForestUndergrowthFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, DarkForestCeilingRootFeature> DARK_FOREST_CEILING_ROOT = FEATURES.register("dark_forest_ceiling_root",
            () -> new DarkForestCeilingRootFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, BarkShelfFungusFeature> BARK_SHELF_FUNGUS_FEATURE = FEATURES.register("bark_shelf_fungus",
            () -> new BarkShelfFungusFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, WeepingLanternGladeFeature> WEEPING_LANTERN_GLADE = FEATURES.register("weeping_lantern_glade",
            () -> new WeepingLanternGladeFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, DarkForestLakeDecoratorFeature> DARK_FOREST_LAKE_DECORATOR = FEATURES.register("dark_forest_lake_decorator",
            () -> new DarkForestLakeDecoratorFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, AncientDarkForestTreeFeature> ANCIENT_DARK_FOREST_TREE = FEATURES.register("ancient_dark_forest_tree",
            () -> new AncientDarkForestTreeFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, CalcifiedDarkTreeFeature> CALCIFIED_DARK_TREE = FEATURES.register("calcified_dark_tree",
            () -> new CalcifiedDarkTreeFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, FallenMushroomLogFeature> FALLEN_MUSHROOM_LOG = FEATURES.register("fallen_mushroom_log",
            () -> new FallenMushroomLogFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, DrownedLanternTreeFeature> DROWNED_LANTERN_TREE = FEATURES.register("drowned_lantern_tree",
            () -> new DrownedLanternTreeFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, DarkForestLakeIsletFeature> DARK_FOREST_LAKE_ISLET = FEATURES.register("dark_forest_lake_islet",
            () -> new DarkForestLakeIsletFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, SporewoodThicketCanopyFeature> SPOREWOOD_THICKET_CANOPY = FEATURES.register("sporewood_thicket_canopy",
            () -> new SporewoodThicketCanopyFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, SporewoodUnderwaterFeature> SPOREWOOD_UNDERWATER_FLORA = FEATURES.register("sporewood_underwater_flora",
            () -> new SporewoodUnderwaterFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, CaveBasaltToothFeature> CAVE_BASALT_TOOTH = FEATURES.register("cave_basalt_tooth",
            () -> new CaveBasaltToothFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, CaveCrystalSpeleothemFeature> CAVE_CRYSTAL_SPELEOTHEM = FEATURES.register("cave_crystal_speleothem",
            () -> new CaveCrystalSpeleothemFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, CaveMyceliumGrottoFeature> CAVE_MYCELIUM_GROTTO = FEATURES.register("cave_mycelium_grotto",
            () -> new CaveMyceliumGrottoFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, CaveGiantRootFeature> CAVE_GIANT_ROOT = FEATURES.register("cave_giant_root",
            () -> new CaveGiantRootFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, CryoThermalCavernFeature> CRYO_THERMAL_CAVERN = FEATURES.register("cryo_thermal_cavern",
            () -> new CryoThermalCavernFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, PetrifiedRibVaultFeature> PETRIFIED_RIB_VAULT = FEATURES.register("petrified_rib_vault",
            () -> new PetrifiedRibVaultFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, PrismaticGeodeRiftFeature> PRISMATIC_GEODE_RIFT = FEATURES.register("prismatic_geode_rift",
            () -> new PrismaticGeodeRiftFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, DrownedAbyssalAquiferFeature> DROWNED_ABYSSAL_AQUIFER = FEATURES.register("drowned_abyssal_aquifer",
            () -> new DrownedAbyssalAquiferFeature(NoneFeatureConfiguration.CODEC));

    // Materials
    private static final Material KYRANIUM = new Material("kyranium", ModCreativeTab.MATERIAL_TAB_ITEMS, ModRarities::insane)
            .fireResistant().trimMaterial(ModTrimDataProvider.KYRANIUM).ingot()
            .materialBlock(MapColor.COLOR_MAGENTA, 14f, 600f, false)
            .armor(22, 3000, new int[]{6, 10, 12, 4}, .4f, 4, SoundEvents.ARMOR_EQUIP_NETHERITE)
            .tools(6, 4200, 18f, 20, .4f, 22);

    private static final Material BLUE_NANITARIUM = new Material("blue_nanitarium")
            .fireResistant().trimMaterial(ModTrimDataProvider.BLUE_NANITARIUM).ingot().raw().crushable().purified()
            .materialBlock(MapColor.COLOR_BLUE, 8f, 600f, true)
            .armor(24, 2600, new int[]{3, 6, 7, 2}, .2f, 2, SoundEvents.ARMOR_EQUIP_NETHERITE)
            .tools(5, 2976, 14f, 16f, .2f, 18)
            .deepslateOre(12f, 20f);

    private static final Material RED_NANITARIUM = new Material("red_nanitarium")
            .fireResistant().trimMaterial(ModTrimDataProvider.RED_NANITARIUM).ingot().raw().crushable().purified()
            .materialBlock(MapColor.COLOR_RED, 8f, 600f, true)
            .armor(28, 2900, new int[]{5, 7, 9, 3}, .3f, 3, SoundEvents.ARMOR_EQUIP_NETHERITE)
            .tools(4, 2600, 10f, 14f, 0f, 12)
            .netherOre(11f, 20f);

    private static final Material TITANIUM = new Material("titanium")
            .trimMaterial(ModTrimDataProvider.TITANIUM).ingot().raw().crushable()
            .materialBlock(MapColor.COLOR_LIGHT_GRAY, 4f, 30f, true)
            .armor(14, 600, new int[]{2, 4, 5, 2}, .0f, 0, SoundEvents.ARMOR_EQUIP_IRON)
            .tools(2, 500, 7.5f, 4.5f, 0f, 12)
            .stoneDeepslateOre(4f, 6f);

    private static final Material RUBY = new Material("ruby")
            .trimMaterial(ModTrimDataProvider.RUBY).gem()
            .materialBlock(MapColor.COLOR_RED, 3f, 15, false)
            .armor(18, 450, new int[]{2, 4, 4, 2}, .0f, 0, SoundEvents.ARMOR_EQUIP_DIAMOND)
            .tools(3, 300, 10.5f, 4f, 0.1f, 18)
            .stoneDeepslateOre(5f, 6f);

    private static final Material VERANIUM = new Material("veranium")
            .fireResistantOreItems().trimMaterial(ModTrimDataProvider.VERANIUM).ingot().raw().crushable().purified()
            .materialBlock(MapColor.COLOR_LIGHT_GRAY, 4f, 30f, true)
            .tools(2, 500, 100f, 2.5f, 1f, 6)
            .endOre(4f, 6f);

    private static final Material THERIUM = new Material("therium")
            .fireResistantOreItems().trimMaterial(ModTrimDataProvider.THERIUM).ingot().raw().crushable().purified()
            .materialBlock(MapColor.COLOR_CYAN, 6f, 40f, true)
            .endOre(4f, 6f);

    private static final Material TUNGSTEN = new Material("tungsten")
            .fireResistantOreItems().trimMaterial(ModTrimDataProvider.TUNGSTEN).ingot().raw().crushable().purified()
            .materialBlock(MapColor.COLOR_GRAY, 10f, 800f, true)
            .ore(14f, 30f);

    public Krasyrum(IEventBus bus, ModContainer modContainer) {
        ModIngots.register();
        ModFoods.register(bus);
        ModBlocks.register();

        ITEMS.register(bus);
        BLOCKS.register(bus);
        ModBlockEntities.register(bus);
        ModCreativeTab.register(bus);
        ModEffects.register(bus);
        ModPotions.register(bus);
        ModAttachments.register(bus);
        ModParticles.register(bus);
        ModDimensions.register();
        ModPoiTypes.register(bus);

        ModFluids.register(bus);
        ModFluidTypes.register(bus);
        FEATURES.register(bus);
        TEST_FUNCTIONS.register(bus);

        bus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModBuildingBlocks.registerStrippables();

            // Lava + Boiling Water = Krasyrum Magma (source lava) / Krasyrum Cobblestone (flowing lava)
            FluidInteractionRegistry.addInteraction(NeoForgeMod.LAVA_TYPE.value(), new FluidInteractionRegistry.InteractionInformation(
                    ModFluidTypes.BOILING_WATER_FLUID_TYPE.get(),
                    fluidState -> fluidState.isSource()
                            ? BLOCKMAP.get("krasyrum_magma").get().defaultBlockState()
                            : BLOCKMAP.get("krasyrum_cobblestone").get().defaultBlockState()
            ));

            // Flowing Boiling Water + Cold Water = Krasyrum Cobblestone
            FluidInteractionRegistry.addInteraction(ModFluidTypes.BOILING_WATER_FLUID_TYPE.get(), new FluidInteractionRegistry.InteractionInformation(
                    NeoForgeMod.WATER_TYPE.value(),
                    fluidState -> fluidState.isSource()
                            ? BLOCKMAP.get("marble").get().defaultBlockState()
                            : BLOCKMAP.get("krasyrum_cobblestone").get().defaultBlockState()
            ));

            // Sulfuric Acid + Boiling Water / Water -> acid_sinter (flowing, renewable) / sulfur_crusted_reibedite (source)
            FluidInteractionRegistry.addInteraction(ModFluidTypes.SULFURIC_ACID_FLUID_TYPE.get(), new FluidInteractionRegistry.InteractionInformation(
                    (level, currentPos, relativePos, currentState) -> {
                        var otherType = level.getFluidState(relativePos).getFluidType();
                        return otherType == ModFluidTypes.BOILING_WATER_FLUID_TYPE.get()
                                || otherType == NeoForgeMod.WATER_TYPE.value();
                    },
                    (level, currentPos, relativePos, currentState) -> {
                        Block result = BLOCKMAP.get(currentState.isSource() ? "sulfur_crusted_reibedite" : "acid_sinter").get();
                        level.setBlockAndUpdate(currentPos, result.defaultBlockState());
                        double px = currentPos.getX() + 0.5;
                        double py = currentPos.getY() + 0.8;
                        double pz = currentPos.getZ() + 0.5;
                        level.playSound(null, currentPos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS,
                                0.45F, 1.65F + level.getRandom().nextFloat() * 0.30F);
                        if (level instanceof ServerLevel sl) {
                            sl.sendParticles(ModParticles.ACID_MIST.get(), px, py, pz, 6, 0.25, 0.20, 0.25, 0.02);
                            sl.sendParticles(ModParticles.STEAM_MIST.get(), px, py, pz, 4, 0.22, 0.18, 0.22, 0.02);
                        }
                    }
            ));

            // Sulfuric Acid + Lava -> volcanic_slate (flowing) / weathered_ashstone (source)
            FluidInteractionRegistry.addInteraction(ModFluidTypes.SULFURIC_ACID_FLUID_TYPE.get(), new FluidInteractionRegistry.InteractionInformation(
                    (level, currentPos, relativePos, currentState) ->
                            level.getFluidState(relativePos).getFluidType() == NeoForgeMod.LAVA_TYPE.value(),
                    (level, currentPos, relativePos, currentState) -> {
                        Block result = BLOCKMAP.get(currentState.isSource() ? "weathered_ashstone" : "volcanic_slate").get();
                        level.setBlockAndUpdate(currentPos, result.defaultBlockState());
                        double px = currentPos.getX() + 0.5;
                        double py = currentPos.getY() + 0.8;
                        double pz = currentPos.getZ() + 0.5;
                        level.playSound(null, currentPos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS,
                                0.55F, 1.10F + level.getRandom().nextFloat() * 0.25F);
                        if (level instanceof ServerLevel sl) {
                            sl.sendParticles(ParticleTypes.LARGE_SMOKE, px, py, pz, 4, 0.20, 0.18, 0.20, 0.02);
                            sl.sendParticles(ModParticles.STEAM_MIST.get(), px, py, pz, 5, 0.22, 0.18, 0.22, 0.02);
                        }
                    }
            ));

            // Symmetric: flowing Boiling Water hitting Sulfuric Acid precipitates into acid_sinter (without touching source acid)
            FluidInteractionRegistry.addInteraction(ModFluidTypes.BOILING_WATER_FLUID_TYPE.get(), new FluidInteractionRegistry.InteractionInformation(
                    (level, currentPos, relativePos, currentState) ->
                            !currentState.isSource()
                                    && level.getFluidState(relativePos).getFluidType() == ModFluidTypes.SULFURIC_ACID_FLUID_TYPE.get(),
                    (level, currentPos, relativePos, currentState) -> {
                        level.setBlockAndUpdate(currentPos, BLOCKMAP.get("acid_sinter").get().defaultBlockState());
                        double px = currentPos.getX() + 0.5;
                        double py = currentPos.getY() + 0.8;
                        double pz = currentPos.getZ() + 0.5;
                        level.playSound(null, currentPos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS,
                                0.45F, 1.65F + level.getRandom().nextFloat() * 0.30F);
                        if (level instanceof ServerLevel sl) {
                            sl.sendParticles(ModParticles.ACID_MIST.get(), px, py, pz, 5, 0.22, 0.18, 0.22, 0.02);
                            sl.sendParticles(ModParticles.STEAM_MIST.get(), px, py, pz, 4, 0.20, 0.18, 0.20, 0.02);
                        }
                    }
            ));
        });
    }
}
