package com.dargonboi.krasyrum.world.feature.karst;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.KarstFernBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.dargonboi.krasyrum.world.feature.hotspot.HotspotSizeTier;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GlowLichenBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Generates Tsingy / Stone Forest pinnacle karst spire clusters strictly inside
 * {@code verdant_karst_spires}: dense packs of 4–10 rotated, thin, blade-like
 * pale limestone needles fused at rocky clefts, tapering sharply over 7–20 blocks
 * into 1×1 jagged tips and anchored solidly downward into slopes.
 */
public class VerdantPinnacleFeature extends Feature<NoneFeatureConfiguration> {

    public VerdantPinnacleFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        BlockPos centerFloor = FeatureHelper.findSurfaceNear(level, origin.getX(), origin.getY(), origin.getZ(), 8);
        if (centerFloor == null || centerFloor.getY() < 103 || centerFloor.getY() > 176) {
            return false;
        }
        if (!level.getFluidState(centerFloor.above()).isEmpty()) {
            return false;
        }

        HotspotSizeTier tier = HotspotSizeTier.roll(random);
        int spireCount = switch (tier) {
            case SMALL -> 4 + random.nextInt(2);       // 4..5 blades
            case MEDIUM -> 5 + random.nextInt(3);      // 5..7 blades
            case LARGE -> 7 + random.nextInt(3);       // 7..9 blades
            case EXTRA_LARGE -> 8 + random.nextInt(3); // 8..10 blades
        };
        int minH = switch (tier) {
            case SMALL -> 7;
            case MEDIUM -> 10;
            case LARGE -> 14;
            case EXTRA_LARGE -> 16;
        };
        int maxH = switch (tier) {
            case SMALL -> 11;
            case MEDIUM -> 15;
            case LARGE -> 18;
            case EXTRA_LARGE -> 20;
        };
        double spreadR = switch (tier) {
            case SMALL -> 3.0;
            case MEDIUM -> 4.2;
            case LARGE -> 5.4;
            case EXTRA_LARGE -> 6.4;
        };

        Block alabaster = Krasyrum.BLOCKMAP.get("weathered_alabaster").get();
        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block marble = Krasyrum.BLOCKMAP.get("marble").get();
        Block slate = Krasyrum.BLOCKMAP.get("karst_slate").get();
        Block moss = Krasyrum.BLOCKMAP.get("karst_moss").get();
        Block carpet = Krasyrum.BLOCKMAP.get("karst_moss_carpet").get();
        Block fern = Krasyrum.BLOCKMAP.get("karst_fern").get();
        Block blossom = Krasyrum.BLOCKMAP.get("karst_blossom").get();
        Block cluster = Krasyrum.BLOCKMAP.get("selenite_cluster").get();
        GlowLichenBlock lichen = (GlowLichenBlock) Krasyrum.BLOCKMAP.get("pale_cavern_lichen").get();

        double strikeYaw = random.nextDouble() * Math.PI;
        long seed = random.nextLong();
        List<BlockPos> lowFlankBlocks = new ArrayList<>();
        boolean placedAny = false;

        for (int i = 0; i < spireCount; i++) {
            double dist = i == 0 ? 0.0 : (1.2 + random.nextDouble() * spreadR);
            double ang = strikeYaw + (random.nextDouble() - 0.5) * 1.15 + (i % 2 == 0 ? 0.0 : Math.PI);
            int sx = centerFloor.getX() + Mth.floor(Math.cos(ang) * dist);
            int sz = centerFloor.getZ() + Mth.floor(Math.sin(ang) * dist);

            BlockPos bladeBase = FeatureHelper.findSurfaceNear(level, sx, centerFloor.getY(), sz, 5);
            if (bladeBase == null || !level.getFluidState(bladeBase.above()).isEmpty()) {
                continue;
            }
            if (FeatureHelper.isOpenSpace(bladeBase.below(2), level)) {
                continue;
            }

            int h = minH + random.nextInt(maxH - minH + 1);
            if (i > 0) {
                h = Math.max(7, Mth.floor(h * (0.72 + random.nextDouble() * 0.30)));
            }
            double baseMajorR = 1.6 + random.nextDouble() * 1.3; // 1.6..2.9 narrow blade width
            double aspect = 1.7 + random.nextDouble() * 0.9;      // elongated razor blade cross-section
            double bladeYaw = strikeYaw + (random.nextDouble() - 0.5) * 0.55;
            double cosY = Math.cos(bladeYaw);
            double sinY = Math.sin(bladeYaw);
            double leanX = (random.nextDouble() - 0.5) * 1.1;
            double leanZ = (random.nextDouble() - 0.5) * 1.1;

            // Anchor -3 downward into hill terrain and taper aggressively into 1x1 tip over top 3–4 blocks
            for (int dy = -3; dy <= h; dy++) {
                double t = dy <= 0 ? 0.0 : (double) dy / h;
                double driftX = leanX * Math.pow(t, 1.3);
                double driftZ = leanZ * Math.pow(t, 1.3);

                double majorR;
                if (dy < 0) {
                    majorR = baseMajorR * 1.15;
                } else if (dy >= h - 2) {
                    // Sharp 1x1 pinnacle needle tip (zero flat tops)
                    majorR = dy == h ? 0.52 : (dy == h - 1 ? 0.72 : 0.92);
                } else {
                    majorR = Math.max(0.85, baseMajorR * Math.pow(1.0 - t * 0.72, 1.25));
                }
                double minorR = dy >= h - 2 ? majorR : Math.max(0.55, majorR / aspect);

                int bound = Mth.ceil(majorR + 1.5);
                for (int dx = -bound; dx <= bound; dx++) {
                    for (int dz = -bound; dz <= bound; dz++) {
                        double px = dx - driftX;
                        double pz = dz - driftZ;
                        double rx = px * cosY + pz * sinY;
                        double rz = -px * sinY + pz * cosY;
                        double norm = Math.sqrt((rx * rx) / (majorR * majorR) + (rz * rz) / (minorR * minorR));
                        if (norm > 1.0) {
                            continue;
                        }
                        BlockPos pos = bladeBase.offset(dx, dy, dz);
                        if (!FeatureHelper.isInsideWriteBounds(level, pos)) {
                            continue;
                        }
                        if (dy < -2 && !FeatureHelper.isOpenSpace(pos, level)) {
                            continue;
                        }

                        double n = FeatureHelper.smoothNoise2D((pos.getX() + dy * 0.35) * 0.35, (pos.getZ() - dy * 0.35) * 0.35, seed + i * 23L);
                        Block chosen;
                        if (dy <= 1 || (dy <= 5 && norm > 0.75 && n < -0.10)) {
                            chosen = slate; // Dark Karst Slate nestled into lower shadow clefts & grooves
                        } else if (dy >= h - 4) {
                            chosen = n > 0.15 ? marble : alabaster; // Crisp bright needle blades
                        } else {
                            chosen = n > 0.32 ? marble : (n < -0.18 ? travertine : alabaster);
                        }
                        FeatureHelper.setBlockSafe(level, pos, chosen.defaultBlockState());
                        placedAny = true;

                        if (dy == 0) {
                            BlockPos.MutableBlockPos skirt = new BlockPos.MutableBlockPos();
                            for (int d = 1; d <= 12; d++) {
                                skirt.set(pos.getX(), pos.getY() - d, pos.getZ());
                                if (!FeatureHelper.isInsideWriteBounds(level, skirt) || !FeatureHelper.isOpenSpace(skirt, level)) {
                                    break;
                                }
                                double sn = FeatureHelper.smoothNoise2D((skirt.getX() + d * 0.3) * 0.3, (skirt.getZ() - d * 0.3) * 0.3, seed + i * 23L);
                                Block sm = d <= 2 ? (sn > 0.2 ? travertine : slate) : (sn > 0.25 ? alabaster : (sn < -0.2 ? slate : travertine));
                                FeatureHelper.setBlockSafe(level, skirt, sm.defaultBlockState());
                            }
                        }

                        if (dy >= 1 && dy <= 5) {
                            lowFlankBlocks.add(pos);
                        }
                    }
                }
            }
        }

        if (!placedAny) {
            return false;
        }

        // Dress mossy bases, clefts & lower spire walls with lush greenery + creeping lichen
        int mossR = Mth.ceil(spreadR + 3.0);
        for (int dx = -mossR; dx <= mossR; dx++) {
            for (int dz = -mossR; dz <= mossR; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > mossR) {
                    continue;
                }
                BlockPos ground = FeatureHelper.findSurfaceNear(level, centerFloor.getX() + dx, centerFloor.getY(), centerFloor.getZ() + dz, 4);
                if (ground == null || !level.getFluidState(ground.above()).isEmpty()) {
                    continue;
                }
                double n = FeatureHelper.smoothNoise2D((ground.getX()) * 0.38, (ground.getZ()) * 0.38, seed + 101L);
                if (n > -0.05 && FeatureHelper.canReplaceWithKarstMoss(level.getBlockState(ground))) {
                    FeatureHelper.setBlockSafe(level, ground, moss.defaultBlockState());
                    BlockPos above = ground.above();
                    if (level.ensureCanWrite(above) && level.isEmptyBlock(above)) {
                        float floraRoll = random.nextFloat();
                        if (floraRoll < 0.24f) {
                            FeatureHelper.setBlockSafe(level, above, carpet.defaultBlockState());
                        } else if (floraRoll < 0.38f && KarstFernBlock.isValidSubstrate(moss.defaultBlockState())) {
                            FeatureHelper.setBlockSafe(level, above, fern.defaultBlockState());
                        } else if (floraRoll < 0.48f) {
                            FeatureHelper.setBlockSafe(level, above, blossom.defaultBlockState());
                        }
                    }
                }
            }
        }

        for (BlockPos skinPos : lowFlankBlocks) {
            float roll = random.nextFloat();
            if (roll > 0.14f) {
                continue;
            }
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos adj = skinPos.relative(dir);
                if (!level.ensureCanWrite(adj) || !level.isEmptyBlock(adj)) {
                    continue;
                }
                if (roll < 0.025f && level.getBlockState(skinPos).isFaceSturdy(level, skinPos, dir)) {
                    FeatureHelper.setBlockSafe(level, adj, cluster.defaultBlockState().setValue(AmethystClusterBlock.FACING, dir));
                } else {
                    FeatureHelper.setBlockSafe(level, adj, lichen.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(dir.getOpposite()), true));
                }
                break;
            }
        }

        // XL clusters optionally feature a validated flat calm crystal puddle at edge
        if (tier == HotspotSizeTier.EXTRA_LARGE) {
            FeatureHelper.BasinBounds puddle = FeatureHelper.validateDryBasinFootprint(
                    level, centerFloor.getX() + 4, centerFloor.getY(), centerFloor.getZ() + 4, 2.5, 2.5, 3, 2
            );
            if (puddle != null) {
                int py = puddle.minY() - 1;
                for (int px = -2; px <= 2; px++) {
                    for (int pz = -2; pz <= 2; pz++) {
                        if (px * px + pz * pz <= 4) {
                            BlockPos wPos = new BlockPos(centerFloor.getX() + 4 + px, py, centerFloor.getZ() + 4 + pz);
                            FeatureHelper.setBlockSafe(level, wPos.below(), marble.defaultBlockState());
                            FeatureHelper.setBlockSafe(level, wPos, Blocks.WATER.defaultBlockState());
                            FeatureHelper.setBlockSafe(level, wPos.above(), Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }

        return true;
    }
}
