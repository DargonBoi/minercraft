package com.dargonboi.krasyrum.world.feature.darkforest;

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
 * Runs in {@code local_modifications} before trees/undergrowth to blend natural
 * {@code crimson_forest_loam} cushions into dry woodland hills strictly over terrain stone.
 */
public class DarkForestFloorPatchFeature extends Feature<NoneFeatureConfiguration> {

    public DarkForestFloorPatchFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos ground = DarkForestHelper.findForestGround(
                level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 4);
        if (ground == null || ground.getY() < 102 || ground.getY() > 158) {
            return false;
        }
        if (DarkForestHelper.hasNearbyWater(level, ground, 9)) {
            return false;
        }
        boolean checkTargetWater = DarkForestHelper.hasNearbyWater(level, ground, 15);

        Block loam = Krasyrum.BLOCKMAP.get("crimson_forest_loam").get();
        double radius = 2.8 + random.nextDouble() * 2.6;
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
                BlockPos target = DarkForestHelper.findForestGround(level, ground.getX() + dx, ground.getY(), ground.getZ() + dz, 2);
                if (target == null) {
                    continue;
                }
                if (checkTargetWater && DarkForestHelper.hasNearbyWater(level, target, 5)) {
                    continue;
                }
                BlockState state = level.getBlockState(target);
                if (!DarkForestHelper.canReplaceFloorWithLoam(state)) {
                    continue;
                }
                FeatureHelper.setBlockSafe(level, target, loam.defaultBlockState());
                placedAny = true;
            }
        }
        return placedAny;
    }
}
