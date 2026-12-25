package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.util.ModParticles;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Dry cracked geothermal vent block that emits thin sulfur-tinted steam wisps
 * and subtle hissing sounds.
 */
public class FumaroleBlock extends Block {
    public static final MapCodec<FumaroleBlock> CODEC = simpleCodec(FumaroleBlock::new);

    public FumaroleBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos.above()).isAir()) {
            return;
        }
        if (random.nextInt(3) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.28;
            double y = pos.getY() + 1.02;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.28;
            level.addParticle(ModParticles.FUMAROLE_STEAM.get(), x, y, z,
                    (random.nextDouble() - 0.5) * 0.008,
                    0.03 + random.nextDouble() * 0.02,
                    (random.nextDouble() - 0.5) * 0.008);
        }
        if (random.nextInt(90) == 0) {
            level.playLocalSound(
                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.BLOCKS,
                    0.12F + random.nextFloat() * 0.08F,
                    1.6F + random.nextFloat() * 0.3F,
                    false
            );
        }
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level.isClientSide() && level.getRandom().nextInt(3) == 0) {
            level.addParticle(ModParticles.FUMAROLE_STEAM.get(),
                    pos.getX() + 0.5, pos.getY() + 1.02, pos.getZ() + 0.5,
                    0.0, 0.05, 0.0);
        }
        super.stepOn(level, pos, state, entity);
    }
}
