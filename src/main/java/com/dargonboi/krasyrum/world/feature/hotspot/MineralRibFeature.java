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
 * Generates curved pale marble and travertine mineral vein ribs (10-18 blocks long)
 * cutting diagonally across dark volcanic hillsides as natural geological landmarks.
 */
public class MineralRibFeature extends Feature<NoneFeatureConfiguration> {

    public MineralRibFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = FeatureHelper.findSurfaceNear(level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 3);
        if (origin == null || origin.getY() < 104 || origin.getY() > 172) {
            return false;
        }
        if (FeatureHelper.isOpenSpace(origin, level) || !FeatureHelper.airTest(origin.above(), level)) {
            return false;
        }

        Block marble = Krasyrum.BLOCKMAP.get("marble").get();
        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block sulfur = Krasyrum.BLOCKMAP.get("sulfur_crusted_reibedite").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block geyser = Krasyrum.BLOCKMAP.get("geyser").get();

        double strike = random.nextDouble() * Mth.TWO_PI;
        double cos = Math.cos(strike);
        double sin = Math.sin(strike);
        double halfLength = 5.0 + random.nextDouble() * 4.0; // 10 - 18 blocks long
        double curveAmp = 1.1 + random.nextDouble() * 1.4;
        double curveFreq = 0.28 + random.nextDouble() * 0.14;
        double curvePhase = random.nextDouble() * Mth.TWO_PI;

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

                double centerCurve = Math.sin(along * curveFreq + curvePhase) * curveAmp;
                double halfWidth = (1.6 + 0.55 * Math.cos(normAlong * Math.PI * 0.5)) * (1.0 - 0.35 * normAlong);
                double veinDist = Math.abs(across - centerCurve);
                if (veinDist > halfWidth) {
                    continue;
                }

                BlockPos ground = FeatureHelper.findSurfaceNear(level, origin.getX() + dx, origin.getY(), origin.getZ() + dz, 4);
                if (ground == null || !level.ensureCanWrite(ground) || FeatureHelper.isOpenSpace(ground, level)) {
                    continue;
                }
                BlockState curState = level.getBlockState(ground);
                if (curState.is(ModBlocks.BOILING_WATER_BLOCK.get()) || curState.is(Blocks.LAVA) || curState.is(geyser)) {
                    continue;
                }

                int protrude = (veinDist <= halfWidth * 0.45 && normAlong < 0.72) ? (1 + (normAlong < 0.35 && random.nextBoolean() ? 1 : 0)) : 0;
                for (int y = -2; y <= protrude; y++) {
                    BlockPos placePos = ground.above(y);
                    if (!level.ensureCanWrite(placePos)) {
                        continue;
                    }
                    BlockState existing = level.getBlockState(placePos);
                    if (y > 0 && !existing.isAir()) {
                        continue;
                    }
                    if (existing.is(Blocks.BEDROCK) || existing.is(geyser)
                            || existing.is(ModBlocks.BOILING_WATER_BLOCK.get()) || existing.is(Blocks.LAVA)) {
                        continue;
                    }

                    Block chosen;
                    if (veinDist <= halfWidth * 0.42) {
                        chosen = (random.nextFloat() < 0.78F) ? marble : travertine;
                    } else if (veinDist <= halfWidth * 0.80) {
                        chosen = (random.nextFloat() < 0.70F) ? travertine : marble;
                    } else {
                        chosen = (random.nextFloat() < 0.25F) ? sulfur : cobble;
                    }
                    FeatureHelper.setBlockSafe(level, placePos, chosen.defaultBlockState());
                    placedAny = true;
                }
            }
        }

        return placedAny;
    }
}
