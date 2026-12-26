package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.BarkShelfFungusBlock;
import com.dargonboi.krasyrum.block.KarstFernBlock;
import com.dargonboi.krasyrum.block.SteamMossBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Signature Dark Forest water-clearing landmark: <b>Weeping Lantern Glade</b>,
 * culminating in the super-rare <b>Extra Large Elder Mirror Sanctuary</b>.
 *
 * <p>Weighted size tiers: Small (40%), Medium (38%), Large (19%), Extra Large (3%).
 * Snaps origins to chunk centers {@code (chunkX * 16 + 8, chunkZ * 16 + 8)} so even a
 * 42-block Extra Large lake sits safely inside the 3x3 {@code WorldGenRegion}, guards
 * all outer clearing/archway placements with {@code level.ensureCanWrite(pos)},
 * enforces strict containment and slope/headroom limits, and populates coves with
 * {@code dusk_lily_pad} and {@code ember_lily_pad}.
 */
public class WeepingLanternGladeFeature extends Feature<NoneFeatureConfiguration> {

    private static final ResourceKey<Biome> DARK_FOREST_BIOME = ResourceKey.create(
            Registries.BIOME,
            Identifier.fromNamespaceAndPath(Krasyrum.MODID, "krasyrum_dark_forest")
    );

    public enum GladeTier {
        SMALL(40, 10, 13, 2, 3, 4, 4, 4, 13, 2, 3, 7, 10, 4.0, 5.2, 1, 2, 3, 5, false),
        MEDIUM(38, 14, 19, 3, 4, 4, 5, 4, 15, 3, 5, 8, 12, 4.5, 6.2, 2, 4, 3, 7, false),
        LARGE(19, 24, 30, 4, 5, 5, 6, 6, 16, 5, 7, 10, 16, 5.2, 8.0, 4, 6, 4, 8, true),
        EXTRA_LARGE(3, 34, 42, 4, 6, 5, 6, 7, 22, 6, 8, 12, 17, 5.4, 8.0, 6, 9, 4, 9, true);

        private static final int TOTAL_WEIGHT = 40 + 38 + 19 + 3;

        final int weight;
        final int minWidth;
        final int maxWidth;
        final int minDepth;
        final int maxDepth;
        final int minApron;
        final int maxApron;
        final int maxSlope;
        final int requiredHeadroom;
        final int minArches;
        final int maxArches;
        final int minArchHeight;
        final int maxArchHeight;
        final double minArchReach;
        final double maxArchReach;
        final int minLilyClusters;
        final int maxLilyClusters;
        final int minLilyPads;
        final int maxLilyPads;
        final boolean grandTwoByTwoArches;

        GladeTier(
                int weight, int minWidth, int maxWidth, int minDepth, int maxDepth,
                int minApron, int maxApron, int maxSlope, int requiredHeadroom,
                int minArches, int maxArches, int minArchHeight, int maxArchHeight,
                double minArchReach, double maxArchReach,
                int minLilyClusters, int maxLilyClusters, int minLilyPads, int maxLilyPads,
                boolean grandTwoByTwoArches
        ) {
            this.weight = weight;
            this.minWidth = minWidth;
            this.maxWidth = maxWidth;
            this.minDepth = minDepth;
            this.maxDepth = maxDepth;
            this.minApron = minApron;
            this.maxApron = maxApron;
            this.maxSlope = maxSlope;
            this.requiredHeadroom = requiredHeadroom;
            this.minArches = minArches;
            this.maxArches = maxArches;
            this.minArchHeight = minArchHeight;
            this.maxArchHeight = maxArchHeight;
            this.minArchReach = minArchReach;
            this.maxArchReach = maxArchReach;
            this.minLilyClusters = minLilyClusters;
            this.maxLilyClusters = maxLilyClusters;
            this.minLilyPads = minLilyPads;
            this.maxLilyPads = maxLilyPads;
            this.grandTwoByTwoArches = grandTwoByTwoArches;
        }

        public static GladeTier roll(RandomSource random) {
            int pick = random.nextInt(TOTAL_WEIGHT);
            int acc = 0;
            for (GladeTier t : values()) {
                acc += t.weight;
                if (pick < acc) {
                    return t;
                }
            }
            return SMALL;
        }

        public @Nullable GladeTier fallback() {
            return switch (this) {
                case EXTRA_LARGE -> LARGE;
                case LARGE -> MEDIUM;
                case MEDIUM -> SMALL;
                case SMALL -> null;
            };
        }
    }

    public WeepingLanternGladeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();

        // Snap to chunk center (chunkX * 16 + 8, chunkZ * 16 + 8) for 3x3 WorldGenRegion safety
        int centerX = (SectionPos.blockToSectionCoord(context.origin().getX()) << 4) + 8;
        int centerZ = (SectionPos.blockToSectionCoord(context.origin().getZ()) << 4) + 8;

        BlockPos surfaceCenter = findGladeGround(level, centerX, context.origin().getY(), centerZ, 12);
        if (surfaceCenter == null || surfaceCenter.getY() < 103 || surfaceCenter.getY() > 142) {
            return false;
        }
        if (!FeatureHelper.isSafeBiomeRead(level, surfaceCenter) || !level.getBiome(surfaceCenter).is(DARK_FOREST_BIOME)) {
            return false;
        }
        if (hasNearbyFluid(level, surfaceCenter, 23)) {
            return false;
        }

        GladeTier tier = GladeTier.roll(random);
        ValidatedGlade plan = null;
        while (tier != null) {
            plan = tryValidatePlan(level, surfaceCenter, tier, random);
            if (plan != null) {
                break;
            }
            tier = tier.fallback();
        }
        if (plan == null) {
            return false;
        }

        buildGlade(level, plan, random);
        return true;
    }

    private record GladeShape(
            double rx, double rz, double rot, double cosR, double sinR,
            double p1, double p2, double p3, double apron, int maxDepth, long seed
    ) {
        Eval evaluate(int dx, int dz) {
            double lx = dx * cosR - dz * sinR;
            double lz = dx * sinR + dz * cosR;
            double theta = Math.atan2(lz, lx);
            double rawWarp = 1.0 + 0.14 * Math.sin(2.0 * theta + p1)
                    + 0.09 * Math.cos(3.0 * theta + p2)
                    + 0.05 * Math.sin(5.0 * theta + p3);
            double warp = Mth.clamp(rawWarp, 0.76, 1.08);
            double ellip = Math.sqrt((lx * lx) / (rx * rx) + (lz * lz) / (rz * rz));
            double frac = ellip / warp;
            double rAtTheta = Math.hypot(lx, lz) / Math.max(0.001, frac);
            double distFromRim = (frac - 1.0) * rAtTheta;
            return new Eval(frac, distFromRim, theta, rAtTheta);
        }

        record Eval(double frac, double distFromRim, double theta, double rAtTheta) {}
    }

    private record ValidatedGlade(
            GladeTier tier,
            BlockPos center,
            int waterY,
            int minY,
            int maxY,
            int haloR,
            GladeShape shape,
            int[][] surfaceGrid
    ) {}

    private @Nullable ValidatedGlade tryValidatePlan(
            WorldGenLevel level, BlockPos center, GladeTier tier, RandomSource random
    ) {
        double width = tier.minWidth + random.nextDouble() * (tier.maxWidth - tier.minWidth);
        double majorR = (width * 0.5) / 1.06;
        if (tier == GladeTier.EXTRA_LARGE) {
            majorR = Math.min(majorR, 19.4); // max warp 1.08 -> 20.95 pond + 1.2 seal <= 22.2 inside [-24..+23] 3x3 region
        }
        double aspect = 0.70 + random.nextDouble() * 0.18;
        double minorR = majorR * aspect;
        double rot = random.nextDouble() * Mth.TWO_PI;
        double apron = tier.minApron + (tier.maxApron > tier.minApron ? random.nextDouble() * (tier.maxApron - tier.minApron) : 0.0);
        int maxDepth = tier.minDepth + (tier.maxDepth > tier.minDepth ? random.nextInt(tier.maxDepth - tier.minDepth + 1) : 0);
        long seed = Mth.getSeed(center) ^ random.nextLong();

        GladeShape shape = new GladeShape(
                majorR, minorR, rot, Math.cos(rot), Math.sin(rot),
                random.nextDouble() * Mth.TWO_PI,
                random.nextDouble() * Mth.TWO_PI,
                random.nextDouble() * Mth.TWO_PI,
                apron, maxDepth, seed
        );

        int haloR = Mth.ceil(majorR * 1.10 + apron) + 2;
        int gridSize = haloR * 2 + 1;
        int[][] surfaceGrid = new int[gridSize][gridSize];
        for (int[] row : surfaceGrid) {
            java.util.Arrays.fill(row, Integer.MIN_VALUE);
        }

        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        int refY = center.getY();

        // Pass 1: Surface elevation, biome lock, and dry terrain check across footprint
        for (int dx = -haloR; dx <= haloR; dx++) {
            for (int dz = -haloR; dz <= haloR; dz++) {
                GladeShape.Eval eval = shape.evaluate(dx, dz);
                boolean inPond = eval.frac <= 1.0;
                boolean nearRim = eval.distFromRim <= 1.2;
                boolean inApron = eval.frac > 1.0 && eval.distFromRim <= apron;
                if (!inPond && !inApron) {
                    continue;
                }

                int wx = center.getX() + dx;
                int wz = center.getZ() + dz;
                BlockPos probe = new BlockPos(wx, refY, wz);
                if (!level.ensureCanWrite(probe)) {
                    if (inPond || nearRim) {
                        return null;
                    }
                    continue;
                }

                if (((dx & 3) == 0 && (dz & 3) == 0)
                        && (!FeatureHelper.isSafeBiomeRead(level, probe) || !level.getBiome(probe).is(DARK_FOREST_BIOME))) {
                    return null;
                }

                BlockPos ground = findGladeGround(level, wx, refY, wz, 8);
                if (ground == null) {
                    return null;
                }
                if (!level.getFluidState(ground).isEmpty() || !level.getFluidState(ground.above()).isEmpty()) {
                    return null;
                }

                surfaceGrid[dx + haloR][dz + haloR] = ground.getY();
                minY = Math.min(minY, ground.getY());
                maxY = Math.max(maxY, ground.getY());
            }
        }

        if (minY == Integer.MAX_VALUE || (maxY - minY) > tier.maxSlope) {
            return null;
        }

        int waterY = minY - 1;
        if (waterY < 95 || minY < 96) {
            return null;
        }

        // Pass 2: Strict containment below basin + vertical headroom above water and rim
        for (int dx = -haloR; dx <= haloR; dx++) {
            for (int dz = -haloR; dz <= haloR; dz++) {
                GladeShape.Eval eval = shape.evaluate(dx, dz);
                int wx = center.getX() + dx;
                int wz = center.getZ() + dz;

                int colSurfaceY = surfaceGrid[dx + haloR][dz + haloR];
                if (eval.frac <= 1.0) {
                    if (colSurfaceY == Integer.MIN_VALUE) {
                        return null;
                    }
                    for (int y = colSurfaceY + 1; y <= waterY + tier.requiredHeadroom; y++) {
                        BlockPos air = new BlockPos(wx, y, wz);
                        if (!level.ensureCanWrite(air) || !isClearableHeadroom(level, air)) {
                            return null;
                        }
                    }
                    for (int y = waterY - maxDepth - 2; y <= colSurfaceY; y++) {
                        BlockPos solid = new BlockPos(wx, y, wz);
                        if (!level.ensureCanWrite(solid)
                                || FeatureHelper.isOpenSpace(solid, level)
                                || !level.getFluidState(solid).isEmpty()) {
                            return null;
                        }
                    }
                    // Verify horizontal containment around perimeter walls
                    for (int[] card : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        GladeShape.Eval nEval = shape.evaluate(dx + card[0], dz + card[1]);
                        if (nEval.frac > 1.0) {
                            for (int y = waterY - maxDepth; y <= waterY; y++) {
                                BlockPos rim = new BlockPos(wx + card[0], y, wz + card[1]);
                                if (!level.ensureCanWrite(rim)
                                        || FeatureHelper.isOpenSpace(rim, level)
                                        || !level.getFluidState(rim).isEmpty()) {
                                    return null;
                                }
                            }
                        }
                    }
                } else if (eval.distFromRim <= 2.4 && colSurfaceY != Integer.MIN_VALUE) {
                    BlockPos check = new BlockPos(wx, colSurfaceY + 1, wz);
                    if (level.ensureCanWrite(check)) {
                        int bankHeadroom = Math.min(18, tier.requiredHeadroom);
                        for (int y = colSurfaceY + 1; y <= waterY + bankHeadroom; y++) {
                            BlockPos air = new BlockPos(wx, y, wz);
                            if (!level.ensureCanWrite(air) || !isClearableHeadroom(level, air)) {
                                return null;
                            }
                        }
                    }
                }
            }
        }

        return new ValidatedGlade(tier, center, waterY, minY, maxY, haloR, shape, surfaceGrid);
    }

    private void buildGlade(WorldGenLevel level, ValidatedGlade glade, RandomSource random) {
        GladeTier tier = glade.tier;
        BlockPos center = glade.center;
        int waterY = glade.waterY;
        int haloR = glade.haloR;
        GladeShape shape = glade.shape;

        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block silt = Krasyrum.BLOCKMAP.get("thermal_silt").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        Block loam = Krasyrum.BLOCKMAP.get("crimson_forest_loam").get();
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();
        Block bracken = Krasyrum.BLOCKMAP.get("crimson_bracken").get();
        Block duskCap = Krasyrum.BLOCKMAP.get("dusk_cap").get();
        Block redShroom = Krasyrum.BLOCKMAP.get("red_krasyrum_mushroom").get();
        Block orangeShroom = Krasyrum.BLOCKMAP.get("orange_krasyrum_mushroom").get();
        Direction[] dirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

        List<BlockPos> apronGround = new ArrayList<>();
        List<BlockPos> innerRimGround = new ArrayList<>();

        // 1) Clear stray overlapping regular trees/flora & carve recessed basin + embankments
        for (int dx = -haloR; dx <= haloR; dx++) {
            for (int dz = -haloR; dz <= haloR; dz++) {
                GladeShape.Eval eval = shape.evaluate(dx, dz);
                boolean inPond = eval.frac <= 1.0;
                boolean inApron = eval.frac > 1.0 && eval.distFromRim <= shape.apron;
                if (!inPond && !inApron) {
                    continue;
                }

                int wx = center.getX() + dx;
                int wz = center.getZ() + dz;
                int origY = glade.surfaceGrid[dx + haloR][dz + haloR];
                if (origY == Integer.MIN_VALUE) {
                    continue;
                }
                double n = FeatureHelper.smoothNoise2D(wx * 0.22, wz * 0.22, shape.seed + 37L);
                double bedNoise = FeatureHelper.smoothNoise2D(wx * 0.30, wz * 0.30, shape.seed + 91L);

                if (inPond) {
                    // Clear everything above waterY (including stray regular trees/logs/flora)
                    int clearTopY = Math.max(glade.maxY + 10, waterY + tier.requiredHeadroom);
                    for (int y = waterY + 1; y <= clearTopY; y++) {
                        BlockPos airPos = new BlockPos(wx, y, wz);
                        if (level.ensureCanWrite(airPos) && !level.getBlockState(airPos).isAir()) {
                            FeatureHelper.setBlockSafe(level, airPos, Blocks.AIR.defaultBlockState());
                        }
                    }

                    double depthWeight = Mth.clamp(1.0 - eval.frac, 0.0, 1.0);
                    int depth = Mth.clamp((int) Math.round(1.0 + depthWeight * (shape.maxDepth - 1.0) + 0.35 * bedNoise), 1, shape.maxDepth);
                    int floorY = waterY - depth;

                    for (int y = floorY + 1; y <= waterY; y++) {
                        FeatureHelper.setBlockSafe(level, new BlockPos(wx, y, wz), Blocks.WATER.defaultBlockState());
                    }

                    Block bedMat;
                    if (depth >= 3 && bedNoise > 0.05) {
                        bedMat = silt;
                    } else if (bedNoise < -0.20) {
                        bedMat = cobble;
                    } else {
                        bedMat = slate;
                    }
                    FeatureHelper.setBlockSafe(level, new BlockPos(wx, floorY, wz), bedMat.defaultBlockState());
                    FeatureHelper.setBlockSafe(level, new BlockPos(wx, floorY - 1, wz), slate.defaultBlockState());

                    // Seal immediate perimeter walls
                    for (int[] card : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        GladeShape.Eval nEval = shape.evaluate(dx + card[0], dz + card[1]);
                        if (nEval.frac > 1.0) {
                            for (int y = floorY; y <= waterY; y++) {
                                BlockPos wall = new BlockPos(wx + card[0], y, wz + card[1]);
                                Block wallMat = (y == waterY && n > 0.10) ? overgrown : slate;
                                FeatureHelper.setBlockSafe(level, wall, wallMat.defaultBlockState());
                            }
                        }
                    }
                } else {
                    // Clearing apron: sculpt smooth terraced uphill embankments & gentle downhill taper
                    int targetY = origY;
                    if (origY > waterY + 1) {
                        int maxTerraceY = waterY + 1 + Mth.floor(eval.distFromRim * 0.85);
                        targetY = Math.min(origY, maxTerraceY);
                    } else if (eval.distFromRim <= 1.2) {
                        targetY = waterY + 1;
                    }

                    BlockPos topPos = new BlockPos(wx, targetY, wz);
                    if (!level.ensureCanWrite(topPos)) {
                        continue;
                    }

                    // Clear any stray regular trees/undergrowth/cut-down slope overhangs above targetY
                    int clearTopY = Math.max(Math.max(origY, targetY) + 10, waterY + Math.min(18, tier.requiredHeadroom));
                    for (int y = targetY + 1; y <= clearTopY; y++) {
                        BlockPos airPos = new BlockPos(wx, y, wz);
                        if (level.ensureCanWrite(airPos) && !level.getBlockState(airPos).isAir()) {
                            FeatureHelper.setBlockSafe(level, airPos, Blocks.AIR.defaultBlockState());
                        }
                    }

                    // Guarantee solid beneath sculpted terrace
                    for (int y = Math.min(origY, targetY) - 1; y < targetY; y++) {
                        BlockPos sub = new BlockPos(wx, y, wz);
                        if (level.ensureCanWrite(sub) && FeatureHelper.isOpenSpace(sub, level)) {
                            FeatureHelper.setBlockSafe(level, sub, (y < waterY ? cobble : slate).defaultBlockState());
                        }
                    }

                    double radialFrac = eval.distFromRim / Math.max(1.0, shape.apron);
                    Block surfaceMat;
                    if (eval.distFromRim <= 1.8) {
                        surfaceMat = (n < -0.22) ? slate : overgrown;
                    } else {
                        surfaceMat = (n + 0.18 * radialFrac > 0.06) ? loam : overgrown;
                    }
                    FeatureHelper.setBlockSafe(level, topPos, surfaceMat.defaultBlockState());

                    // Occasional low volcanic_slate stepping boulders along the inner damp rim
                    if (eval.distFromRim >= 0.8 && eval.distFromRim <= 2.1 && bedNoise > 0.56 && n < -0.05) {
                        BlockPos boulderTop = topPos.above();
                        if (level.ensureCanWrite(boulderTop) && level.isEmptyBlock(boulderTop)) {
                            FeatureHelper.setBlockSafe(level, boulderTop, slate.defaultBlockState());
                        }
                    }

                    apronGround.add(topPos);
                    if (eval.distFromRim <= 2.0) {
                        innerRimGround.add(topPos);
                    }
                }
            }
        }

        // 2) Uphill Terraced Feeder Waterfall (Large & Extra Large, when uphill terrain permits)
        Double waterfallAngle = null;
        if (tier == GladeTier.LARGE || tier == GladeTier.EXTRA_LARGE) {
            waterfallAngle = tryBuildUphillWaterfall(level, center, waterY, shape, random);
        }

        // 3) Extra Large Centerpiece: Sanctuary Island + Causeway + Walk-Through Hollow Elder Tree
        Double causewayAngle = null;
        IslandShape islandShape = null;
        if (tier == GladeTier.EXTRA_LARGE) {
            islandShape = buildSanctuaryIsland(level, center, waterY, shape, random);
            causewayAngle = buildCausewayApproach(level, center, waterY, shape, islandShape, waterfallAngle, random);
            buildHollowElderTree(level, center, islandShape.centerTopY, random);
        } else if (tier == GladeTier.LARGE) {
            // Large centerpiece: off-center mossy boulder islet OR fallen hollow-log bridge across cove
            if (random.nextBoolean()) {
                buildLargeBoulderIslet(level, center, waterY, shape, random);
            } else {
                buildLargeHollowLogBridge(level, center, waterY, shape, waterfallAngle, random);
            }
        }

        // 4) Leaning Crimson Archway Trees & Submerged Shoreline Roots
        int archCount = tier.minArches + (tier.maxArches > tier.minArches ? random.nextInt(tier.maxArches - tier.minArches + 1) : 0);
        double baseAz = random.nextDouble() * Mth.TWO_PI;
        for (int a = 0; a < archCount; a++) {
            double angle = baseAz + (Mth.TWO_PI * a) / archCount + (random.nextDouble() - 0.5) * 0.35;
            for (int shift = 0; shift < 4; shift++) {
                if (!isNearAngle(angle, waterfallAngle, 0.38) && !isNearAngle(angle, causewayAngle, 0.38)) {
                    break;
                }
                angle += 0.45;
            }
            BlockPos foot = findBankAnchorAtAngle(level, center, waterY, shape, angle);
            if (foot != null) {
                int height = tier.minArchHeight + random.nextInt(tier.maxArchHeight - tier.minArchHeight + 1);
                double reach = tier.minArchReach + random.nextDouble() * (tier.maxArchReach - tier.minArchReach);
                buildLeaningArchwayTree(level, foot, center, waterY, height, reach, tier.grandTwoByTwoArches, random);
            }
        }

        // 5) Pond Surface Flora: Dusk Lily Pads & Ember-Bud Lilies (coves, banks, islets)
        placeLilyPadClusters(level, center, waterY, haloR, shape, islandShape, tier, random);

        // 6) Noise-Clumped Bank Apron Groundcover & Steam Moss
        placeBankApronGroundcover(level, apronGround, innerRimGround, waterY, shape.seed,
                steamMoss, bracken, duskCap, redShroom, orangeShroom, dirs, random);
    }

    private record IslandShape(double rx, double rz, double cosR, double sinR, int centerTopY, long seed) {
        double frac(int dx, int dz) {
            double lx = dx * cosR - dz * sinR;
            double lz = dx * sinR + dz * cosR;
            double warp = 1.0 + 0.14 * FeatureHelper.smoothNoise2D(dx * 0.35, dz * 0.35, seed);
            return Math.sqrt((lx * lx) / (rx * rx) + (lz * lz) / (rz * rz)) / warp;
        }
    }

    private IslandShape buildSanctuaryIsland(
            WorldGenLevel level, BlockPos center, int waterY, GladeShape gladeShape, RandomSource random
    ) {
        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        Block loam = Krasyrum.BLOCKMAP.get("crimson_forest_loam").get();

        double rx = 4.6 + random.nextDouble() * 1.6; // 9..13 blocks wide
        double rz = 4.2 + random.nextDouble() * 1.5;
        double rot = random.nextDouble() * Mth.TWO_PI;
        long seed = gladeShape.seed + 701L;
        int centerTopY = waterY + 2;
        IslandShape island = new IslandShape(rx, rz, Math.cos(rot), Math.sin(rot), centerTopY, seed);

        int bound = Mth.ceil(Math.max(rx, rz)) + 2;
        for (int dx = -bound; dx <= bound; dx++) {
            for (int dz = -bound; dz <= bound; dz++) {
                double f = island.frac(dx, dz);
                if (f > 1.0) {
                    continue;
                }
                int wx = center.getX() + dx;
                int wz = center.getZ() + dz;
                double n = FeatureHelper.smoothNoise2D(wx * 0.34, wz * 0.34, seed + 13L);

                int topY;
                if (f <= 0.55) {
                    topY = centerTopY; // flat 2-above-water heart for hollow elder
                } else if (f <= 0.80) {
                    topY = n > 0.34 ? waterY + 3 : waterY + 2;
                } else {
                    topY = waterY + 1;
                }

                int baseFloorY = waterY - gladeShape.maxDepth;
                for (int y = baseFloorY; y < topY; y++) {
                    BlockPos p = new BlockPos(wx, y, wz);
                    Block mat = y <= waterY ? (n > 0.1 ? cobble : slate) : slate;
                    FeatureHelper.setBlockSafe(level, p, mat.defaultBlockState());
                }
                Block capMat = (f <= 0.60 && n > -0.10) ? loam : (f > 0.85 && n < -0.15 ? slate : overgrown);
                FeatureHelper.setBlockSafe(level, new BlockPos(wx, topY, wz), capMat.defaultBlockState());
            }
        }
        return island;
    }

    /**
     * Builds the monumental 3x3 Walk-Through Hollow Elder Tree (15-20 blocks tall)
     * supported by 4-5 arched open roots on the sanctuary island.
     */
    private void buildHollowElderTree(
            WorldGenLevel level, BlockPos center, int groundY, RandomSource random
    ) {
        Block logBlock = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        BlockState logY = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();
        Block loam = Krasyrum.BLOCKMAP.get("crimson_forest_loam").get();
        Block duskCap = Krasyrum.BLOCKMAP.get("dusk_cap").get();
        Block redShroom = Krasyrum.BLOCKMAP.get("red_krasyrum_mushroom").get();
        Block orangeShroom = Krasyrum.BLOCKMAP.get("orange_krasyrum_mushroom").get();
        Block bracken = Krasyrum.BLOCKMAP.get("crimson_bracken").get();
        Direction[] dirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

        int height = 15 + random.nextInt(6); // 15..20 blocks tall
        BlockPos treeBase = new BlockPos(center.getX(), groundY, center.getZ());
        List<BlockPos> logAnchors = new ArrayList<>();

        // Prepare hollow floor & clear walk-through interior (dy = 1..4)
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > 5) {
                    continue;
                }
                BlockPos floor = treeBase.offset(dx, 0, dz);
                if (level.ensureCanWrite(floor)) {
                    FeatureHelper.setBlockSafe(level, floor, loam.defaultBlockState());
                }
                for (int y = 1; y <= 4; y++) {
                    BlockPos clear = floor.above(y);
                    if (level.ensureCanWrite(clear)) {
                        FeatureHelper.setBlockSafe(level, clear, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }

        // 4-5 arched open roots players can walk directly through
        int rootCount = random.nextBoolean() ? 5 : 4;
        double rootRot = random.nextDouble() * Mth.TWO_PI;
        for (int r = 0; r < rootCount; r++) {
            double theta = rootRot + (Mth.TWO_PI * r) / rootCount + (random.nextDouble() - 0.5) * 0.22;
            double cosT = Math.cos(theta);
            double sinT = Math.sin(theta);

            // Outer root foot at r = 3.2..3.7 curving up and inward to join the 3x3 trunk at dy = 4..5
            double outerR = 3.4;
            int footX = (int) Math.round(cosT * outerR);
            int footZ = (int) Math.round(sinT * outerR);
            BlockPos footPos = treeBase.offset(footX, 0, footZ);
            FeatureHelper.setBlockSafe(level, footPos, logY);
            DarkForestHelper.anchorLogDownward(level, footPos, logY, 3);
            logAnchors.add(footPos);

            BlockPos prev = footPos;
            for (int dy = 1; dy <= 5; dy++) {
                double t = dy / 5.0;
                double rad = Mth.lerp(t, outerR, 1.15);
                int rx = (int) Math.round(cosT * rad);
                int rz = (int) Math.round(sinT * rad);
                BlockPos leg = treeBase.offset(rx, dy, rz);
                if (level.ensureCanWrite(leg)) {
                    FeatureHelper.setBlockSafe(level, leg, logY);
                    logAnchors.add(leg);
                    // Reinforce diagonal connection without blocking inner 1x1 walk-through core
                    if (Math.abs(leg.getX() - prev.getX()) + Math.abs(leg.getZ() - prev.getZ()) > 1) {
                        BlockPos bridge = new BlockPos(leg.getX(), prev.getY(), prev.getZ());
                        if (level.ensureCanWrite(bridge) && (Math.abs(bridge.getX() - treeBase.getX()) > 1 || Math.abs(bridge.getZ() - treeBase.getZ()) > 1 || dy >= 4)) {
                            FeatureHelper.setBlockSafe(level, bridge, logY);
                            logAnchors.add(bridge);
                        }
                    }
                    // Attach bark_shelf_fungus along the arched roots
                    if (dy >= 1 && dy <= 4 && random.nextFloat() < 0.45F) {
                        Direction outDir = Direction.getApproximateNearest(cosT, 0, sinT);
                        BlockPos shelfPos = leg.relative(outDir);
                        if (level.ensureCanWrite(shelfPos) && level.isEmptyBlock(shelfPos)) {
                            FeatureHelper.setBlockSafe(level, shelfPos, shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, outDir));
                        }
                    }
                }
                prev = leg;
            }
        }

        // 3x3 gnarled upper trunk (dy = 5 .. height - 2), tapering at the crown
        for (int dy = 5; dy <= height; dy++) {
            double t = (double) (dy - 5) / Math.max(1, height - 5);
            int half = t < 0.72 ? 1 : 0;
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    if (half == 1 && Math.abs(dx) == 1 && Math.abs(dz) == 1 && dy > height - 4) {
                        continue;
                    }
                    BlockPos pos = treeBase.offset(dx, dy, dz);
                    if (level.ensureCanWrite(pos)) {
                        FeatureHelper.setBlockSafe(level, pos, logY);
                        logAnchors.add(pos);
                    }
                }
            }
        }

        // Tuck glowing floor mushrooms & crimson_bracken inside the open root hollow
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos floorAir = treeBase.offset(dx, 1, dz);
                if (level.ensureCanWrite(floorAir)
                        && level.isEmptyBlock(floorAir)
                        && level.getBlockState(floorAir.below()).isFaceSturdy(level, floorAir.below(), Direction.UP)
                        && random.nextFloat() < 0.55F) {
                    float roll = random.nextFloat();
                    BlockState flora;
                    if (roll < 0.42F) {
                        flora = duskCap.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, dirs[random.nextInt(4)]);
                    } else if (roll < 0.65F) {
                        flora = bracken.defaultBlockState();
                    } else if (roll < 0.83F) {
                        flora = redShroom.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, dirs[random.nextInt(4)]);
                    } else {
                        flora = orangeShroom.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, dirs[random.nextInt(4)]);
                    }
                    FeatureHelper.setBlockSafe(level, floorAir, flora);
                }
            }
        }

        // Wide spreading boughs + dramatic crimson canopy + 4-9 block hanging lantern vine curtain
        BlockPos crownCenter = treeBase.above(height);
        DarkForestHelper.placeCanopyCluster(level, crownCenter.above(), 6.0, 5.8, 3.4, logAnchors, random, false);

        int boughs = 5 + random.nextInt(2);
        double azimuth = random.nextDouble() * Mth.TWO_PI;
        List<BlockPos> canopyUndersides = new ArrayList<>();
        for (int b = 0; b < boughs; b++) {
            double angle = azimuth + (Mth.TWO_PI * b) / boughs + (random.nextDouble() - 0.5) * 0.30;
            double bx = Math.cos(angle);
            double bz = Math.sin(angle);
            Direction.Axis axis = Math.abs(bx) >= Math.abs(bz) ? Direction.Axis.X : Direction.Axis.Z;
            BlockState boughState = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);

            int startDy = height - 4 + (b % 3);
            int boughLen = 5 + random.nextInt(3); // 5..7 blocks out
            BlockPos tip = treeBase.above(startDy);
            for (int s = 1; s <= boughLen; s++) {
                int rise = (s <= 2) ? 1 : (s >= boughLen - 1 ? 0 : 1);
                BlockPos bPos = treeBase.offset((int) Math.round(bx * s), startDy + (s * rise) / 2, (int) Math.round(bz * s));
                if (level.ensureCanWrite(bPos) && DarkForestHelper.canPlaceForestWoodOrLeaf(level, bPos)) {
                    FeatureHelper.setBlockSafe(level, bPos, boughState);
                    logAnchors.add(bPos);
                    tip = bPos;
                }
            }
            DarkForestHelper.placeCanopyCluster(level, tip.above(), 3.6, 3.4, 2.4, logAnchors, random, false);
            for (int ox = -2; ox <= 2; ox++) {
                for (int oz = -2; oz <= 2; oz++) {
                    if (ox * ox + oz * oz <= 5) {
                        canopyUndersides.add(tip.offset(ox, -1, oz));
                    }
                }
            }
        }

        // Dramatic curtain of 4-9 block Crimson Lantern Vines stopping 1-3 blocks above water/island
        for (BlockPos under : canopyUndersides) {
            if (random.nextFloat() < 0.30F) {
                int targetLen = 4 + random.nextInt(6); // 4..9 blocks
                int minClearance = 1 + random.nextInt(3); // 1..3 blocks above water/island
                DarkForestHelper.hangLanternVineStrand(level, under, targetLen, minClearance, random);
            }
        }
    }

    /**
     * Connects the sanctuary island to the nearest shoreline via either a gently winding
     * mossy stepping-stone causeway flush with waterY OR a giant fallen elder-log bridge.
     */
    private double buildCausewayApproach(
            WorldGenLevel level, BlockPos center, int waterY, GladeShape shape,
            IslandShape island, @Nullable Double waterfallAngle, RandomSource random
    ) {
        double bestAngle = random.nextDouble() * Mth.TWO_PI;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < 16; i++) {
            double a = (Mth.TWO_PI * i) / 16.0;
            if (isNearAngle(a, waterfallAngle, 1.0)) {
                continue;
            }
            double r = estimateRimRadiusAtAngle(shape, a);
            BlockPos bank = findBankAnchorAtAngle(level, center, waterY, shape, a);
            if (bank != null && r < bestDist) {
                bestDist = r;
                bestAngle = a;
            }
        }

        double cosA = Math.cos(bestAngle);
        double sinA = Math.sin(bestAngle);
        double perpX = -sinA;
        double perpZ = cosA;

        // Find start at island outer edge and end on shoreline bank
        double startR = 4.0;
        for (double r = 3.0; r <= 7.5; r += 0.5) {
            if (island.frac((int) Math.round(cosA * r), (int) Math.round(sinA * r)) > 0.92) {
                startR = r - 0.5;
                break;
            }
        }
        double endR = estimateRimRadiusAtAngle(shape, bestAngle) + 1.0;

        boolean useElderLogBridge = random.nextBoolean();
        if (useElderLogBridge) {
            Block logBlock = Krasyrum.BLOCKMAP.get("darkwood_log").get();
            Direction.Axis axis = Math.abs(cosA) >= Math.abs(sinA) ? Direction.Axis.X : Direction.Axis.Z;
            BlockState logState = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
            Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();
            Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();
            Block duskCap = Krasyrum.BLOCKMAP.get("dusk_cap").get();

            int steps = Mth.ceil((endR - startR) * 1.6);
            for (int s = 0; s <= steps; s++) {
                double t = (double) s / Math.max(1, steps);
                double r = Mth.lerp(t, startR, endR);
                int archY = waterY + 1 + (t > 0.25 && t < 0.75 ? 1 : 0);
                double wx = center.getX() + cosA * r;
                double wz = center.getZ() + sinA * r;

                for (int w = 0; w <= 1; w++) {
                    int px = (int) Math.round(wx + perpX * w);
                    int pz = (int) Math.round(wz + perpZ * w);
                    BlockPos logPos = new BlockPos(px, archY, pz);
                    if (!level.ensureCanWrite(logPos)) {
                        continue;
                    }
                    FeatureHelper.setBlockSafe(level, logPos, logState);
                    if (s == 0 || s == steps) {
                        DarkForestHelper.anchorLogDownward(level, logPos, logState, 3);
                    }
                    BlockPos top = logPos.above();
                    if (level.ensureCanWrite(top) && level.isEmptyBlock(top)) {
                        if (random.nextFloat() < 0.45F) {
                            FeatureHelper.setBlockSafe(level, top, steamMoss.defaultBlockState());
                        } else if (random.nextFloat() < 0.14F) {
                            FeatureHelper.setBlockSafe(level, top, duskCap.defaultBlockState());
                        }
                    }
                    for (Direction dir : Direction.Plane.HORIZONTAL) {
                        BlockPos side = logPos.relative(dir);
                        if (level.ensureCanWrite(side) && level.isEmptyBlock(side) && random.nextFloat() < 0.22F) {
                            FeatureHelper.setBlockSafe(level, side, shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, dir));
                        }
                    }
                }
            }
        } else {
            // Gently winding mossy stepping-stone causeway flush with waterline (top at waterY)
            Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
            Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
            Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();

            int steps = Mth.ceil((endR - startR) * 1.5);
            for (int s = 0; s <= steps; s++) {
                double t = (double) s / Math.max(1, steps);
                double r = Mth.lerp(t, startR, endR);
                double sway = Math.sin(t * Mth.PI * 1.5) * 1.4;
                double cx = center.getX() + cosA * r + perpX * sway;
                double cz = center.getZ() + sinA * r + perpZ * sway;

                // Place 1-2 block wide stepping stones flush with waterline
                int padW = (s % 2 == 0) ? 1 : 0;
                for (int w = -padW; w <= padW; w++) {
                    int px = (int) Math.round(cx + perpX * w * 0.8);
                    int pz = (int) Math.round(cz + perpZ * w * 0.8);
                    BlockPos stoneTop = new BlockPos(px, waterY, pz);
                    if (!level.ensureCanWrite(stoneTop)) {
                        continue;
                    }
                    Block stone = ((px + pz) & 1) == 0 ? slate : cobble;
                    for (int y = waterY - shape.maxDepth; y <= waterY; y++) {
                        FeatureHelper.setBlockSafe(level, new BlockPos(px, y, pz), stone.defaultBlockState());
                    }
                    // Occasional raised mossy shoulder stone along causeway edge
                    if (w != 0 && random.nextFloat() < 0.30F) {
                        BlockPos shoulder = stoneTop.above();
                        if (level.ensureCanWrite(shoulder) && level.isEmptyBlock(shoulder)) {
                            FeatureHelper.setBlockSafe(level, shoulder, slate.defaultBlockState());
                            if (level.ensureCanWrite(shoulder.above()) && level.isEmptyBlock(shoulder.above())) {
                                FeatureHelper.setBlockSafe(level, shoulder.above(), steamMoss.defaultBlockState());
                            }
                        }
                    }
                }
            }
        }
        return bestAngle;
    }

    private void buildLargeBoulderIslet(
            WorldGenLevel level, BlockPos center, int waterY, GladeShape shape, RandomSource random
    ) {
        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();
        Block duskCap = Krasyrum.BLOCKMAP.get("dusk_cap").get();
        Block bracken = Krasyrum.BLOCKMAP.get("crimson_bracken").get();

        double angle = random.nextDouble() * Mth.TWO_PI;
        double offsetR = Math.min(shape.rx, shape.rz) * 0.38;
        int ix = center.getX() + (int) Math.round(Math.cos(angle) * offsetR);
        int iz = center.getZ() + (int) Math.round(Math.sin(angle) * offsetR);
        double rad = 2.2 + random.nextDouble() * 0.9; // 4..6 blocks wide
        int ceilR = Mth.ceil(rad) + 1;

        for (int dx = -ceilR; dx <= ceilR; dx++) {
            for (int dz = -ceilR; dz <= ceilR; dz++) {
                double d = Math.hypot(dx, dz) + 0.35 * FeatureHelper.smoothNoise2D((ix + dx) * 0.4, (iz + dz) * 0.4, shape.seed + 55L);
                if (d > rad) {
                    continue;
                }
                int topY = waterY + (d < rad * 0.55 ? 2 : 1);
                for (int y = waterY - shape.maxDepth; y < topY; y++) {
                    FeatureHelper.setBlockSafe(level, new BlockPos(ix + dx, y, iz + dz), (y <= waterY ? cobble : slate).defaultBlockState());
                }
                Block cap = d < rad * 0.65 ? overgrown : slate;
                BlockPos topPos = new BlockPos(ix + dx, topY, iz + dz);
                FeatureHelper.setBlockSafe(level, topPos, cap.defaultBlockState());
                BlockPos above = topPos.above();
                if (level.ensureCanWrite(above) && level.isEmptyBlock(above)) {
                    float fr = random.nextFloat();
                    if (fr < 0.35F && SteamMossBlock.isValidSubstrate(cap.defaultBlockState())) {
                        FeatureHelper.setBlockSafe(level, above, steamMoss.defaultBlockState());
                    } else if (fr < 0.52F) {
                        FeatureHelper.setBlockSafe(level, above, duskCap.defaultBlockState());
                    } else if (fr < 0.65F) {
                        FeatureHelper.setBlockSafe(level, above, bracken.defaultBlockState());
                    }
                }
            }
        }
    }

    private void buildLargeHollowLogBridge(
            WorldGenLevel level, BlockPos center, int waterY, GladeShape shape,
            @Nullable Double waterfallAngle, RandomSource random
    ) {
        Block logBlock = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();
        Block duskCap = Krasyrum.BLOCKMAP.get("dusk_cap").get();

        // Span a chord across a cove at ~68% of rim radius, extending cleanly onto both banks
        double angle = random.nextDouble() * Mth.TWO_PI;
        if (isNearAngle(angle, waterfallAngle, 0.75)) {
            angle += 1.2;
        }
        double rMid = estimateRimRadiusAtAngle(shape, angle) * 0.68;
        double midX = center.getX() + Math.cos(angle) * rMid;
        double midZ = center.getZ() + Math.sin(angle) * rMid;
        double tangentX = -Math.sin(angle);
        double tangentZ = Math.cos(angle);

        Direction.Axis axis = Math.abs(tangentX) >= Math.abs(tangentZ) ? Direction.Axis.X : Direction.Axis.Z;
        BlockState logState = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);

        int negReach = 1;
        while (negReach < 13) {
            int px = (int) Math.round(midX - tangentX * negReach);
            int pz = (int) Math.round(midZ - tangentZ * negReach);
            if (shape.evaluate(px - center.getX(), pz - center.getZ()).frac >= 1.06) {
                break;
            }
            negReach++;
        }
        int posReach = 1;
        while (posReach < 13) {
            int px = (int) Math.round(midX + tangentX * posReach);
            int pz = (int) Math.round(midZ + tangentZ * posReach);
            if (shape.evaluate(px - center.getX(), pz - center.getZ()).frac >= 1.06) {
                break;
            }
            posReach++;
        }

        int totalSpan = negReach + posReach;
        int steps = Math.max(4, totalSpan * 2);
        List<BlockPos> bridgeCols = new ArrayList<>();
        for (int i = 0; i <= steps; i++) {
            double s = Mth.lerp((double) i / steps, -negReach, posReach);
            int px = (int) Math.round(midX + tangentX * s);
            int pz = (int) Math.round(midZ + tangentZ * s);
            double edgeFrac = Math.min(
                    Math.abs(s + negReach) / Math.max(1.0, totalSpan),
                    Math.abs(posReach - s) / Math.max(1.0, totalSpan)
            );
            int logY = waterY + 1 + (edgeFrac > 0.22 ? 1 : 0);
            BlockPos cand = new BlockPos(px, logY, pz);
            if (!bridgeCols.isEmpty()) {
                BlockPos prev = bridgeCols.get(bridgeCols.size() - 1);
                if (prev.getX() == cand.getX() && prev.getZ() == cand.getZ()) {
                    continue;
                }
                if (Math.abs(cand.getX() - prev.getX()) == 1 && Math.abs(cand.getZ() - prev.getZ()) == 1) {
                    bridgeCols.add(new BlockPos(cand.getX(), prev.getY(), prev.getZ()));
                }
            }
            bridgeCols.add(cand);
        }

        for (int idx = 0; idx < bridgeCols.size(); idx++) {
            BlockPos logPos = bridgeCols.get(idx);
            if (!level.ensureCanWrite(logPos)) {
                continue;
            }
            FeatureHelper.setBlockSafe(level, logPos, logState);
            if (idx == 0 || idx == bridgeCols.size() - 1) {
                DarkForestHelper.anchorLogDownward(level, logPos, logState, shape.maxDepth + 2);
            }
            BlockPos top = logPos.above();
            if (level.ensureCanWrite(top) && level.isEmptyBlock(top)) {
                if (random.nextFloat() < 0.42F) {
                    FeatureHelper.setBlockSafe(level, top, steamMoss.defaultBlockState());
                } else if (random.nextFloat() < 0.16F) {
                    FeatureHelper.setBlockSafe(level, top, duskCap.defaultBlockState());
                }
            }
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos side = logPos.relative(dir);
                if (level.ensureCanWrite(side) && level.isEmptyBlock(side) && random.nextFloat() < 0.25F) {
                    FeatureHelper.setBlockSafe(level, side, shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, dir));
                }
            }
        }
    }

    /**
     * Where uphill terrain rises 3-6 blocks above waterY, carves a contained 3-5 block
     * upper mossy spring bowl + curbed 4-connected stepped volcanic_slate spillway and schedules fluid flow.
     */
    private @Nullable Double tryBuildUphillWaterfall(
            WorldGenLevel level, BlockPos center, int waterY, GladeShape shape, RandomSource random
    ) {
        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();

        double bestAngle = 0.0;
        BlockPos bestSpringCenter = null;
        int bestHillY = -1;

        for (int i = 0; i < 16; i++) {
            double a = (Mth.TWO_PI * i) / 16.0;
            double rimR = estimateRimRadiusAtAngle(shape, a);
            double springR = rimR + 3.4;
            int sx = center.getX() + (int) Math.round(Math.cos(a) * springR);
            int sz = center.getZ() + (int) Math.round(Math.sin(a) * springR);
            BlockPos probe = new BlockPos(sx, waterY + 4, sz);
            if (!level.ensureCanWrite(probe)) {
                continue;
            }
            BlockPos g = findGladeGround(level, sx, waterY + 4, sz, 5);
            if (g == null) {
                continue;
            }
            int rise = g.getY() - waterY;
            if (rise >= 3 && rise <= 6) {
                double inX = -Math.cos(a);
                double inZ = -Math.sin(a);
                int candSpringY = Mth.clamp(g.getY() - 1, waterY + 2, waterY + 4);
                boolean allWritable = true;
                for (int ox = -2; ox <= 2 && allWritable; ox++) {
                    for (int oz = -2; oz <= 2; oz++) {
                        BlockPos c = new BlockPos(sx + ox, candSpringY, sz + oz);
                        if (!level.ensureCanWrite(c) || FeatureHelper.isOpenSpace(c.atY(waterY), level)) {
                            allWritable = false;
                            break;
                        }
                        // Back/flank of the uphill bowl must be anchored in solid hillside
                        if (ox * inX + oz * inZ <= 0.3 && FeatureHelper.isOpenSpace(c.below(), level)) {
                            allWritable = false;
                            break;
                        }
                    }
                }
                if (allWritable && g.getY() > bestHillY) {
                    bestHillY = g.getY();
                    bestAngle = a;
                    bestSpringCenter = g;
                }
            }
        }

        if (bestSpringCenter == null) {
            return null;
        }

        int springWaterY = Mth.clamp(bestHillY - 1, waterY + 2, waterY + 4);
        double dirInX = -Math.cos(bestAngle);
        double dirInZ = -Math.sin(bestAngle);
        double perpX = -dirInZ;
        double perpZ = dirInX;

        // 1) Trace a 4-connected (cardinal) spillway centerline from spring center to pond rim
        int channelWidth = 1 + random.nextInt(2); // 1 or 2 blocks wide
        double bowlR = 1.45 + random.nextDouble() * 0.45; // 3-5 block spring bowl including rim
        List<BlockPos> centerPath = new ArrayList<>();
        for (double d = bowlR * 0.7; d <= 6.8; d += 0.35) {
            int px = bestSpringCenter.getX() + (int) Math.round(dirInX * d);
            int pz = bestSpringCenter.getZ() + (int) Math.round(dirInZ * d);
            BlockPos stepPos = new BlockPos(px, springWaterY, pz);
            if (!level.ensureCanWrite(stepPos)) {
                return null;
            }
            if (!centerPath.isEmpty()) {
                BlockPos prev = centerPath.get(centerPath.size() - 1);
                if (prev.getX() == px && prev.getZ() == pz) {
                    continue;
                }
                if (Math.abs(px - prev.getX()) == 1 && Math.abs(pz - prev.getZ()) == 1) {
                    BlockPos bridge = new BlockPos(px, springWaterY, prev.getZ());
                    if (!level.ensureCanWrite(bridge)) {
                        return null;
                    }
                    centerPath.add(bridge);
                }
            }
            centerPath.add(stepPos);
            if (shape.evaluate(px - center.getX(), pz - center.getZ()).frac <= 0.94) {
                break;
            }
        }
        if (centerPath.size() < 2) {
            return null;
        }

        // Compute ordered channel columns & monotonically descending floor elevations
        Map<Long, Integer> channelFloorY = new LinkedHashMap<>();
        int prevFloorY = springWaterY - 1;
        for (int idx = 0; idx < centerPath.size(); idx++) {
            BlockPos cp = centerPath.get(idx);
            double t = (double) idx / Math.max(1, centerPath.size() - 1);
            int desiredFloorY = Mth.clamp((int) Math.round(Mth.lerp(t, springWaterY - 1, waterY)), waterY, prevFloorY);
            prevFloorY = desiredFloorY;

            boolean inPond = shape.evaluate(cp.getX() - center.getX(), cp.getZ() - center.getZ()).frac <= 0.96;
            if (!inPond) {
                long k0 = packXZ(cp.getX(), cp.getZ());
                channelFloorY.merge(k0, desiredFloorY, Math::min);
                if (channelWidth == 2) {
                    int wx = cp.getX() + (int) Math.round(perpX);
                    int wz = cp.getZ() + (int) Math.round(perpZ);
                    if (level.ensureCanWrite(new BlockPos(wx, desiredFloorY, wz))
                            && shape.evaluate(wx - center.getX(), wz - center.getZ()).frac > 0.96) {
                        channelFloorY.merge(packXZ(wx, wz), desiredFloorY, Math::min);
                    }
                }
            }
        }

        // 2) Carve & seal contained 3-5 block upper spring bowl (walls down to waterY - 1)
        Set<Long> bowlWaterXZ = new HashSet<>();
        int bowlBound = 2;
        for (int ox = -bowlBound; ox <= bowlBound; ox++) {
            for (int oz = -bowlBound; oz <= bowlBound; oz++) {
                double d = Math.hypot(ox, oz);
                int wx = bestSpringCenter.getX() + ox;
                int wz = bestSpringCenter.getZ() + oz;
                long key = packXZ(wx, wz);
                BlockPos colBase = new BlockPos(wx, springWaterY, wz);
                if (!level.ensureCanWrite(colBase) || channelFloorY.containsKey(key)) {
                    continue;
                }
                if (d <= bowlR) {
                    bowlWaterXZ.add(key);
                    for (int y = springWaterY + 1; y <= springWaterY + 5; y++) {
                        FeatureHelper.setBlockSafe(level, new BlockPos(wx, y, wz), Blocks.AIR.defaultBlockState());
                    }
                    for (int y = waterY - 1; y <= springWaterY - 2; y++) {
                        FeatureHelper.setBlockSafe(level, new BlockPos(wx, y, wz), slate.defaultBlockState());
                    }
                    FeatureHelper.setBlockSafe(level, colBase.below(), cobble.defaultBlockState());
                    FeatureHelper.setBlockSafe(level, colBase, Blocks.WATER.defaultBlockState());
                } else if (d <= bowlR + 1.35) {
                    for (int y = waterY - 1; y <= springWaterY; y++) {
                        FeatureHelper.setBlockSafe(level, new BlockPos(wx, y, wz), slate.defaultBlockState());
                    }
                    BlockPos rimTop = colBase.above();
                    if (level.ensureCanWrite(rimTop)) {
                        FeatureHelper.setBlockSafe(level, rimTop, overgrown.defaultBlockState());
                        if (level.ensureCanWrite(rimTop.above()) && level.isEmptyBlock(rimTop.above()) && random.nextFloat() < 0.42F) {
                            FeatureHelper.setBlockSafe(level, rimTop.above(), steamMoss.defaultBlockState());
                        }
                    }
                }
            }
        }

        // 3) Place raised watertight volcanic_slate curbs around ALL 8-neighbors of the channel FIRST
        for (Map.Entry<Long, Integer> entry : channelFloorY.entrySet()) {
            int cx = unpackX(entry.getKey());
            int cz = unpackZ(entry.getKey());
            int floorY = entry.getValue();
            for (int ox = -1; ox <= 1; ox++) {
                for (int oz = -1; oz <= 1; oz++) {
                    if (ox == 0 && oz == 0) {
                        continue;
                    }
                    int nx = cx + ox;
                    int nz = cz + oz;
                    long nKey = packXZ(nx, nz);
                    if (channelFloorY.containsKey(nKey) || bowlWaterXZ.contains(nKey)) {
                        continue;
                    }
                    if (shape.evaluate(nx - center.getX(), nz - center.getZ()).frac <= 1.0) {
                        continue;
                    }
                    BlockPos topCurb = new BlockPos(nx, floorY + 2, nz);
                    if (!level.ensureCanWrite(topCurb)) {
                        continue;
                    }
                    for (int y = waterY - 1; y <= floorY + 1; y++) {
                        FeatureHelper.setBlockSafe(level, new BlockPos(nx, y, nz), slate.defaultBlockState());
                    }
                    FeatureHelper.setBlockSafe(level, topCurb, overgrown.defaultBlockState());
                    if (level.ensureCanWrite(topCurb.above()) && level.isEmptyBlock(topCurb.above()) && random.nextFloat() < 0.28F) {
                        FeatureHelper.setBlockSafe(level, topCurb.above(), steamMoss.defaultBlockState());
                    }
                }
            }
        }

        // 4) Carve channel cells SECOND so curbs can never block or breach the spillway
        boolean placedHeadSource = false;
        for (Map.Entry<Long, Integer> entry : channelFloorY.entrySet()) {
            int cx = unpackX(entry.getKey());
            int cz = unpackZ(entry.getKey());
            int floorY = entry.getValue();
            for (int y = waterY - 1; y <= floorY; y++) {
                FeatureHelper.setBlockSafe(level, new BlockPos(cx, y, cz), slate.defaultBlockState());
            }
            for (int y = floorY + 1; y <= floorY + 5; y++) {
                FeatureHelper.setBlockSafe(level, new BlockPos(cx, y, cz), Blocks.AIR.defaultBlockState());
            }
            if (!placedHeadSource) {
                BlockPos headWater = new BlockPos(cx, floorY + 1, cz);
                FeatureHelper.setBlockSafe(level, headWater, Blocks.WATER.defaultBlockState());
                level.scheduleTick(headWater, Fluids.WATER, 0);
                placedHeadSource = true;
            }
        }

        BlockPos springCenterWater = bestSpringCenter.atY(springWaterY);
        FeatureHelper.setBlockSafe(level, springCenterWater, Blocks.WATER.defaultBlockState());
        level.scheduleTick(springCenterWater, Fluids.WATER, 0);
        return bestAngle;
    }

    private static long packXZ(int x, int z) {
        return (((long) x) << 32) | (z & 0xFFFFFFFFL);
    }

    private static int unpackX(long packed) {
        return (int) (packed >> 32);
    }

    private static int unpackZ(long packed) {
        return (int) packed;
    }

    private void buildLeaningArchwayTree(
            WorldGenLevel level, BlockPos bankFoot, BlockPos poolCenter, int waterY,
            int height, double reach, boolean twoByTwo, RandomSource random
    ) {
        Block logBlock = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        BlockState logY = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();

        double toCenterX = poolCenter.getX() - bankFoot.getX();
        double toCenterZ = poolCenter.getZ() - bankFoot.getZ();
        double len = Math.max(1.0, Math.hypot(toCenterX, toCenterZ));
        double dirX = toCenterX / len;
        double dirZ = toCenterZ / len;
        double perpX = -dirZ;
        double perpZ = dirX;

        List<BlockPos> logAnchors = new ArrayList<>();
        if (!level.ensureCanWrite(bankFoot)) {
            return;
        }
        FeatureHelper.setBlockSafe(level, bankFoot, logY);
        DarkForestHelper.anchorLogDownward(level, bankFoot, logY, 3);
        logAnchors.add(bankFoot);

        // Flared buttress roots on bank
        int[][] buttresses = twoByTwo
                ? new int[][]{{1, 0}, {0, 1}, {1, 1}, {-1, 0}, {0, -1}}
                : new int[][]{{1, 0}, {-1, 0}, {0, 1}};
        for (int[] off : buttresses) {
            BlockPos rootPos = bankFoot.offset(off[0], 0, off[1]);
            if (level.ensureCanWrite(rootPos) && (DarkForestHelper.canPlaceForestWoodOrLeaf(level, rootPos) || DarkForestHelper.canReplaceFloorWithLoam(level.getBlockState(rootPos)))) {
                FeatureHelper.setBlockSafe(level, rootPos, logY);
                DarkForestHelper.anchorLogDownward(level, rootPos, logY, 3);
                logAnchors.add(rootPos);
            }
        }

        // Extend 1-2 crooked submerged shoreline roots from the bank edge 2-4 blocks out into shallow water (1-2 blocks underwater)
        int submergedRoots = twoByTwo ? 2 : 1;
        for (int sr = 0; sr < submergedRoots; sr++) {
            double sideShift = (sr == 0 ? 0.35 : -0.45);
            double rDirX = dirX + perpX * sideShift;
            double rDirZ = dirZ + perpZ * sideShift;
            double rNorm = Math.hypot(rDirX, rDirZ);
            rDirX /= rNorm;
            rDirZ /= rNorm;
            Direction.Axis rootAxis = Math.abs(rDirX) >= Math.abs(rDirZ) ? Direction.Axis.X : Direction.Axis.Z;
            BlockState rootState = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, rootAxis);

            int waterStartStep = 1;
            for (int probe = 1; probe <= 4; probe++) {
                BlockPos check = new BlockPos(
                        bankFoot.getX() + (int) Math.round(rDirX * probe),
                        waterY,
                        bankFoot.getZ() + (int) Math.round(rDirZ * probe)
                );
                if (level.ensureCanWrite(check) && level.getBlockState(check).is(Blocks.WATER)) {
                    waterStartStep = probe;
                    break;
                }
            }
            int waterSpan = 2 + random.nextInt(3); // 2..4 blocks out into shallow water
            int totalSteps = waterStartStep + waterSpan - 1;
            for (int step = 1; step <= totalSteps; step++) {
                int intoWater = step - waterStartStep;
                int ry;
                if (intoWater < 0) {
                    ry = Math.min(bankFoot.getY(), waterY + 1);
                } else if (intoWater == 0) {
                    ry = waterY;
                } else {
                    ry = (intoWater >= 3) ? waterY - 2 : waterY - 1;
                }
                BlockPos rPos = new BlockPos(
                        bankFoot.getX() + (int) Math.round(rDirX * step),
                        ry,
                        bankFoot.getZ() + (int) Math.round(rDirZ * step)
                );
                if (level.ensureCanWrite(rPos) && (level.isEmptyBlock(rPos) || level.getBlockState(rPos).is(Blocks.WATER) || DarkForestHelper.canReplaceFloorWithLoam(level.getBlockState(rPos)))) {
                    FeatureHelper.setBlockSafe(level, rPos, rootState);
                    logAnchors.add(rPos);
                    if (ry > waterY && random.nextFloat() < 0.50F) {
                        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                        BlockPos shelfPos = rPos.relative(side);
                        if (level.ensureCanWrite(shelfPos) && level.isEmptyBlock(shelfPos) && level.getFluidState(shelfPos).isEmpty()) {
                            FeatureHelper.setBlockSafe(level, shelfPos, shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, side));
                        }
                    }
                }
            }
        }

        // Curved trunk leaning smoothly inward over the water (4-8 blocks reach)
        BlockPos prev = bankFoot;
        BlockPos tip = bankFoot;
        double safeReach = Math.min(reach, len * 0.85);
        for (int dy = 1; dy <= height; dy++) {
            double t = (double) dy / height;
            double curve = Math.pow(t, 1.38) * safeReach;
            BlockPos curr = bankFoot.offset((int) Math.round(dirX * curve), dy, (int) Math.round(dirZ * curve));
            if (!level.ensureCanWrite(curr) || !DarkForestHelper.canPlaceForestWoodOrLeaf(level, curr)) {
                break;
            }
            FeatureHelper.setBlockSafe(level, curr, logY);
            logAnchors.add(curr);

            if (twoByTwo && t < 0.72) {
                for (int[] off : new int[][]{{1, 0}, {0, 1}, {1, 1}}) {
                    BlockPos n = curr.offset(off[0], 0, off[1]);
                    if (level.ensureCanWrite(n) && DarkForestHelper.canPlaceForestWoodOrLeaf(level, n)) {
                        FeatureHelper.setBlockSafe(level, n, logY);
                        logAnchors.add(n);
                    }
                }
            }
            if (prev.getX() != curr.getX() && prev.getZ() != curr.getZ()) {
                BlockPos bridge = new BlockPos(curr.getX(), prev.getY(), prev.getZ());
                if (level.ensureCanWrite(bridge) && DarkForestHelper.canPlaceForestWoodOrLeaf(level, bridge)) {
                    FeatureHelper.setBlockSafe(level, bridge, logY);
                    logAnchors.add(bridge);
                }
            }
            if (dy >= 2 && dy <= 5 && random.nextFloat() < 0.36F) {
                Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                BlockPos shelfPos = curr.relative(side);
                if (level.ensureCanWrite(shelfPos) && level.isEmptyBlock(shelfPos) && level.getFluidState(shelfPos).isEmpty()) {
                    FeatureHelper.setBlockSafe(level, shelfPos, shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, side));
                }
            }
            prev = curr;
            tip = curr;
        }

        // Extend crooked overarching crimson boughs over the water
        Direction.Axis boughAxis = Math.abs(dirX) >= Math.abs(dirZ) ? Direction.Axis.X : Direction.Axis.Z;
        BlockState boughState = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, boughAxis);
        BlockPos boughTip = tip;
        int boughSteps = twoByTwo ? 3 : 2;
        for (int step = 1; step <= boughSteps; step++) {
            BlockPos bPos = tip.offset((int) Math.round(dirX * step), step == 1 ? 1 : 0, (int) Math.round(dirZ * step));
            if (level.ensureCanWrite(bPos) && DarkForestHelper.canPlaceForestWoodOrLeaf(level, bPos)) {
                FeatureHelper.setBlockSafe(level, bPos, boughState);
                logAnchors.add(bPos);
                boughTip = bPos;
            }
        }

        double crownRx = twoByTwo ? 3.8 : 2.9;
        double crownRz = twoByTwo ? 3.5 : 2.7;
        DarkForestHelper.placeCanopyCluster(level, boughTip.above(), crownRx, crownRz, twoByTwo ? 2.5 : 2.1, logAnchors, random, false);

        // Hang 3-8 block Crimson Lantern Vines stopping 1-3 blocks above waterY
        int vineTries = twoByTwo ? 8 : 5;
        for (int v = 0; v < vineTries; v++) {
            int ox = random.nextInt(5) - 2;
            int oz = random.nextInt(5) - 2;
            BlockPos under = boughTip.offset(ox, -1, oz);
            if (level.ensureCanWrite(under) && level.isEmptyBlock(under) && !level.isEmptyBlock(under.above())) {
                int targetLen = 3 + random.nextInt(6); // 3..8 blocks
                int minClearance = 1 + random.nextInt(3); // stop 1..3 blocks above water
                DarkForestHelper.hangLanternVineStrand(level, under, targetLen, minClearance, random);
            }
        }
    }

    private void placeLilyPadClusters(
            WorldGenLevel level, BlockPos center, int waterY, int haloR, GladeShape shape,
            @Nullable IslandShape island, GladeTier tier, RandomSource random
    ) {
        Block duskPad = Krasyrum.BLOCKMAP.get("dusk_lily_pad").get();
        Block emberPad = Krasyrum.BLOCKMAP.get("ember_lily_pad").get();

        List<BlockPos> coveCandidates = new ArrayList<>();
        for (int dx = -haloR; dx <= haloR; dx++) {
            for (int dz = -haloR; dz <= haloR; dz++) {
                GladeShape.Eval eval = shape.evaluate(dx, dz);
                if (eval.frac > 1.0) {
                    continue;
                }
                boolean nearShore = eval.frac >= 0.46;
                boolean nearIsland = island != null && island.frac(dx, dz) <= 1.48 && island.frac(dx, dz) > 1.02;
                if (!nearShore && !nearIsland) {
                    continue;
                }
                BlockPos waterPos = new BlockPos(center.getX() + dx, waterY, center.getZ() + dz);
                BlockPos padPos = waterPos.above();
                if (!level.ensureCanWrite(waterPos) || !level.ensureCanWrite(padPos)) {
                    continue;
                }
                if (level.getBlockState(waterPos).is(Blocks.WATER) && level.isEmptyBlock(padPos)) {
                    coveCandidates.add(padPos);
                }
            }
        }
        if (coveCandidates.isEmpty()) {
            return;
        }

        int clusterTarget = tier.minLilyClusters + random.nextInt(tier.maxLilyClusters - tier.minLilyClusters + 1);
        List<BlockPos> clusterCenters = new ArrayList<>();
        for (int tries = 0; tries < coveCandidates.size() && clusterCenters.size() < clusterTarget; tries++) {
            BlockPos cand = coveCandidates.get(random.nextInt(coveCandidates.size()));
            boolean spaced = true;
            for (BlockPos existing : clusterCenters) {
                if (cand.distSqr(existing) < 25.0) {
                    spaced = false;
                    break;
                }
            }
            if (spaced) {
                clusterCenters.add(cand);
            }
        }

        for (BlockPos cPos : clusterCenters) {
            int padGoal = tier.minLilyPads + random.nextInt(tier.maxLilyPads - tier.minLilyPads + 1);
            int placed = 0;
            for (int tries = 0; tries < 28 && placed < padGoal; tries++) {
                int ox = random.nextInt(7) - 3;
                int oz = random.nextInt(7) - 3;
                if (ox * ox + oz * oz > 9) {
                    continue;
                }
                BlockPos p = cPos.offset(ox, 0, oz);
                if (!level.ensureCanWrite(p) || !level.ensureCanWrite(p.below())) {
                    continue;
                }
                if (!level.isEmptyBlock(p) || !level.getBlockState(p.below()).is(Blocks.WATER)) {
                    continue;
                }
                double clumpN = FeatureHelper.smoothNoise2D(p.getX() * 0.55, p.getZ() * 0.55, shape.seed + 909L);
                if (placed > 0 && clumpN < -0.28) {
                    continue;
                }
                Block pad = random.nextFloat() < 0.28F ? emberPad : duskPad;
                BlockState state = pad.defaultBlockState();
                if (state.canSurvive(level, p)) {
                    FeatureHelper.setBlockSafe(level, p, state);
                    placed++;
                }
            }
        }
    }

    private void placeBankApronGroundcover(
            WorldGenLevel level,
            List<BlockPos> apronGround,
            List<BlockPos> innerRimGround,
            int waterY,
            long seed,
            Block steamMoss,
            Block bracken,
            Block duskCap,
            Block redShroom,
            Block orangeShroom,
            Direction[] dirs,
            RandomSource random
    ) {
        // Sparse noise-clumped Steam Moss right near the inner water edge
        for (BlockPos ground : innerRimGround) {
            BlockPos above = ground.above();
            if (!level.ensureCanWrite(above) || !level.isEmptyBlock(above) || !level.getFluidState(above).isEmpty()) {
                continue;
            }
            if (ground.getY() > waterY + 2) {
                continue;
            }
            double mossN = FeatureHelper.smoothNoise2D(ground.getX() * 0.36, ground.getZ() * 0.36, seed + 613L);
            BlockState sub = level.getBlockState(ground);
            if (mossN > 0.24 && SteamMossBlock.isValidSubstrate(sub) && random.nextFloat() < 0.55F) {
                FeatureHelper.setBlockSafe(level, above, steamMoss.defaultBlockState());
            }
        }

        // Clumpy pockets of Crimson Bracken, Red/Orange Mushrooms, and Dusk Caps across dry apron
        for (BlockPos ground : apronGround) {
            BlockPos above = ground.above();
            if (!level.ensureCanWrite(above) || !level.isEmptyBlock(above) || !level.getFluidState(above).isEmpty()) {
                continue;
            }
            BlockState sub = level.getBlockState(ground);
            if (!sub.isFaceSturdy(level, ground, Direction.UP)) {
                continue;
            }
            double fernN = FeatureHelper.smoothNoise2D(ground.getX() * 0.32, ground.getZ() * 0.32, seed + 733L);
            double shroomN = FeatureHelper.smoothNoise2D(ground.getX() * 0.44, ground.getZ() * 0.44, seed + 827L);

            if (shroomN > 0.30 && random.nextFloat() < 0.40F) {
                float r = random.nextFloat();
                Block m = r < 0.45F ? duskCap : (r < 0.75F ? redShroom : orangeShroom);
                FeatureHelper.setBlockSafe(level, above, m.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, dirs[random.nextInt(4)]));
            } else if (fernN > 0.14 && KarstFernBlock.isValidSubstrate(sub) && random.nextFloat() < 0.48F) {
                FeatureHelper.setBlockSafe(level, above, bracken.defaultBlockState());
            }
        }
    }

    private @Nullable BlockPos findBankAnchorAtAngle(
            WorldGenLevel level, BlockPos center, int waterY, GladeShape shape, double angle
    ) {
        double cosA = Math.cos(angle);
        double sinA = Math.sin(angle);
        double rimR = estimateRimRadiusAtAngle(shape, angle);
        for (double dr = 1.0; dr <= 2.8; dr += 0.6) {
            int ax = center.getX() + (int) Math.round(cosA * (rimR + dr));
            int az = center.getZ() + (int) Math.round(sinA * (rimR + dr));
            BlockPos probe = new BlockPos(ax, waterY + 1, az);
            if (!level.ensureCanWrite(probe)) {
                continue;
            }
            BlockPos foot = findGladeGround(level, ax, waterY + 1, az, 4);
            if (foot != null && level.getFluidState(foot).isEmpty() && level.getFluidState(foot.above()).isEmpty()) {
                return foot;
            }
        }
        return null;
    }

    private static double estimateRimRadiusAtAngle(GladeShape shape, double worldAngle) {
        double dx = Math.cos(worldAngle);
        double dz = Math.sin(worldAngle);
        double lx = dx * shape.cosR - dz * shape.sinR;
        double lz = dx * shape.sinR + dz * shape.cosR;
        double theta = Math.atan2(lz, lx);
        double rawWarp = 1.0 + 0.14 * Math.sin(2.0 * theta + shape.p1)
                + 0.09 * Math.cos(3.0 * theta + shape.p2)
                + 0.05 * Math.sin(5.0 * theta + shape.p3);
        double warp = Mth.clamp(rawWarp, 0.76, 1.08);
        double ellip = Math.sqrt((lx * lx) / (shape.rx * shape.rx) + (lz * lz) / (shape.rz * shape.rz));
        return warp / Math.max(0.001, ellip);
    }

    private static boolean isNearAngle(double a, @Nullable Double target, double toleranceRad) {
        if (target == null) {
            return false;
        }
        double diff = Math.abs(Mth.wrapDegrees((float) Math.toDegrees(a - target)));
        return diff <= Math.toDegrees(toleranceRad);
    }

    private static boolean isClearableHeadroom(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (FeatureHelper.isOpenSpace(pos, level) || DarkForestHelper.isProtectedForestStructure(state)) {
            return true;
        }
        return state.is(Krasyrum.BLOCKMAP.get("crimson_bracken").get())
                || state.is(Krasyrum.BLOCKMAP.get("dusk_cap").get())
                || state.is(Krasyrum.BLOCKMAP.get("red_krasyrum_mushroom").get())
                || state.is(Krasyrum.BLOCKMAP.get("orange_krasyrum_mushroom").get())
                || state.is(Krasyrum.BLOCKMAP.get("dark_fungus").get())
                || state.is(Krasyrum.BLOCKMAP.get("dark_fungus_clump").get())
                || state.is(Krasyrum.BLOCKMAP.get("steam_moss").get())
                || state.is(Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get());
    }

    private static @Nullable BlockPos findGladeGround(WorldGenLevel level, int x, int refY, int z, int searchRange) {
        for (int dy = searchRange; dy >= -searchRange; dy--) {
            BlockPos pos = new BlockPos(x, refY + dy, z);
            if (!level.ensureCanWrite(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (FeatureHelper.isOpenSpace(pos, level)
                    || state.is(BlockTags.LOGS)
                    || state.is(BlockTags.LEAVES)
                    || !isSolidTerrainCandidate(state)) {
                continue;
            }
            if (!level.getFluidState(pos).isEmpty() || !state.isFaceSturdy(level, pos, Direction.UP)) {
                continue;
            }
            BlockPos above = pos.above();
            if (!level.ensureCanWrite(above) || !level.getFluidState(above).isEmpty()) {
                continue;
            }
            if (isClearableHeadroom(level, above)) {
                return pos;
            }
        }
        return null;
    }

    private static boolean isSolidTerrainCandidate(BlockState state) {
        return DarkForestHelper.isForestTerrain(state)
                || state.is(Krasyrum.BLOCKMAP.get("weathered_ashstone").get())
                || state.is(Krasyrum.BLOCKMAP.get("krasyrum_sand").get())
                || state.is(Krasyrum.BLOCKMAP.get("thermal_silt").get());
    }

    private static boolean hasNearbyFluid(WorldGenLevel level, BlockPos center, int radius) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if ((Math.abs(dx) > 14 || Math.abs(dz) > 14) && (((dx ^ dz) & 1) != 0)) {
                    continue;
                }
                for (int dy = -5; dy <= 8; dy++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.ensureCanWrite(cursor) && !level.getFluidState(cursor).isEmpty()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
