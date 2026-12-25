package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.BarkShelfFungusBlock;
import com.dargonboi.krasyrum.block.KarstFernBlock;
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
 * Sparse pale leafless {@code calcified_log} dead trees inside
 * {@code krasyrum:krasyrum_dark_forest}, creating stark pale-vs-crimson contrast
 * with crooked bare branches, {@code bark_shelf_fungus}, base {@code crimson_bracken},
 * and 1–2 solitary hanging {@code crimson_lantern_vine}s.
 */
public class CalcifiedDarkTreeFeature extends Feature<NoneFeatureConfiguration> {

    public CalcifiedDarkTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos ground = DarkForestHelper.findForestGround(
                level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 5);
        if (ground == null || ground.getY() < 102 || ground.getY() > 152) {
            return false;
        }
        if (!DarkForestHelper.isForestTerrain(level.getBlockState(ground))) {
            return false;
        }
        if (DarkForestHelper.hasNearbyWater(level, ground, 7) || DarkForestHelper.hasNearbyLog(level, ground, 8)) {
            return false;
        }

        int height = 7 + random.nextInt(9); // 7..15 blocks tall
        boolean twoByTwoBase = height >= 11 && random.nextFloat() < 0.55F;

        for (int y = 1; y <= height; y++) {
            BlockPos check = ground.above(y);
            if (!level.ensureCanWrite(check) || !DarkForestHelper.canPlaceForestWoodOrLeaf(level, check)) {
                return false;
            }
        }

        Block calcified = Krasyrum.BLOCKMAP.get("calcified_log").get();
        BlockState logY = calcified.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        Block bracken = Krasyrum.BLOCKMAP.get("crimson_bracken").get();

        // Anchor base solidly downward (2-4 blocks)
        FeatureHelper.setBlockSafe(level, ground, logY);
        DarkForestHelper.anchorLogDownward(level, ground, logY, 4);

        if (twoByTwoBase) {
            for (int[] off : new int[][]{{1, 0}, {0, 1}, {1, 1}}) {
                BlockPos b = ground.offset(off[0], 0, off[1]);
                if (level.ensureCanWrite(b)) {
                    FeatureHelper.setBlockSafe(level, b, logY);
                    DarkForestHelper.anchorLogDownward(level, b, logY, 4);
                }
            }
        } else {
            // Subtle flared buttress root stub
            int stubs = 1 + random.nextInt(2);
            for (int i = 0; i < stubs; i++) {
                Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                BlockPos stub = ground.relative(d);
                if (level.ensureCanWrite(stub)) {
                    FeatureHelper.setBlockSafe(level, stub, logY);
                    DarkForestHelper.anchorLogDownward(level, stub, logY, 3);
                }
            }
        }

        // Gnarled, gently leaning bare trunk
        double leanAz = random.nextDouble() * Mth.TWO_PI;
        double leanX = Math.cos(leanAz);
        double leanZ = Math.sin(leanAz);
        double maxLean = 1.0 + random.nextDouble() * 1.5;

        BlockPos prev = ground;
        List<BlockPos> branchTips = new ArrayList<>();
        for (int dy = 1; dy <= height; dy++) {
            double t = (double) dy / height;
            BlockPos curr = ground.offset(
                    (int) Math.round(leanX * maxLean * Math.pow(t, 1.3)),
                    dy,
                    (int) Math.round(leanZ * maxLean * Math.pow(t, 1.3))
            );
            if (!level.ensureCanWrite(curr) || !DarkForestHelper.canPlaceForestWoodOrLeaf(level, curr)) {
                break;
            }
            FeatureHelper.setBlockSafe(level, curr, logY);
            if (twoByTwoBase && t < 0.35) {
                for (int[] off : new int[][]{{1, 0}, {0, 1}, {1, 1}}) {
                    BlockPos n = curr.offset(off[0], 0, off[1]);
                    if (level.ensureCanWrite(n) && DarkForestHelper.canPlaceForestWoodOrLeaf(level, n)) {
                        FeatureHelper.setBlockSafe(level, n, logY);
                    }
                }
            }
            if (prev.getX() != curr.getX() && prev.getZ() != curr.getZ()) {
                BlockPos bridge = new BlockPos(curr.getX(), prev.getY(), prev.getZ());
                if (level.ensureCanWrite(bridge) && DarkForestHelper.canPlaceForestWoodOrLeaf(level, bridge)) {
                    FeatureHelper.setBlockSafe(level, bridge, logY);
                }
            }
            // Occasional bark_shelf_fungus dotting the pale bark
            if (dy >= 2 && dy <= 7 && random.nextFloat() < 0.28F) {
                Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                BlockPos sp = curr.relative(side);
                if (level.ensureCanWrite(sp) && level.isEmptyBlock(sp) && level.getFluidState(sp).isEmpty()) {
                    BlockState ss = shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, side);
                    if (ss.canSurvive(level, sp)) {
                        FeatureHelper.setBlockSafe(level, sp, ss);
                    }
                }
            }
            prev = curr;
        }

        // 3-5 crooked asymmetric bare limbs with proper RotatedPillarBlock.AXIS
        int limbs = 3 + random.nextInt(3);
        double limbAz = random.nextDouble() * Mth.TWO_PI;
        for (int i = 0; i < limbs; i++) {
            double angle = limbAz + (Mth.TWO_PI * i) / limbs + (random.nextDouble() - 0.5) * 0.45;
            double dirX = Math.cos(angle);
            double dirZ = Math.sin(angle);
            Direction.Axis axis = Math.abs(dirX) >= Math.abs(dirZ) ? Direction.Axis.X : Direction.Axis.Z;
            BlockState limbState = calcified.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);

            int startDy = Math.max(4, height - 5 + random.nextInt(4));
            double st = (double) startDy / height;
            BlockPos start = ground.offset(
                    (int) Math.round(leanX * maxLean * Math.pow(st, 1.3)),
                    startDy,
                    (int) Math.round(leanZ * maxLean * Math.pow(st, 1.3))
            );
            int limbLen = 2 + random.nextInt(4); // 2..5 blocks bare limb
            BlockPos tip = start;
            for (int s = 1; s <= limbLen; s++) {
                int rise = (s <= 2 && random.nextFloat() < 0.65F) ? 1 : 0;
                BlockPos lp = start.offset((int) Math.round(dirX * s), rise + (s >= 4 ? 1 : 0), (int) Math.round(dirZ * s));
                if (!level.ensureCanWrite(lp) || !DarkForestHelper.canPlaceForestWoodOrLeaf(level, lp)) {
                    break;
                }
                FeatureHelper.setBlockSafe(level, lp, s == 1 && rise == 1 && Math.abs(dirX) < 0.5 && Math.abs(dirZ) < 0.5 ? logY : limbState);
                tip = lp;
            }
            if (!tip.equals(start)) {
                branchTips.add(tip);
            }
        }

        // Optionally hang 1-2 solitary crimson_lantern_vines from dead branches
        int vinesToHang = random.nextFloat() < 0.65F ? (1 + random.nextInt(2)) : 0;
        for (int v = 0; v < vinesToHang && !branchTips.isEmpty(); v++) {
            BlockPos tip = branchTips.remove(random.nextInt(branchTips.size()));
            DarkForestHelper.hangLanternVineStrand(level, tip.below(), 2 + random.nextInt(4), 2, random);
        }

        // Base overgrown_krasyrum_stone & crimson_bracken cluster
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > 5) {
                    continue;
                }
                BlockPos g = DarkForestHelper.findForestGround(level, ground.getX() + dx, ground.getY(), ground.getZ() + dz, 2);
                if (g == null) {
                    continue;
                }
                if (DarkForestHelper.canReplaceFloorWithLoam(level.getBlockState(g)) && random.nextFloat() < 0.55F) {
                    FeatureHelper.setBlockSafe(level, g, overgrown.defaultBlockState());
                }
                BlockPos above = g.above();
                if (level.ensureCanWrite(above) && level.isEmptyBlock(above) && level.getFluidState(above).isEmpty()
                        && KarstFernBlock.isValidSubstrate(level.getBlockState(g)) && random.nextFloat() < 0.35F) {
                    FeatureHelper.setBlockSafe(level, above, bracken.defaultBlockState());
                }
            }
        }

        return true;
    }
}
