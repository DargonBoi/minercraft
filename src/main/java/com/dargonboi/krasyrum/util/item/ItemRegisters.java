package com.dargonboi.krasyrum.util.item;

import com.dargonboi.krasyrum.Krasyrum;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.material.FlowingFluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public class ItemRegisters {

    public static final List<DeferredHolder<Item, ? extends Item>> DEFAULT_TAB = ModCreativeTab.MATERIAL_TAB_ITEMS;

    public static DeferredItem<Item> registerItem(String name, UnaryOperator<Item.Properties> propertiesModifier) {
        return registerItem(name, DEFAULT_TAB, propertiesModifier);
    }

    public static DeferredItem<Item> registerItem(String name, List<DeferredHolder<Item, ? extends Item>> tabList, UnaryOperator<Item.Properties> propertiesModifier) {
        DeferredItem<Item> item = Krasyrum.ITEMS.registerItem(name, props -> new Item(propertiesModifier.apply(props)));
        Krasyrum.ITEMMAP.put(name, item);
        tabList.add(item);
        return item;
    }

    public static DeferredItem<Item> registerItem(String name, List<DeferredHolder<Item, ? extends Item>> tabList, Supplier<Rarity> rarity, boolean isFireResistant) {
        return registerItem(name, tabList, props -> {
            Item.Properties updated = props.rarity(rarity.get());
            return isFireResistant ? updated.fireResistant() : updated;
        });
    }

    public static DeferredItem<Item> registerItem(String name, Supplier<Rarity> rarity, boolean isFireResistant) {
        return registerItem(name, DEFAULT_TAB, rarity, isFireResistant);
    }

    public static DeferredItem<Item> registerItem(String name, Rarity rarity, boolean isFireResistant) {
        return registerItem(name, DEFAULT_TAB, () -> rarity, isFireResistant);
    }

    public static DeferredItem<Item> registerItem(String name, boolean isFireResistant) {
        return registerItem(name, DEFAULT_TAB, () -> Rarity.COMMON, isFireResistant);
    }

    public static DeferredItem<Item> registerItem(String name) {
        return registerItem(name, DEFAULT_TAB, () -> Rarity.COMMON, false);
    }

    public static DeferredItem<Item> registerIngot(String name, List<DeferredHolder<Item, ? extends Item>> tabList, Supplier<Rarity> rarity, boolean isFireResistant) {
        return registerItem(name + "_ingot", tabList, rarity, isFireResistant);
    }

    public static DeferredItem<Item> registerIngot(String name, List<DeferredHolder<Item, ? extends Item>> tabList, Supplier<Rarity> rarity) {
        registerRaw(name, tabList, rarity, false);
        return registerIngot(name, tabList, rarity, false);
    }

    public static DeferredItem<Item> registerIngot(String name, Supplier<Rarity> rarity, boolean isFireResistant) {
        registerRaw(name, DEFAULT_TAB, rarity, isFireResistant);
        return registerIngot(name, DEFAULT_TAB, rarity, isFireResistant);
    }

    public static DeferredItem<Item> registerIngot(String name) {
        registerRaw(name, DEFAULT_TAB, () -> Rarity.COMMON, false);
        return registerIngot(name, DEFAULT_TAB, () -> Rarity.COMMON, false);
    }

    public static DeferredItem<Item> registerRaw(String name, List<DeferredHolder<Item, ? extends Item>> tabList, Supplier<Rarity> rarity, boolean isFireResistant) {
        return registerItem("raw_" + name, tabList, rarity, isFireResistant);
    }

    public static DeferredItem<Item> registerBucket(String name, Supplier<? extends FlowingFluid> fluid, UnaryOperator<Item.Properties> propertiesModifier) {
        DeferredItem<Item> bucket = Krasyrum.ITEMS.registerItem(name, props -> new BucketItem(fluid.get(), propertiesModifier.apply(props)));
        Krasyrum.ITEMMAP.put(name, bucket);
        DEFAULT_TAB.add(bucket);
        return bucket;
    }

    public static DeferredItem<Item> registerBucket(String name, Supplier<? extends FlowingFluid> fluid) {
        return registerBucket(name, fluid, props -> props.craftRemainder(Items.BUCKET).stacksTo(1));
    }
}
