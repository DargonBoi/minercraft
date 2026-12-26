package com.dargonboi.krasyrum.item;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.datagen.ModTrimDataProvider;
import com.dargonboi.krasyrum.fluid.ModFluids;
import com.dargonboi.krasyrum.util.item.ItemRegisters;
import com.dargonboi.krasyrum.util.item.ModCreativeTab;
import com.dargonboi.krasyrum.util.item.ModRarities;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SmithingTemplateItem;
import net.neoforged.neoforge.registries.DeferredItem;

public class ModIngots {

    public static final DeferredItem<Item> BOILING_WATER_BUCKET = Krasyrum.ITEMS.registerItem("boiling_water_bucket",
            props -> new BucketItem(ModFluids.SOURCE_BOILING_WATER.get(),
                    props.craftRemainder(Items.BUCKET).stacksTo(1)));

    public static final DeferredItem<Item> ACID_BUCKET = Krasyrum.ITEMS.registerItem("acid_bucket",
            props -> new BucketItem(ModFluids.SOURCE_SULFURIC_ACID.get(),
                    props.craftRemainder(Items.BUCKET).stacksTo(1)));

    public static final DeferredItem<Item> SELENITE_SHARD = ItemRegisters.registerItem("selenite_shard",
            props -> props.trimMaterial(ModTrimDataProvider.SELENITE));

    public static final DeferredItem<Item> PRISMATIC_SHARD = ItemRegisters.registerItem("prismatic_shard",
            props -> props.trimMaterial(ModTrimDataProvider.PRISMATIC));

    public static final DeferredItem<Item> DARKWOOD_HANDLE = ItemRegisters.registerItem("darkwood_handle", props -> props);

    public static final DeferredItem<Item> BLUE_NANITARIUM_SHARD = ItemRegisters.registerItem("blue_nanitarium_shard",
            props -> props.fireResistant().trimMaterial(ModTrimDataProvider.BLUE_NANITARIUM));

    public static final DeferredItem<Item> RED_NANITARIUM_SHARD = ItemRegisters.registerItem("red_nanitarium_shard",
            props -> props.fireResistant().trimMaterial(ModTrimDataProvider.RED_NANITARIUM));

    public static final DeferredItem<Item> VERANIUM_SHARD = ItemRegisters.registerItem("veranium_shard",
            props -> props.fireResistant().trimMaterial(ModTrimDataProvider.VERANIUM));

    public static final DeferredItem<Item> THERIUM_SHARD = ItemRegisters.registerItem("therium_shard",
            props -> props.fireResistant().trimMaterial(ModTrimDataProvider.THERIUM));

    public static final DeferredItem<Item> TUNGSTEN_SHARD = ItemRegisters.registerItem("tungsten_shard",
            props -> props.fireResistant().trimMaterial(ModTrimDataProvider.TUNGSTEN));

    public static final DeferredItem<Item> CALDERA_ARMOR_TRIM_SMITHING_TEMPLATE = Krasyrum.ITEMS.registerItem(
            "caldera_armor_trim_smithing_template",
            props -> SmithingTemplateItem.createArmorTrimTemplate(props.rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> RIFT_ARMOR_TRIM_SMITHING_TEMPLATE = Krasyrum.ITEMS.registerItem(
            "rift_armor_trim_smithing_template",
            props -> SmithingTemplateItem.createArmorTrimTemplate(props.rarity(Rarity.RARE)));

    // Checkpoint B3: Native Krasyrum Charms (tools/armor tab only, stacksTo(1))
    public static final DeferredItem<Item> BLUE_NANITARIUM_BAND = Krasyrum.ITEMS.registerItem(
            "blue_nanitarium_band",
            props -> new CharmItem(props.rarity(Rarity.UNCOMMON).fireResistant()));

    public static final DeferredItem<Item> RED_NANITARIUM_SIGIL = Krasyrum.ITEMS.registerItem(
            "red_nanitarium_sigil",
            props -> new CharmItem(props.rarity(Rarity.UNCOMMON).fireResistant()));

    public static final DeferredItem<Item> VERANIUM_SPARK_CHARM = Krasyrum.ITEMS.registerItem(
            "veranium_spark_charm",
            props -> new CharmItem(props.rarity(Rarity.UNCOMMON).fireResistant()));

    public static final DeferredItem<Item> THERIUM_CONDUIT = Krasyrum.ITEMS.registerItem(
            "therium_conduit",
            props -> new CharmItem(props.rarity(Rarity.RARE).fireResistant()));

    public static final DeferredItem<Item> TUNGSTEN_BALLAST = Krasyrum.ITEMS.registerItem(
            "tungsten_ballast",
            props -> new CharmItem(props.rarity(Rarity.RARE).fireResistant()));

    // Checkpoint B4: Reusable Krasyrum Portal Igniter (16 uses, fire-resistant)
    public static final DeferredItem<Item> KRASYRUM_PORTAL_CORE = Krasyrum.ITEMS.registerItem(
            "krasyrum_portal_core",
            props -> new KrasyrumPortalCoreItem(props.rarity(Rarity.EPIC)));

    public static void register() {
        ModCreativeTab.MATERIAL_TAB_ITEMS.add(CALDERA_ARMOR_TRIM_SMITHING_TEMPLATE);
        ModCreativeTab.MATERIAL_TAB_ITEMS.add(RIFT_ARMOR_TRIM_SMITHING_TEMPLATE);
        ModCreativeTab.TOOLS_ARMOR_TAB_ITEMS.add(BLUE_NANITARIUM_BAND);
        ModCreativeTab.TOOLS_ARMOR_TAB_ITEMS.add(RED_NANITARIUM_SIGIL);
        ModCreativeTab.TOOLS_ARMOR_TAB_ITEMS.add(VERANIUM_SPARK_CHARM);
        ModCreativeTab.TOOLS_ARMOR_TAB_ITEMS.add(THERIUM_CONDUIT);
        ModCreativeTab.TOOLS_ARMOR_TAB_ITEMS.add(TUNGSTEN_BALLAST);
        ModCreativeTab.TOOLS_ARMOR_TAB_ITEMS.add(KRASYRUM_PORTAL_CORE);
        ItemRegisters.registerItem("kyranium_handle", ModRarities::insane, true);
        ItemRegisters.registerItem("perfect_diamond");
        ItemRegisters.registerItem("compressed_netherite");
        ItemRegisters.registerItem("obsidian_shards");
        ItemRegisters.registerItem("partally_refined_obsidian", true);
        ItemRegisters.registerItem("refined_obsidian", true);
        ItemRegisters.registerItem("refined_obsidian_ingot", true);
    }
}
