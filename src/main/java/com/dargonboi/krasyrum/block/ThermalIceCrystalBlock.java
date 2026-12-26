package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.util.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 6-directional high-pressure Thermal Ice crystal cluster emitting subtle pale-cyan
 * shimmer motes and sparse low-pitched crystalline stress chimes.
 */
public class ThermalIceCrystalBlock extends AmethystClusterBlock {

    public ThermalIceCrystalBlock(float height, float width, BlockBehaviour.Properties properties) {
        super(height, width, properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(18) == 0) {
            Direction facing = state.getValue(FACING);
            double x = pos.getX() + 0.5 + facing.getStepX() * 0.22 + (random.nextDouble() - 0.5) * 0.35;
            double y = pos.getY() + 0.5 + facing.getStepY() * 0.22 + (random.nextDouble() - 0.5) * 0.35;
            double z = pos.getZ() + 0.5 + facing.getStepZ() * 0.22 + (random.nextDouble() - 0.5) * 0.35;
            level.addParticle(ModParticles.KARST_MOTE.get(),
                    x, y, z,
                    (random.nextDouble() - 0.5) * 0.005,
                    0.005 + random.nextDouble() * 0.007,
                    (random.nextDouble() - 0.5) * 0.005);
        }

        if (random.nextInt(900) == 0) {
            level.playLocalSound(
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.BLOCKS,
                    0.07F + random.nextFloat() * 0.04F,
                    0.50F + random.nextFloat() * 0.22F,
                    false
            );
        }
    }
}
