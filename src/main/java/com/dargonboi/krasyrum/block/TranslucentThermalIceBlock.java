package com.dargonboi.krasyrum.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Translucent base {@code thermal_ice} block retaining {@link HalfTransparentBlock}
 * face-culling while emitting hot-ice sublimation vapor and sparse pressure audio.
 */
public class TranslucentThermalIceBlock extends HalfTransparentBlock {
    public static final MapCodec<TranslucentThermalIceBlock> CODEC = simpleCodec(TranslucentThermalIceBlock::new);

    public TranslucentThermalIceBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HalfTransparentBlock> codec() {
        return CODEC;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        ThermalIceBlock.tickHotIceAtmosphere(level, pos, random);
    }
}
