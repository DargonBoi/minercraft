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
        if (random.nextInt(2) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.28;
            double y = pos.getY() + 1.02;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.28;
            level.addParticle(ModParticles.FUMAROLE_STEAM.get(), x, y, z,
                    (random.nextDouble() - 0.5) * 0.008,
                    0.042 + random.nextDouble() * 0.024,
                    (random.nextDouble() - 0.5) * 0.008);

            // Detect enclosed hollow chimney bore above fumarole and vent a secondary plume at the rim
            int mouthY = -1;
            int enclosedWalls = 0;
            for (int dy = 1; dy <= 9; dy++) {
                BlockPos bore = pos.above(dy);
                if (!level.getBlockState(bore).isAir()) {
                    break;
                }
                int solidSides = 0;
                for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    if (level.getBlockState(bore.relative(d)).isSolid()) {
                        solidSides++;
                    }
                }
                if (solidSides >= 3) {
                    enclosedWalls++;
                    mouthY = dy + 1;
                } else if (enclosedWalls >= 2) {
                    mouthY = dy;
                    break;
                }
            }
            if (enclosedWalls >= 2 && mouthY > 2) {
                level.addParticle(ModParticles.STEAM_MIST.get(),
                        pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.35,
                        pos.getY() + mouthY + 0.1,
                        pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.35,
                        (random.nextDouble() - 0.5) * 0.012,
                        0.038 + random.nextDouble() * 0.022,
                        (random.nextDouble() - 0.5) * 0.012);
            }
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
