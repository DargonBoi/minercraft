package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.Krasyrum;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Delicate dusty silver-teal mineral fern growing in sparse clumps near
 * Alabaster Karst water edges, pale cavern lichen mats, and column buttresses.
 */
public class KarstFernBlock extends Block {
    public static final MapCodec<KarstFernBlock> CODEC = simpleCodec(KarstFernBlock::new);
    private static final VoxelShape SHAPE = Block.column(12.0, 0.0, 13.0);

    public KarstFernBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!level.getFluidState(pos).isEmpty()) {
            return false;
        }
        BlockPos below = pos.below();
        BlockState ground = level.getBlockState(below);
        return isValidSubstrate(ground) && ground.isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(
            BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighborState, net.minecraft.util.RandomSource random
    ) {
        if (direction == Direction.DOWN && !this.canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    public static boolean isValidSubstrate(BlockState ground) {
        return ground.is(Krasyrum.BLOCKMAP.get("weathered_alabaster").get())
                || ground.is(Krasyrum.BLOCKMAP.get("travertine").get())
                || ground.is(Krasyrum.BLOCKMAP.get("marble").get())
                || ground.is(Krasyrum.BLOCKMAP.get("karst_slate").get())
                || ground.is(Krasyrum.BLOCKMAP.get("karst_moss").get())
                || ground.is(Krasyrum.BLOCKMAP.get("mycelial_peat").get())
                || ground.is(Krasyrum.BLOCKMAP.get("spore_crusted_slate").get())
                || ground.is(Krasyrum.BLOCKMAP.get("volcanic_slate").get())
                || ground.is(Krasyrum.BLOCKMAP.get("thermal_silt").get())
                || ground.is(Krasyrum.BLOCKMAP.get("krasyrum_stone").get())
                || ground.is(Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get())
                || ground.is(Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get())
                || ground.is(Krasyrum.BLOCKMAP.get("crimson_forest_loam").get());
    }
}
