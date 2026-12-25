package com.dargonboi.krasyrum.util.world.feature;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.CinderReedsBlock;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.block.SteamMossBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class FeatureHelper {

    public record PoolStyle(
            Block fluidBlock,
            Block primaryRim,
            Block secondaryRim,
            Block accentRim,
            @Nullable Block microbialRimA,
            @Nullable Block microbialRimB,
            @Nullable Block geyserBlock,
            float geyserChance,
            int geyserCount,
            boolean placeFlora,
            int minDepth,
            int maxDepth,
            double baseRadius
    ) {
        public PoolStyle(
                Block fluidBlock,
                Block primaryRim,
                Block secondaryRim,
                Block accentRim,
                @Nullable Block microbialRimA,
                @Nullable Block microbialRimB,
                @Nullable Block geyserBlock,
                float geyserChance,
                boolean placeFlora,
                int minDepth,
                int maxDepth,
                double baseRadius
        ) {
            this(fluidBlock, primaryRim, secondaryRim, accentRim, microbialRimA, microbialRimB,
                    geyserBlock, geyserChance, geyserBlock != null ? 1 : 0, placeFlora, minDepth, maxDepth, baseRadius);
        }
    }

    public static void setBlockSafe(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (level.ensureCanWrite(pos)) {
            level.setBlock(pos, state, 2);
        }
    }

    public static void circle(BlockPos origin, Block block, int radius, WorldGenLevel level) {
        ellipse(origin, block, radius, radius, level);
    }

    public static void filledEllipse(BlockPos origin, Block block, double a, double b, WorldGenLevel level) {
        setBlockSafe(level, origin, block.defaultBlockState());
        for (int i = 0; i <= a; i++) {
            for (int j = 0; j <= b; j++) {
                ellipse(origin, block, i, j, level);
            }
        }
    }

    public static void filledNoOverhangEllipse(BlockPos origin, Block block, double a, double b, WorldGenLevel level) {
        BlockState originalBlock = level.getBlockState(origin);
        if (!isOpenSpace(origin, level)) {
            setBlockSafe(level, origin, block.defaultBlockState());
        }
        for (int i = 0; i <= a; i++) {
            for (int j = 0; j <= b; j++) {
                noOverhangEllipse(origin, block, i, j, level);
            }
        }
        noOverhangEllipse(origin, originalBlock.getBlock(), a + 1, b + 1, level);
    }

    public static void noOverhangEllipse(BlockPos origin, Block block, double a, double b, WorldGenLevel level) {
        if (a <= 0 || b <= 0) {
            return;
        }
        for (double x = -a; x <= a; x = x + 0.25) {
            double y = (b / a) * Math.sqrt(Math.max(0.0, (a * a) - (x * x)));

            BlockPos pos = origin.east((int) x).north((int) y);
            if (!isOpenSpace(pos, level)) {
                setBlockSafe(level, pos, block.defaultBlockState());
            }

            pos = origin.west((int) x).south((int) y);
            if (!isOpenSpace(pos, level)) {
                setBlockSafe(level, pos, block.defaultBlockState());
            }
        }
    }

    public static void ellipse(BlockPos origin, Block block, double a, double b, WorldGenLevel level) {
        if (a <= 0 || b <= 0) {
            setBlockSafe(level, origin, block.defaultBlockState());
            return;
        }
        BlockState originalBlock = level.getBlockState(origin);
        for (double x = -a; x <= a; x = x + 0.25) {
            double y = (b / a) * Math.sqrt(Math.max(0.0, (a * a) - (x * x)));
            setBlockSafe(level, origin.east((int) x).north((int) y), block.defaultBlockState());
            setBlockSafe(level, origin.west((int) x).south((int) y), block.defaultBlockState());
        }
        setBlockSafe(level, origin.west((int) a), originalBlock);
        setBlockSafe(level, origin.east((int) a), originalBlock);
        setBlockSafe(level, origin.north((int) b), originalBlock);
        setBlockSafe(level, origin.south((int) b), originalBlock);
    }

    /**
     * Generates a flat-ground-checked, organically warped geothermal pool with a
     * shallow 1-block perimeter shelf, deeper 2-4 block central geyser pocket,
     * strict LakeFeature-style containment validation, and concentric rim zoning.
     */
    public static boolean placeContainedPool(
            WorldGenLevel level,
            BlockPos surfaceCenter,
            RandomSource random,
            PoolStyle style
    ) {
        if (surfaceCenter.getY() < 96 || surfaceCenter.getY() > 156) {
            return false;
        }
        if (isOpenSpace(surfaceCenter, level) || isOpenSpace(surfaceCenter.below(), level)) {
            return false;
        }

        final int halfXZ = (int) Math.ceil(style.baseRadius * 1.35) + 5;
        final int sizeXZ = halfXZ * 2;
        final int surfaceY = Math.max(5, style.maxDepth + 2);
        final int sizeY = surfaceY + 5; // surfaceY is carved air above top fluid at surfaceY - 1
        BlockPos boxOrigin = surfaceCenter.offset(-halfXZ, -surfaceY + 1, -halfXZ);

        int deepDepth = style.minDepth + (style.maxDepth > style.minDepth ? random.nextInt(style.maxDepth - style.minDepth + 1) : 0);
        deepDepth = Mth.clamp(deepDepth, 1, 5);

        double rot = random.nextDouble() * Mth.TWO_PI;
        double cosRot = Math.cos(rot);
        double sinRot = Math.sin(rot);
        double aspect = 0.82 + random.nextDouble() * 0.36;
        double p1 = random.nextDouble() * Mth.TWO_PI;
        double p2 = random.nextDouble() * Mth.TWO_PI;

        boolean[] fluidGrid = new boolean[sizeXZ * sizeXZ * sizeY];
        boolean[] airGrid = new boolean[sizeXZ * sizeXZ * sizeY];
        boolean[][] isWaterCol = new boolean[sizeXZ][sizeXZ];
        double[][] colFrac = new double[sizeXZ][sizeXZ];

        // Build organic noise-warped elliptical basin:
        // outer shelf (0.58 < frac <= 1.0) = 1 block deep; inner pocket (frac <= 0.58) = deepDepth blocks deep
        for (int xx = 1; xx < sizeXZ - 1; xx++) {
            for (int zz = 1; zz < sizeXZ - 1; zz++) {
                double dx = xx - halfXZ;
                double dz = zz - halfXZ;
                double rx = dx * cosRot - dz * sinRot;
                double rz = (dx * sinRot + dz * cosRot) * aspect;
                double dist = Math.sqrt(rx * rx + rz * rz);
                double theta = Math.atan2(rz, rx);
                double warp = 1.0 + 0.16 * Math.sin(2.0 * theta + p1) + 0.10 * Math.cos(3.0 * theta + p2);
                double effectiveR = style.baseRadius * warp;
                double frac = dist / Math.max(1.5, effectiveR);
                colFrac[xx][zz] = frac;

                if (frac <= 1.0) {
                    // Reject if a tall sheer cliff wall cuts through the basin or immediate edge
                    BlockPos colTop = surfaceCenter.offset((int) dx, 0, (int) dz);
                    if (!level.ensureCanWrite(colTop) || !level.ensureCanWrite(colTop.above(3))) {
                        return false;
                    }
                    if (!isOpenSpace(colTop.above(2), level) || !isOpenSpace(colTop.above(3), level)) {
                        return false;
                    }

                    isWaterCol[xx][zz] = true;
                    int colDepth = frac <= 0.58 ? deepDepth : 1;
                    int minFluidY = surfaceY - colDepth;

                    for (int yy = minFluidY; yy < surfaceY; yy++) {
                        fluidGrid[(xx * sizeXZ + zz) * sizeY + yy] = true;
                    }
                    for (int yy = surfaceY; yy < sizeY - 1; yy++) {
                        // Taper air carving slightly above higher edges
                        if (yy <= surfaceY + 1 || frac <= 0.85) {
                            airGrid[(xx * sizeXZ + zz) * sizeY + yy] = true;
                        }
                    }
                }
            }
        }

        // Also ensure no steep cliff wall rises right along the 1-2 block shoreline
        for (int xx = 1; xx < sizeXZ - 1; xx++) {
            for (int zz = 1; zz < sizeXZ - 1; zz++) {
                if (!isWaterCol[xx][zz] && colFrac[xx][zz] <= 1.35) {
                    BlockPos edgePos = surfaceCenter.offset(xx - halfXZ, 0, zz - halfXZ);
                    if (!level.ensureCanWrite(edgePos.above(2)) || !isOpenSpace(edgePos.above(2), level)) {
                        return false;
                    }
                }
            }
        }

        // Pass 1: Strict LakeFeature-style containment check across every boundary cell
        boolean anyFluidCell = false;
        for (int xx = 0; xx < sizeXZ; xx++) {
            for (int zz = 0; zz < sizeXZ; zz++) {
                for (int yy = 0; yy < sizeY; yy++) {
                    int idx = (xx * sizeXZ + zz) * sizeY + yy;
                    if (fluidGrid[idx]) {
                        anyFluidCell = true;
                        if (!level.ensureCanWrite(boxOrigin.offset(xx, yy, zz))) {
                            return false;
                        }
                        continue;
                    }
                    if (airGrid[idx]) {
                        if (!level.ensureCanWrite(boxOrigin.offset(xx, yy, zz))) {
                            return false;
                        }
                        continue;
                    }

                    boolean touchesFluid = (xx < sizeXZ - 1 && fluidGrid[((xx + 1) * sizeXZ + zz) * sizeY + yy])
                            || (xx > 0 && fluidGrid[((xx - 1) * sizeXZ + zz) * sizeY + yy])
                            || (zz < sizeXZ - 1 && fluidGrid[(xx * sizeXZ + zz + 1) * sizeY + yy])
                            || (zz > 0 && fluidGrid[(xx * sizeXZ + (zz - 1)) * sizeY + yy])
                            || (yy < sizeY - 1 && fluidGrid[(xx * sizeXZ + zz) * sizeY + yy + 1])
                            || (yy > 0 && fluidGrid[(xx * sizeXZ + zz) * sizeY + (yy - 1)]);

                    boolean touchesAir = (xx < sizeXZ - 1 && airGrid[((xx + 1) * sizeXZ + zz) * sizeY + yy])
                            || (xx > 0 && airGrid[((xx - 1) * sizeXZ + zz) * sizeY + yy])
                            || (zz < sizeXZ - 1 && airGrid[(xx * sizeXZ + zz + 1) * sizeY + yy])
                            || (zz > 0 && airGrid[(xx * sizeXZ + (zz - 1)) * sizeY + yy])
                            || (yy < sizeY - 1 && airGrid[(xx * sizeXZ + zz) * sizeY + yy + 1])
                            || (yy > 0 && airGrid[(xx * sizeXZ + zz) * sizeY + (yy - 1)]);

                    if (touchesFluid || touchesAir) {
                        BlockPos checkPos = boxOrigin.offset(xx, yy, zz);
                        if (!level.ensureCanWrite(checkPos)) {
                            return false;
                        }
                        BlockState checkState = level.getBlockState(checkPos);
                        if (touchesAir && yy >= surfaceY && checkState.liquid()) {
                            return false;
                        }
                        if (touchesFluid && yy < surfaceY && !checkState.isSolid() && !checkState.is(style.fluidBlock)) {
                            return false;
                        }
                    }
                }
            }
        }

        if (!anyFluidCell) {
            return false;
        }

        // Compute horizontal Euclidean distance to the nearest fluid column for clean concentric zoning
        double[][] distToWater = new double[sizeXZ][sizeXZ];
        for (int xx = 0; xx < sizeXZ; xx++) {
            for (int zz = 0; zz < sizeXZ; zz++) {
                if (isWaterCol[xx][zz]) {
                    distToWater[xx][zz] = 0.0;
                    continue;
                }
                double best = 999.0;
                for (int wx = 1; wx < sizeXZ - 1; wx++) {
                    for (int wz = 1; wz < sizeXZ - 1; wz++) {
                        if (isWaterCol[wx][wz]) {
                            double d = Math.hypot(xx - wx, zz - wz);
                            if (d < best) {
                                best = d;
                            }
                        }
                    }
                }
                distToWater[xx][zz] = best;
            }
        }

        // Pass 2: Carve air pocket above and fill fluid inside basin
        BlockState fluidState = style.fluidBlock.defaultBlockState();
        BlockState airState = Blocks.AIR.defaultBlockState();
        for (int xx = 0; xx < sizeXZ; xx++) {
            for (int zz = 0; zz < sizeXZ; zz++) {
                for (int yy = 0; yy < sizeY; yy++) {
                    int idx = (xx * sizeXZ + zz) * sizeY + yy;
                    if (fluidGrid[idx] || airGrid[idx]) {
                        BlockPos placePos = boxOrigin.offset(xx, yy, zz);
                        BlockState existing = level.getBlockState(placePos);
                        if (canReplacePoolBlock(existing)) {
                            setBlockSafe(level, placePos, fluidGrid[idx] ? fluidState : airState);
                        }
                    }
                }
            }
        }

        // Pass 3: Concentric rim zoning + submerged basin lining
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block marble = Krasyrum.BLOCKMAP.get("marble").get();
        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block sand = Krasyrum.BLOCKMAP.get("krasyrum_sand").get();
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();
        Block cinderReeds = Krasyrum.BLOCKMAP.get("cinder_reeds").get();
        boolean isBoilingPool = style.fluidBlock == ModBlocks.BOILING_WATER_BLOCK.get();

        List<BlockPos> outerDampGround = new ArrayList<>();

        for (int xx = 1; xx < sizeXZ - 1; xx++) {
            for (int zz = 1; zz < sizeXZ - 1; zz++) {
                // 3a. Submerged floor & inner basin walls
                for (int yy = 0; yy < surfaceY; yy++) {
                    int idx = (xx * sizeXZ + zz) * sizeY + yy;
                    if (fluidGrid[idx]) {
                        continue;
                    }
                    boolean bordersFluid = (xx < sizeXZ - 1 && fluidGrid[((xx + 1) * sizeXZ + zz) * sizeY + yy])
                            || (xx > 0 && fluidGrid[((xx - 1) * sizeXZ + zz) * sizeY + yy])
                            || (zz < sizeXZ - 1 && fluidGrid[(xx * sizeXZ + zz + 1) * sizeY + yy])
                            || (zz > 0 && fluidGrid[(xx * sizeXZ + (zz - 1)) * sizeY + yy])
                            || (yy < surfaceY - 1 && fluidGrid[(xx * sizeXZ + zz) * sizeY + yy + 1]);
                    if (bordersFluid) {
                        BlockPos wallPos = boxOrigin.offset(xx, yy, zz);
                        BlockState current = level.getBlockState(wallPos);
                        if (current.isSolid() && canReplacePoolBlock(current)) {
                            Block basinBlock = chooseSubmergedBlock(xx, yy, zz, p1, p2, isBoilingPool, cobble, travertine, marble, style);
                            setBlockSafe(level, wallPos, basinBlock.defaultBlockState());
                        }
                    }
                }

                // 3b. Concentric shoreline & outer damp ring
                double dWater = distToWater[xx][zz];
                if (dWater > 0.0 && dWater <= 3.6) {
                    BlockPos topGround = findSurfaceNear(level, surfaceCenter.getX() + xx - halfXZ, surfaceCenter.getY(), surfaceCenter.getZ() + zz - halfXZ, 2);
                    if (topGround == null || !canReplacePoolBlock(level.getBlockState(topGround))) {
                        continue;
                    }
                    double cluster = Math.sin(xx * 0.55 + p1) + Math.cos(zz * 0.55 + p2);

                    if (dWater <= 1.55) {
                        // Immediate shoreline: clustered microbial crusts + travertine/marble
                        if (style.microbialRimA != null && style.microbialRimB != null && cluster > -0.2) {
                            Block crust = cluster > 0.45 ? style.microbialRimA : style.microbialRimB;
                            setBlockSafe(level, topGround, crust.defaultBlockState());
                        } else {
                            Block inner = ((xx + zz) & 1) == 0 ? style.primaryRim : style.secondaryRim;
                            setBlockSafe(level, topGround, inner.defaultBlockState());
                        }
                        if (style.placeFlora && level.isEmptyBlock(topGround.above())) {
                            outerDampGround.add(topGround);
                        }
                    } else {
                        // Outer damp ring (1.55 - 3.6 blocks): sand/travertine patches blending into stone
                        if (cluster > 0.35) {
                            Block outerBlock = isBoilingPool ? (cluster > 0.9 ? sand : style.primaryRim) : style.primaryRim;
                            setBlockSafe(level, topGround, outerBlock.defaultBlockState());
                        }
                        if (style.placeFlora && level.isEmptyBlock(topGround.above())) {
                            outerDampGround.add(topGround);
                        }
                    }
                }
            }
        }

        // 4. Place geyser(s) in the deepest central pocket (spaced cleanly apart for XL pools)
        if (style.geyserBlock != null && style.geyserCount > 0 && random.nextFloat() < style.geyserChance) {
            List<BlockPos> geyserSpots = findDeepestGeyserSpots(boxOrigin, fluidGrid, sizeXZ, sizeY, surfaceY, style.geyserCount);
            Block collar = Krasyrum.BLOCKMAP.get("sulfur_crusted_reibedite").get();
            for (BlockPos geyserPos : geyserSpots) {
                if (level.ensureCanWrite(geyserPos) && level.ensureCanWrite(geyserPos.below())) {
                    setBlockSafe(level, geyserPos.below(), collar.defaultBlockState());
                    setBlockSafe(level, geyserPos, style.geyserBlock.defaultBlockState());
                }
            }
        }

        // 5. Place clustered steam moss patches & cinder reeds in the outer damp ring
        if (style.placeFlora && !outerDampGround.isEmpty()) {
            placeZonedFlora(level, random, outerDampGround, steamMoss, cinderReeds, p1, p2);
        }

        return true;
    }

    private static Block chooseSubmergedBlock(
            int xx, int yy, int zz, double p1, double p2,
            boolean isBoilingPool, Block cobble, Block travertine, Block marble, PoolStyle style
    ) {
        if (!isBoilingPool) {
            int h = Math.abs(xx * 31 + yy * 17 + zz * 53);
            if (h % 4 == 0) return style.secondaryRim;
            if (h % 3 == 0) return style.accentRim;
            return style.primaryRim;
        }
        double vein = Math.sin(xx * 0.7 + p1) + Math.cos(zz * 0.7 + p2);
        if (yy <= 2) {
            return vein > 0.2 ? cobble : style.primaryRim;
        }
        return vein > 0.4 ? travertine : (vein < -0.4 ? marble : cobble);
    }

    private static void placeZonedFlora(
            WorldGenLevel level, RandomSource random, List<BlockPos> candidates,
            Block steamMoss, Block cinderReeds, double p1, double p2
    ) {
        for (BlockPos groundPos : candidates) {
            BlockPos above = groundPos.above();
            if (!level.ensureCanWrite(above) || !level.isEmptyBlock(above)) {
                continue;
            }
            BlockState ground = level.getBlockState(groundPos);
            double patch = Math.sin(groundPos.getX() * 0.65 + p1) + Math.cos(groundPos.getZ() * 0.65 + p2);

            boolean adjacentWater = false;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockState side = level.getBlockState(groundPos.relative(dir));
                if (side.is(ModBlocks.BOILING_WATER_BLOCK.get()) || side.is(Blocks.WATER)) {
                    adjacentWater = true;
                    break;
                }
            }

            if (adjacentWater && CinderReedsBlock.isValidSubstrate(ground) && patch > 0.35 && random.nextFloat() < 0.45F) {
                int reedHeight = 1 + random.nextInt(3);
                for (int h = 0; h < reedHeight; h++) {
                    BlockPos reedPos = above.above(h);
                    if (level.ensureCanWrite(reedPos) && level.isEmptyBlock(reedPos)) {
                        setBlockSafe(level, reedPos, cinderReeds.defaultBlockState());
                    } else {
                        break;
                    }
                }
            } else if (!adjacentWater && SteamMossBlock.isValidSubstrate(ground) && patch > 0.15 && random.nextFloat() < 0.55F) {
                setBlockSafe(level, above, steamMoss.defaultBlockState());
            }
        }
    }

    private static List<BlockPos> findDeepestGeyserSpots(
            BlockPos boxOrigin, boolean[] grid, int sizeXZ, int sizeY, int surfaceY, int maxCount
    ) {
        int halfXZ = sizeXZ / 2;
        int searchHalf = Math.max(3, sizeXZ / 4);
        int lowestY = surfaceY;
        List<BlockPos> floorCandidates = new ArrayList<>();

        for (int xx = halfXZ - searchHalf; xx <= halfXZ + searchHalf; xx++) {
            for (int zz = halfXZ - searchHalf; zz <= halfXZ + searchHalf; zz++) {
                if (xx <= 0 || xx >= sizeXZ - 1 || zz <= 0 || zz >= sizeXZ - 1) {
                    continue;
                }
                for (int yy = 1; yy < surfaceY; yy++) {
                    if (grid[(xx * sizeXZ + zz) * sizeY + yy]) {
                        if (yy < lowestY) {
                            lowestY = yy;
                            floorCandidates.clear();
                            floorCandidates.add(boxOrigin.offset(xx, yy - 1, zz));
                        } else if (yy == lowestY) {
                            floorCandidates.add(boxOrigin.offset(xx, yy - 1, zz));
                        }
                        break;
                    }
                }
            }
        }

        BlockPos centerFloor = boxOrigin.offset(halfXZ, lowestY - 1, halfXZ);
        floorCandidates.sort((a, b) -> Double.compare(a.distSqr(centerFloor), b.distSqr(centerFloor)));

        List<BlockPos> selected = new ArrayList<>();
        for (BlockPos candidate : floorCandidates) {
            boolean spaced = true;
            for (BlockPos chosen : selected) {
                if (candidate.distManhattan(chosen) < 4) {
                    spaced = false;
                    break;
                }
            }
            if (spaced) {
                selected.add(candidate);
                if (selected.size() >= maxCount) {
                    break;
                }
            }
        }
        return selected;
    }

    private static boolean canReplacePoolBlock(BlockState state) {
        return !state.is(Blocks.BEDROCK)
                && !state.is(Krasyrum.BLOCKMAP.get("geyser").get());
    }

    /**
     * Scans vertically around a reference Y coordinate to find solid ground beneath air.
     */
    public static @Nullable BlockPos findSurfaceNear(WorldGenLevel level, int x, int refY, int z, int searchRange) {
        for (int dy = searchRange; dy >= -searchRange; dy--) {
            BlockPos pos = new BlockPos(x, refY + dy, z);
            if (!level.ensureCanWrite(pos)) {
                continue;
            }
            if (airTest(pos.above(), level) && !isOpenSpace(pos, level)) {
                return pos;
            }
        }
        return null;
    }

    public static boolean blockCheck(BlockPos pos, WorldGenLevel level, int radius, BlockState blockState) {
        BlockPos origin = pos.west(radius).north(radius);
        for (int i = 0; i <= radius * 2; i++) {
            for (int j = 0; j <= radius * 2; j++) {
                if (level.getBlockState(origin.south(i).east(j)) == blockState) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isOpenSpace(BlockPos pos, WorldGenLevel level) {
        BlockState state = level.getBlockState(pos);
        return state.isAir()
                || state.is(Blocks.WATER)
                || state.is(Blocks.LAVA)
                || state.is(ModBlocks.BOILING_WATER_BLOCK.get());
    }

    public static boolean airTest(BlockPos pos, WorldGenLevel level) {
        return level.getBlockState(pos).isAir();
    }
}
