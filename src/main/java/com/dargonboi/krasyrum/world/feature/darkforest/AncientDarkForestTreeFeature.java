package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.BarkShelfFungusBlock;
import com.dargonboi.krasyrum.block.SteamMossBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Rare, monumental old-growth Dark Forest landmark tree featuring a thick
 * {@code 3x3}–{@code 4x4} tapering trunk (18–26 blocks tall), sprawling anchored
 * buttress roots, 4–6 heavy angled boughs (7–12 blocks reach) supporting wide
 * overlapping crimson dome crowns, generous {@code bark_shelf_fungus}, and long
 * {@code crimson_lantern_vine} curtains.
 */
public class AncientDarkForestTreeFeature extends Feature<NoneFeatureConfiguration> {

    public AncientDarkForestTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos ground = DarkForestHelper.findForestGround(
                level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 5);
        if (ground == null || ground.getY() < 103 || ground.getY() > 146) {
            return false;
        }
        if (!DarkForestHelper.isForestTerrain(level.getBlockState(ground))) {
            return false;
        }
        if (DarkForestHelper.hasNearbyWater(level, ground, 10) || DarkForestHelper.hasNearbyLog(level, ground, 16)) {
            return false;
        }

        int height = 18 + random.nextInt(9); // 18..26 blocks tall
        boolean fourByFour = random.nextFloat() < 0.45F;

        // Validate vertical headroom and grounded base footprint
        for (int y = 1; y <= height + 2; y++) {
            BlockPos check = ground.above(y);
            if (!level.ensureCanWrite(check) || !DarkForestHelper.canPlaceForestWoodOrLeaf(level, check)) {
                return false;
            }
        }
        int baseMin = fourByFour ? -1 : -1;
        int baseMax = fourByFour ? 2 : 1;
        int minSupportY = ground.getY();
        int maxSupportY = ground.getY();
        for (int dx = baseMin; dx <= baseMax; dx++) {
            for (int dz = baseMin; dz <= baseMax; dz++) {
                BlockPos sup = DarkForestHelper.findForestGround(level, ground.getX() + dx, ground.getY(), ground.getZ() + dz, 4);
                if (sup == null) {
                    return false;
                }
                minSupportY = Math.min(minSupportY, sup.getY());
                maxSupportY = Math.max(maxSupportY, sup.getY());
            }
        }
        if (maxSupportY - minSupportY > 5) {
            return false;
        }

        Block logBlock = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        BlockState logY = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();

        List<BlockPos> logAnchors = new ArrayList<>();

        // 1) Sprawling flared buttress roots anchored 3-5 blocks downward into slopes
        int rootCount = 4 + random.nextInt(3); // 4..6 roots
        double rootAz = random.nextDouble() * Mth.TWO_PI;
        for (int r = 0; r < rootCount; r++) {
            double theta = rootAz + (Mth.TWO_PI * r) / rootCount + (random.nextDouble() - 0.5) * 0.28;
            double cosT = Math.cos(theta);
            double sinT = Math.sin(theta);
            int rootLen = 3 + random.nextInt(3); // 3..5 blocks outward
            int startH = 3 + random.nextInt(3); // arch height joining trunk at dy = 3..5
            for (int s = 1; s <= rootLen; s++) {
                double t = (double) s / rootLen;
                int rx = (int) Math.round(cosT * (s + (fourByFour ? 0.5 : 0.0)));
                int rz = (int) Math.round(sinT * (s + (fourByFour ? 0.5 : 0.0)));
                int topDy = Math.max(0, (int) Math.round(startH * Math.pow(1.0 - t, 1.35)));
                BlockPos topRoot = ground.offset(rx, topDy, rz);
                if (!level.ensureCanWrite(topRoot)) {
                    continue;
                }
                if (topDy >= 2 && s >= 2 && random.nextFloat() < 0.35F) {
                    // Occasional root arch leaving 1-block gap underneath near outer flare
                    FeatureHelper.setBlockSafe(level, topRoot, logY);
                    logAnchors.add(topRoot);
                } else {
                    for (int y = 0; y <= topDy; y++) {
                        BlockPos rp = ground.offset(rx, y, rz);
                        if (level.ensureCanWrite(rp)) {
                            FeatureHelper.setBlockSafe(level, rp, logY);
                            logAnchors.add(rp);
                        }
                    }
                    DarkForestHelper.anchorLogDownward(level, ground.offset(rx, 0, rz), logY, 5);
                }

                // Tuck small patches of overgrown_krasyrum_stone & steam_moss into root flares
                BlockPos nearGround = DarkForestHelper.findForestGround(level, ground.getX() + rx, ground.getY(), ground.getZ() + rz, 3);
                if (nearGround != null && DarkForestHelper.canReplaceFloorWithLoam(level.getBlockState(nearGround))) {
                    FeatureHelper.setBlockSafe(level, nearGround, overgrown.defaultBlockState());
                    BlockPos mossPos = nearGround.above();
                    if (level.ensureCanWrite(mossPos) && level.isEmptyBlock(mossPos) && level.getFluidState(mossPos).isEmpty()
                            && SteamMossBlock.isValidSubstrate(overgrown.defaultBlockState()) && random.nextFloat() < 0.38F) {
                        FeatureHelper.setBlockSafe(level, mossPos, steamMoss.defaultBlockState());
                    }
                }
            }
        }

        // 2) Thick 3x3 or 4x4 tapering gnarled trunk with slight organic lean
        double leanDirX = Math.cos(random.nextDouble() * Mth.TWO_PI);
        double leanDirZ = Math.sin(random.nextDouble() * Mth.TWO_PI);
        double leanAmp = 1.0 + random.nextDouble() * 1.4;
        BlockPos trunkTop = ground;

        for (int dy = 0; dy <= height; dy++) {
            double t = (double) dy / height;
            int offX = (int) Math.round(leanDirX * leanAmp * Math.sin(t * Mth.PI * 0.85));
            int offZ = (int) Math.round(leanDirZ * leanAmp * Math.sin(t * Mth.PI * 0.85));
            int cMin;
            int cMax;
            if (fourByFour) {
                if (t < 0.38) {
                    cMin = -1; cMax = 2; // 4x4
                } else if (t < 0.72) {
                    cMin = -1; cMax = 1; // 3x3
                } else {
                    cMin = 0; cMax = 1; // 2x2
                }
            } else {
                if (t < 0.55) {
                    cMin = -1; cMax = 1; // 3x3
                } else if (t < 0.85) {
                    cMin = 0; cMax = 1; // 2x2
                } else {
                    cMin = 0; cMax = 0; // 1x1 tip
                }
            }

            for (int dx = cMin; dx <= cMax; dx++) {
                for (int dz = cMin; dz <= cMax; dz++) {
                    // Soften corners slightly for gnarled organic bark silhouette
                    boolean isCorner = (dx == cMin || dx == cMax) && (dz == cMin || dz == cMax);
                    if (isCorner && (cMax - cMin) >= 2 && (dy > 4 && ((dx + dz + dy) & 3) == 0)) {
                        continue;
                    }
                    BlockPos pos = ground.offset(offX + dx, dy, offZ + dz);
                    if (level.ensureCanWrite(pos)) {
                        FeatureHelper.setBlockSafe(level, pos, logY);
                        logAnchors.add(pos);
                        if (dy == 0) {
                            DarkForestHelper.anchorLogDownward(level, pos, logY, 5);
                        }
                    }
                }
            }
            trunkTop = ground.offset(offX, dy, offZ);

            // Generous bark_shelf_fungus along the damp lower & mid trunk
            if (dy >= 2 && dy <= 10 && random.nextFloat() < 0.45F) {
                Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                int sx = offX + (out == Direction.EAST ? cMax + 1 : out == Direction.WEST ? cMin - 1 : random.nextInt(cMax - cMin + 1) + cMin);
                int sz = offZ + (out == Direction.SOUTH ? cMax + 1 : out == Direction.NORTH ? cMin - 1 : random.nextInt(cMax - cMin + 1) + cMin);
                BlockPos shelfPos = ground.offset(sx, dy, sz);
                if (level.ensureCanWrite(shelfPos) && level.isEmptyBlock(shelfPos) && level.getFluidState(shelfPos).isEmpty()) {
                    BlockState shelfState = shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, out);
                    if (shelfState.canSurvive(level, shelfPos)) {
                        FeatureHelper.setBlockSafe(level, shelfPos, shelfState);
                    }
                }
            }
        }

        // 3) 4-6 heavy angled boughs (2x2 tapering to 1x1, reaching 7-12 blocks outward)
        int boughCount = 4 + random.nextInt(3);
        double boughAz = random.nextDouble() * Mth.TWO_PI;
        List<BlockPos> canopyUndersides = new ArrayList<>();

        for (int b = 0; b < boughCount; b++) {
            double angle = boughAz + (Mth.TWO_PI * b) / boughCount + (random.nextDouble() - 0.5) * 0.34;
            double dirX = Math.cos(angle);
            double dirZ = Math.sin(angle);
            Direction.Axis axis = Math.abs(dirX) >= Math.abs(dirZ) ? Direction.Axis.X : Direction.Axis.Z;
            BlockState boughState = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);

            int startDy = height - 6 + random.nextInt(4);
            int reach = 7 + random.nextInt(6); // 7..12 blocks outward
            double riseSlope = 0.25 + random.nextDouble() * 0.30;
            BlockPos boughTip = ground.above(startDy);

            for (int s = 1; s <= reach; s++) {
                double t = (double) s / reach;
                int bx = (int) Math.round(dirX * s);
                int bz = (int) Math.round(dirZ * s);
                int by = startDy + (int) Math.round(s * riseSlope - 0.8 * Math.pow(t, 2.2));
                BlockPos bp = ground.offset(bx, by, bz);
                if (!level.ensureCanWrite(bp) || !DarkForestHelper.canPlaceForestWoodOrLeaf(level, bp)) {
                    break;
                }
                FeatureHelper.setBlockSafe(level, bp, boughState);
                logAnchors.add(bp);
                if (t < 0.55) {
                    BlockPos thick = bp.below();
                    if (level.ensureCanWrite(thick) && DarkForestHelper.canPlaceForestWoodOrLeaf(level, thick)) {
                        FeatureHelper.setBlockSafe(level, thick, boughState);
                        logAnchors.add(thick);
                    }
                    BlockPos wide = bp.offset(axis == Direction.Axis.X ? 0 : 1, 0, axis == Direction.Axis.X ? 1 : 0);
                    if (level.ensureCanWrite(wide) && DarkForestHelper.canPlaceForestWoodOrLeaf(level, wide)) {
                        FeatureHelper.setBlockSafe(level, wide, boughState);
                        logAnchors.add(wide);
                    }
                }
                // Bark shelf fungus tucked along limb undersides
                if (s >= 2 && s <= reach - 2 && random.nextFloat() < 0.30F) {
                    Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                    BlockPos sp = bp.relative(side);
                    if (level.ensureCanWrite(sp) && level.isEmptyBlock(sp) && level.getFluidState(sp).isEmpty()) {
                        BlockState ss = shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, side);
                        if (ss.canSurvive(level, sp)) {
                            FeatureHelper.setBlockSafe(level, sp, ss);
                        }
                    }
                }
                if (s >= 3) {
                    canopyUndersides.add(bp.below());
                }
                boughTip = bp;
            }

            // Wide overlapping dome-like crown at every heavy bough tip
            double cRx = 4.2 + random.nextDouble() * 1.4;
            double cRz = 4.0 + random.nextDouble() * 1.4;
            DarkForestHelper.placeCanopyCluster(level, boughTip.above(), cRx, cRz, 2.8 + random.nextDouble() * 0.8, logAnchors, random, false);
            for (int ox = -2; ox <= 2; ox++) {
                for (int oz = -2; oz <= 2; oz++) {
                    if (ox * ox + oz * oz <= 5) {
                        canopyUndersides.add(boughTip.offset(ox, -1, oz));
                    }
                }
            }
        }

        // Central upper dome crown unifying the bough canopies
        DarkForestHelper.placeCanopyCluster(level, trunkTop.above(2), 6.2, 5.9, 3.6, logAnchors, random, false);

        // Long dramatic crimson_lantern_vine drapery (4-9 blocks, stopping >= 2 above ground)
        for (BlockPos under : canopyUndersides) {
            if (random.nextFloat() < 0.28F) {
                int len = 4 + random.nextInt(6); // 4..9 blocks
                DarkForestHelper.hangLanternVineStrand(level, under, len, 2, random);
            }
        }

        return true;
    }
}
