package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.Krasyrum;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Low carpet-like geothermal moss thriving on damp stone, travertine, sand,
 * and microbial crusts around hot springs.
 */
public class SteamMossBlock extends Block {
    public static final MapCodec<SteamMossBlock> CODEC = simpleCodec(SteamMossBlock::new);
    private static final VoxelShape SHAPE = Block.column(16.0, 0.0, 2.0);

    public SteamMossBlock(Properties properties) {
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
        BlockPos below = pos.below();
        BlockState ground = level.getBlockState(below);
        if (!ground.isFaceSturdy(level, below, Direction.UP)) {
            return false;
        }
        return isValidSubstrate(ground);
    }

    public static boolean isValidSubstrate(BlockState ground) {
        return ground.is(Krasyrum.BLOCKMAP.get("krasyrum_sand").get())
                || ground.is(Krasyrum.BLOCKMAP.get("thermal_silt").get())
                || ground.is(Krasyrum.BLOCKMAP.get("travertine").get())
                || ground.is(Krasyrum.BLOCKMAP.get("marble").get())
                || ground.is(Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get())
                || ground.is(Krasyrum.BLOCKMAP.get("rust_microbial_crust").get())
                || ground.is(Krasyrum.BLOCKMAP.get("krasyrum_stone").get())
                || ground.is(Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get())
                || ground.is(Krasyrum.BLOCKMAP.get("withered_overgrown_reibedite").get())
                || ground.is(Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get())
                || ground.is(Krasyrum.BLOCKMAP.get("mycelial_peat").get())
                || ground.is(Krasyrum.BLOCKMAP.get("spore_crusted_slate").get())
                || ground.is(Krasyrum.BLOCKMAP.get("volcanic_slate").get())
                || ground.is(Krasyrum.BLOCKMAP.get("crimson_forest_loam").get())
                || ground.is(Krasyrum.BLOCKMAP.get("calcified_log").get())
                || ground.is(BlockTags.LOGS);
    }

    @Override
    protected BlockState updateShape(
            BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos,
            BlockState neighbourState, RandomSource random
    ) {
        return !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
    }
}
