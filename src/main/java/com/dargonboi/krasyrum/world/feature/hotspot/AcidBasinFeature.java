package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.fluid.ModFluidTypes;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.FluidState;

import java.util.HashSet;
import java.util.Set;

/**
 * Generates realistic, 100%-enclosed recessed Sulfuric Acid Basins strictly inside {@code krasyrum_hot_spot}:
 * - Four weighted size tiers ({@link HotspotSizeTier}: S 43%, M 40%, L 14%, XL 3%).
 * - Tries up to 4 candidate offsets per chunk while maintaining ~24-block spacing from other acid pools.
 * - Recesses {@code waterY = minRimY - 1} (aborting if slope variance across the rim exceeds 3 blocks).
 * - Mandatory 8-neighbor enclosure post-pass seals every non-acid neighbor at {@code waterY} and below
 *   with a solid downward foundation skirt (up to 6 blocks) so zero vertical acid faces ever hang in air.
 * - Low-frequency {@code smoothNoise2D} geological zoning across floor, waterline collar, and outer apron.
 */
public class AcidBasinFeature extends Feature<NoneFeatureConfiguration> {

    private static final int MIN_SURFACE_Y = 88;
    private static final int MAX_SURFACE_Y = 172;
    private static final int MIN_ACID_SPACING = 24;
    private static final int MAX_RIM_SLOPE_VARIANCE = 3;
    private static final int MAX_RIM_SKIRT_DEPTH = 6;

    public AcidBasinFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        Block acidBlock = ModBlocks.SULFURIC_ACID_BLOCK.get();
        Block acidSinter = Krasyrum.BLOCKMAP.get("acid_sinter").get();
        Block sulfurReib = Krasyrum.BLOCKMAP.get("sulfur_crusted_reibedite").get();
        Block alabaster = Krasyrum.BLOCKMAP.get("weathered_alabaster").get();
        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block thermalSilt = Krasyrum.BLOCKMAP.get("thermal_silt").get();
        Block ashstone = Krasyrum.BLOCKMAP.get("weathered_ashstone").get();
        Block reibedite = Krasyrum.BLOCKMAP.get("krasyrum_stone").get();
        Block volcanicSlate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block krasyrumMagma = Krasyrum.BLOCKMAP.get("krasyrum_magma").get();
        Block fumarole = Krasyrum.BLOCKMAP.get("fumarole").get();
        Block calcifiedLog = Krasyrum.BLOCKMAP.get("calcified_log").get();

        // Try placed origin first, then up to 3 nearby offsets inside the chunk
        for (int attempt = 0; attempt < 4; attempt++) {
            int ox = attempt == 0 ? origin.getX() : origin.getX() + random.nextInt(13) - 6;
            int oz = attempt == 0 ? origin.getZ() : origin.getZ() + random.nextInt(13) - 6;
            BlockPos surface = attempt == 0
                    ? origin.below()
                    : FeatureHelper.findSurfaceNear(level, ox, origin.getY(), oz, 8);
            if (surface == null) {
                continue;
            }
            if (surface.getY() < MIN_SURFACE_Y || surface.getY() > MAX_SURFACE_Y) {
                continue;
            }
            if (!FeatureHelper.isInsideWriteBounds(level, surface)
                    || !FeatureHelper.isInsideWriteBounds(level, surface.below())) {
                continue;
            }
            if (FeatureHelper.isOpenSpace(surface, level) || FeatureHelper.isOpenSpace(surface.below(), level)) {
                continue;
            }
            if (hasNearbyAcid(level, surface, MIN_ACID_SPACING, acidBlock)) {
                continue;
            }

            if (tryPlaceBasin(level, random, surface, acidBlock, acidSinter, sulfurReib, alabaster,
                    travertine, thermalSilt, ashstone, reibedite, volcanicSlate, krasyrumMagma, fumarole, calcifiedLog)) {
                return true;
            }
        }
        return false;
    }

    private boolean tryPlaceBasin(
            WorldGenLevel level,
            RandomSource random,
            BlockPos surface,
            Block acidBlock,
            Block acidSinter,
            Block sulfurReib,
            Block alabaster,
            Block travertine,
            Block thermalSilt,
            Block ashstone,
            Block reibedite,
            Block volcanicSlate,
            Block krasyrumMagma,
            Block fumarole,
            Block calcifiedLog
    ) {
        HotspotSizeTier tier = HotspotSizeTier.roll(random);
        double baseR = switch (tier) {
            case SMALL -> 2.8 + random.nextDouble() * 0.9;
            case MEDIUM -> 4.6 + random.nextDouble() * 1.4;
            case LARGE -> 6.8 + random.nextDouble() * 1.6;
            case EXTRA_LARGE -> 8.8 + random.nextDouble() * 1.6;
        };
        int maxDepth = switch (tier) {
            case SMALL -> 2;
            case MEDIUM -> 3;
            case LARGE -> 3;
            case EXTRA_LARGE -> 4;
        };

        double aspect = 1.15 + random.nextDouble() * 0.50;
        double radX = baseR * aspect;
        double radZ = baseR / Math.sqrt(aspect);
        double rot = random.nextDouble() * Math.PI * 2.0;
        double cosR = Math.cos(rot);
        double sinR = Math.sin(rot);
        double p1 = random.nextDouble() * Math.PI * 2.0;
        double p2 = random.nextDouble() * Math.PI * 2.0;
        int seed = random.nextInt(100_000);

        int poolBound = Mth.ceil(Math.max(radX, radZ) * 1.25) + 2;
        int apronBound = poolBound + 5;

        // Pass 1: Measure rim elevations & compute recessed waterY = minRimY - 1 (slope variance <= 3)
        int minRimY = Integer.MAX_VALUE;
        int maxRimY = Integer.MIN_VALUE;
        for (int dx = -poolBound; dx <= poolBound; dx++) {
            for (int dz = -poolBound; dz <= poolBound; dz++) {
                double nd = warpedNormDist(dx, dz, radX, radZ, cosR, sinR, p1, p2);
                if (nd > 1.15) {
                    continue;
                }
                int wx = surface.getX() + dx;
                int wz = surface.getZ() + dz;
                BlockPos probe = new BlockPos(wx, surface.getY(), wz);
                if (!FeatureHelper.isInsideWriteBounds(level, probe)) {
                    return false;
                }
                if (nd > 0.88) {
                    BlockPos rimSurf = FeatureHelper.findSurfaceNear(level, wx, surface.getY(), wz, 5);
                    if (rimSurf == null) {
                        return false;
                    }
                    minRimY = Math.min(minRimY, rimSurf.getY());
                    maxRimY = Math.max(maxRimY, rimSurf.getY());
                    if (maxRimY - minRimY > MAX_RIM_SLOPE_VARIANCE) {
                        return false;
                    }
                }
            }
        }
        if (minRimY == Integer.MAX_VALUE) {
            return false;
        }

        // Recess surface naturally inside the basin rim (never floating above downhill edge!)
        int waterY = minRimY - 1;
        if (waterY < MIN_SURFACE_Y - 4 || waterY > MAX_SURFACE_Y) {
            return false;
        }

        // Confirm solid containment beneath fluid bowl + 1-block lip across recessed waterY
        for (int dx = -poolBound; dx <= poolBound; dx++) {
            for (int dz = -poolBound; dz <= poolBound; dz++) {
                double nd = warpedNormDist(dx, dz, radX, radZ, cosR, sinR, p1, p2);
                if (nd > 1.15) {
                    continue;
                }
                int wx = surface.getX() + dx;
                int wz = surface.getZ() + dz;
                BlockPos baseCheck = new BlockPos(wx, waterY - maxDepth - 1, wz);
                BlockPos topCheck = new BlockPos(wx, waterY + 1, wz);
                if (!FeatureHelper.isInsideWriteBounds(level, baseCheck)
                        || !FeatureHelper.isInsideWriteBounds(level, topCheck)) {
                    return false;
                }
                if (nd <= 0.96) {
                    // Reject deep voids directly beneath pool floor (no draining into caves)
                    if (FeatureHelper.isOpenSpace(baseCheck, level)) {
                        return false;
                    }
                }
            }
        }

        // Dry shoreline buffer: reject if boiling_water, water, or lava sits within poolBound + 4 (waterY - 2 .. waterY + 2)
        int bufferBound = poolBound + 4;
        BlockPos.MutableBlockPos bufPos = new BlockPos.MutableBlockPos();
        for (int dx = -bufferBound; dx <= bufferBound; dx++) {
            for (int dz = -bufferBound; dz <= bufferBound; dz++) {
                double nd = warpedNormDist(dx, dz, radX, radZ, cosR, sinR, p1, p2);
                if (nd > 1.75) {
                    continue;
                }
                int bx = surface.getX() + dx;
                int bz = surface.getZ() + dz;
                for (int by = waterY - 2; by <= waterY + 2; by++) {
                    bufPos.set(bx, by, bz);
                    if (!FeatureHelper.isInsideWriteBounds(level, bufPos)) {
                        continue;
                    }
                    FluidState fs = level.getFluidState(bufPos);
                    if (fs.isEmpty()) {
                        continue;
                    }
                    if (fs.is(FluidTags.WATER)
                            || fs.is(FluidTags.LAVA)
                            || fs.getFluidType() == ModFluidTypes.BOILING_WATER_FLUID_TYPE.get()) {
                        return false;
                    }
                }
            }
        }

        // Pass 2: Carve recessed bowl, place acid, track every placed acid (wx, wz) column, seal floor down to floorY - 1
        Set<Long> placedAcidCols = new HashSet<>();
        int submergedVentsTarget = switch (tier) {
            case SMALL -> 0;
            case MEDIUM -> 1;
            case LARGE -> 1 + random.nextInt(2);
            case EXTRA_LARGE -> 2 + random.nextInt(2);
        };
        int submergedVentsPlaced = 0;

        for (int dx = -poolBound; dx <= poolBound; dx++) {
            for (int dz = -poolBound; dz <= poolBound; dz++) {
                double nd = warpedNormDist(dx, dz, radX, radZ, cosR, sinR, p1, p2);
                if (nd > 0.96) {
                    continue;
                }
                int wx = surface.getX() + dx;
                int wz = surface.getZ() + dz;
                if (!FeatureHelper.isInsideWriteBounds(level, new BlockPos(wx, waterY, wz))) {
                    continue;
                }
                double n = FeatureHelper.smoothNoise2D(wx * 0.20, wz * 0.20, seed);
                double n2 = FeatureHelper.smoothNoise2D(wx * 0.34, wz * 0.34, seed + 1731);

                double t = Mth.clamp(1.0 - nd / 0.96, 0.0, 1.0);
                int depth = Math.max(1, (int) Math.round(1 + (maxDepth - 1) * Math.sqrt(t)));

                // Clear open sky pocket above the recessed fluid surface (remove flora & overhangs up to 4 blocks)
                for (int ay = 1; ay <= 4; ay++) {
                    BlockPos airPos = new BlockPos(wx, waterY + ay, wz);
                    if (!FeatureHelper.isInsideWriteBounds(level, airPos)) {
                        continue;
                    }
                    BlockState st = level.getBlockState(airPos);
                    if (ay <= 2 || st.canBeReplaced() || !st.canOcclude()) {
                        FeatureHelper.setBlockSafe(level, airPos, Blocks.AIR.defaultBlockState());
                    }
                }

                // Fill sulfuric acid pool
                for (int dy = 0; dy < depth; dy++) {
                    FeatureHelper.setBlockSafe(level, new BlockPos(wx, waterY - dy, wz), acidBlock.defaultBlockState());
                }
                placedAcidCols.add(BlockPos.asLong(wx, waterY, wz));

                // Submerged geological floor zoning: volcanic_slate + sulfur_crusted_reibedite + thermal_silt
                Block floorBlock;
                if (submergedVentsPlaced < submergedVentsTarget && nd <= 0.36 && depth >= 2 && random.nextFloat() < 0.16F) {
                    floorBlock = random.nextFloat() < 0.65F ? krasyrumMagma : fumarole;
                    submergedVentsPlaced++;
                } else if (n > 0.62) {
                    floorBlock = volcanicSlate;
                } else if (n2 > 0.56) {
                    floorBlock = thermalSilt;
                } else {
                    floorBlock = sulfurReib;
                }

                BlockPos floorPos = new BlockPos(wx, waterY - depth, wz);
                FeatureHelper.setBlockSafe(level, floorPos, floorBlock.defaultBlockState());
                // Guarantee solid floor down to floorY - 1 (zero draining into caves underneath)
                for (int sub = 1; sub <= 2; sub++) {
                    BlockPos subPos = floorPos.below(sub);
                    if (!FeatureHelper.isInsideWriteBounds(level, subPos)) {
                        continue;
                    }
                    if (sub == 1 || FeatureHelper.isOpenSpace(subPos, level)) {
                        FeatureHelper.setBlockSafe(level, subPos, (sub == 1 ? volcanicSlate : reibedite).defaultBlockState());
                    }
                }
            }
        }

        if (placedAcidCols.isEmpty()) {
            return false;
        }

        // Pass 3: MANDATORY 8-neighbor enclosure post-pass + downward foundation skirts (zero exposed acid sides!)
        Set<Long> sealedRimCols = new HashSet<>();
        for (long packed : placedAcidCols) {
            BlockPos acidTop = BlockPos.of(packed);
            int ax = acidTop.getX();
            int az = acidTop.getZ();

            for (int ox = -1; ox <= 1; ox++) {
                for (int oz = -1; oz <= 1; oz++) {
                    if (ox == 0 && oz == 0) {
                        continue;
                    }
                    int nx = ax + ox;
                    int nz = az + oz;
                    long nKey = BlockPos.asLong(nx, waterY, nz);
                    if (placedAcidCols.contains(nKey)) {
                        continue;
                    }
                    double n = FeatureHelper.smoothNoise2D(nx * 0.22, nz * 0.22, seed + 409);
                    double n2 = FeatureHelper.smoothNoise2D(nx * 0.35, nz * 0.35, seed + 919);

                    // Seal from waterY down through waterY - maxDepth with solid collar blocks
                    for (int dy = 0; dy <= maxDepth; dy++) {
                        BlockPos wallPos = new BlockPos(nx, waterY - dy, nz);
                        if (!FeatureHelper.isInsideWriteBounds(level, wallPos)) {
                            continue;
                        }
                        BlockState cur = level.getBlockState(wallPos);
                        boolean needsSeal = cur.isAir()
                                || cur.canBeReplaced()
                                || !cur.getFluidState().isEmpty()
                                || !cur.canOcclude()
                                || dy == 0;
                        if (needsSeal) {
                            Block mat = dy == 0
                                    ? pickWaterlineCollar(n, n2, acidSinter, sulfurReib, alabaster, travertine)
                                    : (n > 0.55 ? volcanicSlate : sulfurReib);
                            FeatureHelper.setBlockSafe(level, wallPos, mat.defaultBlockState());
                        }
                    }

                    // Extend solid downward skirt beneath each placed rim block (up to 6 blocks) so nothing floats
                    if (sealedRimCols.add(nKey)) {
                        extendRimSkirt(level, nx, waterY - maxDepth - 1, nz, MAX_RIM_SKIRT_DEPTH, volcanicSlate, sulfurReib);
                        // Clear any pre-existing lush flora directly above the sealed waterline block
                        BlockPos above = new BlockPos(nx, waterY + 1, nz);
                        if (FeatureHelper.isInsideWriteBounds(level, above)) {
                            BlockState aboveSt = level.getBlockState(above);
                            if (!aboveSt.isAir() && aboveSt.getFluidState().isEmpty() && !aboveSt.canOcclude()) {
                                FeatureHelper.setBlockSafe(level, above, Blocks.AIR.defaultBlockState());
                            }
                        }
                    }
                }
            }
        }

        // Pass 4: Barren outer apron, stepped uphill mineral hummocks, dead calcified stubs, & 1–3 outer fumaroles
        int outerFumarolesTarget = 1 + random.nextInt(tier == HotspotSizeTier.SMALL ? 2 : 3);
        int outerFumarolesPlaced = 0;

        for (int dx = -apronBound; dx <= apronBound; dx++) {
            for (int dz = -apronBound; dz <= apronBound; dz++) {
                int wx = surface.getX() + dx;
                int wz = surface.getZ() + dz;
                if (!FeatureHelper.isInsideWriteBounds(level, new BlockPos(wx, waterY, wz))) {
                    continue;
                }
                if (placedAcidCols.contains(BlockPos.asLong(wx, waterY, wz))) {
                    continue;
                }
                double nd = warpedNormDist(dx, dz, radX, radZ, cosR, sinR, p1, p2);
                double n = FeatureHelper.smoothNoise2D(wx * 0.22, wz * 0.22, seed + 409);
                double n2 = FeatureHelper.smoothNoise2D(wx * 0.35, wz * 0.35, seed + 919);
                double apronDist = nd + (n - 0.5) * 0.34;
                if (apronDist > 1.85) {
                    continue;
                }

                BlockPos surf = FeatureHelper.findSurfaceNear(level, wx, waterY + 1, wz, 4);
                if (surf == null) {
                    continue;
                }
                BlockPos above = surf.above();
                if (FeatureHelper.isInsideWriteBounds(level, above)) {
                    BlockState aboveSt = level.getBlockState(above);
                    if (!aboveSt.isAir() && aboveSt.getFluidState().isEmpty() && !aboveSt.canOcclude()) {
                        FeatureHelper.setBlockSafe(level, above, Blocks.AIR.defaultBlockState());
                    }
                }

                boolean isInnerRim = sealedRimCols.contains(BlockPos.asLong(wx, waterY, wz));
                Block rimBlock;
                if (isInnerRim || apronDist <= 1.24) {
                    rimBlock = pickWaterlineCollar(n, n2, acidSinter, sulfurReib, alabaster, travertine);
                } else if (apronDist <= 1.52) {
                    rimBlock = n > 0.52 ? sulfurReib : (n2 > 0.55 ? volcanicSlate : acidSinter);
                } else {
                    rimBlock = n > 0.54 ? ashstone : (n2 > 0.56 ? volcanicSlate : reibedite);
                }
                FeatureHelper.setBlockSafe(level, surf, rimBlock.defaultBlockState());

                // Occasional 1-block-tall stepped mineral crust hummocks at least 1 block OUTSIDE the inner waterline collar
                if (!isInnerRim && nd >= 1.24 && nd <= 1.56 && surf.getY() >= waterY + 1
                        && !isAdjacentToAcid(placedAcidCols, wx, waterY, wz)
                        && n > 0.66 && random.nextFloat() < 0.28F
                        && FeatureHelper.isInsideWriteBounds(level, above)
                        && level.getBlockState(above).isAir()) {
                    FeatureHelper.setBlockSafe(level, above, (n2 > 0.50 ? acidSinter : volcanicSlate).defaultBlockState());
                }

                // Active outer fumarole vents (1–3 per basin) & dead calcified log stubs
                if (apronDist >= 1.32 && apronDist <= 1.76
                        && FeatureHelper.isInsideWriteBounds(level, above)
                        && level.getBlockState(above).isAir()
                        && hasSolidBase(level, surf)) {
                    if (outerFumarolesPlaced < outerFumarolesTarget && random.nextFloat() < 0.06F) {
                        FeatureHelper.setBlockSafe(level, surf, fumarole.defaultBlockState());
                        outerFumarolesPlaced++;
                    } else if (random.nextFloat() < 0.022F) {
                        int stubH = 1 + random.nextInt(tier == HotspotSizeTier.EXTRA_LARGE ? 3 : 2);
                        for (int h = 1; h <= stubH; h++) {
                            FeatureHelper.setBlockSafe(level, surf.above(h), calcifiedLog.defaultBlockState());
                        }
                    }
                }
            }
        }

        return true;
    }

    /**
     * Cohesive low-frequency waterline collar palette ({@code smoothNoise2D} in {@code 0..1}):
     * ~55% acid_sinter, ~30% sulfur_crusted_reibedite, ~15% weathered_alabaster / travertine.
     */
    private static Block pickWaterlineCollar(
            double n, double n2,
            Block acidSinter, Block sulfurReib, Block alabaster, Block travertine
    ) {
        if (n < 0.55) {
            return acidSinter;
        }
        if (n < 0.85) {
            return sulfurReib;
        }
        return n2 > 0.50 ? alabaster : travertine;
    }

    private static void extendRimSkirt(
            WorldGenLevel level, int x, int startY, int z, int maxDepth,
            Block volcanicSlate, Block sulfurReib
    ) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int d = 0; d < maxDepth; d++) {
            cursor.set(x, startY - d, z);
            if (!FeatureHelper.isInsideWriteBounds(level, cursor)) {
                break;
            }
            if (!FeatureHelper.isOpenSpace(cursor, level)) {
                break;
            }
            FeatureHelper.setBlockSafe(level, cursor, (d <= 1 ? sulfurReib : volcanicSlate).defaultBlockState());
        }
    }

    private static boolean isAdjacentToAcid(Set<Long> placedAcidCols, int x, int waterY, int z) {
        for (int ox = -1; ox <= 1; ox++) {
            for (int oz = -1; oz <= 1; oz++) {
                if (ox == 0 && oz == 0) {
                    continue;
                }
                if (placedAcidCols.contains(BlockPos.asLong(x + ox, waterY, z + oz))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasNearbyAcid(WorldGenLevel level, BlockPos center, int radius, Block acidBlock) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int r2 = radius * radius;
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                if (dx * dx + dz * dz > r2) {
                    continue;
                }
                for (int dy = -6; dy <= 6; dy += 3) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!FeatureHelper.isInsideWriteBounds(level, cursor)) {
                        continue;
                    }
                    if (level.getBlockState(cursor).is(acidBlock)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean hasSolidBase(WorldGenLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        return FeatureHelper.isInsideWriteBounds(level, below)
                && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    private static double warpedNormDist(
            int dx, int dz,
            double radX, double radZ,
            double cosR, double sinR,
            double p1, double p2
    ) {
        double rx = dx * cosR - dz * sinR;
        double rz = dx * sinR + dz * cosR;
        double angle = Math.atan2(rz, rx);
        double warp = 1.0 + 0.14 * Math.sin(angle * 3.0 + p1) + 0.09 * Math.cos(angle * 5.0 + p2);
        double ex = rx / (radX * warp);
        double ez = rz / (radZ * warp);
        return Math.sqrt(ex * ex + ez * ez);
    }
}
