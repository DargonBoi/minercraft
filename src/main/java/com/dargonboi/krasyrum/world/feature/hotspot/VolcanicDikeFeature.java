package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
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
 * Generates rare dramatic volcanic dike fin walls (5-12 blocks tall, 1-3 blocks thick)
 * rising sharply out of mountain ridges along a strike angle with cobbled scree skirts.
 */
public class VolcanicDikeFeature extends Feature<NoneFeatureConfiguration> {

    public VolcanicDikeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = FeatureHelper.findSurfaceNear(level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 3);
        if (origin == null || origin.getY() < 110 || origin.getY() > 174) {
            return false;
        }
        if (FeatureHelper.isOpenSpace(origin, level) || !FeatureHelper.airTest(origin.above(), level)) {
            return false;
        }

        Block stone = Krasyrum.BLOCKMAP.get("krasyrum_stone").get();
        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block geyser = Krasyrum.BLOCKMAP.get("geyser").get();

        // Keep dikes off open water/lava basins
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos check = origin.offset(dx, 0, dz);
                if (!level.ensureCanWrite(check)) {
                    return false;
                }
                BlockState s = level.getBlockState(check);
                if (s.is(ModBlocks.BOILING_WATER_BLOCK.get()) || s.is(Blocks.LAVA) || s.is(geyser)) {
                    return false;
                }
            }
        }

        double strike = random.nextDouble() * Mth.TWO_PI;
        double cos = Math.cos(strike);
        double sin = Math.sin(strike);
        double halfLength = 4.5 + random.nextDouble() * 3.0; // 9 - 15 blocks long
        int maxFinHeight = 5 + random.nextInt(8); // 5 - 12 blocks tall
        double phase = random.nextDouble() * Mth.TWO_PI;

        int bound = (int) Math.ceil(halfLength) + 3;
        boolean placedAny = false;

        for (int dx = -bound; dx <= bound; dx++) {
            for (int dz = -bound; dz <= bound; dz++) {
                double along = dx * cos + dz * sin;
                double across = -dx * sin + dz * cos;
                double normAlong = Math.abs(along) / halfLength;
                if (normAlong > 1.0) {
                    continue;
                }

                double slightBent = 0.55 * Math.sin(along * 0.45 + phase);
                double wallDist = Math.abs(across - slightBent);
                double maxWallDist = 1.65 + (1.0 - normAlong) * 0.8;
                if (wallDist > maxWallDist) {
                    continue;
                }

                BlockPos ground = FeatureHelper.findSurfaceNear(level, origin.getX() + dx, origin.getY(), origin.getZ() + dz, 4);
                if (ground == null || !level.ensureCanWrite(ground) || FeatureHelper.isOpenSpace(ground, level)) {
                    continue;
                }

                // Core narrow fin (1-3 wide) rises steeply; base >1.15 widens into cobbled scree skirt
                int colHeight;
                if (wallDist <= 0.85) {
                    double crestWave = 0.82 + 0.25 * Math.sin(along * 0.85 + phase) + random.nextDouble() * 0.22;
                    colHeight = Math.max(2, Mth.floor((1.0 - Math.pow(normAlong, 1.5)) * maxFinHeight * crestWave));
                } else if (wallDist <= 1.35 && normAlong < 0.75) {
                    colHeight = Math.max(1, Mth.floor((1.0 - normAlong) * maxFinHeight * 0.45));
                } else {
                    colHeight = 0; // scree skirt on ground level
                }

                int topY = ground.getY() + colHeight;
                for (int y = ground.getY() - 3; y <= topY; y++) {
                    BlockPos pos = new BlockPos(ground.getX(), y, ground.getZ());
                    if (!level.ensureCanWrite(pos)) {
                        continue;
                    }
                    BlockState existing = level.getBlockState(pos);
                    if (y < ground.getY() && existing.isSolid() && !existing.isAir()) {
                        continue;
                    }
                    if (existing.is(Blocks.BEDROCK) || existing.is(ModBlocks.BOILING_WATER_BLOCK.get()) || existing.is(Blocks.LAVA)) {
                        continue;
                    }

                    Block chosen;
                    if (colHeight == 0 || y <= ground.getY() + 1 && wallDist > 1.0) {
                        chosen = cobble;
                    } else if (((y + Mth.floor(along * 0.5)) & 3) == 0) {
                        chosen = slate;
                    } else {
                        chosen = random.nextFloat() < 0.25F ? cobble : stone;
                    }
                    FeatureHelper.setBlockSafe(level, pos, chosen.defaultBlockState());
                    placedAny = true;
                }
            }
        }

        return placedAny;
    }
}
