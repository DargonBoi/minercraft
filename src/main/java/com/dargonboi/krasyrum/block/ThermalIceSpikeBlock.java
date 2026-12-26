package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.datagen.ModBlockTagsProvider;
import com.dargonboi.krasyrum.util.ModParticles;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Variable-length (1–7+ block) high-pressure Thermal Ice spike modeled on vanilla
 * {@code PointedDripstoneBlock}, supporting {@code TIP}, {@code TIP_MERGE}, {@code FRUSTUM},
 * {@code MIDDLE}, and {@code BASE} thicknesses, fluid-logging, scalding condensation drips,
 * and sparse high-pressure audio cues.
 */
public class ThermalIceSpikeBlock extends Block implements BucketPickup, LiquidBlockContainer {
    public static final MapCodec<ThermalIceSpikeBlock> CODEC = simpleCodec(ThermalIceSpikeBlock::new);
    public static final EnumProperty<Direction> VERTICAL_DIRECTION = BlockStateProperties.VERTICAL_DIRECTION;
    public static final EnumProperty<DripstoneThickness> THICKNESS = BlockStateProperties.DRIPSTONE_THICKNESS;

    private static final VoxelShape SHAPE_TIP_UP = Block.box(5.0, 0.0, 5.0, 11.0, 14.0, 11.0);
    private static final VoxelShape SHAPE_TIP_DOWN = Block.box(5.0, 2.0, 5.0, 11.0, 16.0, 11.0);
    private static final VoxelShape SHAPE_TIP_MERGE = Block.box(4.0, 0.0, 4.0, 12.0, 16.0, 12.0);
    private static final VoxelShape SHAPE_FRUSTUM = Block.box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0);
    private static final VoxelShape SHAPE_MIDDLE = Block.box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);
    private static final VoxelShape SHAPE_BASE = Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);

    public ThermalIceSpikeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(VERTICAL_DIRECTION, Direction.UP)
                .setValue(THICKNESS, DripstoneThickness.TIP)
                .setValue(FluidLoggedSupport.FLUID, FluidLoggedSupport.SubmergedFluid.NONE));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VERTICAL_DIRECTION, THICKNESS, FluidLoggedSupport.FLUID);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        DripstoneThickness thickness = state.getValue(THICKNESS);
        return switch (thickness) {
            case TIP -> state.getValue(VERTICAL_DIRECTION) == Direction.DOWN ? SHAPE_TIP_DOWN : SHAPE_TIP_UP;
            case TIP_MERGE -> SHAPE_TIP_MERGE;
            case FRUSTUM -> SHAPE_FRUSTUM;
            case MIDDLE -> SHAPE_MIDDLE;
            case BASE -> SHAPE_BASE;
        };
    }

    private boolean isValidBaseBlock(BlockState support, LevelReader level, BlockPos supportPos, Direction growDir) {
        if (support.is(ModBlockTagsProvider.THERMAL_ICE)) {
            return true;
        }
        if (support.is(Krasyrum.BLOCKMAP.get("frost_crusted_slate").get())
                || support.is(Krasyrum.BLOCKMAP.get("volcanic_slate").get())
                || support.is(Krasyrum.BLOCKMAP.get("krasyrum_stone").get())) {
            return true;
        }
        return support.isFaceSturdy(level, supportPos, growDir);
    }

    private boolean isSpikeWithDirection(BlockState state, Direction dir) {
        return state.is(this) && state.getValue(VERTICAL_DIRECTION) == dir;
    }

    private DripstoneThickness calculateThickness(LevelReader level, BlockPos pos, Direction dir, boolean isTipMerge) {
        Direction opposite = dir.getOpposite();
        BlockState nextState = level.getBlockState(pos.relative(dir));
        if (isSpikeWithDirection(nextState, opposite)) {
            return !isTipMerge && nextState.getValue(THICKNESS) != DripstoneThickness.TIP_MERGE
                    ? DripstoneThickness.TIP
                    : DripstoneThickness.TIP_MERGE;
        } else if (!isSpikeWithDirection(nextState, dir)) {
            return DripstoneThickness.TIP;
        } else {
            DripstoneThickness nextThickness = nextState.getValue(THICKNESS);
            if (nextThickness != DripstoneThickness.TIP && nextThickness != DripstoneThickness.TIP_MERGE) {
                BlockState backState = level.getBlockState(pos.relative(opposite));
                return !isSpikeWithDirection(backState, dir) ? DripstoneThickness.BASE : DripstoneThickness.MIDDLE;
            } else {
                return DripstoneThickness.FRUSTUM;
            }
        }
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        LevelAccessor level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction opposite = context.getNearestLookingVerticalDirection().getOpposite();
        Direction growDir = calculateTipDirection(level, pos, opposite);
        if (growDir == null) {
            return null;
        }
        boolean merge = !context.isSecondaryUseActive();
        DripstoneThickness thickness = calculateThickness(level, pos, growDir, merge);
        return thickness == null ? null : this.defaultBlockState()
                .setValue(VERTICAL_DIRECTION, growDir)
                .setValue(THICKNESS, thickness)
                .setValue(FluidLoggedSupport.FLUID, FluidLoggedSupport.fromContext(context));
    }

    private @Nullable Direction calculateTipDirection(LevelReader level, BlockPos pos, Direction preferred) {
        if (canAttach(level, pos, preferred)) {
            return preferred;
        }
        Direction other = preferred.getOpposite();
        return canAttach(level, pos, other) ? other : null;
    }

    private boolean canAttach(LevelReader level, BlockPos pos, Direction dir) {
        BlockPos supportPos = pos.relative(dir.getOpposite());
        BlockState support = level.getBlockState(supportPos);
        return isSpikeWithDirection(support, dir) || isValidBaseBlock(support, level, supportPos, dir);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canAttach(level, pos, state.getValue(VERTICAL_DIRECTION));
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
        if (direction.getAxis() != Direction.Axis.Y) {
            return state;
        }
        Direction growDir = state.getValue(VERTICAL_DIRECTION);
        if (direction == growDir && isSpikeWithDirection(neighborState, growDir.getOpposite())) {
            return state.setValue(THICKNESS, DripstoneThickness.TIP_MERGE);
        }
        boolean isMerge = state.getValue(THICKNESS) == DripstoneThickness.TIP_MERGE;
        return state.setValue(THICKNESS, calculateThickness(level, pos, growDir, isMerge));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Direction dir = state.getValue(VERTICAL_DIRECTION);
        DripstoneThickness thickness = state.getValue(THICKNESS);

        if (dir == Direction.DOWN && thickness == DripstoneThickness.TIP && level.getBlockState(pos.below()).isAir()) {
            // Scalding condensation drips falling from downward tips
            if (random.nextFloat() < 0.085F) {
                double dx = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.14;
                double dy = pos.getY() + 0.12;
                double dz = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.14;
                level.addParticle(ParticleTypes.DRIPPING_WATER, dx, dy, dz, 0.0, 0.0, 0.0);
            }

            // Tiny wisp of steam near heat sources
            boolean nearHeat = ThermalIceBlock.isNearHeatSource(level, pos)
                    || ThermalIceBlock.isNearHeatSource(level, pos.below())
                    || ThermalIceBlock.isNearHeatSource(level, pos.above());
            if (nearHeat && random.nextInt(14) == 0) {
                level.addParticle(ModParticles.STEAM_MIST.get(),
                        pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5,
                        (random.nextDouble() - 0.5) * 0.008,
                        0.016 + random.nextDouble() * 0.010,
                        (random.nextDouble() - 0.5) * 0.008);
            }

            // Rare quiet steam hiss or drip
            if (random.nextInt(nearHeat ? 260 : 800) == 0) {
                level.playLocalSound(
                        pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5,
                        nearHeat ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.POINTED_DRIPSTONE_DRIP_WATER,
                        SoundSource.BLOCKS,
                        0.07F + random.nextFloat() * 0.04F,
                        nearHeat ? (1.75F + random.nextFloat() * 0.25F) : (0.95F + random.nextFloat() * 0.15F),
                        false
                );
            }
        }

        // Very sparse low-pitched stress crack on longer spikes
        if (random.nextInt(1600) == 0) {
            level.playLocalSound(
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    random.nextBoolean() ? SoundEvents.GLASS_HIT : SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.BLOCKS,
                    0.07F + random.nextFloat() * 0.04F,
                    0.44F + random.nextFloat() * 0.20F,
                    false
            );
        }
    }

    /**
     * Worldgen helper that grows a variable-length {@code thermal_ice_spike} column in
     * {@code growthDir} ({@code UP} or {@code DOWN}), strictly guarded by
     * {@link FeatureHelper#isInsideWriteBounds}. When {@code allowMerge} is true and the
     * tip meets an opposite {@code thermal_ice_spike}, both fuse into {@code TIP_MERGE}.
     */
    public static int placeSpikeColumn(
            WorldGenLevel level,
            BlockPos startAirPos,
            Direction growthDir,
            int desiredLength,
            boolean allowMerge
    ) {
        if (desiredLength <= 0 || !FeatureHelper.isInsideWriteBounds(level, startAirPos)) {
            return 0;
        }
        Block spikeBlock = Krasyrum.BLOCKMAP.get("thermal_ice_spike").get();
        BlockPos supportPos = startAirPos.relative(growthDir.getOpposite());
        if (!FeatureHelper.isInsideWriteBounds(level, supportPos)) {
            return 0;
        }
        BlockState support = level.getBlockState(supportPos);
        // Require a solid full block anchor (never air, fluid, or another spike block)
        if (support.isAir() || !support.getFluidState().isEmpty() || support.is(spikeBlock)) {
            return 0;
        }
        if (!support.isFaceSturdy(level, supportPos, growthDir)
                && !(support.is(ModBlockTagsProvider.THERMAL_ICE) && support.isSolid())) {
            return 0;
        }

        int actualLen = 0;
        boolean merged = false;
        BlockPos mergeNeighborPos = null;
        for (int i = 0; i < desiredLength; i++) {
            BlockPos p = startAirPos.relative(growthDir, i);
            if (!FeatureHelper.isInsideWriteBounds(level, p)) {
                break;
            }
            BlockState cur = level.getBlockState(p);
            if (cur.isAir() && cur.getFluidState().isEmpty()) {
                actualLen++;
            } else if (allowMerge && cur.is(spikeBlock) && cur.getValue(VERTICAL_DIRECTION) == growthDir.getOpposite()) {
                merged = true;
                mergeNeighborPos = p;
                break;
            } else {
                break;
            }
        }
        if (actualLen == 0) {
            return 0;
        }

        // Also check one block past tip for natural tip-to-tip fusion
        if (!merged && allowMerge) {
            BlockPos beyond = startAirPos.relative(growthDir, actualLen);
            if (FeatureHelper.isInsideWriteBounds(level, beyond)) {
                BlockState bState = level.getBlockState(beyond);
                if (bState.is(spikeBlock) && bState.getValue(VERTICAL_DIRECTION) == growthDir.getOpposite()) {
                    merged = true;
                    mergeNeighborPos = beyond;
                }
            }
        }

        for (int i = 0; i < actualLen; i++) {
            BlockPos p = startAirPos.relative(growthDir, i);
            int distFromTip = actualLen - 1 - i;
            DripstoneThickness th;
            if (distFromTip == 0) {
                th = merged ? DripstoneThickness.TIP_MERGE : DripstoneThickness.TIP;
            } else if (distFromTip == 1) {
                th = DripstoneThickness.FRUSTUM;
            } else if (i == 0) {
                th = DripstoneThickness.BASE;
            } else {
                th = DripstoneThickness.MIDDLE;
            }
            FeatureHelper.setBlockSafe(level, p, spikeBlock.defaultBlockState()
                    .setValue(VERTICAL_DIRECTION, growthDir)
                    .setValue(THICKNESS, th)
                    .setValue(FluidLoggedSupport.FLUID, FluidLoggedSupport.SubmergedFluid.NONE));
        }

        if (merged && mergeNeighborPos != null && FeatureHelper.isInsideWriteBounds(level, mergeNeighborPos)) {
            BlockState existing = level.getBlockState(mergeNeighborPos);
            if (existing.is(spikeBlock)) {
                FeatureHelper.setBlockSafe(level, mergeNeighborPos,
                        existing.setValue(THICKNESS, DripstoneThickness.TIP_MERGE));
            }
        }
        return actualLen;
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
