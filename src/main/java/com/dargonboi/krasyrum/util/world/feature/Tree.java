package com.dargonboi.krasyrum.util.world.feature;

import com.dargonboi.krasyrum.block.StrippablePillarBlock;
import com.dargonboi.krasyrum.util.block.BlockRegisters;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;

public class Tree {

    private final String name;
    private final DeferredBlock<? extends Block> log;
    private final DeferredBlock<? extends Block> leaves;

    public Tree(String name) {
        this.name = name;
        this.leaves = leaves();
        this.log = log();
    }

    public String getName() {
        return name;
    }

    public DeferredBlock<? extends Block> getLog() {
        return log;
    }

    public DeferredBlock<? extends Block> getLeaves() {
        return leaves;
    }

    private DeferredBlock<? extends Block> log() {
        return BlockRegisters.registerBlock(name + "_log",
                props -> new StrippablePillarBlock(props.mapColor(MapColor.COLOR_BLACK).strength(6, 12).sound(SoundType.NETHER_WOOD)));
    }

    private DeferredBlock<? extends Block> leaves() {
        return BlockRegisters.registerBlock(name + "_leaves",
                props -> new UntintedParticleLeavesBlock(0.01f, ParticleTypes.ASH,
                        props.mapColor(MapColor.COLOR_BLACK).strength(3, 5).sound(SoundType.GRASS).noOcclusion()));
    }
}
