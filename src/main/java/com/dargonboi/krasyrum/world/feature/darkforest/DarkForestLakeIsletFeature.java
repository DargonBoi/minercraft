package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.BarkShelfFungusBlock;
import com.dargonboi.krasyrum.block.KarstFernBlock;
import com.dargonboi.krasyrum.block.SteamMossBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Rare mossy open-water island inside natural Dark Forest bays.
 * Scans up to 10 chunk offsets and {@code y = 104..97} (Minecraft's {@code sea_level: 102}
 * top fluid block is {@code y = 101}), allows water depths 2–8 and minimum shore clearance
 * of 4 blocks so typical Dark Forest lakes host scenic islets.
 */
public class DarkForestLakeIsletFeature extends Feature<NoneFeatureConfiguration> {

    public DarkForestLakeIsletFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int baseX = (context.origin().getX() >> 4) << 4;
        int baseZ = (context.origin().getZ() >> 4) << 4;

        BlockPos chosenSurface = null;
        int centerDepth = 0;

        for (int attempt = 0; attempt < 10; attempt++) {
            int cx = (attempt == 0) ? context.origin().getX() : (baseX + random.nextInt(16));
            int cz = (attempt == 0) ? context.origin().getZ() : (baseZ + random.nextInt(16));
            int surfaceY = DrownedLanternTreeFeature.findLakeSurfaceY(level, cx, cz);
            if (surfaceY == Integer.MIN_VALUE) {
                continue;
            }
            BlockPos centerBed = DrownedLanternTreeFeature.findLakebed(level, cx, surfaceY, cz, 9);
            if (centerBed == null) {
                continue;
            }
            int depth = surfaceY - centerBed.getY() + 1; // inclusive of surfaceY
            if (depth < 2 || depth > 8) {
                continue;
            }

            // Require minimum 4 blocks open water clearance from main shore
            boolean clearWater = true;
            for (int dx = -4; dx <= 4 && clearWater; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (dx * dx + dz * dz > 16) {
                        continue;
                    }
                    BlockPos check = new BlockPos(cx + dx, surfaceY, cz + dz);
                    if (!level.ensureCanWrite(check) || !DrownedLanternTreeFeature.isLakeFluid(level.getFluidState(check))) {
                        clearWater = false;
                        break;
                    }
                }
            }
            if (!clearWater) {
                continue;
            }
            if (DrownedLanternTreeFeature.countAirHeadroom(level, cx, surfaceY, cz, 12) < 9) {
                continue;
            }
            chosenSurface = new BlockPos(cx, surfaceY, cz);
            centerDepth = depth;
            break;
        }

        if (chosenSurface == null) {
            return false;
        }

        int ox = chosenSurface.getX();
        int surfaceY = chosenSurface.getY();
        int oz = chosenSurface.getZ();

        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        Block loam = Krasyrum.BLOCKMAP.get("crimson_forest_loam").get();
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();
        Block bracken = Krasyrum.BLOCKMAP.get("crimson_bracken").get();
        Block duskCap = Krasyrum.BLOCKMAP.get("dusk_cap").get();
        Block duskPad = Krasyrum.BLOCKMAP.get("dusk_lily_pad").get();
        Block emberPad = Krasyrum.BLOCKMAP.get("ember_lily_pad").get();

        double rx = 2.6 + random.nextDouble() * 2.5; // 5..10 wide asymmetric islet
        double rz = 2.4 + random.nextDouble() * 2.2;
        double rot = random.nextDouble() * Mth.TWO_PI;
        double cosR = Math.cos(rot);
        double sinR = Math.sin(rot);
        long seed = Mth.getSeed(chosenSurface) ^ random.nextLong();
        int bound = Mth.ceil(Math.max(rx, rz)) + 2;

        int centerTopY = surfaceY + 2;
        for (int dx = -bound; dx <= bound; dx++) {
            for (int dz = -bound; dz <= bound; dz++) {
                double lx = dx * cosR - dz * sinR;
                double lz = dx * sinR + dz * cosR;
                double warp = 1.0 + 0.16 * FeatureHelper.smoothNoise2D((ox + dx) * 0.32, (oz + dz) * 0.32, seed);
                double frac = Math.sqrt((lx * lx) / (rx * rx) + (lz * lz) / (rz * rz)) / warp;
                if (frac > 1.0) {
                    continue;
                }
                int wx = ox + dx;
                int wz = oz + dz;
                double n = FeatureHelper.smoothNoise2D(wx * 0.38, wz * 0.38, seed + 19L);
                int topY = frac < 0.45 ? (n > 0.35 ? surfaceY + 3 : surfaceY + 2)
                        : (frac < 0.78 ? surfaceY + 2 : surfaceY + 1);
                if (dx == 0 && dz == 0) {
                    centerTopY = topY;
                }

                BlockPos bed = DrownedLanternTreeFeature.findLakebed(level, wx, surfaceY, wz, 10);
                int startY = bed != null ? bed.getY() : (surfaceY - centerDepth);
                for (int y = startY; y < topY; y++) {
                    BlockPos p = new BlockPos(wx, y, wz);
                    if (level.ensureCanWrite(p)) {
                        Block underwaterMat = y <= surfaceY ? (n > 0.08 ? cobble : slate) : slate;
                        FeatureHelper.setBlockSafe(level, p, underwaterMat.defaultBlockState());
                    }
                }
                BlockPos capPos = new BlockPos(wx, topY, wz);
                if (level.ensureCanWrite(capPos)) {
                    Block cap = (frac < 0.58 && n > -0.05) ? loam : (frac > 0.85 && n < -0.2 ? slate : overgrown);
                    FeatureHelper.setBlockSafe(level, capPos, cap.defaultBlockState());
                }
            }
        }

        BlockPos crownBase = new BlockPos(ox, centerTopY, oz);
        int archetype = random.nextInt(3);
        if (archetype == 0) {
            placeIsletCrimsonTree(level, crownBase, random);
        } else if (archetype == 1) {
            placeIsletCalcifiedTree(level, crownBase, random);
        } else {
            placeIsletBoulderCluster(level, crownBase, slate, cobble, overgrown, steamMoss, bracken, duskCap, random);
        }

        // Ring islet shores with organic lily drift arcs
        int padsGoal = 6 + random.nextInt(8);
        int padsPlaced = 0;
        for (int tries = 0; tries < 48 && padsPlaced < padsGoal; tries++) {
            double ang = random.nextDouble() * Mth.TWO_PI;
            double dist = Math.max(rx, rz) + 0.8 + random.nextDouble() * 2.8;
            int px = ox + (int) Math.round(Math.cos(ang) * dist);
            int pz = oz + (int) Math.round(Math.sin(ang) * dist);
            BlockPos p = new BlockPos(px, surfaceY + 1, pz);
            if (!level.ensureCanWrite(p) || !level.ensureCanWrite(p.below())) {
                continue;
            }
            if (!level.isEmptyBlock(p) || !DrownedLanternTreeFeature.isLakeFluid(level.getFluidState(p.below()))) {
                continue;
            }
            Block pad = random.nextFloat() < 0.28F ? emberPad : duskPad;
            BlockState st = pad.defaultBlockState();
            if (st.canSurvive(level, p)) {
                FeatureHelper.setBlockSafe(level, p, st);
                padsPlaced++;
            }
        }

        return true;
    }

    private void placeIsletCrimsonTree(WorldGenLevel level, BlockPos base, RandomSource random) {
        Block logBlock = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        BlockState logY = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();

        int height = 6 + random.nextInt(5);
        double leanAz = random.nextDouble() * Mth.TWO_PI;
        double lx = Math.cos(leanAz);
        double lz = Math.sin(leanAz);
        List<BlockPos> anchors = new ArrayList<>();
        FeatureHelper.setBlockSafe(level, base, logY);
        DarkForestHelper.anchorLogDownward(level, base, logY, 3);
        anchors.add(base);

        BlockPos tip = base;
        for (int dy = 1; dy <= height; dy++) {
            double t = (double) dy / height;
            BlockPos curr = base.offset((int) Math.round(lx * 2.2 * Math.pow(t, 1.3)), dy, (int) Math.round(lz * 2.2 * Math.pow(t, 1.3)));
            if (!level.ensureCanWrite(curr) || !DarkForestHelper.canPlaceForestWoodOrLeaf(level, curr)) {
                break;
            }
            FeatureHelper.setBlockSafe(level, curr, logY);
            anchors.add(curr);
            if (dy >= 2 && dy <= 4 && random.nextFloat() < 0.45F) {
                Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                BlockPos sp = curr.relative(d);
                if (level.ensureCanWrite(sp) && level.isEmptyBlock(sp) && level.getFluidState(sp).isEmpty()) {
                    BlockState ss = shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, d);
                    if (ss.canSurvive(level, sp)) {
                        FeatureHelper.setBlockSafe(level, sp, ss);
                    }
                }
            }
            tip = curr;
        }
        DarkForestHelper.placeCanopyCluster(level, tip.above(), 3.2, 3.0, 2.2, anchors, random, true);
    }

    private void placeIsletCalcifiedTree(WorldGenLevel level, BlockPos base, RandomSource random) {
        Block calc = Krasyrum.BLOCKMAP.get("calcified_log").get();
        BlockState logY = calc.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();

        int height = 6 + random.nextInt(5);
        FeatureHelper.setBlockSafe(level, base, logY);
        DarkForestHelper.anchorLogDownward(level, base, logY, 3);
        BlockPos prev = base;
        for (int dy = 1; dy <= height; dy++) {
            BlockPos curr = base.offset(dy > 4 && random.nextFloat() < 0.35F ? 1 : 0, dy, 0);
            if (level.ensureCanWrite(curr)) {
                FeatureHelper.setBlockSafe(level, curr, logY);
                if (dy >= 2 && dy <= 5 && random.nextFloat() < 0.35F) {
                    Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                    BlockPos sp = curr.relative(d);
                    if (level.ensureCanWrite(sp) && level.isEmptyBlock(sp) && level.getFluidState(sp).isEmpty()) {
                        BlockState ss = shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, d);
                        if (ss.canSurvive(level, sp)) {
                            FeatureHelper.setBlockSafe(level, sp, ss);
                        }
                    }
                }
                prev = curr;
            }
        }
        for (Direction d : new Direction[]{Direction.NORTH, Direction.EAST, Direction.WEST}) {
            if (random.nextFloat() < 0.72F) {
                BlockState limb = calc.defaultBlockState().setValue(RotatedPillarBlock.AXIS, d.getAxis());
                int lLen = 2 + random.nextInt(2);
                BlockPos start = prev.below(1 + random.nextInt(2));
                for (int s = 1; s <= lLen; s++) {
                    BlockPos lp = start.relative(d, s).above(s >= 2 ? 1 : 0);
                    if (level.ensureCanWrite(lp) && level.isEmptyBlock(lp)) {
                        FeatureHelper.setBlockSafe(level, lp, limb);
                    }
                }
            }
        }
    }

    private void placeIsletBoulderCluster(
            WorldGenLevel level, BlockPos base, Block slate, Block cobble, Block overgrown,
            Block steamMoss, Block bracken, Block duskCap, RandomSource random
    ) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx * dx + dz * dz > 2) {
                    continue;
                }
                int h = (dx == 0 && dz == 0) ? 2 : 1;
                for (int y = 0; y <= h; y++) {
                    BlockPos p = base.offset(dx, y, dz);
                    if (level.ensureCanWrite(p)) {
                        Block b = (y == h) ? (random.nextFloat() < 0.35F ? overgrown : slate) : (random.nextBoolean() ? slate : cobble);
                        FeatureHelper.setBlockSafe(level, p, b.defaultBlockState());
                    }
                }
                BlockPos topAir = base.offset(dx, h + 1, dz);
                if (level.ensureCanWrite(topAir) && level.isEmptyBlock(topAir) && random.nextFloat() < 0.45F
                        && SteamMossBlock.isValidSubstrate(level.getBlockState(topAir.below()))) {
                    FeatureHelper.setBlockSafe(level, topAir, steamMoss.defaultBlockState());
                }
            }
        }
        int shrooms = 2 + random.nextInt(2);
        for (int i = 0; i < 12 && shrooms > 0; i++) {
            int dx = random.nextInt(5) - 2;
            int dz = random.nextInt(5) - 2;
            BlockPos air = base.offset(dx, 1, dz);
            if (level.ensureCanWrite(air) && level.isEmptyBlock(air) && level.getBlockState(air.below()).isFaceSturdy(level, air.below(), Direction.UP)) {
                FeatureHelper.setBlockSafe(level, air, duskCap.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)));
                shrooms--;
            }
        }
        for (int i = 0; i < 10; i++) {
            int dx = random.nextInt(5) - 2;
            int dz = random.nextInt(5) - 2;
            BlockPos air = base.offset(dx, 1, dz);
            if (level.ensureCanWrite(air) && level.isEmptyBlock(air) && KarstFernBlock.isValidSubstrate(level.getBlockState(air.below())) && random.nextFloat() < 0.45F) {
                FeatureHelper.setBlockSafe(level, air, bracken.defaultBlockState());
            }
        }
    }
}
