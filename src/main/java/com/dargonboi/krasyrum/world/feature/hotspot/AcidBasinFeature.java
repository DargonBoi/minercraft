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
 * - Asymmetric rotated ellipses perturbed by angular waves & low-frequency 2D noise.
 * - Full-footprint containment check (solid ground beneath/around every fluid cell,
 *   open air above surface to prevent cliff-wall slices).
 * - Concentric barren noise aprons: {@code acid_sinter} rim -> {@code sulfur_crusted_reibedite}
 *   -> barren {@code weathered_ashstone}, plus dead {@code calcified_log} stubs & outer fumaroles.
 *   Zero lush flora is placed anywhere on the acid rim.
 */
public class AcidBasinFeature extends Feature<NoneFeatureConfiguration> {

    public AcidBasinFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos surface = context.origin().below();

        if (surface.getY() < 103 || surface.getY() > 164) {
            return false;
        }
        if (FeatureHelper.isOpenSpace(surface, level) || FeatureHelper.isOpenSpace(surface.below(), level)) {
            return false;
        }

        HotspotSizeTier tier = HotspotSizeTier.roll(random);
        double baseR = switch (tier) {
            case SMALL -> 2.8 + random.nextDouble() * 0.9;
            case MEDIUM -> 4.6 + random.nextDouble() * 1.4;
            case LARGE -> 6.8 + random.nextDouble() * 1.8;
            case EXTRA_LARGE -> 9.2 + random.nextDouble() * 2.0;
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

        // Pass 1: Strict full-footprint containment validation
        for (int dx = -poolBound; dx <= poolBound; dx++) {
            for (int dz = -poolBound; dz <= poolBound; dz++) {
                double nd = warpedNormDist(dx, dz, radX, radZ, cosR, sinR, p1, p2);
                if (nd > 1.18) {
                    continue;
                }
                BlockPos col = new BlockPos(surface.getX() + dx, waterY, surface.getZ() + dz);
                if (!FeatureHelper.isInsideWriteBounds(level, col)
                        || !FeatureHelper.isInsideWriteBounds(level, col.above())
                        || !FeatureHelper.isInsideWriteBounds(level, col.below(maxDepth + 1))) {
                    return false;
                }
                // Fluid interior must have open air above waterY and solid rock beneath rim/basin
                if (nd <= 0.96) {
                    if (!FeatureHelper.isOpenSpace(col.above(), level) && !level.getBlockState(col.above()).canBeReplaced()) {
                        return false;
                    }
                    if (FeatureHelper.isOpenSpace(col.below(maxDepth + 1), level)) {
                        return false;
                    }
                } else {
                    // Perimeter lip must be sturdy enough to contain fluid without floating spills
                    if (FeatureHelper.isOpenSpace(col.below(2), level)) {
                        return false;
                    }
                }
            }
        }

        Block acidBlock = ModBlocks.SULFURIC_ACID_BLOCK.get();
        Block acidSinter = Krasyrum.BLOCKMAP.get("acid_sinter").get();
        Block sulfurReib = Krasyrum.BLOCKMAP.get("sulfur_crusted_reibedite").get();
        Block ashstone = Krasyrum.BLOCKMAP.get("weathered_ashstone").get();
        Block reibedite = Krasyrum.BLOCKMAP.get("krasyrum_stone").get();
        Block fumarole = Krasyrum.BLOCKMAP.get("fumarole").get();
        Block calcifiedLog = Krasyrum.BLOCKMAP.get("calcified_log").get();

        // Pass 2: Carve recessed acid bowl & lay concentric noise-driven barren aprons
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
                    // Fluid interior with smooth parabolic bowl depth
                    double t = Mth.clamp(1.0 - nd / 0.96, 0.0, 1.0);
                    int depth = Math.max(1, (int) Math.round(1 + (maxDepth - 1) * Math.sqrt(t)));

                    // Clear air directly above the pool surface (2-3 blocks, never leaving floating plants)
                    for (int ay = 1; ay <= 3; ay++) {
                        BlockPos airPos = new BlockPos(wx, waterY + ay, wz);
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
                    // Seal solid foundation underneath to stop cave leaks
                    BlockPos subPos = floorPos.below();
                    if (FeatureHelper.isInsideWriteBounds(level, subPos) && FeatureHelper.isOpenSpace(subPos, level)) {
                        FeatureHelper.setBlockSafe(level, subPos, reibedite.defaultBlockState());
                    }
                } else {
                    // Outer barren concentric rim & aprons (zero lush flora!)
                    double apronDist = nd + (n - 0.5) * 0.34;
                    if (apronDist > 1.78) {
                        continue;
                    }
                    BlockPos surf = FeatureHelper.findSurfaceNear(level, wx, waterY, wz, 3);
                    if (surf == null) {
                        continue;
                    }
                    // Strip any pre-existing lush flora on the acid apron
                    BlockPos above = surf.above();
                    BlockState aboveSt = level.getBlockState(above);
                    if (!aboveSt.isAir() && aboveSt.getFluidState().isEmpty() && !aboveSt.canOcclude()) {
                        FeatureHelper.setBlockSafe(level, above, Blocks.AIR.defaultBlockState());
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

                    // Ensure liquid-tight inner rim wall
                    if (nd <= 1.15) {
                        for (int dy = 0; dy <= maxDepth; dy++) {
                            BlockPos wall = new BlockPos(wx, waterY - dy, wz);
                            if (FeatureHelper.isOpenSpace(wall, level)) {
                                FeatureHelper.setBlockSafe(level, wall, dy <= 1 ? acidSinter.defaultBlockState() : reibedite.defaultBlockState());
                            }
                        }
                    }

                    // Occasional outer fumarole vents & dead calcified log stubs (barren silhouette)
                    if (apronDist >= 1.38 && apronDist <= 1.70 && level.getBlockState(above).isAir()) {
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
