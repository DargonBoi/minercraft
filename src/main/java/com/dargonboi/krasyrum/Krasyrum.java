package com.dargonboi.krasyrum;

import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.fluid.ModFluidTypes;
import com.dargonboi.krasyrum.fluid.ModFluids;
import com.dargonboi.krasyrum.item.ModFoods;
import com.dargonboi.krasyrum.item.ModIngots;
import com.dargonboi.krasyrum.item.ModPotions;
import com.dargonboi.krasyrum.util.Material;
import com.dargonboi.krasyrum.util.item.ModCreativeTab;
import com.dargonboi.krasyrum.util.item.ModRarities;
import com.dargonboi.krasyrum.util.world.feature.Tree;
import com.dargonboi.krasyrum.world.dimension.ModDimensions;
import com.dargonboi.krasyrum.world.feature.darkforest.DarkFungusFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.DarkwoodBushFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.DarkwoodTreeFeature;
import com.dargonboi.krasyrum.world.feature.darkforest.FallenDarkwoodTree;
import com.dargonboi.krasyrum.world.feature.hotspot.LavaPoolFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.MagmaFeature;
import com.dargonboi.krasyrum.world.feature.hotspot.MiniVolcanoFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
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
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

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

    // Features
    private static final DeferredHolder<Feature<?>, LavaPoolFeature> LAVA_POOL = FEATURES.register("lava_pool",
            () -> new LavaPoolFeature(NoneFeatureConfiguration.CODEC, 5));

    private static final DeferredHolder<Feature<?>, MiniVolcanoFeature> MINI_VOLCANO = FEATURES.register("mini_volcano",
            () -> new MiniVolcanoFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, MagmaFeature> MAGMA = FEATURES.register("magma",
            () -> new MagmaFeature(NoneFeatureConfiguration.CODEC));

    private static final Tree DARKWOOD = new Tree("darkwood");
    private static final DeferredHolder<Feature<?>, DarkwoodTreeFeature> DARKWOOD_TREE = FEATURES.register("darkwood_tree",
            () -> new DarkwoodTreeFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, DarkwoodBushFeature> DARKWOOD_BUSH = FEATURES.register("darkwood_bush",
            () -> new DarkwoodBushFeature(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, FallenDarkwoodTree<NoneFeatureConfiguration>> DARKWOOD_TREE_FALLEN = FEATURES.register("darkwood_tree_fallen",
            () -> new FallenDarkwoodTree<>(NoneFeatureConfiguration.CODEC));

    private static final DeferredHolder<Feature<?>, DarkFungusFeature> DARK_FUNGUS = FEATURES.register("dark_fungus",
            () -> new DarkFungusFeature(NoneFeatureConfiguration.CODEC));

    // Materials
    private static final Material KYRANIUM = new Material("kyranium", ModCreativeTab.MATERIAL_TAB_ITEMS, ModRarities::insane)
            .fireResistant().ingot()
            .materialBlock(MapColor.COLOR_MAGENTA, 14f, 600f, false)
            .armor(22, 3000, new int[]{6, 12, 10, 4}, .4f, 4, SoundEvents.ARMOR_EQUIP_NETHERITE)
            .tools(6, 4200, 18f, 20, .4f, 22);

    private static final Material BLUE_NANITARIUM = new Material("blue_nanitarium")
            .fireResistant().ingot().raw().crushable()
            .materialBlock(MapColor.COLOR_BLUE, 8f, 600f, true)
            .armor(24, 2600, new int[]{3, 7, 6, 2}, .2f, 2, SoundEvents.ARMOR_EQUIP_NETHERITE)
            .tools(5, 2976, 14f, 16f, .2f, 18)
            .deepslateOre(12f, 20f);

    private static final Material RED_NANITARIUM = new Material("red_nanitarium")
            .fireResistant().ingot().raw().crushable()
            .materialBlock(MapColor.COLOR_RED, 8f, 600f, true)
            .armor(28, 2900, new int[]{5, 9, 7, 3}, .3f, 3, SoundEvents.ARMOR_EQUIP_NETHERITE)
            .tools(3, 2600, 10f, 14f, 0f, 12)
            .netherOre(11f, 20f);

    private static final Material TITANIUM = new Material("titanium")
            .ingot().raw().crushable()
            .materialBlock(MapColor.COLOR_LIGHT_GRAY, 4f, 30f, true)
            .armor(14, 600, new int[]{2, 5, 4, 2}, .0f, 0, SoundEvents.ARMOR_EQUIP_IRON)
            .tools(2, 500, 7.5f, 4.5f, 0f, 12)
            .stoneDeepslateOre(4f, 6f);

    private static final Material RUBY = new Material("ruby")
            .gem()
            .materialBlock(MapColor.COLOR_RED, 3f, 15, false)
            .armor(18, 450, new int[]{2, 4, 4, 2}, .0f, 0, SoundEvents.ARMOR_EQUIP_DIAMOND)
            .tools(3, 300, 10.5f, 4f, 0.1f, 18)
            .stoneDeepslateOre(5f, 6f);

    private static final Material VERANIUM = new Material("veranium")
            .ingot().raw().crushable()
            .materialBlock(MapColor.COLOR_LIGHT_GRAY, 4f, 30f, true)
            .tools(2, 500, 100f, 2.5f, 1f, 6)
            .endOre(4f, 6f);

    private static final Material THERIUM = new Material("therium")
            .ingot().raw().crushable()
            .endOre(4f, 6f);

    public Krasyrum(IEventBus bus, ModContainer modContainer) {
        ModIngots.register();
        ModFoods.register(bus);
        ModBlocks.register();

        ITEMS.register(bus);
        BLOCKS.register(bus);
        ModCreativeTab.register(bus);
        ModPotions.register(bus);
        ModDimensions.register();

        ModFluids.register(bus);
        ModFluidTypes.register(bus);
        FEATURES.register(bus);
    }
}
