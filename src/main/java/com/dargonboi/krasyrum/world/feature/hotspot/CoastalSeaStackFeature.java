package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates sparse, asymmetric dark-rock sea stacks (3-7 blocks wide, rising 4-10 blocks
 * above sea level) anchored deep into offshore Krasyrum seabeds.
 */
public class CoastalSeaStackFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SEA_LEVEL = 102;

    public CoastalSeaStackFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        BlockPos seabed = FeatureHelper.findSeabedBelow(level, origin.getX(), SEA_LEVEL - 1, origin.getZ(), 24);
        if (seabed == null) {
            return false;
        }
        int depth = SEA_LEVEL - 1 - seabed.getY();
        if (depth < 2 || depth > 10) {
            return false;
        }

        // Ensure open water overhead so the stack rises out into the cavern
        for (int y = SEA_LEVEL; y <= SEA_LEVEL + 11; y++) {
            BlockPos airCheck = new BlockPos(seabed.getX(), y, seabed.getZ());
            if (!level.ensureCanWrite(airCheck) || !level.isEmptyBlock(airCheck)) {
                return false;
            }
        }

        Block stone = Krasyrum.BLOCKMAP.get("krasyrum_stone").get();
        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block geyser = Krasyrum.BLOCKMAP.get("geyser").get();

        double baseRadX = 1.6 + random.nextDouble() * 1.9; // ~3.2 - 7.0 diameter
        double baseRadZ = 1.5 + random.nextDouble() * 1.8;
        int heightAboveSea = 4 + random.nextInt(7); // 4 - 10 blocks above sea_level
        int topY = SEA_LEVEL + heightAboveSea;
        double rot = random.nextDouble() * Mth.TWO_PI;
        double cos = Math.cos(rot);
        double sin = Math.sin(rot);
        double p1 = random.nextDouble() * Mth.TWO_PI;
        double leanX = (random.nextDouble() - 0.5) * 1.3;
        double leanZ = (random.nextDouble() - 0.5) * 1.3;

        int bound = (int) Math.ceil(Math.max(baseRadX, baseRadZ)) + 2;
        for (int dx = -bound; dx <= bound; dx++) {
            for (int dz = -bound; dz <= bound; dz++) {
                BlockPos colCheck = new BlockPos(seabed.getX() + dx, seabed.getY(), seabed.getZ() + dz);
                if (!level.ensureCanWrite(colCheck) || level.getBlockState(colCheck).is(geyser)) {
                    return false;
                }
            }
        }

        long seed = level.getSeed();
        boolean placedAny = false;

        for (int dx = -bound; dx <= bound; dx++) {
            for (int dz = -bound; dz <= bound; dz++) {
                BlockPos colSeabed = FeatureHelper.findSeabedBelow(level, seabed.getX() + dx, SEA_LEVEL - 1, seabed.getZ() + dz, 26);
                int minFloorY = (colSeabed != null ? colSeabed.getY() : seabed.getY()) - 3;

                for (int y = minFloorY; y <= topY; y++) {
                    double t = Mth.clamp((double) (y - seabed.getY()) / Math.max(1.0, topY - seabed.getY()), 0.0, 1.0);
                    double ox = dx - leanX * t;
                    double oz = dz - leanZ * t;
                    double rx = ox * cos - oz * sin;
                    double rz = ox * sin + oz * cos;
                    double theta = Math.atan2(rz, rx);
                    double warp = 0.82 + 0.28 * Math.sin(2.0 * theta + p1) + 0.14 * Math.cos(3.0 * theta - p1);
                    double taper = 1.0 - 0.68 * Math.pow(t, 1.15);
                    double distNorm = Math.hypot(rx / (baseRadX * taper), rz / (baseRadZ * taper)) / warp;

                    if (distNorm <= 1.0) {
                        BlockPos pos = new BlockPos(seabed.getX() + dx, y, seabed.getZ() + dz);
                        if (!level.ensureCanWrite(pos)) {
                            continue;
                        }
                        BlockState existing = level.getBlockState(pos);
                        if (existing.is(Blocks.BEDROCK)) {
                            continue;
                        }
                        double strata = FeatureHelper.smoothNoise2D((pos.getX() + y * 0.65) * 0.22, pos.getZ() * 0.22, seed + 811L);
                        Block chosen;
                        if (y <= seabed.getY() + 1 && distNorm > 0.58) {
                            chosen = cobble;
                        } else if (strata > 0.22) {
                            chosen = slate;
                        } else if (strata < -0.35 && distNorm > 0.65) {
                            chosen = cobble;
                        } else {
                            chosen = stone;
                        }
                        FeatureHelper.setBlockSafe(level, pos, chosen.defaultBlockState());
                        placedAny = true;
                    }
                }
            }
        }

        return placedAny;
    }
}
