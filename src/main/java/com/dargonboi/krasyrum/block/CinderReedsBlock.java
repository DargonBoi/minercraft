package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.fluid.ModFluidTypes;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Heat-tolerant reed plant growing up to 3 blocks tall along the cooler outer
 * edges of boiling-water hot springs and pools.
 */
public class CinderReedsBlock extends Block {
    public static final MapCodec<CinderReedsBlock> CODEC = simpleCodec(CinderReedsBlock::new);
    public static final IntegerProperty AGE = BlockStateProperties.AGE_15;
    private static final VoxelShape SHAPE = Block.column(12.0, 0.0, 16.0);

    public CinderReedsBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.canSurvive(level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.isEmptyBlock(pos.above())) {
            int height = 1;
            while (level.getBlockState(pos.below(height)).is(this)) {
                height++;
            }
            if (height < 3) {
                int age = state.getValue(AGE);
                if (age >= 15) {
                    level.setBlockAndUpdate(pos.above(), this.defaultBlockState());
                    level.setBlock(pos, state.setValue(AGE, 0), 260);
                } else {
                    level.setBlock(pos, state.setValue(AGE, age + 1), 260);
                }
            }
        }
    }

    @Override
    protected BlockState updateShape(
            BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos,
            BlockState neighbourState, RandomSource random
    ) {
        if (!state.canSurvive(level, pos)) {
            ticks.scheduleTick(pos, this, 1);
        }
        return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        if (below.is(this)) {
            return true;
        }
        if (!isValidSubstrate(below)) {
            return false;
        }
        BlockPos groundPos = pos.below();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            FluidState fluid = level.getFluidState(groundPos.relative(dir));
            if (fluid.is(FluidTags.WATER) || fluid.getFluidType() == ModFluidTypes.BOILING_WATER_FLUID_TYPE.get()) {
                return true;
            }
        }
        return false;
    }

    public static boolean isValidSubstrate(BlockState ground) {
        return ground.is(Krasyrum.BLOCKMAP.get("krasyrum_sand").get())
                || ground.is(Krasyrum.BLOCKMAP.get("travertine").get())
                || ground.is(Krasyrum.BLOCKMAP.get("marble").get())
                || ground.is(Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get())
                || ground.is(Krasyrum.BLOCKMAP.get("rust_microbial_crust").get())
                || ground.is(Krasyrum.BLOCKMAP.get("krasyrum_stone").get())
                || ground.is(Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get())
                || ground.is(Blocks.SAND)
                || ground.is(Blocks.GRAVEL);
    }
}
