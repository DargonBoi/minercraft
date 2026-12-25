package com.dargonboi.krasyrum.world.feature.karst;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Carves collapsed elliptical cenote shafts plunging 16–28 blocks from the upper
 * Alabaster Karst floor down into lower mining levels, holding a sealed calm water
 * pool at the bottom with dry horizontal exit adits just above the waterline.
 */
public class CenoteSinkholeFeature extends Feature<NoneFeatureConfiguration> {

    public CenoteSinkholeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        BlockPos rimCenter = FeatureHelper.findSurfaceNear(level, origin.getX(), origin.getY(), origin.getZ(), 8);
        if (rimCenter == null || rimCenter.getY() < 108 || rimCenter.getY() > 163) {
            return false;
        }
        int rimY = rimCenter.getY();

        double upperR = 5.0 + random.nextDouble() * 1.4;
        double lowerR = upperR + 1.8 + random.nextDouble() * 0.8;

        // Full integer-grid flat & dry validation around upper rim (zero cliff-sliced rims or open bays)
        FeatureHelper.BasinBounds rimBasin = FeatureHelper.validateDryBasinFootprint(
                level, rimCenter.getX(), rimY, rimCenter.getZ(), upperR + 1.5, upperR + 1.5, 4, 3
        );
        if (rimBasin == null) {
            return false;
        }
        rimY = Math.min(rimY, rimBasin.minY());

        int dropDepth = 16 + random.nextInt(13); // 16..28 blocks
        int waterDepth = 4 + random.nextInt(3);  // 4..6 blocks
        int poolBottomY = Math.max(40, rimY - dropDepth);
        int waterSurfaceY = poolBottomY + waterDepth - 1;
        if (rimY - waterSurfaceY < 10) {
            return false;
        }

        // Verify solid host rock column underneath before carving
        int solidSamples = 0;
        int totalSamples = 0;
        for (int dy = 2; dy <= dropDepth; dy += 2) {
            for (int dx = -4; dx <= 4; dx += 2) {
                for (int dz = -4; dz <= 4; dz += 2) {
                    BlockPos p = new BlockPos(rimCenter.getX() + dx, rimY - dy, rimCenter.getZ() + dz);
                    totalSamples++;
                    if (level.ensureCanWrite(p)) {
                        BlockState st = level.getBlockState(p);
                        if (st.is(Blocks.LAVA) || st.is(Blocks.WATER) || st.is(ModBlocks.BOILING_WATER_BLOCK.get())) {
                            return false;
                        }
                        if (!st.isAir()) {
                            solidSamples++;
                        }
                    }
                }
            }
        }
        if (solidSamples < totalSamples * 0.85) {
            return false;
        }

        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block alabaster = Krasyrum.BLOCKMAP.get("weathered_alabaster").get();
        Block slate = Krasyrum.BLOCKMAP.get("karst_slate").get();
        Block marble = Krasyrum.BLOCKMAP.get("marble").get();
        Block selenite = Krasyrum.BLOCKMAP.get("selenite_block").get();
        Block seleniteCluster = Krasyrum.BLOCKMAP.get("selenite_cluster").get();

        double rot = random.nextDouble() * Math.PI;
        double cosR = Math.cos(rot);
        double sinR = Math.sin(rot);
        double aspect = 1.15 + random.nextDouble() * 0.30;
        long seed = random.nextLong();

        // Carve elliptical bell shaft & line outer rim / submerged walls cleanly
        int maxRad = Mth.ceil(lowerR + 3.5);
        for (int y = rimY + 2; y >= poolBottomY - 2; y--) {
            double fracDown = Mth.clamp((double) (rimY - y) / dropDepth, 0.0, 1.0);
            double targetR = Mth.lerp(Math.pow(fracDown, 0.72), upperR, lowerR);
            for (int dx = -maxRad; dx <= maxRad; dx++) {
                for (int dz = -maxRad; dz <= maxRad; dz++) {
                    double lx = (dx * cosR + dz * sinR) / aspect;
                    double lz = (-dx * sinR + dz * cosR);
                    double warp = FeatureHelper.smoothNoise2D((rimCenter.getX() + dx) * 0.25, (rimCenter.getZ() + dz) * 0.25, seed + y * 7L) * 0.85;
                    double dist = Math.hypot(lx, lz) + warp;
                    BlockPos pos = new BlockPos(rimCenter.getX() + dx, y, rimCenter.getZ() + dz);
                    if (!level.ensureCanWrite(pos)) {
                        continue;
                    }

                    if (y < poolBottomY) {
                        if (dist <= lowerR + 2.2) {
                            boolean glowBed = y == poolBottomY - 1 && dist <= lowerR - 1.2 && ((Math.abs(dx * 3 + dz * 5) % 9) == 0);
                            Block bedMat = glowBed ? selenite : (y == poolBottomY - 1 && (dx + dz) % 4 == 0 ? marble : slate);
                            FeatureHelper.setBlockSafe(level, pos, bedMat.defaultBlockState());
                        }
                        continue;
                    }

                    if (dist <= targetR) {
                        if (y > rimY) {
                            if (level.getFluidState(pos).isEmpty() && !level.getBlockState(pos).isAir()) {
                                FeatureHelper.setBlockSafe(level, pos, Blocks.AIR.defaultBlockState());
                            }
                        } else if (y <= waterSurfaceY) {
                            FeatureHelper.setBlockSafe(level, pos, Blocks.WATER.defaultBlockState());
                        } else {
                            FeatureHelper.setBlockSafe(level, pos, Blocks.AIR.defaultBlockState());
                        }
                    } else if (dist <= targetR + 1.8) {
                        // Seal lower walls strictly around the pool so water never leaks into lower caves
                        if (y <= waterSurfaceY + 1) {
                            Block wallMat = y == waterSurfaceY + 1 ? travertine : ((Math.abs(dx) + y) % 5 == 0 ? marble : slate);
                            FeatureHelper.setBlockSafe(level, pos, wallMat.defaultBlockState());
                        } else if (y >= rimY - 2 && y <= rimY && !FeatureHelper.isOpenSpace(pos, level)) {
                            Block rimMat = y == rimY ? (dist < targetR + 0.9 ? travertine : alabaster) : slate;
                            FeatureHelper.setBlockSafe(level, pos, rimMat.defaultBlockState());
                        }
                    }
                }
            }
        }

        // Glow selenite accents along pool rim and inner ledges
        for (int i = 0; i < 6; i++) {
            double ang = random.nextDouble() * Math.PI * 2.0;
            int wx = rimCenter.getX() + Mth.floor(Math.cos(ang) * (lowerR - 0.5));
            int wz = rimCenter.getZ() + Mth.floor(Math.sin(ang) * (lowerR - 0.5));
            BlockPos ledge = new BlockPos(wx, waterSurfaceY + 1 + random.nextInt(3), wz);
            if (level.ensureCanWrite(ledge) && level.isEmptyBlock(ledge)) {
                BlockPos under = ledge.below();
                if (level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) {
                    FeatureHelper.setBlockSafe(level, under, selenite.defaultBlockState());
                    FeatureHelper.setBlockSafe(level, ledge, seleniteCluster.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP));
                }
            }
        }

        // Cut 1–2 dry exit adits 2 blocks ABOVE waterline so players can walk into lower mining layer
        int adits = 1 + random.nextInt(2);
        double aditAngle = random.nextDouble() * Math.PI * 2.0;
        int aditFloorY = waterSurfaceY + 2;
        for (int a = 0; a < adits; a++) {
            double theta = aditAngle + a * Math.PI;
            double dirX = Math.cos(theta);
            double dirZ = Math.sin(theta);
            for (int step = Mth.floor(lowerR - 1); step <= Mth.floor(lowerR + 10); step++) {
                int cx = rimCenter.getX() + Mth.floor(dirX * step);
                int cz = rimCenter.getZ() + Mth.floor(dirZ * step);
                for (int w = -1; w <= 1; w++) {
                    int px = cx + Mth.floor(-dirZ * w);
                    int pz = cz + Mth.floor(dirX * w);
                    FeatureHelper.setBlockSafe(level, new BlockPos(px, aditFloorY, pz), travertine.defaultBlockState());
                    for (int h = 1; h <= 3; h++) {
                        BlockPos airPos = new BlockPos(px, aditFloorY + h, pz);
                        if (h == 3 && Math.abs(w) == 1) {
                            continue;
                        }
                        if (level.getFluidState(airPos).isEmpty()) {
                            FeatureHelper.setBlockSafe(level, airPos, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }

        // Hang 2–4 small travertine stalactites along upper cenote overhang
        int stalactites = 2 + random.nextInt(3);
        for (int s = 0; s < stalactites; s++) {
            double ang = random.nextDouble() * Math.PI * 2.0;
            int sx = rimCenter.getX() + Mth.floor(Math.cos(ang) * (upperR - 0.6));
            int sz = rimCenter.getZ() + Mth.floor(Math.sin(ang) * (upperR - 0.6));
            int len = 2 + random.nextInt(3);
            for (int d = 0; d < len; d++) {
                BlockPos stPos = new BlockPos(sx, rimY - 1 - d, sz);
                if (level.ensureCanWrite(stPos) && level.isEmptyBlock(stPos)) {
                    FeatureHelper.setBlockSafe(level, stPos, (d == 0 ? alabaster : travertine).defaultBlockState());
                }
            }
        }

        return true;
    }
}
