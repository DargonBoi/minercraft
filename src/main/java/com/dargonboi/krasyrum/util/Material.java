package com.dargonboi.krasyrum.util;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.block.BlockRegisters;
import com.dargonboi.krasyrum.util.item.ModCreativeTab;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class Material {

    private static final List<DeferredHolder<Item, ? extends Item>> DEFAULT_TAB = ModCreativeTab.MATERIAL_TAB_ITEMS;
    private final String name;
    private final List<DeferredHolder<Item, ? extends Item>> tabList;
    private boolean fireResistant = false;
    private boolean fireResistantOreItems = false;
    private ResourceKey<TrimMaterial> trimMaterialKey = null;
    private final Supplier<Rarity> rarity;
    private ToolMaterial toolMaterial;
    private ArmorMaterial armorMaterial;
    private final TagKey<Item> repairTag;

    public Material(String name, List<DeferredHolder<Item, ? extends Item>> tabList, Supplier<Rarity> rarity) {
        this.name = name;
        this.rarity = rarity;
        this.tabList = tabList;
        this.repairTag = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Krasyrum.MODID, "repairs_" + name));
    }

    public Material(String name, List<DeferredHolder<Item, ? extends Item>> tabList, Rarity rarity) {
        this(name, tabList, () -> rarity);
    }

    public Material(String name, List<DeferredHolder<Item, ? extends Item>> tabList) {
        this(name, tabList, () -> Rarity.COMMON);
    }

    public Material(String name) {
        this(name, DEFAULT_TAB, () -> Rarity.COMMON);
    }

    public String getName() {
        return this.name;
    }

    public ToolMaterial getToolMaterial() {
        return this.toolMaterial;
    }

    public ArmorMaterial getArmorMaterial() {
        return this.armorMaterial;
    }

    public TagKey<Item> getRepairTag() {
        return this.repairTag;
    }

    public boolean getFireResistant() {
        return this.fireResistant;
    }

    public Material fireResistant(boolean isFireResistant) {
        this.fireResistant = isFireResistant;
        return this;
    }

    public Material fireResistant() {
        this.fireResistant = true;
        return this;
    }

    public Material fireResistantOreItems() {
        this.fireResistantOreItems = true;
        return this;
    }

    public Material trimMaterial(ResourceKey<TrimMaterial> trimMaterialKey) {
        this.trimMaterialKey = trimMaterialKey;
        return this;
    }

    private Item.Properties applyCommonItemProperties(Item.Properties properties) {
        Item.Properties updated = properties.rarity(this.rarity.get());
        return this.fireResistant ? updated.fireResistant() : updated;
    }

    private Item.Properties applyOreItemProperties(Item.Properties properties) {
        Item.Properties updated = properties.rarity(this.rarity.get());
        return (this.fireResistant || this.fireResistantOreItems) ? updated.fireResistant() : updated;
    }

    public Material ingot() {
        DeferredItem<Item> item = Krasyrum.ITEMS.registerItem(this.name + "_ingot",
                props -> {
                    Item.Properties p = applyCommonItemProperties(props);
                    return new Item(this.trimMaterialKey != null ? p.trimMaterial(this.trimMaterialKey) : p);
                });
        Krasyrum.ITEMMAP.put(this.name + "_ingot", item);
        this.tabList.add(item);
        return this;
    }

    public Material gem() {
        DeferredItem<Item> item = Krasyrum.ITEMS.registerItem(this.name,
                props -> {
                    Item.Properties p = applyCommonItemProperties(props);
                    return new Item(this.trimMaterialKey != null ? p.trimMaterial(this.trimMaterialKey) : p);
                });
        Krasyrum.ITEMMAP.put(this.name, item);
        this.tabList.add(item);
        return this;
    }

    public Material raw() {
        DeferredItem<Item> item = Krasyrum.ITEMS.registerItem("raw_" + this.name,
                props -> new Item(applyOreItemProperties(props)));
        Krasyrum.ITEMMAP.put("raw_" + this.name, item);
        this.tabList.add(item);
        return this;
    }

    public Material crushable() {
        DeferredItem<Item> item = Krasyrum.ITEMS.registerItem("crushed_" + this.name,
                props -> new Item(applyOreItemProperties(props)));
        Krasyrum.ITEMMAP.put("crushed_" + this.name, item);
        this.tabList.add(item);
        return this;
    }

    public Material purified() {
        DeferredItem<Item> item = Krasyrum.ITEMS.registerItem("purified_" + this.name,
                props -> new Item(applyOreItemProperties(props)));
        Krasyrum.ITEMMAP.put("purified_" + this.name, item);
        this.tabList.add(item);
        return this;
    }

    private static TagKey<Block> incorrectBlocksTagForLevel(int level) {
        if (level <= 1) {
            return BlockTags.INCORRECT_FOR_STONE_TOOL;
        } else if (level == 2) {
            return BlockTags.INCORRECT_FOR_IRON_TOOL;
        } else if (level == 3) {
            return BlockTags.INCORRECT_FOR_DIAMOND_TOOL;
        } else {
            return BlockTags.INCORRECT_FOR_NETHERITE_TOOL;
        }
    }

    public Material tools(int level, int durability, float speed, float attackDamageBonus, float attackSpeedBonus, int enchantmentValue) {
        this.toolMaterial = new ToolMaterial(
                incorrectBlocksTagForLevel(level),
                durability,
                speed,
                attackDamageBonus,
                enchantmentValue,
                this.repairTag
        );
        Krasyrum.TIERMAP.put(this.name, this.toolMaterial);

        final float swordAttackBaseline = attackDamageBonus * 0.2f;
        final float pickAttackBaseline = 0.0f;
        final float axeAttackBaseline = attackDamageBonus * 0.4f;
        final float shovelAttackBaseline = 0.0f;
        final float hoeAttackBaseline = -attackDamageBonus * 0.8f;

        DeferredItem<Item> sword = Krasyrum.ITEMS.registerItem(this.name + "_sword",
                props -> new Item(applyCommonItemProperties(props).sword(this.toolMaterial, swordAttackBaseline, -2.4F + attackSpeedBonus)));
        DeferredItem<Item> pickaxe = Krasyrum.ITEMS.registerItem(this.name + "_pickaxe",
                props -> new Item(applyCommonItemProperties(props).pickaxe(this.toolMaterial, pickAttackBaseline, -2.8F + attackSpeedBonus)));
        DeferredItem<Item> axe = Krasyrum.ITEMS.registerItem(this.name + "_axe",
                props -> new AxeItem(this.toolMaterial, axeAttackBaseline, -3.0F + attackSpeedBonus, applyCommonItemProperties(props)));
        DeferredItem<Item> shovel = Krasyrum.ITEMS.registerItem(this.name + "_shovel",
                props -> new ShovelItem(this.toolMaterial, shovelAttackBaseline, -2.8F + attackSpeedBonus, applyCommonItemProperties(props)));
        DeferredItem<Item> hoe = Krasyrum.ITEMS.registerItem(this.name + "_hoe",
                props -> new HoeItem(this.toolMaterial, hoeAttackBaseline, attackSpeedBonus, applyCommonItemProperties(props)));

        Krasyrum.TOOLMAP.put(this.name + "_pickaxe", pickaxe);
        Krasyrum.TOOLMAP.put(this.name + "_axe", axe);
        Krasyrum.TOOLMAP.put(this.name + "_shovel", shovel);
        Krasyrum.TOOLMAP.put(this.name + "_sword", sword);
        Krasyrum.TOOLMAP.put(this.name + "_hoe", hoe);

        ModCreativeTab.TOOLS_ARMOR_TAB_ITEMS.addAll(List.of(sword, pickaxe, axe, shovel, hoe));

        return this;
    }

    public Material armor(int enchantability, int baseDurability, int[] armor, float knockbackResistance, float toughness, Holder<SoundEvent> sound) {
        ResourceKey<EquipmentAsset> assetId = ResourceKey.create(
                EquipmentAssets.ROOT_ID,
                Identifier.fromNamespaceAndPath(Krasyrum.MODID, this.name)
        );
        Map<ArmorType, Integer> defenseMap = Map.of(
                ArmorType.BOOTS, armor[0],
                ArmorType.LEGGINGS, armor[1],
                ArmorType.CHESTPLATE, armor[2],
                ArmorType.HELMET, armor[3]
        );

        this.armorMaterial = new ArmorMaterial(
                baseDurability,
                defenseMap,
                enchantability,
                sound,
                toughness,
                knockbackResistance,
                this.repairTag,
                assetId
        );
        Krasyrum.ARMORMATERIALMAP.put(this.name, this.armorMaterial);

        DeferredItem<Item> helmet = Krasyrum.ITEMS.registerItem(this.name + "_helmet",
                props -> new Item(applyCommonItemProperties(props).humanoidArmor(this.armorMaterial, ArmorType.HELMET)));
        DeferredItem<Item> chestplate = Krasyrum.ITEMS.registerItem(this.name + "_chestplate",
                props -> new Item(applyCommonItemProperties(props).humanoidArmor(this.armorMaterial, ArmorType.CHESTPLATE)));
        DeferredItem<Item> leggings = Krasyrum.ITEMS.registerItem(this.name + "_leggings",
                props -> new Item(applyCommonItemProperties(props).humanoidArmor(this.armorMaterial, ArmorType.LEGGINGS)));
        DeferredItem<Item> boots = Krasyrum.ITEMS.registerItem(this.name + "_boots",
                props -> new Item(applyCommonItemProperties(props).humanoidArmor(this.armorMaterial, ArmorType.BOOTS)));

        Krasyrum.ARMORMAP.put(this.name + "_helmet", helmet);
        Krasyrum.ARMORMAP.put(this.name + "_chestplate", chestplate);
        Krasyrum.ARMORMAP.put(this.name + "_leggings", leggings);
        Krasyrum.ARMORMAP.put(this.name + "_boots", boots);

        ModCreativeTab.TOOLS_ARMOR_TAB_ITEMS.addAll(List.of(helmet, chestplate, leggings, boots));

        return this;
    }

    public Material materialBlock(MapColor color, float destroyTime, float explosionResistance, boolean rawOreBlock) {
        BlockRegisters.registerMaterialBlock(this.name + "_block", color, destroyTime, explosionResistance, rawOreBlock);
        return this;
    }

    public Material ore(float destroyTime, float explosionResistance) {
        BlockRegisters.registerOre(this.name + "_ore", destroyTime, explosionResistance);
        return this;
    }

    public Material deepslateOre(float destroyTime, float explosionResistance) {
        BlockRegisters.registerDeepslateOre(this.name + "_ore", destroyTime, explosionResistance);
        return this;
    }

    public Material stoneDeepslateOre(float destroyTime, float explosionResistance) {
        BlockRegisters.registerOres(this.name + "_ore", destroyTime, explosionResistance);
        return this;
    }

    public Material netherOre(float destroyTime, float explosionResistance) {
        BlockRegisters.registerOre(this.name + "_ore", destroyTime, explosionResistance);
        return this;
    }

    public Material endOre(float destroyTime, float explosionResistance) {
        BlockRegisters.registerOre(this.name + "_ore", destroyTime, explosionResistance);
        return this;
    }
}
