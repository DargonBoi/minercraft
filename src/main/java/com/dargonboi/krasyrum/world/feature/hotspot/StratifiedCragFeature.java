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
 * Generates massive stratified stepped rock outcrops / crags (8-16 blocks wide, 4-10 blocks tall)
 * across Krasyrum hotspot hillsides with tilted geological bedding of reibedite, volcanic slate,
 * weathered ashstone, and cobbled scree anchored downward into terrain.
 */
public class StratifiedCragFeature extends Feature<NoneFeatureConfiguration> {

    public StratifiedCragFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = FeatureHelper.findSurfaceNear(level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 3);
        if (origin == null || origin.getY() < 103 || origin.getY() > 166) {
            return false;
        }
        if (FeatureHelper.isOpenSpace(origin, level) || !FeatureHelper.airTest(origin.above(), level)) {
            return false;
        }

        Block stone = Krasyrum.BLOCKMAP.get("krasyrum_stone").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block ashstone = Krasyrum.BLOCKMAP.get("weathered_ashstone").get();
        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block geyser = Krasyrum.BLOCKMAP.get("geyser").get();

        // Keep macro crags clear of hot spring / lava pool centers
        for (int dx = -4; dx <= 4; dx += 2) {
            for (int dz = -4; dz <= 4; dz += 2) {
                BlockPos c = origin.offset(dx, 0, dz);
                if (!level.ensureCanWrite(c)) {
                    return false;
                }
                BlockState s = level.getBlockState(c);
                if (s.is(ModBlocks.BOILING_WATER_BLOCK.get()) || s.is(Blocks.LAVA) || s.is(geyser) || s.is(travertine)) {
                    return false;
                }
            }
        }

        double radX = 4.0 + random.nextDouble() * 3.8; // 8 - 15.6 blocks wide
        double radZ = 3.6 + random.nextDouble() * 3.4;
        int peakHeight = 4 + random.nextInt(7); // 4 - 10 blocks tall
        double rot = random.nextDouble() * Mth.TWO_PI;
        double cos = Math.cos(rot);
        double sin = Math.sin(rot);
        double phase = random.nextDouble() * Mth.TWO_PI;
        double tiltX = (random.nextDouble() - 0.5) * 0.45;
        double tiltZ = (random.nextDouble() - 0.5) * 0.45;

        // Asymmetric peak offset inside the footprint
        double offsetRx = (random.nextDouble() - 0.5) * radX * 0.45;
        double offsetRz = (random.nextDouble() - 0.5) * radZ * 0.45;

        int bound = (int) Math.ceil(Math.max(radX, radZ)) + 2;
        boolean placedAny = false;

        for (int dx = -bound; dx <= bound; dx++) {
            for (int dz = -bound; dz <= bound; dz++) {
                double rx = dx * cos - dz * sin;
                double rz = dx * sin + dz * cos;
                double theta = Math.atan2(rz, rx);
                double warp = 0.82 + 0.24 * Math.sin(2.0 * theta + phase) + 0.14 * Math.cos(3.0 * theta - phase);
                double edgeDist = Math.hypot(rx / radX, rz / radZ) / warp;
                if (edgeDist > 1.0) {
                    continue;
                }

                BlockPos ground = FeatureHelper.findSurfaceNear(level, origin.getX() + dx, origin.getY(), origin.getZ() + dz, 4);
                if (ground == null || FeatureHelper.isOpenSpace(ground, level)) {
                    continue;
                }
                if (!level.ensureCanWrite(ground) || !level.ensureCanWrite(ground.above(peakHeight))) {
                    continue;
                }

                double peakDist = Math.hypot((rx - offsetRx) / radX, (rz - offsetRz) / radZ) / warp;
                double terraceProfile = Math.pow(Math.max(0.0, 1.0 - peakDist * 0.88), 1.35);
                // Stepped geological ledges (quantize gently every ~2 blocks)
                int colTopY = origin.getY() + Math.max(1, Mth.floor(terraceProfile * peakHeight));
                if (colTopY <= ground.getY()) {
                    if (edgeDist > 0.72) {
                        FeatureHelper.setBlockSafe(level, ground, cobble.defaultBlockState());
                    }
                    continue;
                }

                // Anchor 4 blocks downward from ground surface up to colTopY
                int minY = ground.getY() - 4;
                for (int y = minY; y <= colTopY; y++) {
                    BlockPos pos = new BlockPos(ground.getX(), y, ground.getZ());
                    if (!level.ensureCanWrite(pos)) {
                        continue;
                    }
                    BlockState existing = level.getBlockState(pos);
                    if (y < ground.getY() && existing.isSolid() && !existing.isAir()) {
                        continue;
                    }
                    if (!existing.isAir() && existing.getBlock() != stone && existing.getBlock() != cobble
                            && existing.getBlock() != slate && existing.getBlock() != ashstone) {
                        continue;
                    }

                    double strataCoord = (y - origin.getY()) + dx * tiltX + dz * tiltZ;
                    int band = Math.floorMod(Mth.floor(strataCoord * 0.75), 5);
                    Block chosen;
                    if (edgeDist > 0.80 && y <= ground.getY() + 1) {
                        chosen = cobble;
                    } else if (band == 0 || band == 3) {
                        chosen = slate;
                    } else if (band == 2) {
                        chosen = ashstone;
                    } else {
                        chosen = (y == colTopY && edgeDist > 0.55) ? cobble : stone;
                    }
                    FeatureHelper.setBlockSafe(level, pos, chosen.defaultBlockState());
                    placedAny = true;
                }
            }
        }

        return placedAny;
    }
}
