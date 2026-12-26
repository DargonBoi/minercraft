package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates realistic Sulfuric Acid Basins strictly inside {@code krasyrum_hot_spot}:
 * - Four weighted size tiers ({@link HotspotSizeTier}: S 43%, M 40%, L 14%, XL 3%).
 * - Tries up to 4 candidate offsets per chunk while keeping ~24-block spacing from other acid pools.
 * - Asymmetric rotated ellipses perturbed by angular waves & low-frequency 2D noise.
 * - Strict full-footprint containment on the fluid bowl (zero cliff leaks or floating acid),
 *   while gently sealing minor 1-block undulations across the outer retaining lip.
 * - Concentric barren noise aprons: {@code acid_sinter} rim -> {@code sulfur_crusted_reibedite}
 *   -> barren {@code weathered_ashstone}, plus dead {@code calcified_log} stubs & outer fumaroles.
 */
public class AcidBasinFeature extends Feature<NoneFeatureConfiguration> {

    private static final int MIN_SURFACE_Y = 88;
    private static final int MAX_SURFACE_Y = 172;
    private static final int MIN_ACID_SPACING = 24;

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
        Block ashstone = Krasyrum.BLOCKMAP.get("weathered_ashstone").get();
        Block reibedite = Krasyrum.BLOCKMAP.get("krasyrum_stone").get();
        Block volcanicSlate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block fumarole = Krasyrum.BLOCKMAP.get("fumarole").get();
        Block calcifiedLog = Krasyrum.BLOCKMAP.get("calcified_log").get();

        // Try the placed origin first, then up to 3 nearby offsets inside the chunk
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

            if (tryPlaceBasin(level, random, surface, acidBlock, acidSinter, sulfurReib, ashstone,
                    reibedite, volcanicSlate, fumarole, calcifiedLog)) {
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
            Block ashstone,
            Block reibedite,
            Block volcanicSlate,
            Block fumarole,
            Block calcifiedLog
    ) {
        HotspotSizeTier tier = HotspotSizeTier.roll(random);
        double baseR = switch (tier) {
            case SMALL -> 2.8 + random.nextDouble() * 0.9;
            case MEDIUM -> 4.6 + random.nextDouble() * 1.4;
            case LARGE -> 6.8 + random.nextDouble() * 1.8;
            case EXTRA_LARGE -> 9.0 + random.nextDouble() * 1.8;
        };
        int maxDepth = switch (tier) {
            case SMALL -> 2;
            case MEDIUM -> 3;
            case LARGE -> 3;
            case EXTRA_LARGE -> 4;
        };

        double aspect = 1.15 + random.nextDouble() * 0.55;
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
        int waterY = surface.getY();

        // Pass 1: Strict containment on fluid bowl + 1-block retaining lip (nd <= 1.10).
        // Outer decorative apron columns are NOT required to stay inside write bounds (skipped in Pass 2).
        for (int dx = -poolBound; dx <= poolBound; dx++) {
            for (int dz = -poolBound; dz <= poolBound; dz++) {
                double nd = warpedNormDist(dx, dz, radX, radZ, cosR, sinR, p1, p2);
                if (nd > 1.10) {
                    continue;
                }
                BlockPos col = new BlockPos(surface.getX() + dx, waterY, surface.getZ() + dz);
                if (!FeatureHelper.isInsideWriteBounds(level, col)
                        || !FeatureHelper.isInsideWriteBounds(level, col.above())
                        || !FeatureHelper.isInsideWriteBounds(level, col.below(maxDepth + 1))) {
                    return false;
                }
                if (nd <= 0.96) {
                    // Fluid interior must have open/replaceable air above surface and solid rock beneath bowl floor
                    if (!FeatureHelper.isOpenSpace(col.above(), level) && !level.getBlockState(col.above()).canBeReplaced()) {
                        return false;
                    }
                    if (FeatureHelper.isOpenSpace(col.below(maxDepth + 1), level)) {
                        return false;
                    }
                } else {
                    // Retaining lip tolerates minor 1-block undulations (sealed in Pass 2);
                    // only abort on true cliff drop-offs below bowl depth.
                    if (FeatureHelper.isOpenSpace(col.below(maxDepth + 1), level)) {
                        return false;
                    }
                }
            }
        }

        // Pass 2: Carve recessed acid bowl, seal retaining lip dips, & lay concentric noise-driven barren aprons
        for (int dx = -apronBound; dx <= apronBound; dx++) {
            for (int dz = -apronBound; dz <= apronBound; dz++) {
                int wx = surface.getX() + dx;
                int wz = surface.getZ() + dz;
                if (!FeatureHelper.isInsideWriteBounds(level, new BlockPos(wx, waterY, wz))) {
                    continue;
                }
                double nd = warpedNormDist(dx, dz, radX, radZ, cosR, sinR, p1, p2);
                double n = FeatureHelper.smoothNoise2D(wx * 0.22, wz * 0.22, seed);

                if (nd <= 0.96) {
                    double t = Mth.clamp(1.0 - nd / 0.96, 0.0, 1.0);
                    int depth = Math.max(1, (int) Math.round(1 + (maxDepth - 1) * Math.sqrt(t)));

                    // Clear air directly above the pool surface
                    for (int ay = 1; ay <= 3; ay++) {
                        BlockPos airPos = new BlockPos(wx, waterY + ay, wz);
                        if (!FeatureHelper.isInsideWriteBounds(level, airPos)) {
                            continue;
                        }
                        BlockState st = level.getBlockState(airPos);
                        if (st.canBeReplaced() || !st.canOcclude()) {
                            FeatureHelper.setBlockSafe(level, airPos, Blocks.AIR.defaultBlockState());
                        }
                    }

                    // Fill acid pool
                    for (int dy = 0; dy < depth; dy++) {
                        FeatureHelper.setBlockSafe(level, new BlockPos(wx, waterY - dy, wz), acidBlock.defaultBlockState());
                    }

                    // Seal floor with acid_sinter / sulfur_crusted_reibedite
                    Block floorBlock = (nd > 0.65 || n > 0.55) ? acidSinter : sulfurReib;
                    BlockPos floorPos = new BlockPos(wx, waterY - depth, wz);
                    FeatureHelper.setBlockSafe(level, floorPos, floorBlock.defaultBlockState());
                    BlockPos subPos = floorPos.below();
                    if (FeatureHelper.isInsideWriteBounds(level, subPos) && FeatureHelper.isOpenSpace(subPos, level)) {
                        FeatureHelper.setBlockSafe(level, subPos, reibedite.defaultBlockState());
                    }
                } else {
                    // Always seal inner retaining lip (nd <= 1.15) to absorb gentle 1-block rim dips with zero leaks
                    if (nd <= 1.15) {
                        for (int dy = 0; dy <= maxDepth + 1; dy++) {
                            BlockPos wall = new BlockPos(wx, waterY - dy, wz);
                            if (!FeatureHelper.isInsideWriteBounds(level, wall)) {
                                continue;
                            }
                            if (dy == 0 || FeatureHelper.isOpenSpace(wall, level)) {
                                Block seal = dy <= 1 ? acidSinter : volcanicSlate;
                                FeatureHelper.setBlockSafe(level, wall, seal.defaultBlockState());
                            }
                        }
                    }

                    double apronDist = nd + (n - 0.5) * 0.34;
                    if (apronDist > 1.78) {
                        continue;
                    }
                    BlockPos surf = FeatureHelper.findSurfaceNear(level, wx, waterY, wz, 3);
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

                    Block rimBlock;
                    if (nd <= 1.15 || apronDist <= 1.24) {
                        rimBlock = acidSinter;
                    } else if (apronDist <= 1.50) {
                        rimBlock = n > 0.38 ? sulfurReib : acidSinter;
                    } else {
                        rimBlock = n > 0.45 ? ashstone : sulfurReib;
                    }
                    FeatureHelper.setBlockSafe(level, surf, rimBlock.defaultBlockState());

                    // Occasional outer fumarole vents & dead calcified log stubs (barren silhouette)
                    if (apronDist >= 1.38 && apronDist <= 1.70
                            && FeatureHelper.isInsideWriteBounds(level, above)
                            && level.getBlockState(above).isAir()) {
                        if (random.nextFloat() < 0.035F && hasSolidBase(level, surf)) {
                            FeatureHelper.setBlockSafe(level, surf, fumarole.defaultBlockState());
                        } else if (random.nextFloat() < 0.022F && hasSolidBase(level, surf)) {
                            int stubH = 1 + random.nextInt(tier == HotspotSizeTier.EXTRA_LARGE ? 3 : 2);
                            for (int h = 1; h <= stubH; h++) {
                                FeatureHelper.setBlockSafe(level, surf.above(h), calcifiedLog.defaultBlockState());
                            }
                        }
                    }
                }
            }
        }

        return true;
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
