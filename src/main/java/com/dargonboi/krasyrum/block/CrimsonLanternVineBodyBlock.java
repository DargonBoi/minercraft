package com.dargonboi.krasyrum.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantBodyBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Continuous dark tangled stem segment paired with {@link CrimsonLanternVineHeadBlock}.
 */
public class CrimsonLanternVineBodyBlock extends GrowingPlantBodyBlock {
    public static final MapCodec<CrimsonLanternVineBodyBlock> CODEC = simpleCodec(CrimsonLanternVineBodyBlock::new);
    private static final VoxelShape SHAPE = Block.column(10.0, 0.0, 16.0);

    public CrimsonLanternVineBodyBlock(Properties properties) {
        super(properties, Direction.DOWN, SHAPE, false);
    }

    @Override
    protected MapCodec<? extends GrowingPlantBodyBlock> codec() {
        return CODEC;
    }

    @Override
    protected GrowingPlantHeadBlock getHeadBlock() {
        return ModBlocks.CRIMSON_LANTERN_VINE.get();
    }
}
