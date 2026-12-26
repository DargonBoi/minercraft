package com.dargonboi.krasyrum.util.block;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.item.ModCreativeTab;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

public class BlockRegisters {

    public static DeferredBlock<Block> registerOres(String name, float destroyTime, float explosionResistance) {
        DeferredBlock<Block> oreBlock = registerBlock(name,
                props -> new Block(props.mapColor(MapColor.STONE)
                        .requiresCorrectToolForDrops().strength(destroyTime, explosionResistance).sound(SoundType.STONE)));

        DeferredBlock<Block> deepslateOreBlock = registerBlock("deepslate_" + name,
                props -> new Block(props.mapColor(MapColor.DEEPSLATE)
                        .requiresCorrectToolForDrops().strength(destroyTime + 1.5f, explosionResistance + 1.5f).sound(SoundType.DEEPSLATE)));

        Krasyrum.OREBLOCKMAP.put(name, oreBlock);
        Krasyrum.OREBLOCKMAP.put("deepslate_" + name, deepslateOreBlock);
        trackOreItem(name);
        trackOreItem("deepslate_" + name);
        return oreBlock;
    }

    public static DeferredBlock<Block> registerOre(String name, float destroyTime, float explosionResistance) {
        DeferredBlock<Block> oreBlock = registerBlock(name,
                props -> new Block(props.mapColor(MapColor.STONE)
                        .requiresCorrectToolForDrops().strength(destroyTime, explosionResistance).sound(SoundType.STONE)));

        Krasyrum.OREBLOCKMAP.put(name, oreBlock);
        trackOreItem(name);
        return oreBlock;
    }

    public static DeferredBlock<Block> registerDeepslateOre(String name, float destroyTime, float explosionResistance) {
        DeferredBlock<Block> deepslateOreBlock = registerBlock("deepslate_" + name,
                props -> new Block(props.mapColor(MapColor.DEEPSLATE)
                        .requiresCorrectToolForDrops().strength(destroyTime + 1.5f, explosionResistance + 1.5f).sound(SoundType.DEEPSLATE)));

        Krasyrum.OREBLOCKMAP.put("deepslate_" + name, deepslateOreBlock);
        trackOreItem("deepslate_" + name);
        return deepslateOreBlock;
    }

    public static DeferredBlock<Block> registerOre(String name, MapColor color, float destroyTime, float explosionResistance, SoundType soundType) {
        DeferredBlock<Block> oreBlock = registerBlock(name,
                props -> new Block(props.mapColor(color)
                        .requiresCorrectToolForDrops().strength(destroyTime, explosionResistance).sound(soundType)));
        Krasyrum.OREBLOCKMAP.put(name, oreBlock);
        trackOreItem(name);
        return oreBlock;
    }

    public static DeferredBlock<? extends Block> registerMaterialBlock(String name, MapColor color, float destroyTime, float explosionResistance, boolean rawOreBlock) {
        DeferredBlock<Block> materialBlock = registerBlock(name,
                props -> new Block(props.mapColor(color)
                        .requiresCorrectToolForDrops().strength(destroyTime, explosionResistance).sound(SoundType.METAL)));
        Krasyrum.BLOCKMAP.put(name, materialBlock);
        trackOreItem(name);

        if (rawOreBlock) {
            DeferredBlock<Block> rawMaterialBlock = registerBlock("raw_" + name,
                    props -> new Block(props.mapColor(color)
                            .requiresCorrectToolForDrops().strength(destroyTime - 2f, explosionResistance - 5f).sound(SoundType.METAL)));
            Krasyrum.BLOCKMAP.put("raw_" + name, rawMaterialBlock);
            trackOreItem("raw_" + name);
        }
        return materialBlock;
    }

    public static DeferredBlock<? extends Block> registerMaterialBlock(String name, MapColor color, float destroyTime, float explosionResistance, SoundType soundType, boolean rawOreBlock) {
        DeferredBlock<Block> materialBlock = registerBlock(name,
                props -> new Block(props.mapColor(color)
                        .requiresCorrectToolForDrops().strength(destroyTime, explosionResistance).sound(soundType)));
        Krasyrum.BLOCKMAP.put(name, materialBlock);
        trackOreItem(name);

        if (rawOreBlock) {
            DeferredBlock<Block> rawMaterialBlock = registerBlock("raw_" + name,
                    props -> new Block(props.mapColor(color)
                            .requiresCorrectToolForDrops().strength(destroyTime - 2f, explosionResistance - 5f).sound(soundType)));
            Krasyrum.BLOCKMAP.put("raw_" + name, rawMaterialBlock);
            trackOreItem("raw_" + name);
        }
        return materialBlock;
    }

    public static <T extends Block> DeferredBlock<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> blockFactory) {
        return registerBlock(name, blockFactory, ModCreativeTab.MATERIAL_TAB_ITEMS);
    }

    public static <T extends Block> DeferredBlock<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> blockFactory, List<DeferredHolder<Item, ? extends Item>> tabList) {
        DeferredBlock<T> toReturn = Krasyrum.BLOCKS.registerBlock(name, blockFactory);
        registerBlockItem(name, toReturn, tabList);
        Krasyrum.BLOCKMAP.put(name, toReturn);
        return toReturn;
    }

    public static <T extends Block> DeferredItem<BlockItem> registerBlockItem(String name, Supplier<T> block) {
        return registerBlockItem(name, block, ModCreativeTab.MATERIAL_TAB_ITEMS);
    }

    private static final java.util.Map<String, DeferredItem<BlockItem>> PENDING_ITEMS = new java.util.HashMap<>();

    private static void trackOreItem(String name) {
        DeferredItem<BlockItem> item = PENDING_ITEMS.get(name);
        if (item != null) {
            Krasyrum.OREITEMMAP.put(name, item);
        }
    }

    public static <T extends Block> DeferredItem<BlockItem> registerBlockItem(String name, Supplier<T> block, List<DeferredHolder<Item, ? extends Item>> tabList) {
        DeferredItem<BlockItem> toReturn = Krasyrum.ITEMS.registerSimpleBlockItem(name, block);
        PENDING_ITEMS.put(name, toReturn);
        return toReturn;
    }
}
