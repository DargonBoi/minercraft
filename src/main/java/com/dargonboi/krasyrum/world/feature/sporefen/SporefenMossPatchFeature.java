package com.dargonboi.krasyrum.world.feature.sporefen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Runs in {@code local_modifications} strictly before vegetative structures to blend
 * cohesive peat and steam-moss cushions on dry lowland/slope terrain without ever
 * replacing wood logs, fungal stems, caps, or gills.
 */
public class SporefenMossPatchFeature extends Feature<NoneFeatureConfiguration> {

    public SporefenMossPatchFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos ground = SporefenFeatureHelper.findSporefenGround(
                level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 4);
        if (ground == null || ground.getY() < 102 || ground.getY() > 155) {
            return false;
        }

        Block peat = Krasyrum.BLOCKMAP.get("mycelial_peat").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        double radius = 2.4 + random.nextDouble() * 2.4;
        int ceilR = (int) Math.ceil(radius) + 1;
        long seed = random.nextLong();
        boolean placedAny = false;

        for (int dx = -ceilR; dx <= ceilR; dx++) {
            for (int dz = -ceilR; dz <= ceilR; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                double warp = 1.0 + 0.25 * FeatureHelper.smoothNoise2D((ground.getX() + dx) * 0.4, (ground.getZ() + dz) * 0.4, seed);
                if (dist > radius * warp) {
                    continue;
                }
                BlockPos targetGround = SporefenFeatureHelper.findSporefenGround(
                        level, ground.getX() + dx, ground.getY(), ground.getZ() + dz, 2);
                if (targetGround == null) {
                    continue;
                }
                BlockState state = level.getBlockState(targetGround);
                if (!SporefenFeatureHelper.canReplaceTerrainWithMossOrPeat(state)) {
                    continue;
                }

                double n = FeatureHelper.smoothNoise2D((ground.getX() + dx) * 0.35, (ground.getZ() + dz) * 0.35, seed + 41L);
                if (dist <= radius * 0.72 || n > 0.15) {
                    FeatureHelper.setBlockSafe(level, targetGround, (n > 0.28 ? overgrown : peat).defaultBlockState());
                    placedAny = true;
                }
                if (n > -0.05 && dist <= radius * 0.90) {
                    if (SporefenFeatureHelper.tryPlaceSteamMossAbove(level, targetGround)) {
                        placedAny = true;
                    }
                }
            }
        }
        return placedAny;
    }
}
