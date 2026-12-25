package com.dargonboi.krasyrum.world.feature.sporefen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.FluidLoggedSupport;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates well-spaced, wide umbrella-profile Giant Asymmetric Parasol Mushrooms
 * across four weighted size tiers with concave open {@code luminous_gills} undersides:
 * <ul>
 *   <li><b>Small (~40%)</b>: Clustered crooked 3–5 tall toadstools.</li>
 *   <li><b>Medium (~40%)</b>: 6–10 tall curved parasols (6–9 wide caps, >= 6-block spacing).</li>
 *   <li><b>Large (~15%)</b>: 11–16 tall 2×2 curved mega-shrooms (10–15 wide layered canopies, >= 9-block spacing).</li>
 *   <li><b>Extra Large (~5% — The Great Spore-Hollow)</b>: 16–22 wide multi-tiered canopy on 3–4 arched hollow legs over a sunken glowing pool (>= 18-block spacing).</li>
 * </ul>
 */
public class GiantSporefenMushroomFeature extends Feature<NoneFeatureConfiguration> {

    public enum Tier {
        SMALL(40),
        MEDIUM(40),
        LARGE(15),
        EXTRA_LARGE(5);

        private final int weight;

        Tier(int weight) {
            this.weight = weight;
        }

        public static Tier roll(RandomSource random) {
            int pick = random.nextInt(100);
            int acc = 0;
            for (Tier t : values()) {
                acc += t.weight;
                if (pick < acc) {
                    return t;
                }
            }
            return MEDIUM;
        }
    }

    public GiantSporefenMushroomFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos originGround = SporefenFeatureHelper.findSporefenGround(
                level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 5);
        if (originGround == null || originGround.getY() < 102 || originGround.getY() > 152) {
            return false;
        }

        Tier tier = Tier.roll(random);
        SporefenFeatureHelper.MushroomPalette palette = SporefenFeatureHelper.MushroomPalette.roll(random);

        if (tier == Tier.EXTRA_LARGE) {
            if (placeGreatSporeHollow(level, originGround, random, palette)) {
                return true;
            }
            tier = Tier.LARGE;
        }
        if (tier == Tier.LARGE) {
            if (placeLargeMegaShroom(level, originGround, random, palette)) {
                return true;
            }
            tier = Tier.MEDIUM;
        }
        if (tier == Tier.MEDIUM) {
            if (placeMediumParasol(level, originGround, random, palette, false)) {
                return true;
            }
            return placeSmallToadstoolCluster(level, originGround, random, palette);
        }
        return placeSmallToadstoolCluster(level, originGround, random, palette);
    }

    /**
     * Shared entry point for {@code sporewood_thicket}: generates Small and Medium
     * giant parasol mushrooms enforcing 7-block spacing against both {@code fungal_stem}
     * and {@code darkwood_log} canopies.
     */
    public boolean placeParasolForThicket(WorldGenLevel level, BlockPos originGround, RandomSource random) {
        SporefenFeatureHelper.MushroomPalette palette = SporefenFeatureHelper.MushroomPalette.roll(random);
        if (random.nextFloat() < 0.55F && placeMediumParasol(level, originGround, random, palette, true)) {
            return true;
        }
        return placeSmallToadstoolCluster(level, originGround, random, palette);
    }

    private boolean placeSmallToadstoolCluster(
            WorldGenLevel level, BlockPos baseGround, RandomSource random, SporefenFeatureHelper.MushroomPalette palette
    ) {
        int count = 2 + random.nextInt(2);
        int placed = 0;
        for (int i = 0; i < count; i++) {
            int ox = i == 0 ? 0 : (random.nextInt(5) - 2);
            int oz = i == 0 ? 0 : (random.nextInt(5) - 2);
            if (i > 0 && Math.abs(ox) <= 1 && Math.abs(oz) <= 1) {
                ox += ox >= 0 ? 2 : -2;
            }
            BlockPos g = i == 0 ? baseGround
                    : SporefenFeatureHelper.findSporefenGround(level, baseGround.getX() + ox, baseGround.getY(), baseGround.getZ() + oz, 3);
            if (g == null || !hasVerticalAir(level, g.above(), 7)) {
                continue;
            }
            int height = 3 + random.nextInt(3);
            double angle = random.nextDouble() * Mth.TWO_PI;
            double lean = 1.0 + random.nextDouble() * 0.9;
            BlockPos top = buildCurvedStem(level, g, height, angle, lean, 1, 1, random);
            if (top == null) {
                continue;
            }
            placeUmbrellaCap(level, top, 1.7 + random.nextDouble() * 0.5, 1.5 + random.nextDouble() * 0.5,
                    angle, palette.capBlock(), false, false, false, random);
            placed++;
        }
        return placed > 0;
    }

    private boolean placeMediumParasol(
            WorldGenLevel level, BlockPos baseGround, RandomSource random, SporefenFeatureHelper.MushroomPalette palette, boolean inThicket
    ) {
        Block stemBlock = Krasyrum.BLOCKMAP.get("fungal_stem").get();
        Block logBlock = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        if (SporefenFeatureHelper.hasNearbyBlock(level, baseGround, inThicket ? 7 : 6, stemBlock)
                || (inThicket && SporefenFeatureHelper.hasNearbyBlock(level, baseGround, 7, logBlock))) {
            return false;
        }
        FeatureHelper.BasinBounds bounds = FeatureHelper.validateDryBasinFootprint(
                level, baseGround.getX(), baseGround.getY(), baseGround.getZ(), 2.2, 2.2, 2, 3);
        if (bounds == null) {
            return false;
        }
        int height = 6 + random.nextInt(5);
        if (!hasVerticalAir(level, baseGround.above(), height + 4)) {
            return false;
        }

        double leanAngle = random.nextDouble() * Mth.TWO_PI;
        double leanAmount = 1.5 + random.nextDouble() * 1.1;
        BlockPos top = buildCurvedStem(level, baseGround, height, leanAngle, leanAmount, 1, 3, random);
        if (top == null) {
            return false;
        }

        double rx = 3.2 + random.nextDouble() * 1.3; // 6..9 wide umbrella
        double rz = 2.9 + random.nextDouble() * 1.2;
        placeUmbrellaCap(level, top, rx, rz, leanAngle + (random.nextDouble() - 0.5) * 0.6,
                palette.capBlock(), true, true, false, random);
        return true;
    }

    private boolean placeLargeMegaShroom(
            WorldGenLevel level, BlockPos baseGround, RandomSource random, SporefenFeatureHelper.MushroomPalette palette
    ) {
        Block stemBlock = Krasyrum.BLOCKMAP.get("fungal_stem").get();
        if (SporefenFeatureHelper.hasNearbyBlock(level, baseGround, 9, stemBlock)) {
            return false;
        }
        FeatureHelper.BasinBounds bounds = FeatureHelper.validateDryBasinFootprint(
                level, baseGround.getX(), baseGround.getY(), baseGround.getZ(), 3.2, 3.2, 3, 3);
        if (bounds == null) {
            return false;
        }
        int height = 11 + random.nextInt(6);
        if (!hasVerticalAir(level, baseGround.above(), height + 5)) {
            return false;
        }

        double leanAngle = random.nextDouble() * Mth.TWO_PI;
        double leanAmount = 2.0 + random.nextDouble() * 1.2;
        BlockPos top = buildCurvedStem(level, baseGround, height, leanAngle, leanAmount, 2, 4, random);
        if (top == null) {
            return false;
        }

        double rx = 5.0 + random.nextDouble() * 2.4; // 10..15 wide canopy
        double rz = 4.6 + random.nextDouble() * 2.2;
        double capRot = leanAngle + (random.nextDouble() - 0.5) * 0.7;
        Block capBlock = palette.capBlock();
        placeUmbrellaCap(level, top, rx, rz, capRot, capBlock, true, true, true, random);

        if (random.nextFloat() < 0.65F) {
            int crownOffX = (int) Math.round(Math.cos(leanAngle + 1.4) * 2.6);
            int crownOffZ = (int) Math.round(Math.sin(leanAngle + 1.4) * 2.6);
            placeUmbrellaCap(level, top.offset(crownOffX, 3, crownOffZ), rx * 0.52, rz * 0.50,
                    capRot + 0.8, capBlock, true, false, false, random);
        }
        return true;
    }

    private boolean placeGreatSporeHollow(
            WorldGenLevel level, BlockPos baseGround, RandomSource random, SporefenFeatureHelper.MushroomPalette palette
    ) {
        if (baseGround.getY() < 102 || baseGround.getY() > 124) {
            return false;
        }
        Block stemBlock = Krasyrum.BLOCKMAP.get("fungal_stem").get();
        if (SporefenFeatureHelper.hasNearbyBlock(level, baseGround, 18, stemBlock)) {
            return false;
        }
        FeatureHelper.BasinBounds bounds = FeatureHelper.validateDryBasinFootprint(
                level, baseGround.getX(), baseGround.getY(), baseGround.getZ(), 9.5, 9.5, 4, 3);
        if (bounds == null) {
            return false;
        }

        int crownHeight = 13 + random.nextInt(5);
        if (!hasVerticalAir(level, baseGround.above(), crownHeight + 6)) {
            return false;
        }

        int floorY = bounds.minY();
        BlockPos hollowCenter = new BlockPos(baseGround.getX(), floorY, baseGround.getZ());

        placeHollowSunkenPool(level, hollowCenter, random);

        int legCount = random.nextBoolean() ? 3 : 4;
        double baseAzimuth = random.nextDouble() * Mth.TWO_PI;
        BlockState stemY = stemBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockPos crownCenter = hollowCenter.above(crownHeight);

        for (int leg = 0; leg < legCount; leg++) {
            double angle = baseAzimuth + (Mth.TWO_PI * leg) / legCount + (random.nextDouble() - 0.5) * 0.42;
            double startDist = 4.6 + random.nextDouble() * 1.6;
            double startX = hollowCenter.getX() + Math.cos(angle) * startDist;
            double startZ = hollowCenter.getZ() + Math.sin(angle) * startDist;

            BlockPos footGround = SporefenFeatureHelper.findSporefenGround(level, (int) Math.round(startX), floorY, (int) Math.round(startZ), 3);
            int footY = footGround != null ? footGround.getY() : floorY;
            BlockPos footPos = new BlockPos((int) Math.round(startX), footY, (int) Math.round(startZ));
            for (int[] off : new int[][]{{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}}) {
                BlockPos rootCol = footPos.offset(off[0], 0, off[1]);
                if (SporefenFeatureHelper.canPlaceFungalBlock(level, rootCol) || SporefenFeatureHelper.canReplaceTerrainWithMossOrPeat(level.getBlockState(rootCol))) {
                    FeatureHelper.setBlockSafe(level, rootCol, stemY);
                    SporefenFeatureHelper.anchorColumnDownward(level, rootCol, stemBlock, 3);
                }
            }

            BlockPos prev = null;
            int totalSteps = crownHeight * 2;
            for (int step = 0; step <= totalSteps; step++) {
                double t = (double) step / totalSteps;
                double radFrac = Math.pow(1.0 - t, 1.35);
                double twist = Math.sin(t * Math.PI) * 0.25 * (leg % 2 == 0 ? 1 : -1);
                double x = Mth.lerp(1.0 - radFrac, crownCenter.getX(), startX) + Math.cos(angle + 1.57) * twist * 2.0;
                double z = Mth.lerp(1.0 - radFrac, crownCenter.getZ(), startZ) + Math.sin(angle + 1.57) * twist * 2.0;
                int y = (int) Math.round(Mth.lerp(t, footY, crownCenter.getY()));

                BlockPos curr = new BlockPos((int) Math.round(x), y, (int) Math.round(z));
                placeStemNode(level, curr, t < 0.7, stemY, prev);
                prev = curr;
            }
        }

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos hub = crownCenter.offset(dx, 0, dz);
                if (SporefenFeatureHelper.canPlaceFungalBlock(level, hub)) {
                    FeatureHelper.setBlockSafe(level, hub, stemY);
                }
            }
        }

        double mainRx = 8.2 + random.nextDouble() * 2.6;
        double mainRz = 7.6 + random.nextDouble() * 2.4;
        double capRot = random.nextDouble() * Mth.TWO_PI;
        Block capBlock = palette.capBlock();

        placeUmbrellaCap(level, crownCenter, mainRx, mainRz, capRot, capBlock, true, true, true, random);

        double secAngle = random.nextDouble() * Mth.TWO_PI;
        BlockPos upperTier = crownCenter.offset(
                (int) Math.round(Math.cos(secAngle) * 2.8),
                3,
                (int) Math.round(Math.sin(secAngle) * 2.8)
        );
        placeUmbrellaCap(level, upperTier, mainRx * 0.54, mainRz * 0.52, capRot + 0.7, capBlock, true, true, false, random);
        return true;
    }

    private void placeHollowSunkenPool(WorldGenLevel level, BlockPos center, RandomSource random) {
        Block peat = Krasyrum.BLOCKMAP.get("mycelial_peat").get();
        Block slate = Krasyrum.BLOCKMAP.get("spore_crusted_slate").get();
        Block gills = Krasyrum.BLOCKMAP.get("luminous_gills").get();
        Block bulb = Krasyrum.BLOCKMAP.get("submerged_spore_bulb").get();
        Block fenFern = Krasyrum.BLOCKMAP.get("fen_fern").get();
        Block tealShroom = Krasyrum.BLOCKMAP.get("teal_mushroom").get();
        Direction[] dirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

        long seed = Mth.getSeed(center) ^ random.nextLong();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                double warp = 1.0 + 0.16 * FeatureHelper.smoothNoise2D((center.getX() + dx) * 0.45, (center.getZ() + dz) * 0.45, seed);
                double frac = dist / (3.1 * warp);
                int wx = center.getX() + dx;
                int wz = center.getZ() + dz;

                if (frac <= 1.0) {
                    int waterY = center.getY();
                    int floorY = frac <= 0.48 ? waterY - 2 : waterY - 1;
                    for (int y = waterY + 1; y <= waterY + 4; y++) {
                        BlockPos airPos = new BlockPos(wx, y, wz);
                        if (level.ensureCanWrite(airPos) && !SporefenFeatureHelper.isProtectedFungalOrWood(level.getBlockState(airPos))) {
                            FeatureHelper.setBlockSafe(level, airPos, Blocks.AIR.defaultBlockState());
                        }
                    }
                    for (int y = floorY + 1; y <= waterY; y++) {
                        FeatureHelper.setBlockSafe(level, new BlockPos(wx, y, wz), Blocks.WATER.defaultBlockState());
                    }
                    BlockPos floor = new BlockPos(wx, floorY, wz);
                    Block bed = (frac <= 0.35 && random.nextFloat() < 0.35F) ? gills : (random.nextFloat() < 0.65F ? peat : slate);
                    FeatureHelper.setBlockSafe(level, floor, bed.defaultBlockState());

                    if (frac <= 0.78 && random.nextFloat() < 0.28F) {
                        BlockPos waterCell = floor.above();
                        if (level.getBlockState(waterCell).is(Blocks.WATER)) {
                            FeatureHelper.setBlockSafe(level, waterCell,
                                    bulb.defaultBlockState().setValue(FluidLoggedSupport.FLUID, FluidLoggedSupport.SubmergedFluid.WATER));
                        }
                    }
                } else if (frac <= 1.45) {
                    BlockPos bank = SporefenFeatureHelper.findSporefenGround(level, wx, center.getY(), wz, 2);
                    if (bank != null && SporefenFeatureHelper.canReplaceTerrainWithMossOrPeat(level.getBlockState(bank))) {
                        FeatureHelper.setBlockSafe(level, bank, (random.nextFloat() < 0.75F ? peat : slate).defaultBlockState());
                        if (random.nextFloat() < 0.40F) {
                            SporefenFeatureHelper.tryPlaceSteamMossAbove(level, bank);
                        } else if (random.nextFloat() < 0.22F) {
                            BlockPos flora = bank.above();
                            if (level.ensureCanWrite(flora) && level.isEmptyBlock(flora) && level.getFluidState(flora).isEmpty()) {
                                BlockState fState = random.nextFloat() < 0.55F
                                        ? fenFern.defaultBlockState()
                                        : tealShroom.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, dirs[random.nextInt(4)]);
                                FeatureHelper.setBlockSafe(level, flora, fState);
                            }
                        }
                    }
                }
            }
        }
    }

    private BlockPos buildCurvedStem(
            WorldGenLevel level,
            BlockPos baseGround,
            int height,
            double leanAngle,
            double leanAmount,
            int stemWidth,
            int rootDepth,
            RandomSource random
    ) {
        Block stemBlock = Krasyrum.BLOCKMAP.get("fungal_stem").get();
        BlockState stemY = stemBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);

        BlockPos startBase = baseGround.above();
        if (!SporefenFeatureHelper.canPlaceFungalBlock(level, startBase)) {
            return null;
        }
        FeatureHelper.setBlockSafe(level, baseGround, stemY);
        SporefenFeatureHelper.anchorColumnDownward(level, baseGround, stemBlock, rootDepth);

        if (stemWidth >= 2 || rootDepth >= 3) {
            int buttresses = stemWidth >= 2 ? 4 : 3;
            double rot = random.nextDouble() * Mth.TWO_PI;
            for (int b = 0; b < buttresses; b++) {
                double a = rot + (Mth.TWO_PI * b) / buttresses + (random.nextDouble() - 0.5) * 0.4;
                int bx = (int) Math.round(Math.cos(a) * (stemWidth >= 2 ? 1.5 : 1.0));
                int bz = (int) Math.round(Math.sin(a) * (stemWidth >= 2 ? 1.5 : 1.0));
                BlockPos rootTop = baseGround.offset(bx, 1, bz);
                if (SporefenFeatureHelper.canPlaceFungalBlock(level, rootTop)) {
                    FeatureHelper.setBlockSafe(level, rootTop, stemY);
                    SporefenFeatureHelper.anchorColumnDownward(level, rootTop, stemBlock, rootDepth + 1);
                }
            }
        }

        double dirX = Math.cos(leanAngle);
        double dirZ = Math.sin(leanAngle);
        BlockPos prev = baseGround;
        BlockPos top = baseGround;

        for (int dy = 1; dy <= height; dy++) {
            double t = (double) dy / height;
            double curve = Math.pow(t, 1.35) * leanAmount;
            int ox = (int) Math.round(dirX * curve);
            int oz = (int) Math.round(dirZ * curve);
            BlockPos curr = baseGround.offset(ox, dy, oz);
            boolean use2x2 = stemWidth >= 2 && t < 0.78;

            if (!SporefenFeatureHelper.canPlaceFungalBlock(level, curr)) {
                return dy >= 3 ? prev : null;
            }
            placeStemNode(level, curr, use2x2, stemY, prev);
            prev = curr;
            top = curr;
        }
        return top;
    }

    private void placeStemNode(WorldGenLevel level, BlockPos curr, boolean twoByTwo, BlockState stemState, BlockPos prev) {
        FeatureHelper.setBlockSafe(level, curr, stemState);
        if (twoByTwo) {
            for (int[] off : new int[][]{{1, 0}, {0, 1}, {1, 1}}) {
                BlockPos neighbor = curr.offset(off[0], 0, off[1]);
                if (SporefenFeatureHelper.canPlaceFungalBlock(level, neighbor)) {
                    FeatureHelper.setBlockSafe(level, neighbor, stemState);
                }
            }
        }
        if (prev != null && prev.getX() != curr.getX() && prev.getZ() != curr.getZ()) {
            BlockPos bridge = new BlockPos(curr.getX(), prev.getY(), prev.getZ());
            if (SporefenFeatureHelper.canPlaceFungalBlock(level, bridge)) {
                FeatureHelper.setBlockSafe(level, bridge, stemState);
            }
        }
    }

    private void placeUmbrellaCap(
            WorldGenLevel level,
            BlockPos capCenter,
            double rx,
            double rz,
            double rotAngle,
            Block capBlock,
            boolean withGills,
            boolean withPods,
            boolean withCurtains,
            RandomSource random
    ) {
        Block gills = Krasyrum.BLOCKMAP.get("luminous_gills").get();
        Block pod = Krasyrum.BLOCKMAP.get("luminous_spore_pod").get();
        double cosR = Math.cos(rotAngle);
        double sinR = Math.sin(rotAngle);
        double droopAngle = rotAngle + (random.nextDouble() - 0.5) * 1.3;
        double droopX = Math.cos(droopAngle);
        double droopZ = Math.sin(droopAngle);
        double p1 = random.nextDouble() * Mth.TWO_PI;
        double p2 = random.nextDouble() * Mth.TWO_PI;
        int ceilR = Mth.ceil(Math.max(rx, rz)) + 2;

        int size = ceilR * 2 + 1;
        boolean[][] inside = new boolean[size][size];
        double[][] normMap = new double[size][size];
        double[][] thetaMap = new double[size][size];
        int[][] topY = new int[size][size];

        double crownLift = rx >= 7.5 ? 3.5 : (rx >= 4.5 ? 2.6 : (rx >= 2.8 ? 2.0 : 1.0));
        double rimDroopTilt = rx >= 4.5 ? 1.1 : 0.7;

        for (int dx = -ceilR; dx <= ceilR; dx++) {
            for (int dz = -ceilR; dz <= ceilR; dz++) {
                int ix = dx + ceilR;
                int iz = dz + ceilR;
                double lx = dx * cosR - dz * sinR;
                double lz = dx * sinR + dz * cosR;
                double theta = Math.atan2(lz, lx);
                double lobeWave = 1.0 + 0.14 * Math.sin(3.0 * theta + p1) + 0.08 * Math.cos(5.0 * theta + p2);
                double norm = Math.sqrt((lx * lx) / (rx * rx) + (lz * lz) / (rz * rz)) / lobeWave;
                if (norm > 1.0) {
                    continue;
                }
                inside[ix][iz] = true;
                normMap[ix][iz] = norm;
                thetaMap[ix][iz] = theta;

                double domeArch = crownLift * Math.pow(Math.max(0.0, 1.0 - Math.pow(norm, 1.55)), 0.85);
                double tilt = ((dx * droopX + dz * droopZ) / Math.max(2.0, rx)) * rimDroopTilt * Math.min(1.0, norm * 1.15);
                double waveDroop = norm >= 0.72 ? (0.65 * Math.sin(4.0 * theta + p1) - 0.55) : 0.0;
                topY[ix][iz] = (int) Math.round(domeArch - tilt + waveDroop);
            }
        }

        int podsPlaced = 0;
        int podTarget = withPods ? (rx >= 7.5 ? 4 : (rx >= 4.5 ? 3 : 2)) : 0;

        for (int dx = -ceilR; dx <= ceilR; dx++) {
            for (int dz = -ceilR; dz <= ceilR; dz++) {
                int ix = dx + ceilR;
                int iz = dz + ceilR;
                if (!inside[ix][iz]) {
                    continue;
                }
                double norm = normMap[ix][iz];
                double theta = thetaMap[ix][iz];
                int sy = topY[ix][iz];

                BlockPos capTop = capCenter.offset(dx, sy, dz);
                if (SporefenFeatureHelper.canPlaceFungalBlock(level, capTop)) {
                    FeatureHelper.setBlockSafe(level, capTop, capBlock.defaultBlockState());
                }

                int minNeighborY = sy;
                boolean isOuterPerimeter = false;
                for (int[] card : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int nx = ix + card[0];
                    int nz = iz + card[1];
                    if (nx < 0 || nx >= size || nz < 0 || nz >= size || !inside[nx][nz]) {
                        isOuterPerimeter = true;
                    } else {
                        minNeighborY = Math.min(minNeighborY, topY[nx][nz]);
                    }
                }
                if (sy - minNeighborY >= 2) {
                    BlockPos stepBridge = capTop.below();
                    if (SporefenFeatureHelper.canPlaceFungalBlock(level, stepBridge)) {
                        FeatureHelper.setBlockSafe(level, stepBridge, capBlock.defaultBlockState());
                    }
                }

                if (isOuterPerimeter && norm >= 0.80 && Math.sin(5.0 * theta + p2) > -0.15) {
                    BlockPos rimTip = capTop.below();
                    if (SporefenFeatureHelper.canPlaceFungalBlock(level, rimTip)) {
                        FeatureHelper.setBlockSafe(level, rimTip, capBlock.defaultBlockState());
                        if (withCurtains && random.nextFloat() < 0.22F) {
                            int maxLen = rx >= 7.5 ? (2 + random.nextInt(5)) : (1 + random.nextInt(4));
                            SporefenFeatureHelper.placeHangingCurtainStrand(level, rimTip.below(), maxLen, random);
                        }
                    }
                } else if (withGills && norm >= 0.22 && norm <= 0.78) {
                    boolean radialSpoke = Math.cos(8.0 * theta + p1) > -0.25;
                    if (radialSpoke) {
                        BlockPos gillPos = capTop.below();
                        if (SporefenFeatureHelper.canPlaceFungalBlock(level, gillPos)) {
                            FeatureHelper.setBlockSafe(level, gillPos, gills.defaultBlockState());
                            if (podsPlaced < podTarget && norm >= 0.38 && norm <= 0.68 && random.nextFloat() < 0.16F) {
                                BlockPos podPos = gillPos.below();
                                if (level.ensureCanWrite(podPos) && level.isEmptyBlock(podPos) && level.getFluidState(podPos).isEmpty()) {
                                    FeatureHelper.setBlockSafe(level, podPos, pod.defaultBlockState());
                                    podsPlaced++;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean hasVerticalAir(WorldGenLevel level, BlockPos start, int height) {
        for (int dy = 0; dy < height; dy++) {
            BlockPos check = start.above(dy);
            if (!level.ensureCanWrite(check) || !level.isEmptyBlock(check) || !level.getFluidState(check).isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
