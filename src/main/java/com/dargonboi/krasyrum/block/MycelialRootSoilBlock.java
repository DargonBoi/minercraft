package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.util.ModParticles;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Luminous subterranean "Wood Wide Web" humus (light level 4) emitting subtle
 * rising golden-amber spore motes where exposed to open cavern air.
 */
public class MycelialRootSoilBlock extends Block {
    public static final MapCodec<MycelialRootSoilBlock> CODEC = simpleCodec(MycelialRootSoilBlock::new);

    public MycelialRootSoilBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(38) == 0 && level.getBlockState(pos.above()).isAir()) {
            level.addParticle(ModParticles.FOREST_FIREFLY.get(),
                    pos.getX() + 0.15 + random.nextDouble() * 0.7,
                    pos.getY() + 1.04,
                    pos.getZ() + 0.15 + random.nextDouble() * 0.7,
                    (random.nextDouble() - 0.5) * 0.004,
                    0.006 + random.nextDouble() * 0.008,
                    (random.nextDouble() - 0.5) * 0.004);
        }
    }
}
