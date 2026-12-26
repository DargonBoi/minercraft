package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.fluid.ModFluidTypes;
import com.dargonboi.krasyrum.util.ModParticles;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Opaque high-pressure Ice VII block ({@code packed_thermal_ice}, {@code pressurized_thermal_ice}).
 * Emits soft translucent rising sublimation vapor wisps and rare quiet high-pressure audio cues.
 */
public class ThermalIceBlock extends Block {
    public static final MapCodec<ThermalIceBlock> CODEC = simpleCodec(ThermalIceBlock::new);

    public ThermalIceBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        tickHotIceAtmosphere(level, pos, random);
    }

    public static boolean isNearHeatSource(Level level, BlockPos pos) {
        Block magma = Krasyrum.BLOCKMAP.get("krasyrum_magma").get();
        Block fumarole = Krasyrum.BLOCKMAP.get("fumarole").get();
        for (Direction d : Direction.values()) {
            BlockState adj = level.getBlockState(pos.relative(d));
            if (adj.is(magma) || adj.is(Blocks.MAGMA_BLOCK) || adj.is(fumarole)
                    || adj.getFluidState().is(FluidTags.LAVA)
                    || adj.getFluidState().getFluidType() == ModFluidTypes.BOILING_WATER_FLUID_TYPE.get()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Shared sublimation mist and sparse high-pressure audio cue handler for all
     * {@code #krasyrum:thermal_ice} blocks.
     */
    public static void tickHotIceAtmosphere(Level level, BlockPos pos, RandomSource random) {
        boolean openAbove = level.getBlockState(pos.above()).isAir();
        boolean openSide = false;
        if (!openAbove) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (level.getBlockState(pos.relative(d)).isAir()) {
                    openSide = true;
                    break;
                }
            }
        }
        if (!openAbove && !openSide) {
            return;
        }

        boolean nearHeat = isNearHeatSource(level, pos);
        int mistChance = nearHeat ? 10 : 52;
        if (random.nextInt(mistChance) == 0) {
            double px = pos.getX() + 0.15 + random.nextDouble() * 0.7;
            double py = openAbove ? (pos.getY() + 1.03) : (pos.getY() + 0.25 + random.nextDouble() * 0.6);
            double pz = pos.getZ() + 0.15 + random.nextDouble() * 0.7;
            level.addParticle(ModParticles.STEAM_MIST.get(),
                    px, py, pz,
                    (random.nextDouble() - 0.5) * 0.009,
                    0.014 + random.nextDouble() * 0.014,
                    (random.nextDouble() - 0.5) * 0.009);
        }

        // Sparse quiet steam hiss when heated or very rare ambient hiss
        if (random.nextInt(nearHeat ? 220 : 950) == 0) {
            level.playLocalSound(
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    nearHeat ? SoundEvents.LAVA_EXTINGUISH : SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.BLOCKS,
                    0.06F + random.nextFloat() * 0.04F,
                    1.65F + random.nextFloat() * 0.35F,
                    false
            );
        }

        // Very sparse deep low-pitched crystalline pressure creak / stress crack
        if (random.nextInt(1400) == 0) {
            level.playLocalSound(
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    random.nextBoolean() ? SoundEvents.GLASS_HIT : SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.BLOCKS,
                    0.08F + random.nextFloat() * 0.04F,
                    0.46F + random.nextFloat() * 0.18F,
                    false
            );
        }
    }
}
