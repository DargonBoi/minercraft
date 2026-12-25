package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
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
 * Generates grounded, flared volcanoes across four weighted size tiers
 * (Small 43%, Medium 40%, Large 14%, Extra Large Caldera 3%) with solid dark-rock
 * foundation skirts, recessed summit craters, vertical lava fissures, and ringed pools.
 */
public class MiniVolcanoFeature extends Feature<NoneFeatureConfiguration> {

    private record VolcanoSpec(
            int height,
            int baseRadius,
            int maxSkirtDepth,
            double topRadius,
            double flareAmount,
            double craterRadius,
            int craterDepth,
            int fissureCount,
            boolean wideFissures,
            boolean calderaSpire,
            int lavaPoolCount,
            int springCount,
            double poolScale
    ) {
    }

    public MiniVolcanoFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        BlockPos origin = context.origin().below();
        WorldGenLevel level = context.level();
        RandomSource random = context.random();

        if (origin.getY() < 96 || origin.getY() > 152) {
            return false;
        }
        if (FeatureHelper.isOpenSpace(origin, level) || FeatureHelper.isOpenSpace(origin.below(), level)) {
            return false;
        }
        for (int y = 1; y <= 8; y++) {
            if (!FeatureHelper.airTest(origin.above(y), level)) {
                return false;
            }
        }

        HotspotSizeTier tier = HotspotSizeTier.roll(random);
        VolcanoSpec spec = buildSpec(tier, random);

        if (origin.getY() + spec.height + 3 > 224) {
            return false;
        }

        int maxSkirtRadius = spec.baseRadius + (int) Math.ceil(spec.flareAmount) + 1;
        if (!validateVolcanoFootprint(level, origin, maxSkirtRadius, spec.maxSkirtDepth)) {
            return false;
        }

        placeAnchoredVolcano(random, origin, level, spec);

        FeatureHelper.PoolStyle innerLavaStyle = new FeatureHelper.PoolStyle(
                Blocks.LAVA,
                Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get(),
                Krasyrum.BLOCKMAP.get("obsidian_block").get(),
                Krasyrum.BLOCKMAP.get("krasyrum_magma").get(),
                null, null,
                null, 0.0F, false,
                tier == HotspotSizeTier.SMALL ? 1 : 2,
                tier == HotspotSizeTier.EXTRA_LARGE ? 3 : 2,
                3.6 * spec.poolScale
        );
        for (int i = 0; i < spec.lavaPoolCount; i++) {
            double angle = (Math.PI * 2.0 * i / spec.lavaPoolCount) + random.nextDouble() * 0.65;
            int dist = spec.baseRadius + 4 + random.nextInt(4);
            BlockPos poolSurface = FeatureHelper.findSurfaceNear(
                    level,
                    origin.getX() + (int) Math.round(Math.cos(angle) * dist),
                    origin.getY(),
                    origin.getZ() + (int) Math.round(Math.sin(angle) * dist),
                    8
            );
            if (poolSurface != null) {
                FeatureHelper.placeContainedPool(level, poolSurface, random, innerLavaStyle);
            }
        }

        FeatureHelper.PoolStyle outerSpringStyle = new FeatureHelper.PoolStyle(
                ModBlocks.BOILING_WATER_BLOCK.get(),
                Krasyrum.BLOCKMAP.get("travertine").get(),
                Krasyrum.BLOCKMAP.get("marble").get(),
                Krasyrum.BLOCKMAP.get("krasyrum_sand").get(),
                Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get(),
                Krasyrum.BLOCKMAP.get("rust_microbial_crust").get(),
                Krasyrum.BLOCKMAP.get("geyser").get(),
                tier == HotspotSizeTier.EXTRA_LARGE ? 0.55F : 0.28F,
                tier == HotspotSizeTier.EXTRA_LARGE ? 2 : 1,
                true,
                tier == HotspotSizeTier.SMALL ? 1 : 2,
                tier == HotspotSizeTier.LARGE || tier == HotspotSizeTier.EXTRA_LARGE ? 4 : 3,
                4.4 * spec.poolScale
        );
        for (int i = 0; i < spec.springCount; i++) {
            double angle = (Math.PI * 2.0 * i / spec.springCount) + 0.45 + random.nextDouble() * 0.55;
            int dist = spec.baseRadius + 7 + random.nextInt(5);
            BlockPos springSurface = FeatureHelper.findSurfaceNear(
                    level,
                    origin.getX() + (int) Math.round(Math.cos(angle) * dist),
                    origin.getY(),
                    origin.getZ() + (int) Math.round(Math.sin(angle) * dist),
                    8
            );
            if (springSurface != null) {
                FeatureHelper.placeContainedPool(level, springSurface, random, outerSpringStyle);
            }
        }

        return true;
    }

    private static VolcanoSpec buildSpec(HotspotSizeTier tier, RandomSource random) {
        return switch (tier) {
            case SMALL -> new VolcanoSpec(
                    6 + random.nextInt(3), 4 + random.nextInt(2), 12,
                    2.0, 1.0, 1.4, 2, 1, false, false, 1, 1 + random.nextInt(2), 0.75
            );
            case MEDIUM -> new VolcanoSpec(
                    10 + random.nextInt(6), 6 + random.nextInt(3), 12,
                    2.9, 1.6, 2.1, 3, 1 + random.nextInt(3), false, false, 2 + random.nextInt(2), 2 + random.nextInt(3), 1.0
            );
            case LARGE -> new VolcanoSpec(
                    16 + random.nextInt(6), 10 + random.nextInt(3), 16,
                    4.0, 2.0, 3.2, 4, 3 + random.nextInt(2), true, false, 3 + random.nextInt(2), 3 + random.nextInt(3), 1.15
            );
            case EXTRA_LARGE -> new VolcanoSpec(
                    21 + random.nextInt(6), 14 + random.nextInt(3), 16,
                    6.2, 2.4, 5.2, 5, 4 + random.nextInt(3), true, true, 4 + random.nextInt(2), 4 + random.nextInt(3), 1.30
            );
        };
    }

    /**
     * Requires a mostly solid base footprint and ensures every overhanging base edge
     * reaches solid ground within maxSkirtDepth blocks.
     */
    private static boolean validateVolcanoFootprint(WorldGenLevel level, BlockPos origin, int checkRadius, int maxSkirtDepth) {
        int totalColumns = 0;
        int solidAtBase = 0;

        for (int dx = -checkRadius; dx <= checkRadius; dx++) {
            for (int dz = -checkRadius; dz <= checkRadius; dz++) {
                if (dx * dx + dz * dz > checkRadius * checkRadius) {
                    continue;
                }
                totalColumns++;
                BlockPos col = origin.offset(dx, 0, dz);
                if (!level.ensureCanWrite(col)) {
                    return false;
                }
                if (!FeatureHelper.isOpenSpace(col, level) || !FeatureHelper.isOpenSpace(col.below(), level)) {
                    solidAtBase++;
                    continue;
                }

                boolean foundSupport = false;
                for (int dy = 2; dy <= maxSkirtDepth; dy++) {
                    BlockPos belowPos = col.below(dy);
                    if (!level.ensureCanWrite(belowPos)) {
                        return false;
                    }
                    if (!FeatureHelper.isOpenSpace(belowPos, level)) {
                        foundSupport = true;
                        break;
                    }
                }
                if (!foundSupport) {
                    return false;
                }
            }
        }

        return totalColumns > 0 && (solidAtBase / (double) totalColumns) >= 0.70;
    }

    private static void placeAnchoredVolcano(RandomSource random, BlockPos origin, WorldGenLevel level, VolcanoSpec spec) {
        Block stone = Krasyrum.BLOCKMAP.get("krasyrum_stone").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block magma = Krasyrum.BLOCKMAP.get("krasyrum_magma").get();
        Block obsidian = Krasyrum.BLOCKMAP.get("obsidian_block").get();
        Block sulfurStone = Krasyrum.BLOCKMAP.get("sulfur_crusted_reibedite").get();

        double[] fissureAngles = new double[spec.fissureCount];
        double baseAngle = random.nextDouble() * Mth.TWO_PI;
        for (int i = 0; i < spec.fissureCount; i++) {
            fissureAngles[i] = baseAngle + (Mth.TWO_PI * i / spec.fissureCount) + (random.nextDouble() - 0.5) * 0.40;
        }

        int craterFloorY = spec.height - spec.craterDepth;
        double pipeRadius = spec.calderaSpire ? 1.8 : 1.2;

        // 1. Solid dark-rock foundation skirt under every base column
        int skirtRadius = spec.baseRadius + (int) Math.ceil(spec.flareAmount);
        for (int dx = -skirtRadius; dx <= skirtRadius; dx++) {
            for (int dz = -skirtRadius; dz <= skirtRadius; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > skirtRadius + 0.35) {
                    continue;
                }
                for (int dy = 0; dy <= spec.maxSkirtDepth; dy++) {
                    BlockPos pos = origin.offset(dx, -dy, dz);
                    if (!level.ensureCanWrite(pos)) {
                        break;
                    }
                    if (!FeatureHelper.isOpenSpace(pos, level) && dy > 0) {
                        break;
                    }
                    BlockState foundation = ((dx * 17 + dz * 31 + dy) & 3) == 0
                            ? cobble.defaultBlockState()
                            : (((dx + dz + dy) & 5) == 0 ? Blocks.BASALT.defaultBlockState() : stone.defaultBlockState());
                    FeatureHelper.setBlockSafe(level, pos, foundation);
                }
            }
        }

        // 2. Smooth flared cone profile from y = 0 to spec.height
        for (int y = 0; y <= spec.height; y++) {
            double t = y / (double) spec.height;
            double flare = Math.pow(1.0 - t, 2.2) * spec.flareAmount;
            double outerRadius = Mth.lerp(t, spec.baseRadius, spec.topRadius) + flare;

            for (int dx = (int) -Math.ceil(outerRadius); dx <= (int) Math.ceil(outerRadius); dx++) {
                for (int dz = (int) -Math.ceil(outerRadius); dz <= (int) Math.ceil(outerRadius); dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist > outerRadius + 0.25) {
                        continue;
                    }

                    BlockPos pos = origin.offset(dx, y, dz);

                    if (dist <= pipeRadius && y < craterFloorY) {
                        FeatureHelper.setBlockSafe(level, pos, Blocks.LAVA.defaultBlockState());
                        continue;
                    }

                    // Recessed crater & caldera lake
                    if (y >= craterFloorY && dist <= spec.craterRadius) {
                        if (spec.calderaSpire && dist <= 1.25 && y <= craterFloorY + 2) {
                            Block spire = y == craterFloorY + 2 ? sulfurStone : obsidian;
                            FeatureHelper.setBlockSafe(level, pos, spire.defaultBlockState());
                        } else if (y == craterFloorY) {
                            FeatureHelper.setBlockSafe(level, pos, magma.defaultBlockState());
                        } else if (y <= craterFloorY + (spec.craterDepth >= 4 ? 2 : 1)) {
                            FeatureHelper.setBlockSafe(level, pos, Blocks.LAVA.defaultBlockState());
                        } else {
                            FeatureHelper.setBlockSafe(level, pos, Blocks.AIR.defaultBlockState());
                        }
                        continue;
                    }

                    boolean isOuterSkin = dist >= outerRadius - (spec.wideFissures ? 1.45 : 1.15);
                    boolean isCraterRim = y >= spec.height - 1 && dist <= spec.craterRadius + 1.35;
                    boolean isInnerCraterWall = y >= craterFloorY && dist <= spec.craterRadius + 1.15;

                    if (isCraterRim || isInnerCraterWall) {
                        Block rimBlock = ((dx + dz + y) & 1) == 0 ? magma : sulfurStone;
                        FeatureHelper.setBlockSafe(level, pos, rimBlock.defaultBlockState());
                        continue;
                    }

                    if (isOuterSkin && y >= 1 && y <= spec.height - 2 && isOnFissure(dx, dz, fissureAngles, spec.wideFissures)) {
                        Block fissureBlock = (spec.wideFissures && y % 5 == 0)
                                ? Blocks.MAGMA_BLOCK
                                : ((y % 3 == 0) ? sulfurStone : magma);
                        FeatureHelper.setBlockSafe(level, pos, fissureBlock.defaultBlockState());
                        continue;
                    }

                    BlockState rock = chooseGeologicalRock(dx, y, dz, stone, cobble, obsidian);
                    FeatureHelper.setBlockSafe(level, pos, rock);
                }
            }
        }

        // Clear air directly above the summit crater
        int clearRadius = (int) Math.ceil(spec.craterRadius);
        for (int y = spec.height + 1; y <= spec.height + 3; y++) {
            for (int dx = -clearRadius; dx <= clearRadius; dx++) {
                for (int dz = -clearRadius; dz <= clearRadius; dz++) {
                    if (dx * dx + dz * dz <= clearRadius * clearRadius + 1) {
                        FeatureHelper.setBlockSafe(level, origin.offset(dx, y, dz), Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }

    private static boolean isOnFissure(int dx, int dz, double[] fissureAngles, boolean wide) {
        if (dx == 0 && dz == 0) {
            return false;
        }
        double angle = Math.atan2(dz, dx);
        double dist = Math.sqrt(dx * dx + dz * dz);
        double maxAngularWidth = (wide ? 0.78 : 0.55) / Math.max(1.5, dist);

        for (double fissureAngle : fissureAngles) {
            double diff = Math.abs(Mth.wrapDegrees(Math.toDegrees(angle - fissureAngle))) * Mth.DEG_TO_RAD;
            if (diff <= maxAngularWidth) {
                return true;
            }
        }
        return false;
    }

    private static BlockState chooseGeologicalRock(int dx, int y, int dz, Block stone, Block cobble, Block obsidian) {
        int hash = Math.abs(dx * 73856093 ^ y * 19349663 ^ dz * 83492791);
        if (y <= 2 && hash % 5 == 0) {
            return obsidian.defaultBlockState();
        }
        if ((y + (hash % 3)) % 4 == 0) {
            return Blocks.BASALT.defaultBlockState();
        }
        return (hash % 3 == 0 ? cobble : stone).defaultBlockState();
    }
}
