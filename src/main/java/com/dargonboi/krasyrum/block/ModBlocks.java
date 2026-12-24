package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.fluid.ModFluids;
import com.dargonboi.krasyrum.util.block.BlockRegisters;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.MagmaBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;

public class ModBlocks {

    public static final DeferredBlock<LiquidBlock> BOILING_WATER_BLOCK = Krasyrum.BLOCKS.registerBlock("boiling_water_block",
            props -> new LiquidBlock(ModFluids.SOURCE_BOILING_WATER.get(), props),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.WATER));

    public static void register() {
        BlockRegisters.registerBlock("krasyrum_stone", props -> new Block(props.mapColor(MapColor.COLOR_GRAY).strength(20f, 1200f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("krasyrum_cobblestone", props -> new Block(props.mapColor(MapColor.COLOR_GRAY).strength(20f, 1200f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("krasyrum_magma", props -> new MagmaBlock(props.mapColor(MapColor.COLOR_GRAY).strength(20f, 1200f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
        BlockRegisters.registerBlock("overgrown_krasyrum_stone", props -> new Block(props.mapColor(MapColor.COLOR_GRAY).strength(20f, 1200f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));

        BlockRegisters.registerBlock("dark_fungus", props -> new FungusBlock(props.mapColor(MapColor.COLOR_BLACK).strength(1, 5).sound(SoundType.FUNGUS).requiresCorrectToolForDrops().noOcclusion()));
        BlockRegisters.registerBlock("dark_fungus_clump", props -> new FungusGroupBlock(props.mapColor(MapColor.COLOR_BLACK).strength(1, 5).sound(SoundType.FUNGUS).requiresCorrectToolForDrops().noOcclusion()));
    }
}
