package com.dargonboi.krasyrum.world.feature.sporefen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.FluidLoggedSupport;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Populates Sunken Sporefen shallow bog channels and seabed flats with luminous
 * {@code submerged_spore_bulb} clusters and {@code thermal_seagrass} beds so murky
 * peat-teal water glows softly from beneath.
 */
public class SporefenUnderwaterFloraFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SEA_LEVEL = 96;

    public SporefenUnderwaterFloraFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        BlockPos center = FeatureHelper.findSeabedBelow(level, origin.getX(), SEA_LEVEL - 1, origin.getZ(), 24);
        if (center == null) {
            return false;
        }

        Block silt = Krasyrum.BLOCKMAP.get("thermal_silt").get();
        Block peat = Krasyrum.BLOCKMAP.get("mycelial_peat").get();
        Block slate = Krasyrum.BLOCKMAP.get("spore_crusted_slate").get();
        Block volcanic = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block seagrass = Krasyrum.BLOCKMAP.get("thermal_seagrass").get();
        Block bulb = Krasyrum.BLOCKMAP.get("submerged_spore_bulb").get();

        long seed = level.getSeed();
        int radius = 4 + random.nextInt(3);
        boolean placedAny = false;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                int wx = center.getX() + dx;
                int wz = center.getZ() + dz;
                double meadow = FeatureHelper.smoothNoise2D(wx * 0.34, wz * 0.34, seed + 7309L);
                if (meadow < 0.02) {
                    continue;
                }

                BlockPos floor = FeatureHelper.findSeabedBelow(level, wx, SEA_LEVEL - 1, wz, 24);
                if (floor == null || floor.getY() >= SEA_LEVEL) {
                    continue;
                }
                BlockState floorState = level.getBlockState(floor);
                if (!floorState.isFaceSturdy(level, floor, Direction.UP)) {
                    continue;
                }
                if (!floorState.is(silt)
                        && !floorState.is(peat)
                        && !floorState.is(slate)
                        && !floorState.is(volcanic)
                        && !floorState.is(cobble)) {
                    continue;
                }

                BlockPos waterCell = floor.above();
                if (!level.ensureCanWrite(waterCell)
                        || !FluidLoggedSupport.isFluidBlock(level.getFluidState(waterCell))
                        || !level.getBlockState(waterCell).getFluidState().isSource()) {
                    continue;
                }

                double bulbPatch = FeatureHelper.smoothNoise2D(wx * 0.48, wz * 0.48, seed + 7919L);
                if (bulbPatch > 0.14 && random.nextFloat() < 0.58F) {
                    FeatureHelper.setBlockSafe(level, waterCell, FeatureHelper.withOceanFluid(level, waterCell, bulb.defaultBlockState()));
                    placedAny = true;
                } else if (random.nextFloat() < 0.62F) {
                    FeatureHelper.setBlockSafe(level, waterCell, FeatureHelper.withOceanFluid(level, waterCell, seagrass.defaultBlockState()));
                    placedAny = true;
                }
            }
        }

        return placedAny;
    }
}
