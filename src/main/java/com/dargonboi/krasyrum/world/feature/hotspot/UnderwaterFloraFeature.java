package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.AshKelpBlock;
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
 * Populates submerged Krasyrum thermal silt and cobbled seabeds with noise-clumped beds
 * of Thermal Seagrass and 1-4 block tall Ash Kelp in deeper pockets.
 */
public class UnderwaterFloraFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SEA_LEVEL = 102;

    public UnderwaterFloraFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        BlockPos center = FeatureHelper.findSeabedBelow(level, origin.getX(), SEA_LEVEL - 1, origin.getZ(), 32);
        if (center == null) {
            return false;
        }

        Block thermalSilt = Krasyrum.BLOCKMAP.get("thermal_silt").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block stone = Krasyrum.BLOCKMAP.get("krasyrum_stone").get();
        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block seagrass = Krasyrum.BLOCKMAP.get("thermal_seagrass").get();
        Block ashKelp = Krasyrum.BLOCKMAP.get("ash_kelp").get();

        long seed = level.getSeed();
        boolean placedAny = false;
        int radius = 4 + random.nextInt(3);

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                int wx = center.getX() + dx;
                int wz = center.getZ() + dz;
                double meadow = FeatureHelper.smoothNoise2D(wx * 0.32, wz * 0.32, seed + 1207L);
                if (meadow < 0.04) {
                    continue;
                }

                BlockPos floor = FeatureHelper.findSeabedBelow(level, wx, SEA_LEVEL - 1, wz, 32);
                if (floor == null || floor.getY() >= SEA_LEVEL - 1) {
                    continue;
                }
                BlockState floorState = level.getBlockState(floor);
                if (!floorState.isFaceSturdy(level, floor, Direction.UP)) {
                    continue;
                }
                boolean isSiltOrCobble = floorState.is(thermalSilt) || floorState.is(cobble);
                if (!isSiltOrCobble && !floorState.is(stone) && !floorState.is(travertine)) {
                    continue;
                }

                BlockPos basePlant = floor.above();
                if (!level.ensureCanWrite(basePlant) || !FluidLoggedSupport.isFluidBlock(level.getFluidState(basePlant))) {
                    continue;
                }

                int waterHeadroom = SEA_LEVEL - basePlant.getY();
                double kelpPocket = FeatureHelper.smoothNoise2D(wx * 0.48, wz * 0.48, seed + 1319L);

                // Deeper pockets with silt grow 1-4 block Ash Kelp stalks; shallower/general silt grows Thermal Seagrass
                if (waterHeadroom >= 5 && isSiltOrCobble && kelpPocket > 0.22 && random.nextFloat() < 0.55F) {
                    int maxHeight = Math.min(4, waterHeadroom - 1);
                    int height = 1 + random.nextInt(maxHeight);
                    for (int h = 0; h < height; h++) {
                        BlockPos kp = basePlant.above(h);
                        if (!level.ensureCanWrite(kp) || !FluidLoggedSupport.isFluidBlock(level.getFluidState(kp))) {
                            break;
                        }
                        boolean isTip = (h == height - 1) || !FluidLoggedSupport.isFluidBlock(level.getFluidState(kp.above()));
                        BlockState kelpState = FeatureHelper.withOceanFluid(level, kp, ashKelp.defaultBlockState())
                                .setValue(AshKelpBlock.TIP, isTip);
                        FeatureHelper.setBlockSafe(level, kp, kelpState);
                        placedAny = true;
                    }
                } else if (isSiltOrCobble && random.nextFloat() < 0.52F) {
                    FeatureHelper.setBlockSafe(level, basePlant, FeatureHelper.withOceanFluid(level, basePlant, seagrass.defaultBlockState()));
                    placedAny = true;
                }
            }
        }

        return placedAny;
    }
}
