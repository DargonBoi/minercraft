package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.util.ModParticles;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.NetherVines;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Waitomo-style glowing hanging cave vine tip block (light level 11) paired with
 * {@link AbyssalGlowVineBodyBlock}. Emits tiny falling aqua-cyan light motes.
 */
public class AbyssalGlowVineHeadBlock extends GrowingPlantHeadBlock {
    public static final MapCodec<AbyssalGlowVineHeadBlock> CODEC = simpleCodec(AbyssalGlowVineHeadBlock::new);
    private static final VoxelShape SHAPE = Block.column(10.0, 2.0, 16.0);

    public AbyssalGlowVineHeadBlock(Properties properties) {
        super(properties, Direction.DOWN, SHAPE, false, 0.06D);
    }

    @Override
    protected MapCodec<? extends GrowingPlantHeadBlock> codec() {
        return CODEC;
    }

    @Override
    protected int getBlocksToGrowWhenBonemealed(RandomSource random) {
        return NetherVines.getBlocksToGrowWhenBonemealed(random);
    }

    @Override
    protected boolean canGrowInto(BlockState state) {
        return state.isAir();
    }

    @Override
    protected Block getBodyBlock() {
        return ModBlocks.ABYSSAL_GLOW_VINE_PLANT.get();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) == 0) {
            level.addParticle(ModParticles.KARST_MOTE.get(),
                    pos.getX() + 0.25 + random.nextDouble() * 0.5,
                    pos.getY() + 0.25 + random.nextDouble() * 0.5,
                    pos.getZ() + 0.25 + random.nextDouble() * 0.5,
                    (random.nextDouble() - 0.5) * 0.004,
                    -0.012 - random.nextDouble() * 0.010,
                    (random.nextDouble() - 0.5) * 0.004);
        }
    }
}
