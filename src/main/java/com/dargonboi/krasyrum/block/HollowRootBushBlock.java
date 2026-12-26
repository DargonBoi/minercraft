package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.datagen.ModBlockTagsProvider;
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
 * Gnarled subterranean root-bush (light level 4) that grows on BOTH cavern soils/moss
 * AND directly atop root/log/bark blocks ({@code #minecraft:logs} / {@code #krasyrum:root_blocks}).
 */
public class HollowRootBushBlock extends Block {
    public static final MapCodec<HollowRootBushBlock> CODEC = simpleCodec(HollowRootBushBlock::new);
    private static final VoxelShape SHAPE = Block.column(12.0, 0.0, 14.0);

    public HollowRootBushBlock(Properties properties) {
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
            BlockState neighborState, RandomSource random
    ) {
        if (direction == Direction.DOWN && !this.canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    public static boolean isValidSubstrate(BlockState ground) {
        if (ground.is(BlockTags.LOGS) || ground.is(ModBlockTagsProvider.ROOT_BLOCKS)
                || ground.is(BlockTags.DIRT) || ground.is(BlockTags.MOSS_REPLACEABLE)) {
            return true;
        }
        return ground.is(Krasyrum.BLOCKMAP.get("mycelial_root_soil").get())
                || ground.is(Krasyrum.BLOCKMAP.get("crimson_forest_loam").get())
                || ground.is(Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get())
                || ground.is(Krasyrum.BLOCKMAP.get("karst_moss").get())
                || ground.is(Krasyrum.BLOCKMAP.get("mycelial_peat").get())
                || ground.is(Krasyrum.BLOCKMAP.get("amber_polypore_cap").get());
    }
}
