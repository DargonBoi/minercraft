package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.BarkShelfFungusBlock;
import com.dargonboi.krasyrum.block.FluidLoggedSupport;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Signature Dark Forest aquatic landmark: <b>Drowned Lantern Tree</b>.
 * Scans up to 10 chunk offsets and {@code y = 104..97} (never cavern-blocked heightmaps
 * and never assuming exact {@code y = 102} — Minecraft's {@code sea_level: 102} top water
 * block is {@code y = 101}). Supports water depths 1–6, headroom >= 8, and 1–12 blocks
 * from shore.
 */
public class DrownedLanternTreeFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SCAN_MAX_Y = 104;
    private static final int SCAN_MIN_Y = 97;

    public DrownedLanternTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int baseX = (context.origin().getX() >> 4) << 4;
        int baseZ = (context.origin().getZ() >> 4) << 4;

        // Scan up to 10 candidate (x, z) offsets inside the chunk to reliably hit any bay
        BlockPos chosenSurface = null;
        BlockPos chosenBed = null;
        for (int attempt = 0; attempt < 10; attempt++) {
            int cx = (attempt == 0) ? context.origin().getX() : (baseX + random.nextInt(16));
            int cz = (attempt == 0) ? context.origin().getZ() : (baseZ + random.nextInt(16));
            int surfaceY = findLakeSurfaceY(level, cx, cz);
            if (surfaceY == Integer.MIN_VALUE) {
                continue;
            }
            BlockPos waterSurface = new BlockPos(cx, surfaceY, cz);
            BlockPos lakebed = findLakebed(level, cx, surfaceY, cz, 7);
            if (lakebed == null) {
                continue;
            }
            int depth = surfaceY - lakebed.getY() + 1; // fluid blocks inclusive of surfaceY
            if (depth < 1 || depth > 6) {
                continue;
            }
            if (distanceToShore(level, cx, surfaceY, cz, 16) > 16) {
                continue;
            }
            if (hasNearbyLogAroundSurface(level, waterSurface, 7)) {
                continue;
            }
            int headroom = countAirHeadroom(level, cx, surfaceY, cz, 15);
            if (headroom < 8) {
                continue;
            }
            chosenSurface = waterSurface;
            chosenBed = lakebed;
            break;
        }

        if (chosenSurface == null || chosenBed == null) {
            return false;
        }

        int ox = chosenSurface.getX();
        int surfaceY = chosenSurface.getY();
        int oz = chosenSurface.getZ();
        int headroom = countAirHeadroom(level, ox, surfaceY, oz, 15);
        int heightAboveWater = Math.min(headroom - 2, 6 + random.nextInt(6)); // 6..11 (fits tight roofs >= 8)
        heightAboveWater = Math.max(5, heightAboveWater);

        Block logBlock = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        BlockState logY = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();
        Block duskPad = Krasyrum.BLOCKMAP.get("dusk_lily_pad").get();
        Block emberPad = Krasyrum.BLOCKMAP.get("ember_lily_pad").get();

        List<BlockPos> logAnchors = new ArrayList<>();
        int collarY = surfaceY + 1 + random.nextInt(Math.min(3, Math.max(1, heightAboveWater - 4))); // 1..3 above waterline

        // 1) 3-5 arched stilt roots embedded 1-2 blocks solidly into the lakebed
        int rootCount = 3 + random.nextInt(3);
        double rootAz = random.nextDouble() * Mth.TWO_PI;
        for (int r = 0; r < rootCount; r++) {
            double theta = rootAz + (Mth.TWO_PI * r) / rootCount + (random.nextDouble() - 0.5) * 0.35;
            double cosT = Math.cos(theta);
            double sinT = Math.sin(theta);
            double spread = 2.0 + random.nextDouble() * 1.4;
            int footX = ox + (int) Math.round(cosT * spread);
            int footZ = oz + (int) Math.round(sinT * spread);

            BlockPos footBed = findLakebed(level, footX, surfaceY, footZ, 8);
            int bedY = footBed != null ? footBed.getY() : chosenBed.getY();
            int embedBottomY = bedY - (1 + random.nextInt(2)); // 1..2 blocks into lakebed

            int elbowY = surfaceY + 1;
            for (int y = embedBottomY; y <= elbowY; y++) {
                BlockPos rp = new BlockPos(footX, y, footZ);
                if (level.ensureCanWrite(rp)) {
                    FeatureHelper.setBlockSafe(level, rp, logY);
                    logAnchors.add(rp);
                    if (y > surfaceY && random.nextFloat() < 0.45F) {
                        attachShelfIfDry(level, rp, shelf, random);
                    }
                }
            }

            int steps = Math.max(2, Mth.ceil(spread) + 1);
            for (int s = 1; s <= steps; s++) {
                double t = (double) s / steps;
                int kx = (int) Math.round(Mth.lerp(t, footX, ox));
                int kz = (int) Math.round(Mth.lerp(t, footZ, oz));
                int ky = (int) Math.round(Mth.lerp(t, elbowY, collarY));
                BlockPos kp = new BlockPos(kx, ky, kz);
                if (level.ensureCanWrite(kp)) {
                    FeatureHelper.setBlockSafe(level, kp, logY);
                    logAnchors.add(kp);
                    if (ky > surfaceY && random.nextFloat() < 0.35F) {
                        attachShelfIfDry(level, kp, shelf, random);
                    }
                }
            }
        }

        // 2) Raised trunk collar & gently leaning trunk
        double leanAz = random.nextDouble() * Mth.TWO_PI;
        double leanX = Math.cos(leanAz);
        double leanZ = Math.sin(leanAz);
        double maxLean = 1.4 + random.nextDouble() * 1.6;

        BlockPos prev = new BlockPos(ox, collarY, oz);
        BlockPos top = prev;
        for (int y = collarY; y <= surfaceY + heightAboveWater; y++) {
            double t = (double) (y - collarY) / Math.max(1, (surfaceY + heightAboveWater) - collarY);
            BlockPos curr = new BlockPos(
                    ox + (int) Math.round(leanX * maxLean * Math.pow(t, 1.3)),
                    y,
                    oz + (int) Math.round(leanZ * maxLean * Math.pow(t, 1.3))
            );
            if (!level.ensureCanWrite(curr) || !DarkForestHelper.canPlaceForestWoodOrLeaf(level, curr)) {
                break;
            }
            FeatureHelper.setBlockSafe(level, curr, logY);
            logAnchors.add(curr);
            if (prev.getX() != curr.getX() && prev.getZ() != curr.getZ()) {
                BlockPos bridge = new BlockPos(curr.getX(), prev.getY(), prev.getZ());
                if (level.ensureCanWrite(bridge) && DarkForestHelper.canPlaceForestWoodOrLeaf(level, bridge)) {
                    FeatureHelper.setBlockSafe(level, bridge, logY);
                    logAnchors.add(bridge);
                }
            }
            if (y <= collarY + 2 && random.nextFloat() < 0.40F) {
                attachShelfIfDry(level, curr, shelf, random);
            }
            prev = curr;
            top = curr;
        }

        Direction.Axis bAxis = Math.abs(leanX) >= Math.abs(leanZ) ? Direction.Axis.X : Direction.Axis.Z;
        BlockState bState = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, bAxis);
        BlockPos bTip = top;
        for (int s = 1; s <= 2; s++) {
            BlockPos bp = top.offset((int) Math.round(leanX * s), s == 1 ? 1 : 0, (int) Math.round(leanZ * s));
            if (level.ensureCanWrite(bp) && DarkForestHelper.canPlaceForestWoodOrLeaf(level, bp)) {
                FeatureHelper.setBlockSafe(level, bp, bState);
                logAnchors.add(bp);
                bTip = bp;
            }
        }
        DarkForestHelper.placeCanopyCluster(level, bTip.above(), 3.4, 3.2, 2.2, logAnchors, random, false);

        // Hang 2-5 crimson_lantern_vines stopping 1-3 blocks above water
        int vinesTarget = 2 + random.nextInt(4);
        int hung = 0;
        for (int tries = 0; tries < 24 && hung < vinesTarget; tries++) {
            int dx = random.nextInt(7) - 3;
            int dz = random.nextInt(7) - 3;
            BlockPos under = bTip.offset(dx, -1, dz);
            if (!level.ensureCanWrite(under) || !level.isEmptyBlock(under)) {
                continue;
            }
            BlockState above = level.getBlockState(under.above());
            if (!above.is(BlockTags.LEAVES) && !above.is(BlockTags.LOGS)) {
                continue;
            }
            int minClear = 1 + random.nextInt(3);
            int maxLen = Math.min(6, Math.max(1, (under.getY() - surfaceY) - minClear));
            DarkForestHelper.hangLanternVineStrand(level, under, Math.min(5, maxLen), minClear, random);
            hung++;
        }

        // Ring stilt roots loosely with 3-7 dusk & ember lily pads
        int padsGoal = 3 + random.nextInt(5);
        int padsPlaced = 0;
        for (int tries = 0; tries < 36 && padsPlaced < padsGoal; tries++) {
            double ang = random.nextDouble() * Mth.TWO_PI;
            double dist = 1.8 + random.nextDouble() * 3.0;
            int px = ox + (int) Math.round(Math.cos(ang) * dist);
            int pz = oz + (int) Math.round(Math.sin(ang) * dist);
            BlockPos padPos = new BlockPos(px, surfaceY + 1, pz);
            if (!level.ensureCanWrite(padPos) || !level.ensureCanWrite(padPos.below())) {
                continue;
            }
            if (!level.isEmptyBlock(padPos) || !isLakeFluid(level.getFluidState(padPos.below()))) {
                continue;
            }
            Block pad = random.nextFloat() < 0.30F ? emberPad : duskPad;
            BlockState st = pad.defaultBlockState();
            if (st.canSurvive(level, padPos)) {
                FeatureHelper.setBlockSafe(level, padPos, st);
                padsPlaced++;
            }
        }

        return true;
    }

    private static void attachShelfIfDry(WorldGenLevel level, BlockPos logPos, Block shelf, RandomSource random) {
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos sp = logPos.relative(side);
        if (level.ensureCanWrite(sp) && level.isEmptyBlock(sp) && level.getFluidState(sp).isEmpty()) {
            BlockState st = shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, side);
            if (st.canSurvive(level, sp)) {
                FeatureHelper.setBlockSafe(level, sp, st);
            }
        }
    }

    static boolean isLakeFluid(FluidState state) {
        return FluidLoggedSupport.isFluidBlock(state);
    }

    static int findLakeSurfaceY(WorldGenLevel level, int x, int z) {
        for (int y = SCAN_MAX_Y; y >= SCAN_MIN_Y; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (!level.ensureCanWrite(p) || !level.ensureCanWrite(p.above())) {
                continue;
            }
            BlockState above = level.getBlockState(p.above());
            boolean clearAbove = above.isAir()
                    || above.is(Krasyrum.BLOCKMAP.get("dusk_lily_pad").get())
                    || above.is(Krasyrum.BLOCKMAP.get("ember_lily_pad").get());
            if (isLakeFluid(level.getFluidState(p)) && clearAbove) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    static int countAirHeadroom(WorldGenLevel level, int x, int surfaceY, int z, int maxCheck) {
        int air = 0;
        for (int dy = 1; dy <= maxCheck; dy++) {
            BlockPos p = new BlockPos(x, surfaceY + dy, z);
            if (!level.ensureCanWrite(p) || !level.isEmptyBlock(p) || !level.getFluidState(p).isEmpty()) {
                break;
            }
            air++;
        }
        return air;
    }

    static @Nullable BlockPos findLakebed(WorldGenLevel level, int x, int surfaceY, int z, int maxDepth) {
        for (int dy = 1; dy <= maxDepth; dy++) {
            BlockPos p = new BlockPos(x, surfaceY - dy, z);
            if (!level.ensureCanWrite(p)) {
                return null;
            }
            if (!FluidLoggedSupport.isFluidBlock(level.getFluidState(p)) && !level.isEmptyBlock(p)) {
                BlockState st = level.getBlockState(p);
                return st.isFaceSturdy(level, p, Direction.UP) ? p : null;
            }
        }
        return null;
    }

    static int distanceToShore(WorldGenLevel level, int x, int surfaceY, int z, int maxDist) {
        for (int d = 1; d <= maxDist; d++) {
            for (int ox = -d; ox <= d; ox++) {
                for (int oz = -d; oz <= d; oz++) {
                    if (Math.abs(ox) != d && Math.abs(oz) != d) {
                        continue;
                    }
                    BlockPos p = new BlockPos(x + ox, surfaceY, z + oz);
                    if (level.ensureCanWrite(p) && !FluidLoggedSupport.isFluidBlock(level.getFluidState(p)) && !level.isEmptyBlock(p)) {
                        return d;
                    }
                }
            }
        }
        return maxDist + 1;
    }

    private static boolean hasNearbyLogAroundSurface(WorldGenLevel level, BlockPos center, int radius) {
        Block log = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                for (int dy = 0; dy <= 5; dy += 2) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.ensureCanWrite(cursor) && level.getBlockState(cursor).is(log)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
