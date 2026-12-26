package com.dargonboi.krasyrum.fluid;

import com.dargonboi.krasyrum.util.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

/**
 * Custom flowing/source fluid for Sulfuric Acid with restrained surface popping
 * bubbles and soft translucent chartreuse-lime caustic mist wisps.
 */
public final class SulfuricAcidFluid {

    private SulfuricAcidFluid() {
    }

    private static void animateAcidTick(Level level, BlockPos pos, FluidState fluidState, RandomSource random) {
        if (!level.getBlockState(pos.above()).isAir()) {
            return;
        }
        double x = pos.getX() + random.nextDouble();
        double y = pos.getY() + fluidState.getHeight(level, pos);
        double z = pos.getZ() + random.nextDouble();

        // Restrained popping acid bubbles
        if (random.nextInt(16) == 0) {
            level.addParticle(ParticleTypes.BUBBLE_POP, x, y + 0.02, z, 0.0, 0.04 + random.nextDouble() * 0.03, 0.0);
        }

        // Gentle translucent caustic mist wisps (peak alpha 0.16..0.26, scale 0.18..0.32)
        if (random.nextInt(26) == 0) {
            level.addParticle(ModParticles.ACID_MIST.get(),
                    x, y + 0.05, z,
                    (random.nextDouble() - 0.5) * 0.010,
                    0.014 + random.nextDouble() * 0.010,
                    (random.nextDouble() - 0.5) * 0.010);
        }

        if (random.nextInt(90) == 0) {
            level.playLocalSound(
                    x, y, z,
                    SoundEvents.LAVA_POP,
                    SoundSource.AMBIENT,
                    0.12F + random.nextFloat() * 0.08F,
                    1.65F + random.nextFloat() * 0.30F,
                    false
            );
        }
    }

    public static class Source extends BaseFlowingFluid.Source {
        public Source(Properties properties) {
            super(properties);
        }

        @Override
        public void animateTick(Level level, BlockPos pos, FluidState fluidState, RandomSource random) {
            animateAcidTick(level, pos, fluidState, random);
        }
    }

    public static class Flowing extends BaseFlowingFluid.Flowing {
        public Flowing(Properties properties) {
            super(properties);
        }

        @Override
        public void animateTick(Level level, BlockPos pos, FluidState fluidState, RandomSource random) {
            animateAcidTick(level, pos, fluidState, random);
        }
    }
}
