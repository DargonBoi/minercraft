package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.util.ModParticles;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Mineral-encrusted tapered underwater hydrothermal chimney cap ("black smoker")
 * that vents rising bubble streams and dark smoky plumes when submerged.
 */
public class HydrothermalVentBlock extends Block implements BucketPickup, LiquidBlockContainer {
    public static final MapCodec<HydrothermalVentBlock> CODEC = simpleCodec(HydrothermalVentBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(2.0, 0.0, 2.0, 14.0, 7.0, 14.0),
            Block.box(4.0, 7.0, 4.0, 12.0, 16.0, 12.0)
    );

    public HydrothermalVentBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FluidLoggedSupport.FLUID, FluidLoggedSupport.SubmergedFluid.NONE));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FluidLoggedSupport.FLUID);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FluidLoggedSupport.FLUID, FluidLoggedSupport.fromContext(context));
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return FluidLoggedSupport.fluidStateFor(state);
    }

    @Override
    protected BlockState updateShape(
            BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighborState, RandomSource random
    ) {
        if (level instanceof LevelAccessor accessor) {
            FluidLoggedSupport.tickFluidIfLogged(state, accessor, ticks, pos);
        }
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        boolean submerged = state.getValue(FluidLoggedSupport.FLUID).isSubmerged()
                || FluidLoggedSupport.isFluidBlock(level.getFluidState(pos.above()));
        if (!submerged) {
            return;
        }

        double cx = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.22;
        double cy = pos.getY() + 1.03;
        double cz = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.22;

        // Rising underwater bubbles
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, cx, cy, cz, 0.0, 0.14 + random.nextDouble() * 0.08, 0.0);
        }
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.BUBBLE, cx, cy + 0.05, cz,
                    (random.nextDouble() - 0.5) * 0.02,
                    0.12 + random.nextDouble() * 0.08,
                    (random.nextDouble() - 0.5) * 0.02);
        }

        // Dense dark hydrothermal smoke plume rising through water
        for (int i = 0; i < 2; i++) {
            if (random.nextFloat() < 0.72F) {
                level.addParticle(ModParticles.VENT_SMOKE.get(),
                        pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.18,
                        cy + random.nextDouble() * 0.12,
                        pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.18,
                        (random.nextDouble() - 0.5) * 0.014,
                        0.055 + random.nextDouble() * 0.035,
                        (random.nextDouble() - 0.5) * 0.014);
            }
        }

        if (random.nextInt(70) == 0) {
            level.playLocalSound(cx, cy, cz, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS,
                    0.28F + random.nextFloat() * 0.12F, 0.55F + random.nextFloat() * 0.2F, false);
        }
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
