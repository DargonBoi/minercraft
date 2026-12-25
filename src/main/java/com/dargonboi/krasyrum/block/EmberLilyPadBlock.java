package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.util.ModParticles;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Dusk lily pad crowned with a glowing amber-coral lotus bud that emits occasional
 * slow-drifting golden firefly sparks and faint water-skimming mist wisps.
 */
public class EmberLilyPadBlock extends DuskLilyPadBlock {
    public static final MapCodec<EmberLilyPadBlock> CODEC = simpleCodec(EmberLilyPadBlock::new);

    public EmberLilyPadBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends DuskLilyPadBlock> codec() {
        return CODEC;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < 0.03F) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.7;
            double y = pos.getY() + 0.14 + random.nextDouble() * 0.24;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.7;
            level.addParticle(ModParticles.FOREST_FIREFLY.get(), x, y, z,
                    (random.nextDouble() - 0.5) * 0.006,
                    0.002 + random.nextDouble() * 0.003,
                    (random.nextDouble() - 0.5) * 0.006);
        }
        if (random.nextFloat() < 0.02F) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.75;
            double y = pos.getY() + 0.06 + random.nextDouble() * 0.06;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.75;
            level.addParticle(ModParticles.POND_MIST.get(), x, y, z,
                    (random.nextDouble() - 0.5) * 0.008,
                    0.007,
                    (random.nextDouble() - 0.5) * 0.008);
        }
    }
}
