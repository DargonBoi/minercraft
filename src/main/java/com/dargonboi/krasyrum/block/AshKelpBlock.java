package com.dargonboi.krasyrum.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * 1-4 block tall submerged ash-olive kelp with pixel-aligned stem and tip
 * textures locked vertically via {@code OffsetType.XZ}.
 */
public class AshKelpBlock extends Block implements BucketPickup, LiquidBlockContainer {
    public static final MapCodec<AshKelpBlock> CODEC = simpleCodec(AshKelpBlock::new);
    public static final BooleanProperty TIP = BooleanProperty.create("tip");
    private static final VoxelShape SHAPE = Block.column(12.0, 0.0, 16.0);

    public AshKelpBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FluidLoggedSupport.FLUID, FluidLoggedSupport.SubmergedFluid.NONE)
                .setValue(TIP, true));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FluidLoggedSupport.FLUID, TIP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidLoggedSupport.SubmergedFluid fluid = FluidLoggedSupport.fromContext(context);
        if (!fluid.isSubmerged()) {
            return null;
        }
        boolean hasAbove = context.getLevel().getBlockState(context.getClickedPos().above()).is(this);
        return this.defaultBlockState()
                .setValue(FluidLoggedSupport.FLUID, fluid)
                .setValue(TIP, !hasAbove);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return FluidLoggedSupport.fluidStateFor(state);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!state.getValue(FluidLoggedSupport.FLUID).isSubmerged()) {
            return false;
        }
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        return belowState.is(this) || belowState.isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(
            BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighborState, RandomSource random
    ) {
        if (!state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (level instanceof LevelAccessor accessor) {
            FluidLoggedSupport.tickFluidIfLogged(state, accessor, ticks, pos);
        }
        boolean hasKelpAbove = level.getBlockState(pos.above()).is(this);
        BlockState base = super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
        return base.is(this) ? base.setValue(TIP, !hasKelpAbove) : base;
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
    public Optional<SoundEvent> getPickupSound() {
        return FluidLoggedSupport.getPickupSound();
    }
}
