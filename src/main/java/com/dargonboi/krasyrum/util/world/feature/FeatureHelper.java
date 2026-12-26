package com.dargonboi.krasyrum.util.world.feature;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.CinderReedsBlock;
import com.dargonboi.krasyrum.block.FluidLoggedSupport;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.block.SteamMossBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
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

    /**
     * Checks whether {@code pos} lies safely within the 3x3 {@link WorldGenRegion} write window
     * and build height without triggering {@code WorldGenRegion.ensureCanWrite}'s noisy IDE error log.
     */
    public static boolean isInsideWriteBounds(WorldGenLevel level, BlockPos pos) {
        int y = pos.getY();
        if (y < level.getMinY() || y >= level.getMaxY()) {
            return false;
        }
        if (level instanceof WorldGenRegion region) {
            int centerX = region.getCenter().x();
            int centerZ = region.getCenter().z();
            int chunkX = SectionPos.blockToSectionCoord(pos.getX());
            int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
            return Math.abs(centerX - chunkX) <= 1 && Math.abs(centerZ - chunkZ) <= 1;
        }
        return level.ensureCanWrite(pos);
    }

    /**
     * Checks {@code pos} and its four horizontal {@code ±4} corners against {@link #isInsideWriteBounds}
     * so {@code BiomeManager.getBiome} jitter cannot spill into distance-2 chunks during worldgen.
     */
    public static boolean isSafeBiomeRead(WorldGenLevel level, BlockPos pos) {
        return isInsideWriteBounds(level, pos)
                && isInsideWriteBounds(level, pos.offset(-4, 0, -4))
                && isInsideWriteBounds(level, pos.offset(4, 0, -4))
                && isInsideWriteBounds(level, pos.offset(-4, 0, 4))
                && isInsideWriteBounds(level, pos.offset(4, 0, 4));
    }

    public static void setBlockSafe(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (isInsideWriteBounds(level, pos)) {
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
        if (surfaceCenter.getY() < 102 || surfaceCenter.getY() > 166) {
            return false;
        }
        if (isOpenSpace(surfaceCenter, level) || isOpenSpace(surfaceCenter.below(), level)) {
            return false;
        }

        final int poolHalfXZ = (int) Math.ceil(style.baseRadius * 1.35) + 3;
        final int poolSizeXZ = poolHalfXZ * 2;
        final int surfaceY = Math.max(5, style.maxDepth + 2);
        final int sizeY = surfaceY + 5; // surfaceY is carved air above top fluid at surfaceY - 1
        BlockPos boxOrigin = surfaceCenter.offset(-poolHalfXZ, -surfaceY + 1, -poolHalfXZ);

        int deepDepth = style.minDepth + (style.maxDepth > style.minDepth ? random.nextInt(style.maxDepth - style.minDepth + 1) : 0);
        deepDepth = Mth.clamp(deepDepth, 1, 5);

        double rot = random.nextDouble() * Mth.TWO_PI;
        double cosRot = Math.cos(rot);
        double sinRot = Math.sin(rot);
        double aspect = 0.82 + random.nextDouble() * 0.36;
        double p1 = random.nextDouble() * Mth.TWO_PI;
        double p2 = random.nextDouble() * Mth.TWO_PI;
        long poolSeed = Mth.getSeed(surfaceCenter) ^ random.nextLong();

        boolean[] fluidGrid = new boolean[poolSizeXZ * poolSizeXZ * sizeY];
        boolean[] airGrid = new boolean[poolSizeXZ * poolSizeXZ * sizeY];
        boolean[][] isWaterCol = new boolean[poolSizeXZ][poolSizeXZ];
        double[][] colFrac = new double[poolSizeXZ][poolSizeXZ];

        // Build organic noise-warped elliptical basin:
        // outer shelf (0.58 < frac <= 1.0) = 1 block deep; inner pocket (frac <= 0.58) = deepDepth blocks deep
        for (int xx = 1; xx < poolSizeXZ - 1; xx++) {
            for (int zz = 1; zz < poolSizeXZ - 1; zz++) {
                double dx = xx - poolHalfXZ;
                double dz = zz - poolHalfXZ;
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
                        fluidGrid[(xx * poolSizeXZ + zz) * sizeY + yy] = true;
                    }
                    for (int yy = surfaceY; yy < sizeY - 1; yy++) {
                        if (yy <= surfaceY + 1 || frac <= 0.85) {
                            airGrid[(xx * poolSizeXZ + zz) * sizeY + yy] = true;
                        }
                    }
                }
            }
        }

        // Also ensure no steep cliff wall rises right along the immediate shoreline
        for (int xx = 1; xx < poolSizeXZ - 1; xx++) {
            for (int zz = 1; zz < poolSizeXZ - 1; zz++) {
                if (!isWaterCol[xx][zz] && colFrac[xx][zz] <= 1.30) {
                    BlockPos edgePos = surfaceCenter.offset(xx - poolHalfXZ, 0, zz - poolHalfXZ);
                    if (!level.ensureCanWrite(edgePos.above(2)) || !isOpenSpace(edgePos.above(2), level)) {
                        return false;
                    }
                }
            }
        }

        // Pass 1: Strict LakeFeature-style containment check across every boundary cell
        boolean anyFluidCell = false;
        for (int xx = 0; xx < poolSizeXZ; xx++) {
            for (int zz = 0; zz < poolSizeXZ; zz++) {
                for (int yy = 0; yy < sizeY; yy++) {
                    int idx = (xx * poolSizeXZ + zz) * sizeY + yy;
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

                    boolean touchesFluid = (xx < poolSizeXZ - 1 && fluidGrid[((xx + 1) * poolSizeXZ + zz) * sizeY + yy])
                            || (xx > 0 && fluidGrid[((xx - 1) * poolSizeXZ + zz) * sizeY + yy])
                            || (zz < poolSizeXZ - 1 && fluidGrid[(xx * poolSizeXZ + zz + 1) * sizeY + yy])
                            || (zz > 0 && fluidGrid[(xx * poolSizeXZ + (zz - 1)) * sizeY + yy])
                            || (yy < sizeY - 1 && fluidGrid[(xx * poolSizeXZ + zz) * sizeY + yy + 1])
                            || (yy > 0 && fluidGrid[(xx * poolSizeXZ + zz) * sizeY + (yy - 1)]);

                    boolean touchesAir = (xx < poolSizeXZ - 1 && airGrid[((xx + 1) * poolSizeXZ + zz) * sizeY + yy])
                            || (xx > 0 && airGrid[((xx - 1) * poolSizeXZ + zz) * sizeY + yy])
                            || (zz < poolSizeXZ - 1 && airGrid[(xx * poolSizeXZ + zz + 1) * sizeY + yy])
                            || (zz > 0 && airGrid[(xx * poolSizeXZ + (zz - 1)) * sizeY + yy])
                            || (yy < sizeY - 1 && airGrid[(xx * poolSizeXZ + zz) * sizeY + yy + 1])
                            || (yy > 0 && airGrid[(xx * poolSizeXZ + zz) * sizeY + (yy - 1)]);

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

        // Collect all water column offsets so the wider outer halo can measure distance accurately
        List<int[]> waterOffsets = new ArrayList<>();
        for (int xx = 1; xx < poolSizeXZ - 1; xx++) {
            for (int zz = 1; zz < poolSizeXZ - 1; zz++) {
                if (isWaterCol[xx][zz]) {
                    waterOffsets.add(new int[]{xx - poolHalfXZ, zz - poolHalfXZ});
                }
            }
        }

        // Pass 2: Carve air pocket above and fill fluid inside basin
        BlockState fluidState = style.fluidBlock.defaultBlockState();
        BlockState airState = Blocks.AIR.defaultBlockState();
        for (int xx = 0; xx < poolSizeXZ; xx++) {
            for (int zz = 0; zz < poolSizeXZ; zz++) {
                for (int yy = 0; yy < sizeY; yy++) {
                    int idx = (xx * poolSizeXZ + zz) * sizeY + yy;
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

        // Pass 3a: Submerged basin floor & inner walls
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block marble = Krasyrum.BLOCKMAP.get("marble").get();
        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block sand = Krasyrum.BLOCKMAP.get("krasyrum_sand").get();
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();
        Block cinderReeds = Krasyrum.BLOCKMAP.get("cinder_reeds").get();
        boolean isBoilingPool = style.fluidBlock == ModBlocks.BOILING_WATER_BLOCK.get();

        for (int xx = 1; xx < poolSizeXZ - 1; xx++) {
            for (int zz = 1; zz < poolSizeXZ - 1; zz++) {
                for (int yy = 0; yy < surfaceY; yy++) {
                    int idx = (xx * poolSizeXZ + zz) * sizeY + yy;
                    if (fluidGrid[idx]) {
                        continue;
                    }
                    boolean bordersFluid = (xx < poolSizeXZ - 1 && fluidGrid[((xx + 1) * poolSizeXZ + zz) * sizeY + yy])
                            || (xx > 0 && fluidGrid[((xx - 1) * poolSizeXZ + zz) * sizeY + yy])
                            || (zz < poolSizeXZ - 1 && fluidGrid[(xx * poolSizeXZ + zz + 1) * sizeY + yy])
                            || (zz > 0 && fluidGrid[(xx * poolSizeXZ + (zz - 1)) * sizeY + yy])
                            || (yy < surfaceY - 1 && fluidGrid[(xx * poolSizeXZ + zz) * sizeY + yy + 1]);
                    if (bordersFluid) {
                        BlockPos wallPos = boxOrigin.offset(xx, yy, zz);
                        BlockState current = level.getBlockState(wallPos);
                        if (current.isSolid() && canReplacePoolBlock(current)) {
                            Block basinBlock = chooseSubmergedBlock(
                                    wallPos.getX(), yy, wallPos.getZ(), poolSeed, isBoilingPool, cobble, travertine, marble, style
                            );
                            setBlockSafe(level, wallPos, basinBlock.defaultBlockState());
                        }
                    }
                }
            }
        }

        // Pass 3b: Expanded, low-frequency noise-clumped outer thermal halo (+2 to +5 blocks scaled by tier)
        double baseHaloReach = isBoilingPool
                ? Mth.clamp(3.6 + style.baseRadius * 0.42, 4.6, 8.0)
                : Mth.clamp(2.4 + style.baseRadius * 0.25, 3.0, 4.8);
        int haloMaxDelta = poolHalfXZ + (int) Math.ceil(baseHaloReach) + 3;
        double outflowAngle1 = rot + (random.nextDouble() - 0.5) * 0.8;
        double outflowAngle2 = outflowAngle1 + Math.PI * (0.75 + random.nextDouble() * 0.45);

        List<DampSurfaceSpot> outerDampGround = new ArrayList<>();

        for (int dx = -haloMaxDelta; dx <= haloMaxDelta; dx++) {
            for (int dz = -haloMaxDelta; dz <= haloMaxDelta; dz++) {
                // Skip columns inside the pool footprint itself
                int gx = dx + poolHalfXZ;
                int gz = dz + poolHalfXZ;
                if (gx >= 0 && gx < poolSizeXZ && gz >= 0 && gz < poolSizeXZ && isWaterCol[gx][gz]) {
                    continue;
                }

                double dWater = nearestWaterDistance(dx, dz, waterOffsets);
                if (dWater <= 0.0 || dWater > baseHaloReach + 3.0) {
                    continue;
                }

                int wx = surfaceCenter.getX() + dx;
                int wz = surfaceCenter.getZ() + dz;
                double theta = Math.atan2(dz, dx);
                double fan1 = Math.pow(Math.max(0.0, Math.cos(theta - outflowAngle1)), 3.0);
                double fan2 = Math.pow(Math.max(0.0, Math.cos(theta - outflowAngle2)), 3.0);
                double fanStrength = Math.max(fan1, fan2 * 0.8);

                double lobeNoise = smoothNoise2D(wx * 0.14, wz * 0.14, poolSeed + 101L);
                double effectiveHalo = baseHaloReach * (0.74 + 0.36 * lobeNoise)
                        + (isBoilingPool ? fan1 * 2.2 + fan2 * 1.4 : fan1 * 0.9);
                if (dWater > effectiveHalo) {
                    continue;
                }

                BlockPos topGround = findSurfaceNear(level, wx, surfaceCenter.getY(), wz, 3);
                if (topGround == null || !level.ensureCanWrite(topGround) || !canReplacePoolBlock(level.getBlockState(topGround))) {
                    continue;
                }

                double zoneNoise = smoothNoise2D(wx * 0.16, wz * 0.16, poolSeed + 211L);
                double bandNoise = smoothNoise2D(wx * 0.21 + 11.3, wz * 0.21 - 7.1, poolSeed + 313L);
                double mossNoise = smoothNoise2D(wx * 0.20 - 5.7, wz * 0.20 + 13.4, poolSeed + 419L);
                double rFrac = dWater / Math.max(1.5, effectiveHalo);

                if (style.microbialRimA != null && style.microbialRimB != null) {
                    boolean inInnerOrFan = dWater <= 1.55 + 0.40 * zoneNoise
                            || (fanStrength > 0.34 && rFrac < 0.72 + 0.12 * zoneNoise);
                    if (inInnerOrFan) {
                        Block rimBlock = bandNoise > 0.46 ? style.secondaryRim : style.primaryRim;
                        setBlockSafe(level, topGround, rimBlock.defaultBlockState());
                    } else if (rFrac < 0.78 + 0.12 * zoneNoise) {
                        // Sweeping 4-14 block crescent bands of Ochre shifting into Rust microbial crust
                        double crescent = bandNoise + 0.45 * (0.44 - rFrac);
                        if (crescent >= 0.02) {
                            setBlockSafe(level, topGround, style.microbialRimA.defaultBlockState());
                        } else if (crescent >= -0.45 || mossNoise < 0.05) {
                            setBlockSafe(level, topGround, style.microbialRimB.defaultBlockState());
                        } else {
                            setBlockSafe(level, topGround, sand.defaultBlockState());
                        }
                    } else if (mossNoise > 0.28 || bandNoise > 0.30) {
                        // Cooler outer apron tapers cleanly into ash sand and cobbled pockets
                        Block outerBlock = (mossNoise > 0.28 && rFrac > 0.62) ? sand : style.primaryRim;
                        setBlockSafe(level, topGround, outerBlock.defaultBlockState());
                    }
                } else {
                    // Scorched basalt/magma apron around lava pools using cohesive noise fields
                    if (dWater <= 1.6 || (zoneNoise > 0.15 && rFrac < 0.75)) {
                        Block scorched = bandNoise > 0.38 ? style.accentRim
                                : (bandNoise < -0.45 ? style.secondaryRim : style.primaryRim);
                        setBlockSafe(level, topGround, scorched.defaultBlockState());
                    }
                }

                if (style.placeFlora && level.isEmptyBlock(topGround.above())) {
                    outerDampGround.add(new DampSurfaceSpot(topGround, dWater, rFrac, mossNoise));
                }
            }
        }

        // 4. Place geyser(s) in the deepest central pocket (spaced cleanly apart for XL pools)
        if (style.geyserBlock != null && style.geyserCount > 0 && random.nextFloat() < style.geyserChance) {
            List<BlockPos> geyserSpots = findDeepestGeyserSpots(boxOrigin, fluidGrid, poolSizeXZ, sizeY, surfaceY, style.geyserCount);
            Block collar = Krasyrum.BLOCKMAP.get("sulfur_crusted_reibedite").get();
            for (BlockPos geyserPos : geyserSpots) {
                if (level.ensureCanWrite(geyserPos) && level.ensureCanWrite(geyserPos.below())) {
                    setBlockSafe(level, geyserPos.below(), collar.defaultBlockState());
                    setBlockSafe(level, geyserPos, style.geyserBlock.defaultBlockState());
                }
            }
        }

        // 5. Place cohesive outer Steam Moss patches and tight 2-5 reed marsh clusters
        if (style.placeFlora && !outerDampGround.isEmpty()) {
            placeZonedFlora(level, random, outerDampGround, surfaceCenter.getY(), style.baseRadius, steamMoss, cinderReeds);
        }

        // 6. Trace 1-2 short winding downhill mineral runoff streaks from lowest rim edges
        if (isBoilingPool && style.placeFlora && !outerDampGround.isEmpty()) {
            Block ochreCrust = Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get();
            placeRunoffStreaks(level, random, surfaceCenter, outerDampGround, travertine, ochreCrust);
        }

        return true;
    }

    private static void placeRunoffStreaks(
            WorldGenLevel level,
            RandomSource random,
            BlockPos surfaceCenter,
            List<DampSurfaceSpot> outerRimSpots,
            Block travertine,
            Block ochreCrust
    ) {
        List<DampSurfaceSpot> bankCandidates = new ArrayList<>();
        for (DampSurfaceSpot spot : outerRimSpots) {
            if (spot.distToWater() >= 1.0 && spot.distToWater() <= 2.3) {
                bankCandidates.add(spot);
            }
        }
        if (bankCandidates.isEmpty()) {
            return;
        }
        // Prefer lowest rim elevations first so streaks drain down slopes
        bankCandidates.sort((a, b) -> Integer.compare(a.groundPos().getY(), b.groundPos().getY()));

        int streakCount = 1 + (random.nextFloat() < 0.55F ? 1 : 0);
        List<BlockPos> starts = new ArrayList<>();
        for (DampSurfaceSpot spot : bankCandidates) {
            boolean wellSpaced = true;
            for (BlockPos chosen : starts) {
                if (spot.groundPos().distSqr(chosen) < 16.0) {
                    wellSpaced = false;
                    break;
                }
            }
            if (wellSpaced) {
                starts.add(spot.groundPos());
                if (starts.size() >= streakCount) {
                    break;
                }
            }
        }

        for (BlockPos start : starts) {
            BlockPos cur = start;
            double dirX = cur.getX() - surfaceCenter.getX();
            double dirZ = cur.getZ() - surfaceCenter.getZ();
            double len = Math.hypot(dirX, dirZ);
            if (len < 0.1) {
                continue;
            }
            dirX /= len;
            dirZ /= len;

            int streakSteps = 4 + random.nextInt(5); // 4 - 8 blocks
            for (int step = 0; step < streakSteps; step++) {
                // Gently curve drainage direction
                double wobble = (random.nextDouble() - 0.5) * 0.45;
                double nextDirX = dirX * Math.cos(wobble) - dirZ * Math.sin(wobble);
                double nextDirZ = dirX * Math.sin(wobble) + dirZ * Math.cos(wobble);
                dirX = nextDirX;
                dirZ = nextDirZ;

                int nx = cur.getX() + (int) Math.round(dirX);
                int nz = cur.getZ() + (int) Math.round(dirZ);
                if (nx == cur.getX() && nz == cur.getZ()) {
                    nx += dirX >= 0 ? 1 : -1;
                }
                BlockPos nextSurface = findSurfaceNear(level, nx, cur.getY() - 1, nz, 2);
                if (nextSurface == null || nextSurface.getY() > cur.getY()) {
                    break;
                }
                if (!level.ensureCanWrite(nextSurface)
                        || !canReplacePoolBlock(level.getBlockState(nextSurface))
                        || isOpenSpace(nextSurface, level)) {
                    break;
                }

                // Core of runoff streak: travertine near rim tapering into ochre crust tail
                boolean tipTail = step >= streakSteps - 2;
                setBlockSafe(level, nextSurface, (tipTail ? ochreCrust : travertine).defaultBlockState());

                // Widen start/middle of streak organically to 2 blocks wide on one side
                if (!tipTail && step < streakSteps - 2) {
                    int sideX = nextSurface.getX() + (Math.abs(dirZ) >= Math.abs(dirX) ? 1 : 0);
                    int sideZ = nextSurface.getZ() + (Math.abs(dirX) > Math.abs(dirZ) ? 1 : 0);
                    BlockPos sideGround = findSurfaceNear(level, sideX, nextSurface.getY(), sideZ, 1);
                    if (sideGround != null && level.ensureCanWrite(sideGround)
                            && canReplacePoolBlock(level.getBlockState(sideGround))
                            && !isOpenSpace(sideGround, level)
                            && sideGround.getY() <= nextSurface.getY()) {
                        Block sideBlock = step <= 1 && random.nextBoolean() ? travertine : ochreCrust;
                        setBlockSafe(level, sideGround, sideBlock.defaultBlockState());
                    }
                }
                cur = nextSurface;
            }
        }
    }

    private record DampSurfaceSpot(BlockPos groundPos, double distToWater, double radialFrac, double mossNoise) {}

    private static double nearestWaterDistance(int dx, int dz, List<int[]> waterOffsets) {
        double bestSq = Double.MAX_VALUE;
        for (int[] w : waterOffsets) {
            double ddx = dx - w[0];
            double ddz = dz - w[1];
            double sq = ddx * ddx + ddz * ddz;
            if (sq < bestSq) {
                bestSq = sq;
            }
        }
        return bestSq < Double.MAX_VALUE ? Math.sqrt(bestSq) : 999.0;
    }

    /**
     * Smooth 2D quintic value noise returning approximately [-1.0, 1.0] for large geological clumps.
     */
    public static double smoothNoise2D(double x, double z, long seed) {
        int ix = Mth.floor(x);
        int iz = Mth.floor(z);
        double fx = x - ix;
        double fz = z - iz;
        double u = fx * fx * fx * (fx * (fx * 6.0 - 15.0) + 10.0);
        double v = fz * fz * fz * (fz * (fz * 6.0 - 15.0) + 10.0);

        double n00 = hashCorner(ix, iz, seed);
        double n10 = hashCorner(ix + 1, iz, seed);
        double n01 = hashCorner(ix, iz + 1, seed);
        double n11 = hashCorner(ix + 1, iz + 1, seed);

        double nx0 = Mth.lerp(u, n00, n10);
        double nx1 = Mth.lerp(u, n01, n11);
        return Mth.lerp(v, nx0, nx1);
    }

    private static double hashCorner(int ix, int iz, long seed) {
        long h = Mth.getSeed(ix, 0, iz) ^ seed * 6364136223846793005L;
        h ^= (h >>> 30);
        h *= 0xBF58476D1CE4E5B9L;
        h ^= (h >>> 27);
        return ((h & 0xFFFFL) / 32767.5) - 1.0;
    }

    private static Block chooseSubmergedBlock(
            int wx, int yy, int wz, long seed,
            boolean isBoilingPool, Block cobble, Block travertine, Block marble, PoolStyle style
    ) {
        double vein = smoothNoise2D(wx * 0.24, wz * 0.24, seed + 503L);
        if (!isBoilingPool) {
            if (vein > 0.38) return style.secondaryRim;
            if (vein < -0.25) return style.accentRim;
            return style.primaryRim;
        }
        if (yy <= 2) {
            return vein > 0.22 ? cobble : style.primaryRim;
        }
        return vein > 0.18 ? travertine : (vein < -0.35 ? marble : cobble);
    }

    private static void placeZonedFlora(
            WorldGenLevel level,
            RandomSource random,
            List<DampSurfaceSpot> candidates,
            int poolSurfaceY,
            double baseRadius,
            Block steamMoss,
            Block cinderReeds
    ) {
        List<DampSurfaceSpot> reedCandidates = new ArrayList<>();

        // 1) Place cohesive multi-block Steam Moss pockets along the cooler outer lobes
        for (DampSurfaceSpot spot : candidates) {
            BlockPos groundPos = spot.groundPos();
            BlockPos above = groundPos.above();
            if (!level.ensureCanWrite(above)
                    || !level.getBlockState(above).isAir()
                    || !level.getFluidState(above).isEmpty()
                    || groundPos.getY() < poolSurfaceY) {
                continue;
            }

            boolean touchesWaterHoriz = false;
            boolean waterBesideAir = false;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockState sideGround = level.getBlockState(groundPos.relative(dir));
                if (sideGround.is(ModBlocks.BOILING_WATER_BLOCK.get()) || sideGround.is(Blocks.WATER)) {
                    touchesWaterHoriz = true;
                }
                if (!level.getFluidState(above.relative(dir)).isEmpty()) {
                    waterBesideAir = true;
                }
            }

            BlockState ground = level.getBlockState(groundPos);
            if (!touchesWaterHoriz && spot.distToWater() >= 1.35 && SteamMossBlock.isValidSubstrate(ground)) {
                boolean mainPatch = spot.mossNoise() > 0.16 && spot.radialFrac() >= 0.38;
                boolean edgeAccent = spot.mossNoise() > 0.04 && spot.radialFrac() >= 0.50 && ((groundPos.getX() + groundPos.getZ() * 3) & 3) == 0;
                if (mainPatch || edgeAccent) {
                    setBlockSafe(level, above, steamMoss.defaultBlockState());
                }
            }

            if (!waterBesideAir
                    && spot.distToWater() >= 1.15
                    && spot.distToWater() <= 3.1
                    && CinderReedsBlock.isValidSubstrate(ground)
                    && spot.mossNoise() > -0.05) {
                reedCandidates.add(spot);
            }
        }

        if (reedCandidates.isEmpty()) {
            return;
        }

        // 2) Spawn 1-3 tight marsh reed clusters (2-5 reeds per clump) anchored on damp outer/moss lobes
        reedCandidates.sort((a, b) -> Double.compare(b.mossNoise(), a.mossNoise()));
        int targetClusters = baseRadius >= 8.0 ? 3 : (baseRadius >= 4.0 ? 2 : 1);
        List<BlockPos> clusterCenters = new ArrayList<>();
        for (DampSurfaceSpot spot : reedCandidates) {
            boolean spaced = true;
            for (BlockPos chosen : clusterCenters) {
                if (spot.groundPos().distSqr(chosen) < 25.0) { // >= 5 blocks between distinct clumps
                    spaced = false;
                    break;
                }
            }
            if (spaced) {
                clusterCenters.add(spot.groundPos());
                if (clusterCenters.size() >= targetClusters) {
                    break;
                }
            }
        }

        boolean allowRareTall = baseRadius >= 6.0;
        for (BlockPos center : clusterCenters) {
            int clumpTarget = 2 + random.nextInt(4); // 2-5 reeds per marsh clump
            List<DampSurfaceSpot> nearby = new ArrayList<>();
            for (DampSurfaceSpot spot : reedCandidates) {
                if (spot.groundPos().distSqr(center) <= 6.25) { // tight <= 2.5 block cluster radius
                    nearby.add(spot);
                }
            }
            nearby.sort((a, b) -> Double.compare(a.groundPos().distSqr(center), b.groundPos().distSqr(center)));

            int placedInClump = 0;
            for (DampSurfaceSpot member : nearby) {
                if (placedInClump >= clumpTarget) {
                    break;
                }
                if (placedInClump > 0 && member.mossNoise() < -0.08 && random.nextFloat() < 0.4F) {
                    continue;
                }
                BlockPos rootAir = member.groundPos().above();
                BlockState existingAbove = level.getBlockState(rootAir);
                if (!level.ensureCanWrite(rootAir)
                        || !(existingAbove.isAir() || existingAbove.is(steamMoss))
                        || !level.getFluidState(rootAir).isEmpty()) {
                    continue;
                }

                // Cap height at 1-2 blocks (occasionally 3 blocks on Large / Extra Large springs)
                int reedHeight = 1 + random.nextInt(2);
                if (allowRareTall && random.nextFloat() < 0.22F) {
                    reedHeight = 3;
                }
                for (int h = 0; h < reedHeight; h++) {
                    BlockPos reedPos = rootAir.above(h);
                    BlockState cur = level.getBlockState(reedPos);
                    if (level.ensureCanWrite(reedPos)
                            && (cur.isAir() || (h == 0 && cur.is(steamMoss)))
                            && level.getFluidState(reedPos).isEmpty()) {
                        boolean isTip = (h == reedHeight - 1)
                                || !level.ensureCanWrite(reedPos.above())
                                || !level.getBlockState(reedPos.above()).isAir()
                                || !level.getFluidState(reedPos.above()).isEmpty();
                        setBlockSafe(level, reedPos, cinderReeds.defaultBlockState().setValue(CinderReedsBlock.TIP, isTip));
                    } else {
                        break;
                    }
                }
                placedInClump++;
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
     * Skips logs and leaves so tree trunks/canopies are never treated as terrain.
     */
    public static @Nullable BlockPos findSurfaceNear(WorldGenLevel level, int x, int refY, int z, int searchRange) {
        for (int dy = searchRange; dy >= -searchRange; dy--) {
            BlockPos pos = new BlockPos(x, refY + dy, z);
            if (!isInsideWriteBounds(level, pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (isOpenSpace(pos, level) || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) {
                continue;
            }
            BlockPos above = pos.above();
            if (!isInsideWriteBounds(level, above)) {
                continue;
            }
            BlockState aboveState = level.getBlockState(above);
            if (aboveState.isAir() || aboveState.is(BlockTags.LEAVES)) {
                return pos;
            }
        }
        return null;
    }

    /**
     * Whitelist of natural Krasyrum/karst ground stones that {@code karst_moss} is allowed to replace.
     * Strictly excludes logs, leaves, air, fluids, and fragile flora.
     */
    public static boolean canReplaceWithKarstMoss(BlockState state) {
        if (state.isAir() || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) {
            return false;
        }
        return state.is(Krasyrum.BLOCKMAP.get("weathered_alabaster").get())
                || state.is(Krasyrum.BLOCKMAP.get("travertine").get())
                || state.is(Krasyrum.BLOCKMAP.get("marble").get())
                || state.is(Krasyrum.BLOCKMAP.get("karst_slate").get())
                || state.is(Krasyrum.BLOCKMAP.get("volcanic_slate").get())
                || state.is(Krasyrum.BLOCKMAP.get("weathered_ashstone").get())
                || state.is(Krasyrum.BLOCKMAP.get("krasyrum_stone").get())
                || state.is(Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get())
                || state.is(Krasyrum.BLOCKMAP.get("thermal_silt").get());
    }

    /**
     * Scans downward from {@code startY} (typically {@code sea_level - 1}) through open ocean
     * fluid to find the top sturdy block of the submerged seabed.
     */
    public static @Nullable BlockPos findSeabedBelow(WorldGenLevel level, int x, int startY, int z, int maxDepth) {
        BlockPos surfaceFluid = new BlockPos(x, startY, z);
        if (!level.ensureCanWrite(surfaceFluid) || !FluidLoggedSupport.isFluidBlock(level.getFluidState(surfaceFluid))) {
            return null;
        }
        for (int dy = 1; dy <= maxDepth; dy++) {
            BlockPos pos = new BlockPos(x, startY - dy, z);
            if (!level.ensureCanWrite(pos)) {
                return null;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isFaceSturdy(level, pos, Direction.UP)
                    && level.getFluidState(pos).isEmpty()
                    && FluidLoggedSupport.isFluidBlock(level.getFluidState(pos.above()))) {
                return pos;
            }
            if (!state.isAir() && !FluidLoggedSupport.isFluidBlock(level.getFluidState(pos))) {
                return null;
            }
        }
        return null;
    }

    public record BasinBounds(int minY, int maxY) {}

    /**
     * Validates every integer column in an elliptical footprint for dry, solid terrain
     * without fluid overlap, deep air pockets underneath, or steep slope variance.
     */
    public static @Nullable BasinBounds validateDryBasinFootprint(
            WorldGenLevel level,
            int centerX,
            int refY,
            int centerZ,
            double radiusX,
            double radiusZ,
            int minSolidDepth,
            int maxSlopeVariance
    ) {
        int bx = Mth.ceil(radiusX);
        int bz = Mth.ceil(radiusZ);
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;

        for (int dx = -bx; dx <= bx; dx++) {
            for (int dz = -bz; dz <= bz; dz++) {
                double norm = (dx * dx) / (radiusX * radiusX) + (dz * dz) / (radiusZ * radiusZ);
                if (norm > 1.0) {
                    continue;
                }
                BlockPos surface = findSurfaceNear(level, centerX + dx, refY, centerZ + dz, 4);
                if (surface == null) {
                    return null;
                }
                if (!level.getFluidState(surface.above()).isEmpty() || !level.getFluidState(surface).isEmpty()) {
                    return null;
                }
                for (int d = 1; d <= minSolidDepth; d++) {
                    BlockPos sub = surface.below(d);
                    if (!level.ensureCanWrite(sub) || isOpenSpace(sub, level)) {
                        return null;
                    }
                }
                minY = Math.min(minY, surface.getY());
                maxY = Math.max(maxY, surface.getY());
            }
        }
        if (minY == Integer.MAX_VALUE || (maxY - minY) > maxSlopeVariance) {
            return null;
        }
        return new BasinBounds(minY, maxY);
    }

    /**
     * Scans upward from an open air block to locate the nearest sturdy cavern ceiling face.
     */
    public static @Nullable BlockPos findCeilingAbove(WorldGenLevel level, int x, int startAirY, int z, int maxScan) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(x, startAirY, z);
        for (int dy = 0; dy <= maxScan; dy++) {
            cursor.set(x, startAirY + dy, z);
            if (!level.ensureCanWrite(cursor)) {
                return null;
            }
            BlockState state = level.getBlockState(cursor);
            if (state.isFaceSturdy(level, cursor, Direction.DOWN) && level.getFluidState(cursor).isEmpty()) {
                return cursor.immutable();
            }
            if (!isOpenSpace(cursor, level)) {
                return null;
            }
        }
        return null;
    }

    public static BlockState withOceanFluid(WorldGenLevel level, BlockPos pos, BlockState baseState) {
        return baseState.setValue(
                FluidLoggedSupport.FLUID,
                FluidLoggedSupport.fromFluidState(level.getFluidState(pos))
        );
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
        if (!isInsideWriteBounds(level, pos)) {
            return false;
        }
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
