package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.KrasyrumMushroomBlock;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * Places asymmetric dark-volcanic rock outcrops/boulders (2-5 blocks wide, 1-4 blocks tall)
 * anchored into hillside slopes to break up bare reibedite terrain.
 */
public class RockOutcropFeature extends Feature<NoneFeatureConfiguration> {

    public RockOutcropFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = FeatureHelper.findSurfaceNear(level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 2);
        if (origin == null) {
            return false;
        }

        if (origin.getY() < 102 || origin.getY() > 176) {
            return false;
        }
        if (FeatureHelper.isOpenSpace(origin, level) || !FeatureHelper.airTest(origin.above(), level)) {
            return false;
        }

        Block stone = Krasyrum.BLOCKMAP.get("krasyrum_stone").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block sulfur = Krasyrum.BLOCKMAP.get("sulfur_crusted_reibedite").get();
        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block geyser = Krasyrum.BLOCKMAP.get("geyser").get();

        // Avoid stamping boulders right on top of pool rims or vents
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos check = origin.offset(dx, 0, dz);
                if (!level.ensureCanWrite(check)) {
                    return false;
                }
                BlockState state = level.getBlockState(check);
                if (state.is(travertine) || state.is(geyser)
                        || state.is(ModBlocks.BOILING_WATER_BLOCK.get()) || state.is(Blocks.LAVA)) {
                    return false;
                }
            }
        }

        double radX = 1.2 + random.nextDouble() * 1.4; // ~2.4 - 5.2 diameter
        double radZ = 1.1 + random.nextDouble() * 1.4;
        int maxHeight = 1 + random.nextInt(4); // 1 - 4 blocks tall
        double rot = random.nextDouble() * Mth.TWO_PI;
        double cos = Math.cos(rot);
        double sin = Math.sin(rot);
        double phase = random.nextDouble() * Mth.TWO_PI;

        int bound = (int) Math.ceil(Math.max(radX, radZ)) + 1;
        boolean placedAny = false;
        BlockPos shadedBaseSpot = null;

        for (int dx = -bound; dx <= bound; dx++) {
            for (int dz = -bound; dz <= bound; dz++) {
                double rx = dx * cos - dz * sin;
                double rz = dx * sin + dz * cos;
                double theta = Math.atan2(rz, rx);
                double warp = 0.85 + 0.28 * Math.sin(2.0 * theta + phase);
                double distNorm = Math.hypot(rx / radX, rz / radZ) / warp;
                if (distNorm > 1.0) {
                    continue;
                }

                BlockPos colSurface = FeatureHelper.findSurfaceNear(level, origin.getX() + dx, origin.getY(), origin.getZ() + dz, 3);
                if (colSurface == null || FeatureHelper.isOpenSpace(colSurface, level)) {
                    continue;
                }

                int colTop = Math.max(1, Mth.floor((1.0 - distNorm * 0.78) * maxHeight + random.nextDouble() * 0.45));
                // Anchor 2 blocks downward into the hillside so no edge hangs in air
                for (int y = -2; y <= colTop; y++) {
                    BlockPos placePos = colSurface.above(y);
                    if (!level.ensureCanWrite(placePos)) {
                        continue;
                    }
                    BlockState existing = level.getBlockState(placePos);
                    if (y < 0 && existing.isSolid() && !existing.isAir()) {
                        continue;
                    }
                    if (!existing.isAir() && existing.getBlock() != stone && existing.getBlock() != cobble) {
                        continue;
                    }
                    Block chosen;
                    if (y <= 1 && distNorm > 0.55 && random.nextFloat() < 0.20F) {
                        chosen = sulfur;
                    } else if (distNorm > 0.45 || y == colTop) {
                        chosen = random.nextFloat() < 0.65F ? cobble : stone;
                    } else {
                        chosen = random.nextFloat() < 0.35F ? cobble : stone;
                    }
                    FeatureHelper.setBlockSafe(level, placePos, chosen.defaultBlockState());
                    placedAny = true;
                }

                if (distNorm > 0.68 && shadedBaseSpot == null) {
                    shadedBaseSpot = colSurface.offset(dx >= 0 ? 1 : -1, 0, dz >= 0 ? 1 : -1);
                }
            }
        }

        // Occasional mushrooms nestled against the shaded base of the outcrop
        if (placedAny && shadedBaseSpot != null && random.nextFloat() < 0.22F) {
            BlockPos ground = FeatureHelper.findSurfaceNear(level, shadedBaseSpot.getX(), origin.getY(), shadedBaseSpot.getZ(), 2);
            if (ground != null && level.ensureCanWrite(ground.above()) && level.isEmptyBlock(ground.above())
                    && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)) {
                Block mushroom = (random.nextFloat() < 0.7F ? ModBlocks.RED_KRASYRUM_MUSHROOM : ModBlocks.ORANGE_KRASYRUM_MUSHROOM).get();
                Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                FeatureHelper.setBlockSafe(level, ground.above(), mushroom.defaultBlockState().setValue(KrasyrumMushroomBlock.FACING, facing));
            }
        }

        return placedAny;
    }
}
