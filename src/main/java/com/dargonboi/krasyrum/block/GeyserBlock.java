package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.fluid.ModFluidTypes;
import com.dargonboi.krasyrum.util.ModParticles;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Geothermal geyser block modeled after Potent Sulfur geysers:
 * scales eruption height, duration, and vertical launch impulse with the water
 * depth above it, erupts continuously when placed directly over lava, and emits
 * layered poof, plume, and lingering steam-mist particles.
 */
public class GeyserBlock extends Block {
    public static final MapCodec<GeyserBlock> CODEC = simpleCodec(GeyserBlock::new);
    public static final BooleanProperty ERUPTING = BooleanProperty.create("erupting");
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    private static final int MAX_DEPTH_SCAN = 8;
    private static final int MIN_COOLDOWN_TICKS = 70;
    private static final int COOLDOWN_JITTER_TICKS = 90;

    public GeyserBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(ERUPTING, false)
                .setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ERUPTING, POWERED);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide() && !oldState.is(state.getBlock())) {
            level.scheduleTick(pos, this, 30 + level.getRandom().nextInt(60));
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.isClientSide()) {
            return;
        }
        boolean hasSignal = level.hasNeighborSignal(pos);
        if (hasSignal != state.getValue(POWERED)) {
            BlockState updated = state.setValue(POWERED, hasSignal);
            level.setBlock(pos, updated, 2);
            if (hasSignal && !updated.getValue(ERUPTING) && level instanceof ServerLevel serverLevel) {
                triggerEruption(updated, serverLevel, pos);
            }
        }
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level instanceof ServerLevel serverLevel && !state.getValue(ERUPTING)) {
            triggerEruption(state, serverLevel, pos);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean overLava = isOverLava(level, pos);
        if (state.getValue(ERUPTING)) {
            if (overLava) {
                // Continuous rapid geyser cycling when sitting over lava
                level.setBlock(pos, state.setValue(ERUPTING, false), 3);
                level.scheduleTick(pos, this, 6);
            } else {
                level.setBlock(pos, state.setValue(ERUPTING, false), 3);
                level.scheduleTick(pos, this, MIN_COOLDOWN_TICKS + random.nextInt(COOLDOWN_JITTER_TICKS));
            }
        } else {
            triggerEruption(state, level, pos);
        }
    }

    private void triggerEruption(BlockState state, ServerLevel level, BlockPos pos) {
        int fluidDepth = getFluidDepthAbove(level, pos);
        boolean overLava = isOverLava(level, pos);

        int durationTicks = overLava ? 28 : Math.min(56, 16 + fluidDepth * 5);
        double plumeReach = (overLava ? 3.5 : 2.2) + fluidDepth * 1.15;
        double launchVelocity = Math.min(1.48, (overLava ? 0.95 : 0.72) + fluidDepth * 0.11);

        level.setBlock(pos, state.setValue(ERUPTING, true), 3);
        level.scheduleTick(pos, this, durationTicks);

        AABB plumeBox = new AABB(
                pos.getX() - 0.35, pos.getY() + 0.5, pos.getZ() - 0.35,
                pos.getX() + 1.35, pos.getY() + 1.0 + plumeReach, pos.getZ() + 1.35
        );
        List<Entity> entities = level.getEntities(null, plumeBox);
        for (Entity entity : entities) {
            Vec3 motion = entity.getDeltaMovement();
            entity.setDeltaMovement(motion.x, Math.max(motion.y, launchVelocity), motion.z);
            entity.hurtMarked = true;
            entity.resetFallDistance();
        }

        double cx = pos.getX() + 0.5;
        double surfaceY = pos.getY() + Math.max(1.05, fluidDepth + 0.15);
        double cz = pos.getZ() + 0.5;

        // Layered server particles: surface poof + vertical plume + lingering mist
        level.sendParticles(ModParticles.GEYSER_POOF.get(), cx, surfaceY, cz, 8, 0.35, 0.1, 0.35, 0.04);
        int plumeSteps = Math.max(3, (int) Math.round(plumeReach * 1.5));
        for (int i = 0; i < plumeSteps; i++) {
            double py = pos.getY() + 1.05 + (plumeReach * i / plumeSteps);
            level.sendParticles(ModParticles.GEYSER_PLUME.get(), cx, py, cz, 2, 0.15, 0.12, 0.15, 0.06);
        }
        level.sendParticles(ModParticles.STEAM_MIST.get(), cx, surfaceY + 0.5, cz, 6, 0.45, 0.35, 0.45, 0.02);

        if (fluidDepth > 0) {
            level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, cx, pos.getY() + 1.05, cz,
                    10 + fluidDepth * 4, 0.25, Math.min(2.5, fluidDepth * 0.5), 0.25, 0.12);
        }

        level.playSound(null, pos, SoundEvents.BREEZE_SHOOT, SoundSource.BLOCKS, 0.6F, 0.72F + level.getRandom().nextFloat() * 0.2F);
        level.playSound(null, pos, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.55F, 0.9F + level.getRandom().nextFloat() * 0.2F);
        level.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.45F, 0.85F);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int fluidDepth = getFluidDepthAbove(level, pos);
        double cx = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.3;
        double baseY = pos.getY() + 1.02;
        double surfaceY = pos.getY() + Math.max(1.05, fluidDepth + 0.12);
        double cz = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.3;

        if (state.getValue(ERUPTING)) {
            if (fluidDepth > 0) {
                level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, cx, baseY, cz, 0.0, 0.32 + fluidDepth * 0.05, 0.0);
                level.addParticle(ModParticles.GEYSER_POOF.get(), cx, surfaceY, cz,
                        (random.nextDouble() - 0.5) * 0.08, 0.05, (random.nextDouble() - 0.5) * 0.08);
            }
            level.addParticle(ModParticles.GEYSER_PLUME.get(), cx, surfaceY, cz,
                    (random.nextDouble() - 0.5) * 0.03, 0.24 + fluidDepth * 0.05, (random.nextDouble() - 0.5) * 0.03);
            if (random.nextInt(2) == 0) {
                level.addParticle(ModParticles.STEAM_MIST.get(), cx, surfaceY + 0.3, cz,
                        (random.nextDouble() - 0.5) * 0.03, 0.06, (random.nextDouble() - 0.5) * 0.03);
            }
            return;
        }

        if (fluidDepth > 0 && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, cx, baseY, cz, 0.0, 0.12, 0.0);
            if (random.nextInt(3) == 0) {
                level.addParticle(ModParticles.STEAM_MIST.get(), cx, surfaceY, cz, 0.0, 0.03, 0.0);
            }
        } else if (fluidDepth == 0 && random.nextInt(4) == 0) {
            level.addParticle(ModParticles.STEAM_MIST.get(), cx, baseY, cz, 0.0, 0.025, 0.0);
        }
    }

    private static int getFluidDepthAbove(Level level, BlockPos pos) {
        int depth = 0;
        for (int i = 1; i <= MAX_DEPTH_SCAN; i++) {
            FluidState aboveFluid = level.getFluidState(pos.above(i));
            if (isGeyserFluid(aboveFluid)) {
                depth++;
            } else {
                break;
            }
        }
        return depth;
    }

    private static boolean isGeyserFluid(FluidState fluidState) {
        return fluidState.is(FluidTags.WATER)
                || fluidState.getFluidType() == ModFluidTypes.BOILING_WATER_FLUID_TYPE.get();
    }

    private static boolean isOverLava(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(Blocks.LAVA) || below.getFluidState().is(FluidTags.LAVA);
    }
}
