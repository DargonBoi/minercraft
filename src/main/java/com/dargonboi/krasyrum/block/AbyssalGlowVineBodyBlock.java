package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.util.ModParticles;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantBodyBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Continuous body segment (light level 6) of {@link AbyssalGlowVineHeadBlock},
 * aligned pixel-for-pixel across {@code y=0..15} with zero gaps.
 */
public class AbyssalGlowVineBodyBlock extends GrowingPlantBodyBlock {
    public static final MapCodec<AbyssalGlowVineBodyBlock> CODEC = simpleCodec(AbyssalGlowVineBodyBlock::new);
    private static final VoxelShape SHAPE = Block.column(10.0, 0.0, 16.0);

    public AbyssalGlowVineBodyBlock(Properties properties) {
        super(properties, Direction.DOWN, SHAPE, false);
    }

    @Override
    protected MapCodec<? extends GrowingPlantBodyBlock> codec() {
        return CODEC;
    }

    @Override
    protected GrowingPlantHeadBlock getHeadBlock() {
        return ModBlocks.ABYSSAL_GLOW_VINE.get();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(26) == 0) {
            level.addParticle(ModParticles.KARST_MOTE.get(),
                    pos.getX() + 0.25 + random.nextDouble() * 0.5,
                    pos.getY() + random.nextDouble(),
                    pos.getZ() + 0.25 + random.nextDouble() * 0.5,
                    (random.nextDouble() - 0.5) * 0.004,
                    -0.010 - random.nextDouble() * 0.008,
                    (random.nextDouble() - 0.5) * 0.004);
        }
    }
}
