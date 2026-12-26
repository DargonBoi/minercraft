package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.util.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 6-directional glowing coral / sea-fan bracket (light level 9) that attaches to solid
 * faces both underwater in cenote basins and on damp cavern walls, pillars, and ceilings.
 */
public class BioluminescentFanBlock extends AmethystClusterBlock {

    public BioluminescentFanBlock(float height, float width, BlockBehaviour.Properties properties) {
        super(height, width, properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(22) == 0) {
            Direction facing = state.getValue(FACING);
            level.addParticle(ModParticles.KARST_MOTE.get(),
                    pos.getX() + 0.5 + facing.getStepX() * 0.25 + (random.nextDouble() - 0.5) * 0.35,
                    pos.getY() + 0.5 + facing.getStepY() * 0.25 + (random.nextDouble() - 0.5) * 0.35,
                    pos.getZ() + 0.5 + facing.getStepZ() * 0.25 + (random.nextDouble() - 0.5) * 0.35,
                    (random.nextDouble() - 0.5) * 0.005,
                    0.004 + random.nextDouble() * 0.006,
                    (random.nextDouble() - 0.5) * 0.005);
        }
    }
}
