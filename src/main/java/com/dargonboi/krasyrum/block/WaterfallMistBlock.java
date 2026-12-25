package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.util.ModParticles;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Wet travertine bed block placed beneath cavern waterfalls to emit subtle
 * drifting splash mist where cascading water strikes the mirror pool.
 */
public class WaterfallMistBlock extends Block {
    public static final MapCodec<WaterfallMistBlock> CODEC = simpleCodec(WaterfallMistBlock::new);

    public WaterfallMistBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        BlockPos above = pos.above();
        if (!level.getFluidState(above).is(FluidTags.WATER)) {
            return;
        }
        // Scan up 1–2 blocks to emit right above the mirror pool surface
        BlockPos surfaceAir = above.above();
        if (!level.isEmptyBlock(surfaceAir)) {
            surfaceAir = surfaceAir.above();
        }
        if (!level.isEmptyBlock(surfaceAir)) {
            return;
        }
        if (random.nextInt(2) == 0) {
            double x = surfaceAir.getX() + 0.5 + (random.nextDouble() - 0.5) * 1.4;
            double y = surfaceAir.getY() + 0.08 + random.nextDouble() * 0.35;
            double z = surfaceAir.getZ() + 0.5 + (random.nextDouble() - 0.5) * 1.4;
            level.addParticle(ModParticles.STEAM_MIST.get(), x, y, z,
                    (random.nextDouble() - 0.5) * 0.025,
                    0.015 + random.nextDouble() * 0.018,
                    (random.nextDouble() - 0.5) * 0.025);
        }
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.SPLASH,
                    surfaceAir.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.9,
                    surfaceAir.getY() + 0.05,
                    surfaceAir.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.9,
                    0.0, 0.06, 0.0);
        }
    }
}
