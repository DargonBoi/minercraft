package com.dargonboi.krasyrum.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Razor-sharp pointed stalactite/stalagmite tip needle supporting {@code UP}/{@code DOWN}
 * orientation and both vanilla water and boiling water fluid-logging.
 */
public class CaveSpikeBlock extends Block implements BucketPickup, LiquidBlockContainer {
    public static final MapCodec<CaveSpikeBlock> CODEC = simpleCodec(CaveSpikeBlock::new);
    public static final EnumProperty<Direction> VERTICAL_DIRECTION = BlockStateProperties.VERTICAL_DIRECTION;
    private static final VoxelShape SHAPE_UP = Block.box(4.0, 0.0, 4.0, 12.0, 15.0, 12.0);
    private static final VoxelShape SHAPE_DOWN = Block.box(4.0, 1.0, 4.0, 12.0, 16.0, 12.0);

    public CaveSpikeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(VERTICAL_DIRECTION, Direction.UP)
                .setValue(FluidLoggedSupport.FLUID, FluidLoggedSupport.SubmergedFluid.NONE));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VERTICAL_DIRECTION, FluidLoggedSupport.FLUID);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(VERTICAL_DIRECTION) == Direction.DOWN ? SHAPE_DOWN : SHAPE_UP;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction dir = context.getClickedFace().getAxis() == Direction.Axis.Y
                ? context.getClickedFace()
                : Direction.UP;
        return this.defaultBlockState()
                .setValue(VERTICAL_DIRECTION, dir)
                .setValue(FluidLoggedSupport.FLUID, FluidLoggedSupport.fromContext(context));
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction dir = state.getValue(VERTICAL_DIRECTION);
        BlockPos supportPos = pos.relative(dir.getOpposite());
        BlockState support = level.getBlockState(supportPos);
        if (support.getBlock() instanceof CaveSpikeBlock && support.getValue(VERTICAL_DIRECTION) == dir) {
            return true;
        }
        return support.isFaceSturdy(level, supportPos, dir);
    }

    @Override
    protected BlockState updateShape(
            BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random
    ) {
        if (level instanceof LevelAccessor accessor) {
            FluidLoggedSupport.tickFluidIfLogged(state, accessor, ticks, pos);
        }
        if (!state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return FluidLoggedSupport.fluidStateFor(state);
    }

    @Override
    public boolean canPlaceLiquid(@Nullable LivingEntity entity, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return FluidLoggedSupport.canPlaceLiquid(entity, level, pos, state, fluid);
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
        return FluidLoggedSupport.placeLiquid(level, pos, state, fluidState);
    }

    @Override
    public ItemStack pickupBlock(@Nullable LivingEntity entity, LevelAccessor level, BlockPos pos, BlockState state) {
        return FluidLoggedSupport.pickupBlock(entity, level, pos, state);
    }

    @Override
    public Optional<net.minecraft.sounds.SoundEvent> getPickupSound() {
        return FluidLoggedSupport.getPickupSound();
    }
}
