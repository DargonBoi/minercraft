package com.dargonboi.krasyrum.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.NetherVines;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Downward-hanging bioluminescent mycelial vine tip block paired with
 * {@link MycelialCurtainBodyBlock}. Only this head block owns a BlockItem.
 */
public class MycelialCurtainHeadBlock extends GrowingPlantHeadBlock {
    public static final MapCodec<MycelialCurtainHeadBlock> CODEC = simpleCodec(MycelialCurtainHeadBlock::new);
    private static final VoxelShape SHAPE = Block.column(10.0, 2.0, 16.0);

    public MycelialCurtainHeadBlock(Properties properties) {
        super(properties, Direction.DOWN, SHAPE, false, 0.08D);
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
        return ModBlocks.MYCELIAL_CURTAIN_PLANT.get();
    }
}
