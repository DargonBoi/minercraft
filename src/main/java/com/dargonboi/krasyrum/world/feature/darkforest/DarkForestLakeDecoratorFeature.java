package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.AshKelpBlock;
import com.dargonboi.krasyrum.block.BarkShelfFungusBlock;
import com.dargonboi.krasyrum.block.CinderReedsBlock;
import com.dargonboi.krasyrum.block.FluidLoggedSupport;
import com.dargonboi.krasyrum.block.SteamMossBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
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
 * Decorates natural terrain-generated Dark Forest lakes and bays by scanning dynamically
 * across {@code y = 104..97} (Minecraft's {@code sea_level: 102} fills {@code y <= 101}, so
 * {@code y = 102} is air!). Populates coves with sweeping lily drifts (6–14 pads),
 * {@code dusk_kelp} (1–5 tall), {@code thermal_seagrass}, sparse {@code sunken_lantern_bulb}s,
 * submerged logs, shoreline boulders, roots, reeds, moss, and overhanging trees.
 */
public class DarkForestLakeDecoratorFeature extends Feature<NoneFeatureConfiguration> {

    public DarkForestLakeDecoratorFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int ox = context.origin().getX();
        int oz = context.origin().getZ();

        int refSurfaceY = findNearbyLakeSurfaceY(level, ox, oz, 7);
        if (refSurfaceY == Integer.MIN_VALUE) {
            return false;
        }

        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block silt = Krasyrum.BLOCKMAP.get("thermal_silt").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();
        Block reeds = Krasyrum.BLOCKMAP.get("cinder_reeds").get();
        Block seagrass = Krasyrum.BLOCKMAP.get("thermal_seagrass").get();
        Block duskKelp = Krasyrum.BLOCKMAP.get("dusk_kelp").get();
        Block lanternBulb = Krasyrum.BLOCKMAP.get("sunken_lantern_bulb").get();
        Block duskPad = Krasyrum.BLOCKMAP.get("dusk_lily_pad").get();
        Block emberPad = Krasyrum.BLOCKMAP.get("ember_lily_pad").get();
        Block log = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();

        long seed = level.getSeed();
        int radius = 10;
        boolean placedAny = false;

        List<BlockPos> coveSurfaceSpots = new ArrayList<>();
        List<BlockPos> shorelineSpots = new ArrayList<>();
        List<BlockPos> submergedBedSpots = new ArrayList<>();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                int wx = ox + dx;
                int wz = oz + dz;
                int surfaceY = DrownedLanternTreeFeature.findLakeSurfaceY(level, wx, wz);

                if (surfaceY != Integer.MIN_VALUE) {
                    BlockPos waterPos = new BlockPos(wx, surfaceY, wz);
                    int shoreDist = DrownedLanternTreeFeature.distanceToShore(level, wx, surfaceY, wz, 7);
                    if (shoreDist >= 1 && shoreDist <= 6) {
                        coveSurfaceSpots.add(waterPos.above());
                    }

                    BlockPos floor = DrownedLanternTreeFeature.findLakebed(level, wx, surfaceY, wz, 16);
                    if (floor == null) {
                        continue;
                    }
                    int depth = surfaceY - floor.getY() + 1;
                    BlockState fState = level.getBlockState(floor);
                    if (!fState.isFaceSturdy(level, floor, Direction.UP)
                            || (!fState.is(silt) && !fState.is(slate) && !fState.is(cobble)
                            && !fState.is(overgrown) && !fState.is(Krasyrum.BLOCKMAP.get("krasyrum_stone").get()))) {
                        continue;
                    }
                    submergedBedSpots.add(floor);

                    BlockPos cell = floor.above();
                    if (!level.ensureCanWrite(cell)
                            || !DrownedLanternTreeFeature.isLakeFluid(level.getFluidState(cell))) {
                        continue;
                    }

                    double kelpN = FeatureHelper.smoothNoise2D(wx * 0.28, wz * 0.28, seed + 3313L);
                    double grassN = FeatureHelper.smoothNoise2D(wx * 0.36, wz * 0.36, seed + 4447L);
                    double bulbN = FeatureHelper.smoothNoise2D(wx * 0.42, wz * 0.42, seed + 4987L);

                    if (depth >= 3 && bulbN > 0.28 && random.nextFloat() < 0.16F) {
                        FeatureHelper.setBlockSafe(level, cell, FeatureHelper.withOceanFluid(level, cell, lanternBulb.defaultBlockState()));
                        placedAny = true;
                    } else if (depth >= 2 && kelpN > 0.30 && random.nextFloat() < 0.10F) {
                        int maxKelpH = Math.min(5, Math.max(1, depth - 1));
                        int kelpH = 1 + random.nextInt(maxKelpH);
                        for (int k = 0; k < kelpH; k++) {
                            BlockPos kp = cell.above(k);
                            if (!level.ensureCanWrite(kp) || !DrownedLanternTreeFeature.isLakeFluid(level.getFluidState(kp))) {
                                break;
                            }
                            boolean isTop = (k == kelpH - 1)
                                    || kp.getY() >= surfaceY
                                    || !DrownedLanternTreeFeature.isLakeFluid(level.getFluidState(kp.above()));
                            BlockState kState = duskKelp.defaultBlockState().setValue(AshKelpBlock.TIP, isTop);
                            FeatureHelper.setBlockSafe(level, kp, FeatureHelper.withOceanFluid(level, kp, kState));
                            placedAny = true;
                            if (isTop) {
                                break;
                            }
                        }
                    } else if (depth <= 7 && grassN > 0.20 && random.nextFloat() < 0.22F) {
                        FeatureHelper.setBlockSafe(level, cell, FeatureHelper.withOceanFluid(level, cell, seagrass.defaultBlockState()));
                        placedAny = true;
                    }
                } else {
                    BlockPos bank = findDryBank(level, wx, wz, refSurfaceY);
                    if (bank != null && isAdjacentToLake(level, bank.getX(), bank.getZ(), refSurfaceY, 2)) {
                        shorelineSpots.add(bank);
                    }
                }
            }
        }

        // 1) Loose, organic cove lily mats (4-8 pads hugging banks/coveline, center open)
        if (!coveSurfaceSpots.isEmpty() && random.nextFloat() < 0.62F) {
            BlockPos clusterCenter = coveSurfaceSpots.get(random.nextInt(coveSurfaceSpots.size()));
            int padGoal = 4 + random.nextInt(5); // 4..8 pads
            int placedPads = 0;
            for (int tries = 0; tries < 36 && placedPads < padGoal; tries++) {
                int lx = random.nextInt(9) - 4;
                int lz = random.nextInt(9) - 4;
                if (lx * lx + lz * lz > 16) {
                    continue;
                }
                BlockPos padPos = clusterCenter.offset(lx, 0, lz);
                if (!level.ensureCanWrite(padPos) || !level.ensureCanWrite(padPos.below())) {
                    continue;
                }
                if (!level.isEmptyBlock(padPos) || !DrownedLanternTreeFeature.isLakeFluid(level.getFluidState(padPos.below()))) {
                    continue;
                }
                if (DrownedLanternTreeFeature.distanceToShore(level, padPos.getX(), padPos.getY() - 1, padPos.getZ(), 7) > 7) {
                    continue;
                }
                double clumpN = FeatureHelper.smoothNoise2D(padPos.getX() * 0.44, padPos.getZ() * 0.44, seed + 6101L);
                if (placedPads > 0 && clumpN < -0.22) {
                    continue;
                }
                Block pad = random.nextFloat() < 0.22F ? emberPad : duskPad;
                BlockState state = pad.defaultBlockState();
                if (state.canSurvive(level, padPos)) {
                    FeatureHelper.setBlockSafe(level, padPos, state);
                    placedPads++;
                    placedAny = true;
                }
            }
        }

        // 2) Submerged fallen logs resting on lakebed slopes
        if (!submergedBedSpots.isEmpty() && random.nextFloat() < 0.35F) {
            BlockPos bedAnchor = submergedBedSpots.get(random.nextInt(submergedBedSpots.size()));
            if (placeSubmergedFallenLog(level, bedAnchor, refSurfaceY, log, random)) {
                placedAny = true;
            }
        }

        // 3) Shoreline Steam Moss & Cinder Reeds (strictly dry bank with air above)
        for (BlockPos bank : shorelineSpots) {
            BlockPos above = bank.above();
            if (!level.ensureCanWrite(above) || !level.isEmptyBlock(above) || !level.getFluidState(above).isEmpty()) {
                continue;
            }
            BlockState sub = level.getBlockState(bank);
            double mossN = FeatureHelper.smoothNoise2D(bank.getX() * 0.34, bank.getZ() * 0.34, seed + 5107L);
            double reedN = FeatureHelper.smoothNoise2D(bank.getX() * 0.42, bank.getZ() * 0.42, seed + 5527L);

            if (reedN > 0.22 && CinderReedsBlock.isValidSubstrate(sub) && random.nextFloat() < 0.38F) {
                BlockState baseReed = reeds.defaultBlockState().setValue(CinderReedsBlock.TIP, true);
                if (baseReed.canSurvive(level, above)) {
                    int h = random.nextFloat() < 0.42F ? 2 : 1;
                    if (h == 2 && level.ensureCanWrite(above.above()) && level.isEmptyBlock(above.above()) && level.getFluidState(above.above()).isEmpty()) {
                        FeatureHelper.setBlockSafe(level, above, reeds.defaultBlockState().setValue(CinderReedsBlock.TIP, false));
                        FeatureHelper.setBlockSafe(level, above.above(), reeds.defaultBlockState().setValue(CinderReedsBlock.TIP, true));
                    } else {
                        FeatureHelper.setBlockSafe(level, above, baseReed);
                    }
                    placedAny = true;
                }
            } else if (mossN > 0.14 && bank.getY() <= refSurfaceY + 2 && SteamMossBlock.isValidSubstrate(sub) && random.nextFloat() < 0.48F) {
                FeatureHelper.setBlockSafe(level, above, steamMoss.defaultBlockState());
                placedAny = true;
            }
        }

        // 4) Waterside volcanic_slate boulders
        if (!shorelineSpots.isEmpty() && random.nextFloat() < 0.44F) {
            BlockPos anchor = shorelineSpots.get(random.nextInt(shorelineSpots.size()));
            if (placeShoreBoulder(level, anchor, slate, cobble, overgrown, steamMoss, random)) {
                placedAny = true;
            }
        }

        // 5) Overhanging shore tree, exposed dipping root, or half-submerged driftwood
        if (!shorelineSpots.isEmpty()) {
            float pick = random.nextFloat();
            BlockPos anchor = shorelineSpots.get(random.nextInt(shorelineSpots.size()));
            if (pick < 0.24F) {
                if (placeOverhangingShoreTree(level, anchor, refSurfaceY, log, shelf, random)) {
                    placedAny = true;
                }
            } else if (pick < 0.50F) {
                if (placeShorelineRoot(level, anchor, refSurfaceY, log, shelf, random)) {
                    placedAny = true;
                }
            } else if (pick < 0.72F) {
                if (placeHalfSubmergedDriftwood(level, anchor, refSurfaceY, log, shelf, steamMoss, random)) {
                    placedAny = true;
                }
            }
        }

        return placedAny;
    }

    private boolean placeSubmergedFallenLog(WorldGenLevel level, BlockPos bedStart, int surfaceY, Block log, RandomSource random) {
        Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockState logState = log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, dir.getAxis());
        int len = 4 + random.nextInt(5);
        List<BlockPos> placed = new ArrayList<>();

        for (int i = 0; i < len; i++) {
            int wx = bedStart.getX() + dir.getStepX() * i;
            int wz = bedStart.getZ() + dir.getStepZ() * i;
            BlockPos bed = DrownedLanternTreeFeature.findLakebed(level, wx, surfaceY, wz, 9);
            if (bed == null || surfaceY - bed.getY() < 1) {
                break;
            }
            BlockPos logPos = bed.above();
            if (!level.ensureCanWrite(logPos) || !DrownedLanternTreeFeature.isLakeFluid(level.getFluidState(logPos))) {
                break;
            }
            placed.add(logPos);
        }
        if (placed.size() < 4) {
            return false;
        }
        for (BlockPos p : placed) {
            FeatureHelper.setBlockSafe(level, p, logState);
        }
        return true;
    }

    private boolean placeOverhangingShoreTree(WorldGenLevel level, BlockPos bank, int surfaceY, Block log, Block shelf, RandomSource random) {
        if (bank.getY() < surfaceY || bank.getY() > surfaceY + 3) {
            return false;
        }
        if (DarkForestHelper.hasNearbyLog(level, bank, 6)) {
            return false;
        }
        Direction toWater = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos check = bank.relative(d, 3).atY(surfaceY);
            if (level.ensureCanWrite(check) && DrownedLanternTreeFeature.isLakeFluid(level.getFluidState(check))) {
                toWater = d;
                break;
            }
        }
        if (toWater == null) {
            return false;
        }
        int height = 6 + random.nextInt(4);
        for (int y = 1; y <= height + 2; y++) {
            BlockPos air = bank.above(y);
            if (!level.ensureCanWrite(air) || !level.isEmptyBlock(air)) {
                return false;
            }
        }
        BlockState logY = log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        List<BlockPos> anchors = new ArrayList<>();
        FeatureHelper.setBlockSafe(level, bank, logY);
        DarkForestHelper.anchorLogDownward(level, bank, logY, 3);
        anchors.add(bank);

        BlockPos tip = bank;
        for (int dy = 1; dy <= height; dy++) {
            int reach = (int) Math.round(Math.pow((double) dy / height, 1.3) * 3.5);
            BlockPos curr = bank.relative(toWater, reach).above(dy);
            if (!level.ensureCanWrite(curr) || !DarkForestHelper.canPlaceForestWoodOrLeaf(level, curr)) {
                break;
            }
            FeatureHelper.setBlockSafe(level, curr, logY);
            anchors.add(curr);
            if (dy >= 2 && dy <= 4 && random.nextFloat() < 0.40F) {
                attachShelfIfDry(level, curr, shelf, random, 1.0F);
            }
            tip = curr;
        }
        DarkForestHelper.placeCanopyCluster(level, tip.above(), 3.0, 2.8, 2.1, anchors, random, true);
        return true;
    }

    private boolean placeShoreBoulder(
            WorldGenLevel level, BlockPos anchor, Block slate, Block cobble, Block overgrown, Block steamMoss, RandomSource random
    ) {
        int rad = 1;
        boolean placed = false;
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                if (dx * dx + dz * dz > 2 && random.nextBoolean()) {
                    continue;
                }
                int h = (dx == 0 && dz == 0) ? (1 + random.nextInt(2)) : 1;
                for (int y = -2; y <= h; y++) {
                    BlockPos p = anchor.offset(dx, y, dz);
                    if (!level.ensureCanWrite(p) || DarkForestHelper.isProtectedForestStructure(level.getBlockState(p))) {
                        continue;
                    }
                    if (y < 0 && !FeatureHelper.isOpenSpace(p, level) && !DrownedLanternTreeFeature.isLakeFluid(level.getFluidState(p))) {
                        continue;
                    }
                    Block b = (y == h) ? (random.nextFloat() < 0.25F ? overgrown : slate) : (random.nextBoolean() ? slate : cobble);
                    FeatureHelper.setBlockSafe(level, p, b.defaultBlockState());
                    placed = true;
                }
                BlockPos topAir = anchor.offset(dx, h + 1, dz);
                if (level.ensureCanWrite(topAir) && level.isEmptyBlock(topAir) && level.getFluidState(topAir).isEmpty() && random.nextFloat() < 0.35F) {
                    FeatureHelper.setBlockSafe(level, topAir, steamMoss.defaultBlockState());
                }
            }
        }
        return placed;
    }

    private boolean placeShorelineRoot(
            WorldGenLevel level, BlockPos bank, int surfaceY, Block log, Block shelf, RandomSource random
    ) {
        Direction toWater = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos check = bank.relative(d, 2).atY(surfaceY);
            if (level.ensureCanWrite(check) && DrownedLanternTreeFeature.isLakeFluid(level.getFluidState(check))) {
                toWater = d;
                break;
            }
        }
        if (toWater == null) {
            return false;
        }
        BlockState logAxis = log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, toWater.getAxis());
        int len = 3 + random.nextInt(2);
        for (int i = 0; i < len; i++) {
            int ry = (i == 0) ? Math.min(bank.getY() + 1, surfaceY + 2) : (i == 1 ? surfaceY : surfaceY - 1);
            BlockPos p = bank.relative(toWater, i).atY(ry);
            if (!level.ensureCanWrite(p) || DarkForestHelper.isProtectedForestStructure(level.getBlockState(p))) {
                continue;
            }
            if (i == 0) {
                BlockState logY = log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
                FeatureHelper.setBlockSafe(level, p, logY);
                DarkForestHelper.anchorLogDownward(level, p, logY, 3);
                attachShelfIfDry(level, p, shelf, random, 0.55F);
            } else {
                FeatureHelper.setBlockSafe(level, p, logAxis);
            }
        }
        return true;
    }

    private boolean placeHalfSubmergedDriftwood(
            WorldGenLevel level, BlockPos bank, int surfaceY, Block log, Block shelf, Block steamMoss, RandomSource random
    ) {
        Direction toWater = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos check = bank.relative(d, 3).atY(surfaceY);
            if (level.ensureCanWrite(check) && DrownedLanternTreeFeature.isLakeFluid(level.getFluidState(check))) {
                toWater = d;
                break;
            }
        }
        if (toWater == null) {
            return false;
        }
        BlockState logState = log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, toWater.getAxis());
        int len = 4 + random.nextInt(3);
        boolean placed = false;
        for (int i = -1; i < len - 1; i++) {
            BlockPos p = bank.relative(toWater, i).atY(surfaceY);
            if (!level.ensureCanWrite(p) || DarkForestHelper.isProtectedForestStructure(level.getBlockState(p))) {
                continue;
            }
            if (i <= 0) {
                p = p.atY(Math.min(bank.getY() + 1, surfaceY + 2));
            }
            FeatureHelper.setBlockSafe(level, p, logState);
            placed = true;
            BlockPos top = p.above();
            if (level.ensureCanWrite(top) && level.isEmptyBlock(top) && level.getFluidState(top).isEmpty() && random.nextFloat() < 0.45F) {
                FeatureHelper.setBlockSafe(level, top, steamMoss.defaultBlockState());
            }
            if (p.getY() >= surfaceY) {
                attachShelfIfDry(level, p, shelf, random, 0.35F);
            }
        }
        return placed;
    }

    private static void attachShelfIfDry(WorldGenLevel level, BlockPos logPos, Block shelf, RandomSource random, float chance) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (random.nextFloat() >= chance) {
                continue;
            }
            BlockPos side = logPos.relative(dir);
            if (level.ensureCanWrite(side) && level.isEmptyBlock(side) && level.getFluidState(side).isEmpty()) {
                BlockState s = shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, dir);
                if (s.canSurvive(level, side)) {
                    FeatureHelper.setBlockSafe(level, side, s);
                }
            }
        }
    }

    private static int findNearbyLakeSurfaceY(WorldGenLevel level, int cx, int cz, int radius) {
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                int sy = DrownedLanternTreeFeature.findLakeSurfaceY(level, cx + dx, cz + dz);
                if (sy != Integer.MIN_VALUE) {
                    return sy;
                }
            }
        }
        return Integer.MIN_VALUE;
    }

    private static boolean isAdjacentToLake(WorldGenLevel level, int x, int z, int surfaceY, int maxDist) {
        for (int dx = -maxDist; dx <= maxDist; dx++) {
            for (int dz = -maxDist; dz <= maxDist; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                BlockPos p = new BlockPos(x + dx, surfaceY, z + dz);
                if (level.ensureCanWrite(p) && DrownedLanternTreeFeature.isLakeFluid(level.getFluidState(p))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static BlockPos findDryBank(WorldGenLevel level, int x, int z, int surfaceY) {
        for (int y = surfaceY + 3; y >= surfaceY; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (!level.ensureCanWrite(p) || !level.ensureCanWrite(p.above())) {
                continue;
            }
            BlockState st = level.getBlockState(p);
            if (st.is(BlockTags.LOGS) || st.is(BlockTags.LEAVES) || FeatureHelper.isOpenSpace(p, level)) {
                continue;
            }
            if (!FluidLoggedSupport.isFluidBlock(level.getFluidState(p))
                    && st.isFaceSturdy(level, p, Direction.UP)
                    && level.isEmptyBlock(p.above())
                    && level.getFluidState(p.above()).isEmpty()) {
                return p;
            }
        }
        return null;
    }
}
