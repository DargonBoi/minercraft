package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.fluid.ModFluidTypes;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Heat-tolerant reed plant growing up to 3 blocks tall along the cooler outer
 * banks and damp marsh lobes of boiling-water hot springs and pools.
 * Uses {@code TIP} to seamlessly switch between full-height connected stem
 * segments and tapered ember-tipped tops.
 */
public class CinderReedsBlock extends Block {
    public static final MapCodec<CinderReedsBlock> CODEC = simpleCodec(CinderReedsBlock::new);
    public static final IntegerProperty AGE = BlockStateProperties.AGE_15;
    public static final BooleanProperty TIP = BooleanProperty.create("tip");
    private static final VoxelShape SHAPE = Block.column(12.0, 0.0, 16.0);
    private static final int MOISTURE_RADIUS = 3;

    public CinderReedsBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(AGE, 0)
                .setValue(TIP, true));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, TIP);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean hasAbove = context.getLevel().getBlockState(context.getClickedPos().above()).is(this);
        return this.defaultBlockState().setValue(TIP, !hasAbove);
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
                    level.setBlockAndUpdate(pos.above(), this.defaultBlockState().setValue(TIP, true));
                    level.setBlock(pos, state.setValue(AGE, 0).setValue(TIP, false), 260);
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
        boolean hasReedAbove = level.getBlockState(pos.above()).is(this);
        BlockState base = super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
        return base.is(this) ? base.setValue(TIP, !hasReedAbove) : base;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!level.getFluidState(pos).isEmpty()) {
            return false;
        }
        BlockState below = level.getBlockState(pos.below());
        if (below.is(this)) {
            return true;
        }
        if (!isValidSubstrate(below)) {
            return false;
        }
        BlockPos groundPos = pos.below();
        for (int dx = -MOISTURE_RADIUS; dx <= MOISTURE_RADIUS; dx++) {
            for (int dz = -MOISTURE_RADIUS; dz <= MOISTURE_RADIUS; dz++) {
                if (dx * dx + dz * dz > MOISTURE_RADIUS * MOISTURE_RADIUS + 1) {
                    continue;
                }
                for (int dy = -1; dy <= 0; dy++) {
                    FluidState fluid = level.getFluidState(groundPos.offset(dx, dy, dz));
                    if (fluid.is(FluidTags.WATER) || fluid.getFluidType() == ModFluidTypes.BOILING_WATER_FLUID_TYPE.get()) {
                        return true;
                    }
                }
            }
        }
        return false;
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
                || ground.is(Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get())
                || ground.is(Krasyrum.BLOCKMAP.get("mycelial_peat").get())
                || ground.is(Krasyrum.BLOCKMAP.get("spore_crusted_slate").get())
                || ground.is(Krasyrum.BLOCKMAP.get("volcanic_slate").get())
                || ground.is(Krasyrum.BLOCKMAP.get("crimson_forest_loam").get())
                || ground.is(Blocks.SAND)
                || ground.is(Blocks.GRAVEL);
    }
}
