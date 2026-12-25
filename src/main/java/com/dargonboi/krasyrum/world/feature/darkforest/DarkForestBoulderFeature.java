package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GlowLichenBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates asymmetric 2–5 block wide {@code volcanic_slate} and
 * {@code krasyrum_cobblestone} boulders anchored 2+ blocks into Dark Forest
 * slopes with creeping surface roots and pale lichen/flora accents.
 */
public class DarkForestBoulderFeature extends Feature<NoneFeatureConfiguration> {

    public DarkForestBoulderFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos center = DarkForestHelper.findForestGround(
                level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 4);
        if (center == null || center.getY() < 102 || center.getY() > 152) {
            return false;
        }
        if (!DarkForestHelper.isForestTerrain(level.getBlockState(center))) {
            return false;
        }
        if (DarkForestHelper.hasNearbyWater(level, center, 8)) {
            return false;
        }

        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block log = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        GlowLichenBlock lichen = (GlowLichenBlock) Krasyrum.BLOCKMAP.get("pale_cavern_lichen").get();
        Block duskCap = Krasyrum.BLOCKMAP.get("dusk_cap").get();

        double rx = 1.4 + random.nextDouble() * 1.4; // 2..5 wide
        double rz = 1.2 + random.nextDouble() * 1.3;
        double peakH = 1.8 + random.nextDouble() * 1.8;
        double rot = random.nextDouble() * Mth.TWO_PI;
        double cosR = Math.cos(rot);
        double sinR = Math.sin(rot);
        int ceilR = Mth.ceil(Math.max(rx, rz)) + 1;
        long seed = random.nextLong();
        boolean placedAny = false;

        for (int dx = -ceilR; dx <= ceilR; dx++) {
            for (int dz = -ceilR; dz <= ceilR; dz++) {
                double lx = dx * cosR - dz * sinR;
                double lz = dx * sinR + dz * cosR;
                double norm = (lx * lx) / (rx * rx) + (lz * lz) / (rz * rz);
                if (norm > 1.0) {
                    continue;
                }
                BlockPos colGround = DarkForestHelper.findForestGround(level, center.getX() + dx, center.getY(), center.getZ() + dz, 3);
                if (colGround == null) {
                    continue;
                }
                int colH = Math.max(1, (int) Math.round(peakH * (1.0 - norm * 0.72)));
                for (int y = -2; y <= colH; y++) {
                    BlockPos p = new BlockPos(center.getX() + dx, center.getY() + y, center.getZ() + dz);
                    if (!level.ensureCanWrite(p)) {
                        continue;
                    }
                    if (y < 0 && !FeatureHelper.isOpenSpace(p, level)) {
                        continue;
                    }
                    if (DarkForestHelper.isProtectedForestStructure(level.getBlockState(p))) {
                        continue;
                    }
                    double n = FeatureHelper.smoothNoise2D(p.getX() * 0.45 + y * 0.25, p.getZ() * 0.45, seed);
                    Block stone = (n > 0.12 || y == colH) ? slate : cobble;
                    FeatureHelper.setBlockSafe(level, p, stone.defaultBlockState());
                    placedAny = true;
                }

                // Accent rock shelf top or base crevices with lichen & dusk_cap
                BlockPos topAir = new BlockPos(center.getX() + dx, center.getY() + colH + 1, center.getZ() + dz);
                if (level.ensureCanWrite(topAir) && level.isEmptyBlock(topAir) && level.getFluidState(topAir).isEmpty()) {
                    if (norm > 0.55 && random.nextFloat() < 0.22F) {
                        FeatureHelper.setBlockSafe(level, topAir, lichen.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true));
                    } else if (norm > 0.70 && random.nextFloat() < 0.16F) {
                        FeatureHelper.setBlockSafe(level, topAir, duskCap.defaultBlockState());
                    }
                }
            }
        }

        // 1-2 creeping darkwood roots hugging one boulder flank
        if (placedAny) {
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockState rootState = log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, side.getAxis());
            BlockPos rootStart = center.relative(side, Mth.ceil(rx));
            BlockPos rootGround = DarkForestHelper.findForestGround(level, rootStart.getX(), center.getY(), rootStart.getZ(), 2);
            if (rootGround != null && DarkForestHelper.canPlaceForestWoodOrLeaf(level, rootGround.above())) {
                FeatureHelper.setBlockSafe(level, rootGround.above(), rootState);
                FeatureHelper.setBlockSafe(level, rootGround.above().relative(side.getOpposite()), rootState);
            }
        }

        return placedAny;
    }
}
