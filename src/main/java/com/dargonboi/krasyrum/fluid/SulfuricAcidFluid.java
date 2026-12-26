package com.dargonboi.krasyrum.fluid;

import com.dargonboi.krasyrum.util.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

/**
 * Custom flowing/source fluid for Sulfuric Acid with layered caustic mist,
 * frequent popping lime-yellow bubbles, occasional sputter droplets, and ambient sizzle.
 */
public final class SulfuricAcidFluid {

    private SulfuricAcidFluid() {
    }

    private static void animateAcidTick(Level level, BlockPos pos, FluidState fluidState, RandomSource random) {
        if (!level.getBlockState(pos.above()).isAir()) {
            return;
        }
        double x = pos.getX() + random.nextDouble();
        double surfaceH = fluidState.isSource()
                ? (0.85 + random.nextDouble() * 0.10)
                : fluidState.getHeight(level, pos);
        double y = pos.getY() + surfaceH;
        double z = pos.getZ() + random.nextDouble();

        // Layer 1: Visible translucent caustic mist drifting upward 1.5..2.5 blocks
        if (random.nextInt(7) == 0) {
            level.addParticle(ModParticles.ACID_MIST.get(),
                    x, y + 0.04, z,
                    (random.nextDouble() - 0.5) * 0.012,
                    0.018 + random.nextDouble() * 0.012,
                    (random.nextDouble() - 0.5) * 0.012);
        }

        // Layer 2: Frequent small bright lime-yellow popping acid bubbles at the surface
        if (random.nextInt(4) == 0) {
            level.addParticle(ModParticles.ACID_BUBBLE.get(),
                    x, y + 0.01, z,
                    0.0, 0.012 + random.nextDouble() * 0.010, 0.0);
        }

        // Layer 3: Occasional caustic sputter droplets + subtle ambient sizzling/bubbling audio
        if (random.nextInt(28) == 0) {
            level.addParticle(ModParticles.ACID_DROPLET.get(),
                    x, y + 0.03, z,
                    (random.nextDouble() - 0.5) * 0.04,
                    0.07 + random.nextDouble() * 0.05,
                    (random.nextDouble() - 0.5) * 0.04);
        }

        if (random.nextInt(45) == 0) {
            level.playLocalSound(
                    x, y, z,
                    random.nextBoolean() ? SoundEvents.LAVA_POP : SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT,
                    SoundSource.AMBIENT,
                    0.15F + random.nextFloat() * 0.10F,
                    1.20F + random.nextFloat() * 0.30F,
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
