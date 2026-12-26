package com.dargonboi.krasyrum.world.feature.caves;

import com.dargonboi.krasyrum.Krasyrum;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

/**
 * Populates {@code magma_vein_caldera} with jagged tapered {@code volcanic_slate} and
 * {@code sulfur_crusted_reibedite} fangs finished with {@code slate_spike} tips,
 * sulfur fumarole mounds, and contained deep lava basins.
 */
public class CaveBasaltToothFeature extends Feature<NoneFeatureConfiguration> {

    public CaveBasaltToothFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (origin.getY() > CaveFeatureHelper.CAVE_MAX_Y || origin.getY() < CaveFeatureHelper.CAVE_MIN_Y) {
            return false;
        }
        if (!level.ensureCanWrite(origin) || !level.getBlockState(origin).isAir()) {
            return false;
        }

        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block sulfur = Krasyrum.BLOCKMAP.get("sulfur_crusted_reibedite").get();
        Block magma = Krasyrum.BLOCKMAP.get("krasyrum_magma").get();
        Block fumarole = Krasyrum.BLOCKMAP.get("fumarole").get();
        Block slateSpike = Krasyrum.BLOCKMAP.get("slate_spike").get();

        BlockPos ceiling = CaveFeatureHelper.findCaveCeiling(level, origin.getX(), origin.getY(), origin.getZ(), 30);
        BlockPos floor = CaveFeatureHelper.findCaveFloor(level, origin.getX(), origin.getY(), origin.getZ(), 30);
        boolean placedAny = false;

        if (ceiling != null) {
            int len = 4 + random.nextInt(10);
            double baseR = len >= 8 ? 2.1 : 1.2;
            CaveFeatureHelper.placeTaperedStalactite(level, ceiling, len, baseR,
                    step -> (step <= 2 && random.nextFloat() < 0.35F ? sulfur : slate).defaultBlockState(),
                    slateSpike, false, random);
            placedAny = true;
        }

        if (floor != null) {
            if (floor.getY() <= -82 && random.nextFloat() < 0.45F) {
                int pr = 2 + random.nextInt(2);
                boolean canPool = true;
                for (int dx = -pr; dx <= pr && canPool; dx++) {
                    for (int dz = -pr; dz <= pr; dz++) {
                        if (dx * dx + dz * dz > pr * pr) continue;
                        BlockPos p = floor.offset(dx, 0, dz);
                        if (!CaveFeatureHelper.isContainedForFluid(level, p)
                                || level.getBlockState(p).isAir()
                                || level.getBlockState(p.below()).isAir()) {
                            canPool = false;
                            break;
                        }
                    }
                }
                if (canPool) {
                    for (int dx = -pr; dx <= pr; dx++) {
                        for (int dz = -pr; dz <= pr; dz++) {
                            double d2 = dx * dx + dz * dz;
                            if (d2 > pr * pr + 0.5) continue;
                            BlockPos p = floor.offset(dx, 0, dz);
                            if (d2 <= (pr - 1) * (pr - 1)) {
                                CaveFeatureHelper.setSafe(level, p, Blocks.LAVA.defaultBlockState());
                                level.scheduleTick(p, Fluids.LAVA, 0);
                                if (!level.getBlockState(p.below()).isAir()) {
                                    CaveFeatureHelper.setSafe(level, p.below(), magma.defaultBlockState());
                                }
                            } else if (!level.getBlockState(p).isAir()) {
                                CaveFeatureHelper.setSafe(level, p, (random.nextFloat() < 0.5F ? sulfur : magma).defaultBlockState());
                            }
                            placedAny = true;
                        }
                    }
                }
            } else if (random.nextFloat() < 0.55F) {
                int len = 3 + random.nextInt(7);
                CaveFeatureHelper.placeTaperedStalagmite(level, floor, len, len >= 7 ? 1.8 : 1.0,
                        step -> (step == 0 && !level.getBlockState(floor.below()).isAir() ? magma : (step <= 2 ? sulfur : slate)).defaultBlockState(),
                        slateSpike, false, random);
                placedAny = true;
            } else {
                BlockPos top = floor.above();
                if (level.ensureCanWrite(top) && level.getBlockState(top).isAir()
                        && level.getBlockState(floor).isFaceSturdy(level, floor, net.minecraft.core.Direction.UP)) {
                    CaveFeatureHelper.setSafe(level, floor, sulfur.defaultBlockState());
                    CaveFeatureHelper.setSafe(level, top, fumarole.defaultBlockState());
                    placedAny = true;
                }
            }
        }

        return placedAny;
    }
}
