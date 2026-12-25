package com.dargonboi.krasyrum.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantBodyBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Continuous body segment of {@link MycelialCurtainHeadBlock}, pixel-aligned
 * across y=0..15 with zero gaps when hanging from ceilings or fungal canopies.
 */
public class MycelialCurtainBodyBlock extends GrowingPlantBodyBlock {
    public static final MapCodec<MycelialCurtainBodyBlock> CODEC = simpleCodec(MycelialCurtainBodyBlock::new);
    private static final VoxelShape SHAPE = Block.column(10.0, 0.0, 16.0);

    public MycelialCurtainBodyBlock(Properties properties) {
        super(properties, Direction.DOWN, SHAPE, false);
    }

    @Override
    protected MapCodec<? extends GrowingPlantBodyBlock> codec() {
        return CODEC;
    }

    @Override
    protected GrowingPlantHeadBlock getHeadBlock() {
        return ModBlocks.MYCELIAL_CURTAIN.get();
    }
}
