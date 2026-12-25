package com.dargonboi.krasyrum.world.feature.karst;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.dargonboi.krasyrum.world.feature.hotspot.HotspotSizeTier;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates sunken, organic limestone sinter & marble amphitheater basins
 * flush-carved into flat-to-gentle dry Alabaster Karst terrain (zero perched
 * bathtub walls or water-edge overhangs), optionally holding a shallow glowing
 * water puddle in the recessed center.
 */
public class SinterAmphitheaterFeature extends Feature<NoneFeatureConfiguration> {

    public SinterAmphitheaterFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        BlockPos startFloor = FeatureHelper.findSurfaceNear(level, origin.getX(), origin.getY(), origin.getZ(), 8);
        if (startFloor == null || startFloor.getY() < 104 || startFloor.getY() > 173) {
            return false;
        }

        HotspotSizeTier tier = HotspotSizeTier.roll(random);
        double rx = switch (tier) {
            case SMALL -> 3.0 + random.nextDouble() * 0.6;
            case MEDIUM -> 3.8 + random.nextDouble() * 0.8;
            case LARGE, EXTRA_LARGE -> 4.6 + random.nextDouble() * 1.0;
        };
        double rz = rx * (0.75 + random.nextDouble() * 0.35);

        // Strict flat-ground & dry-substrate validation across full oval + rim margin
        FeatureHelper.BasinBounds basin = FeatureHelper.validateDryBasinFootprint(
                level, startFloor.getX(), startFloor.getY(), startFloor.getZ(), rx + 1.5, rz + 1.5, 3, 3
        );
        if (basin == null) {
            return false;
        }

        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block alabaster = Krasyrum.BLOCKMAP.get("weathered_alabaster").get();
        Block marble = Krasyrum.BLOCKMAP.get("marble").get();
        Block selenite = Krasyrum.BLOCKMAP.get("selenite_block").get();

        // Sink bowl level strictly to lowest perimeter elevation so zero raised boxes jut out
        int waterSurfaceY = basin.minY() - 1;
        boolean wetCenter = random.nextFloat() < 0.45f;
        double rot = random.nextDouble() * Math.PI;
        double cosR = Math.cos(rot);
        double sinR = Math.sin(rot);
        long seed = random.nextLong();

        int bound = Mth.ceil(Math.max(rx, rz) + 2.0);
        for (int dx = -bound; dx <= bound; dx++) {
            for (int dz = -bound; dz <= bound; dz++) {
                double lx = (dx * cosR + dz * sinR) / rx;
                double lz = (-dx * sinR + dz * cosR) / rz;
                double warp = FeatureHelper.smoothNoise2D((startFloor.getX() + dx) * 0.35, (startFloor.getZ() + dz) * 0.35, seed) * 0.16;
                double norm = Math.hypot(lx, lz) + warp;
                if (norm > 1.25) {
                    continue;
                }

                BlockPos localSurf = FeatureHelper.findSurfaceNear(level, startFloor.getX() + dx, basin.maxY(), startFloor.getZ() + dz, 4);
                if (localSurf == null) {
                    continue;
                }

                if (norm <= 0.55) {
                    // Inner recessed bowl carved downward below terrain
                    int innerBedY = waterSurfaceY - 1;
                    for (int y = localSurf.getY() + 1; y > innerBedY; y--) {
                        BlockPos pos = new BlockPos(startFloor.getX() + dx, y, startFloor.getZ() + dz);
                        if (wetCenter && y == waterSurfaceY) {
                            FeatureHelper.setBlockSafe(level, pos, Blocks.WATER.defaultBlockState());
                        } else {
                            FeatureHelper.setBlockSafe(level, pos, Blocks.AIR.defaultBlockState());
                        }
                    }
                    boolean glow = wetCenter && ((Math.abs(dx * 5 + dz * 7) % 6) == 0);
                    Block bedMat = glow ? selenite : marble;
                    FeatureHelper.setBlockSafe(level, new BlockPos(startFloor.getX() + dx, innerBedY, startFloor.getZ() + dz), bedMat.defaultBlockState());
                    FeatureHelper.setBlockSafe(level, new BlockPos(startFloor.getX() + dx, innerBedY - 1, startFloor.getZ() + dz), travertine.defaultBlockState());
                } else if (norm <= 0.90) {
                    // Outer shelf step sunk into terrain (dry fossilized sinter step)
                    int stepY = waterSurfaceY;
                    for (int y = localSurf.getY() + 1; y > stepY; y--) {
                        FeatureHelper.setBlockSafe(level, new BlockPos(startFloor.getX() + dx, y, startFloor.getZ() + dz), Blocks.AIR.defaultBlockState());
                    }
                    Block stepMat = (dx + dz) % 2 == 0 ? travertine : alabaster;
                    FeatureHelper.setBlockSafe(level, new BlockPos(startFloor.getX() + dx, stepY, startFloor.getZ() + dz), stepMat.defaultBlockState());
                    FeatureHelper.setBlockSafe(level, new BlockPos(startFloor.getX() + dx, stepY - 1, startFloor.getZ() + dz), travertine.defaultBlockState());
                } else {
                    // Smooth natural flush rim blending into surrounding Weathered Alabaster / Travertine
                    Block rimMat = FeatureHelper.smoothNoise2D((startFloor.getX() + dx) * 0.45, (startFloor.getZ() + dz) * 0.45, seed + 9L) > 0.0 ? travertine : alabaster;
                    FeatureHelper.setBlockSafe(level, localSurf, rimMat.defaultBlockState());
                }
            }
        }
        return true;
    }
}
