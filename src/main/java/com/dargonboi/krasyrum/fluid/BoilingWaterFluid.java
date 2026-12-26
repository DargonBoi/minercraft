package com.dargonboi.krasyrum.fluid;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

/**
 * Custom flowing/source fluid implementation for Boiling Water, adding lively
 * surface bubbles, droplet splashes, translucent steam mist, and snow/ice melting.
 */
public final class BoilingWaterFluid {

    private BoilingWaterFluid() {
    }

    private static void animateBoilingTick(Level level, BlockPos pos, FluidState fluidState, RandomSource random) {
        BlockPos above = pos.above();
        if (level.getBlockState(above).isAir()) {
            double x = pos.getX() + random.nextDouble();
            double y = pos.getY() + fluidState.getHeight(level, pos);
            double z = pos.getZ() + random.nextDouble();

            // Occasional crisp rising & popping surface bubbles
            if (random.nextInt(10) == 0) {
                level.addParticle(ParticleTypes.BUBBLE_POP, x, y + 0.02, z, 0.0, 0.05 + random.nextDouble() * 0.04, 0.0);
                level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, x, Math.max(pos.getY() + 0.1, y - 0.18), z, 0.0, 0.06, 0.0);
            }

            // Rich translucent rising steam plumes over active boiling pools
            if (random.nextInt(7) == 0) {
                level.addParticle(ModParticles.STEAM_MIST.get(),
                        x, y + 0.06, z,
                        (random.nextDouble() - 0.5) * 0.010,
                        0.032 + random.nextDouble() * 0.018,
                        (random.nextDouble() - 0.5) * 0.010);
            }

            // Occasional popping water-droplet splashes + simmering sound
            if (random.nextInt(22) == 0) {
                level.addParticle(ParticleTypes.SPLASH, x, y + 0.03, z,
                        (random.nextDouble() - 0.5) * 0.05,
                        0.11 + random.nextDouble() * 0.06,
                        (random.nextDouble() - 0.5) * 0.05);
                if (random.nextInt(5) == 0) {
                    level.playLocalSound(
                            x, y, z,
                            SoundEvents.LAVA_POP,
                            SoundSource.AMBIENT,
                            0.18F + random.nextFloat() * 0.12F,
                            1.35F + random.nextFloat() * 0.35F,
                            false
                    );
                }
            }

            if (random.nextInt(120) == 0) {
                level.playLocalSound(
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT,
                        SoundSource.AMBIENT,
                        0.2F + random.nextFloat() * 0.15F,
                        0.95F + random.nextFloat() * 0.15F,
                        false
                );
            }
        } else {
            boolean overMagma = level.getBlockState(pos.below()).is(Krasyrum.BLOCKMAP.get("krasyrum_magma").get())
                    || level.getBlockState(pos.below(2)).is(Krasyrum.BLOCKMAP.get("krasyrum_magma").get());
            if (overMagma && random.nextInt(3) == 0) {
                level.addParticle(
                        ParticleTypes.BUBBLE_COLUMN_UP,
                        pos.getX() + random.nextDouble(),
                        pos.getY() + random.nextDouble() * 0.4,
                        pos.getZ() + random.nextDouble(),
                        0.0, 0.14 + random.nextDouble() * 0.08, 0.0
                );
                if (random.nextInt(3) == 0) {
                    level.addParticle(
                            ParticleTypes.BUBBLE,
                            pos.getX() + random.nextDouble(),
                            pos.getY() + random.nextDouble() * 0.6,
                            pos.getZ() + random.nextDouble(),
                            (random.nextDouble() - 0.5) * 0.02,
                            0.10,
                            (random.nextDouble() - 0.5) * 0.02
                    );
                }
            } else if (random.nextInt(32) == 0) {
                level.addParticle(
                        ParticleTypes.BUBBLE,
                        pos.getX() + random.nextDouble(),
                        pos.getY() + random.nextDouble() * 0.85,
                        pos.getZ() + random.nextDouble(),
                        0.0, 0.05, 0.0
                );
            }
        }
    }

    private static void meltNearbySnowAndIce(ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos target = pos.offset(
                random.nextInt(5) - 2,
                random.nextInt(3) - 1,
                random.nextInt(5) - 2
        );
        BlockState state = level.getBlockState(target);
        boolean vaporizes = level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, target);

        BlockState replacement = null;
        if (state.is(Blocks.SNOW)) {
            replacement = Blocks.AIR.defaultBlockState();
        } else if (state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE)) {
            replacement = vaporizes ? Blocks.AIR.defaultBlockState() : Blocks.WATER.defaultBlockState();
        }

        if (replacement != null) {
            level.setBlockAndUpdate(target, replacement);
            level.sendParticles(ModParticles.STEAM_MIST.get(),
                    target.getX() + 0.5, target.getY() + 0.8, target.getZ() + 0.5,
                    5, 0.25, 0.15, 0.25, 0.02);
            level.playSound(null, target, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS,
                    0.25F, 1.8F + random.nextFloat() * 0.4F);
        }
    }

    public static class Source extends BaseFlowingFluid.Source {
        public Source(Properties properties) {
            super(properties);
        }

        @Override
        public void animateTick(Level level, BlockPos pos, FluidState fluidState, RandomSource random) {
            animateBoilingTick(level, pos, fluidState, random);
        }

        @Override
        protected boolean isRandomlyTicking() {
            return true;
        }

        @Override
        protected void randomTick(ServerLevel level, BlockPos pos, FluidState fluidState, RandomSource random) {
            meltNearbySnowAndIce(level, pos, random);
        }
    }

    public static class Flowing extends BaseFlowingFluid.Flowing {
        public Flowing(Properties properties) {
            super(properties);
        }

        @Override
        public void animateTick(Level level, BlockPos pos, FluidState fluidState, RandomSource random) {
            animateBoilingTick(level, pos, fluidState, random);
        }

        @Override
        protected boolean isRandomlyTicking() {
            return true;
        }

        @Override
        protected void randomTick(ServerLevel level, BlockPos pos, FluidState fluidState, RandomSource random) {
            meltNearbySnowAndIce(level, pos, random);
        }
    }
}
