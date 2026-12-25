package com.dargonboi.krasyrum.world.feature.sporefen;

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
 * Populates Sunken Sporefen shallow bog channels, lakes, and deeper seabed flats with
 * luminous {@code submerged_spore_bulb} clusters, {@code thermal_seagrass} beds, and
 * {@code ash_kelp} stalks so murky peat-teal water feels alive and glows softly from beneath.
 */
public class SporefenUnderwaterFloraFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SEA_LEVEL = 102;
    private static final int SCAN_MAX_Y = SEA_LEVEL + 2;
    private static final int SCAN_MIN_Y = SEA_LEVEL - 10;

    public SporefenUnderwaterFloraFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static int findFluidSurfaceY(WorldGenLevel level, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = SCAN_MAX_Y; y >= SCAN_MIN_Y; y--) {
            p.set(x, y, z);
            if (!level.ensureCanWrite(p) || !level.ensureCanWrite(p.above())) {
                continue;
            }
            if (FluidLoggedSupport.isFluidBlock(level.getFluidState(p))
                    && level.getBlockState(p.above()).isAir()) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int baseX = (context.origin().getX() >> 4) << 4;
        int baseZ = (context.origin().getZ() >> 4) << 4;

        BlockPos center = null;
        for (int attempt = 0; attempt < 6; attempt++) {
            int cx = (attempt == 0) ? context.origin().getX() : (baseX + random.nextInt(16));
            int cz = (attempt == 0) ? context.origin().getZ() : (baseZ + random.nextInt(16));
            int surfaceY = findFluidSurfaceY(level, cx, cz);
            if (surfaceY == Integer.MIN_VALUE) {
                continue;
            }
            BlockPos candidate = FeatureHelper.findSeabedBelow(level, cx, surfaceY, cz, 34);
            if (candidate != null) {
                center = candidate;
                break;
            }
        }
        if (center == null) {
            return false;
        }

        Block silt = Krasyrum.BLOCKMAP.get("thermal_silt").get();
        Block peat = Krasyrum.BLOCKMAP.get("mycelial_peat").get();
        Block slate = Krasyrum.BLOCKMAP.get("spore_crusted_slate").get();
        Block volcanic = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block stone = Krasyrum.BLOCKMAP.get("krasyrum_stone").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        Block seagrass = Krasyrum.BLOCKMAP.get("thermal_seagrass").get();
        Block bulb = Krasyrum.BLOCKMAP.get("submerged_spore_bulb").get();
        Block ashKelp = Krasyrum.BLOCKMAP.get("ash_kelp").get();

        long seed = level.getSeed();
        int radius = 5 + random.nextInt(3);
        boolean placedAny = false;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                int wx = center.getX() + dx;
                int wz = center.getZ() + dz;
                double meadow = FeatureHelper.smoothNoise2D(wx * 0.34, wz * 0.34, seed + 7309L);
                if (meadow < -0.18) {
                    continue;
                }

                int surfaceY = findFluidSurfaceY(level, wx, wz);
                if (surfaceY == Integer.MIN_VALUE) {
                    continue;
                }
                BlockPos floor = FeatureHelper.findSeabedBelow(level, wx, surfaceY, wz, 34);
                if (floor == null || floor.getY() >= surfaceY) {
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
                        && !floorState.is(cobble)
                        && !floorState.is(stone)
                        && !floorState.is(overgrown)) {
                    continue;
                }

                BlockPos waterCell = floor.above();
                if (!level.ensureCanWrite(waterCell)
                        || !FluidLoggedSupport.isFluidBlock(level.getFluidState(waterCell))) {
                    continue;
                }

                int depth = surfaceY - floor.getY();
                double bulbPatch = FeatureHelper.smoothNoise2D(wx * 0.44, wz * 0.44, seed + 7919L);
                double kelpPatch = FeatureHelper.smoothNoise2D(wx * 0.38, wz * 0.38, seed + 8219L);

                if (bulbPatch > 0.04 && random.nextFloat() < 0.62F) {
                    FeatureHelper.setBlockSafe(level, waterCell, FeatureHelper.withOceanFluid(level, waterCell, bulb.defaultBlockState()));
                    placedAny = true;
                } else if (depth >= 4 && kelpPatch > 0.14 && random.nextFloat() < 0.38F) {
                    int maxHeight = Math.min(5, depth - 1);
                    int height = 1 + random.nextInt(Math.max(1, maxHeight));
                    for (int h = 0; h < height; h++) {
                        BlockPos kp = waterCell.above(h);
                        if (!level.ensureCanWrite(kp) || !FluidLoggedSupport.isFluidBlock(level.getFluidState(kp))) {
                            break;
                        }
                        boolean isTip = (h == height - 1) || kp.getY() >= surfaceY
                                || !FluidLoggedSupport.isFluidBlock(level.getFluidState(kp.above()));
                        BlockState kelpState = FeatureHelper.withOceanFluid(level, kp, ashKelp.defaultBlockState())
                                .setValue(AshKelpBlock.TIP, isTip);
                        FeatureHelper.setBlockSafe(level, kp, kelpState);
                        placedAny = true;
                        if (isTip) {
                            break;
                        }
                    }
                } else if (random.nextFloat() < 0.68F) {
                    FeatureHelper.setBlockSafe(level, waterCell, FeatureHelper.withOceanFluid(level, waterCell, seagrass.defaultBlockState()));
                    placedAny = true;
                }
            }
        }

        return placedAny;
    }
}
