package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

/**
 * Generates rare, widely spaced, asymmetric volcanic landmarks across 4 size tiers
 * (Small 43%, Medium 40%, Large 14%, Extra Large Caldera 3%) and 4 geological
 * material archetypes with concave aprons, elliptical warping, offset craters,
 * rim breaches, parasitic flank vents, and solid terrain-anchored foundation skirts.
 */
public class MiniVolcanoFeature extends Feature<NoneFeatureConfiguration> {

    private static final int REGION_GRID_CHUNKS = 5; // 5x5 chunks (~80x80 blocks) per region cell
    private static final int MAX_SKIRT_DEPTH = 14;

    private enum VolcanoArchetype {
        ACTIVE_BREACHED_FLOW,
        STRATIFIED_BANDED_CONE,
        SULFUR_VENTED_HYDROTHERMAL,
        SMOLDERING_SCORIA_CALDERA;

        static VolcanoArchetype roll(RandomSource random) {
            return values()[random.nextInt(values().length)];
        }
    }

    private record VolcanoSpec(
            HotspotSizeTier tier,
            int height,
            double baseRadius,
            double craterRadius,
            int craterDepth,
            double rimTiltAmount,
            double crestNoiseAmp,
            boolean allowParasiticVent,
            int lavaPoolCount,
            int springCount,
            double poolScale
    ) {
    }

    private record VolcanoGeometry(
            VolcanoSpec spec,
            VolcanoArchetype archetype,
            double ellipseAngle,
            double aspectRatio,
            double warpP1,
            double warpP2,
            double warpP3,
            double craterOffX,
            double craterOffZ,
            double tiltAngle,
            double crestP1,
            double crestP2,
            boolean hasBreach,
            double breachAngle,
            double breachHalfWidth,
            double meanderPhase,
            double flowDirAngle,
            double windAngle,
            boolean hasParasiticVent,
            double ventDx,
            double ventDz,
            int materialSeed
    ) {
    }

    public MiniVolcanoFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos rawOrigin = context.origin().below();

        int centerChunkX = SectionPos.blockToSectionCoord(context.origin().getX());
        int centerChunkZ = SectionPos.blockToSectionCoord(context.origin().getZ());
        if (!isDesignatedVolcanoChunk(level.getSeed(), centerChunkX, centerChunkZ)) {
            return false;
        }

        HotspotSizeTier tier = HotspotSizeTier.roll(random);
        VolcanoSpec spec = buildSpec(tier, random);

        // Nudge larger volcanoes toward chunk interior so wider aprons stay inside ±1 chunk write bounds
        BlockPos origin = rawOrigin;
        if (spec.baseRadius >= 12.0) {
            int clampedX = Mth.clamp(rawOrigin.getX(), centerChunkX * 16 + 5, centerChunkX * 16 + 10);
            int clampedZ = Mth.clamp(rawOrigin.getZ(), centerChunkZ * 16 + 5, centerChunkZ * 16 + 10);
            BlockPos recentered = FeatureHelper.findSurfaceNear(level, clampedX, rawOrigin.getY(), clampedZ, 6);
            if (recentered == null) {
                return false;
            }
            origin = recentered;
        }

        if (origin.getY() < 102 || origin.getY() > 160) {
            return false;
        }
        if (origin.getY() + spec.height + 5 > 224) {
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

        VolcanoGeometry geo = buildGeometry(spec, random);
        int maxReach = (int) Math.ceil(spec.baseRadius * 1.28) + 1;

        if (!validateVolcanoFootprint(level, origin, centerChunkX, centerChunkZ, geo, maxReach)) {
            return false;
        }

        placeAsymmetricVolcano(level, origin, centerChunkX, centerChunkZ, geo, maxReach, random);
        placeSurroundingPools(level, origin, centerChunkX, centerChunkZ, geo, random);
        return true;
    }

    /**
     * Deterministic 5x5-chunk spacing filter selecting one interior chunk per
     * 80x80-block region so landmarks never clump 4-5 next to each other.
     */
    private static boolean isDesignatedVolcanoChunk(long worldSeed, int chunkX, int chunkZ) {
        int regionX = Math.floorDiv(chunkX, REGION_GRID_CHUNKS);
        int regionZ = Math.floorDiv(chunkZ, REGION_GRID_CHUNKS);
        long h = worldSeed * 6364136223846793005L
                ^ (regionX * 0x9E3779B97F4A7C15L)
                ^ (regionZ * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = h ^ (h >>> 27);
        // Pick an interior chunk (1..3 out of 0..4) to guarantee >= 3 chunks (48+ blocks) minimum gap
        int targetOffX = 1 + (int) Math.floorMod(h, 3);
        int targetOffZ = 1 + (int) Math.floorMod(h >>> 8, 3);
        return Math.floorMod(chunkX, REGION_GRID_CHUNKS) == targetOffX
                && Math.floorMod(chunkZ, REGION_GRID_CHUNKS) == targetOffZ;
    }

    private static VolcanoSpec buildSpec(HotspotSizeTier tier, RandomSource random) {
        return switch (tier) {
            case SMALL -> new VolcanoSpec(
                    tier, 5 + random.nextInt(3), 7.2 + random.nextDouble() * 1.4,
                    1.8, 2, 0.8, 0.8, false,
                    random.nextInt(2), 1, 0.75
            );
            case MEDIUM -> new VolcanoSpec(
                    tier, 8 + random.nextInt(3), 11.0 + random.nextDouble() * 1.6,
                    2.8, 3, 1.3, 1.1, false,
                    1 + random.nextInt(2), 1 + random.nextInt(2), 1.0
            );
            case LARGE -> new VolcanoSpec(
                    tier, 10 + random.nextInt(3), 14.0 + random.nextDouble() * 1.8,
                    4.0, 4, 1.7, 1.4, true,
                    2 + random.nextInt(2), 2 + random.nextInt(2), 1.15
            );
            case EXTRA_LARGE -> new VolcanoSpec(
                    tier, 12 + random.nextInt(3), 17.5 + random.nextDouble() * 1.8,
                    5.6, 4, 2.1, 1.7, true,
                    2 + random.nextInt(2), 3 + random.nextInt(2), 1.25
            );
        };
    }

    private static VolcanoGeometry buildGeometry(VolcanoSpec spec, RandomSource random) {
        VolcanoArchetype archetype = VolcanoArchetype.roll(random);
        double ellipseAngle = random.nextDouble() * Mth.TWO_PI;
        double aspectRatio = 0.74 + random.nextDouble() * 0.18;

        double craterOffAngle = random.nextDouble() * Mth.TWO_PI;
        double craterOffMag = spec.baseRadius * (0.14 + random.nextDouble() * 0.09);
        double craterOffX = Math.cos(craterOffAngle) * craterOffMag;
        double craterOffZ = Math.sin(craterOffAngle) * craterOffMag;

        boolean hasBreach = archetype == VolcanoArchetype.ACTIVE_BREACHED_FLOW || random.nextFloat() < 0.65F;
        double breachAngle = random.nextDouble() * Mth.TWO_PI;
        double flowDirAngle = hasBreach ? breachAngle : random.nextDouble() * Mth.TWO_PI;
        double windAngle = random.nextDouble() * Mth.TWO_PI;

        boolean hasVent = spec.allowParasiticVent
                && random.nextFloat() < (spec.tier == HotspotSizeTier.EXTRA_LARGE ? 0.75F : 0.45F);
        double ventAngle = flowDirAngle + Math.PI * (0.65 + random.nextDouble() * 0.70);
        double ventDist = spec.baseRadius * (0.56 + random.nextDouble() * 0.12);

        return new VolcanoGeometry(
                spec,
                archetype,
                ellipseAngle,
                aspectRatio,
                random.nextDouble() * Mth.TWO_PI,
                random.nextDouble() * Mth.TWO_PI,
                random.nextDouble() * Mth.TWO_PI,
                craterOffX,
                craterOffZ,
                random.nextDouble() * Mth.TWO_PI,
                random.nextDouble() * Mth.TWO_PI,
                random.nextDouble() * Mth.TWO_PI,
                hasBreach,
                breachAngle,
                spec.tier == HotspotSizeTier.SMALL ? 0.36 : 0.44,
                random.nextDouble() * Mth.TWO_PI,
                flowDirAngle,
                windAngle,
                hasVent,
                Math.cos(ventAngle) * ventDist,
                Math.sin(ventAngle) * ventDist,
                random.nextInt(100000)
        );
    }

    private static boolean isInsideWritableChunks(int centerChunkX, int centerChunkZ, int blockX, int blockZ) {
        return Math.abs(SectionPos.blockToSectionCoord(blockX) - centerChunkX) <= 1
                && Math.abs(SectionPos.blockToSectionCoord(blockZ) - centerChunkZ) <= 1;
    }

    private static boolean isPoolBoxWritable(int centerChunkX, int centerChunkZ, int centerX, int centerZ, double baseRadius) {
        int margin = (int) Math.ceil(baseRadius * 1.35) + 5;
        return isInsideWritableChunks(centerChunkX, centerChunkZ, centerX - margin, centerZ - margin)
                && isInsideWritableChunks(centerChunkX, centerChunkZ, centerX + margin, centerZ + margin);
    }

    /**
     * Evaluates the warped elliptical base fraction (<= 1.0 inside base footprint).
     */
    private static double computeBaseFraction(double dx, double dz, VolcanoGeometry geo) {
        double cosE = Math.cos(geo.ellipseAngle);
        double sinE = Math.sin(geo.ellipseAngle);
        double rx = dx * cosE + dz * sinE;
        double rz = (-dx * sinE + dz * cosE) / geo.aspectRatio;
        double ellipDist = Math.hypot(rx, rz);
        double theta = Math.atan2(rz, rx);
        double warp = 1.0
                + 0.13 * Math.sin(2.0 * theta + geo.warpP1)
                + 0.08 * Math.cos(3.0 * theta + geo.warpP2)
                + 0.04 * Math.sin(5.0 * theta + geo.warpP3);
        return ellipDist / Math.max(2.0, geo.spec.baseRadius * warp);
    }

    private static double computeRimHeightOffset(double angleFromCrater, VolcanoGeometry geo) {
        double tilt = geo.spec.rimTiltAmount * Math.cos(angleFromCrater - geo.tiltAngle);
        double crest = geo.spec.crestNoiseAmp
                * (0.60 * Math.sin(2.0 * angleFromCrater + geo.crestP1)
                + 0.40 * Math.cos(3.0 * angleFromCrater + geo.crestP2));
        return tilt + crest;
    }

    private static double computeBreachFactor(double angleFromCrater, VolcanoGeometry geo) {
        if (!geo.hasBreach) {
            return 0.0;
        }
        double diff = Math.abs(Mth.wrapDegrees(Math.toDegrees(angleFromCrater - geo.breachAngle))) * Mth.DEG_TO_RAD;
        if (diff >= geo.breachHalfWidth) {
            return 0.0;
        }
        return 0.5 * (1.0 + Math.cos(Math.PI * diff / geo.breachHalfWidth));
    }

    private static boolean validateVolcanoFootprint(
            WorldGenLevel level, BlockPos origin, int centerChunkX, int centerChunkZ, VolcanoGeometry geo, int maxReach
    ) {
        int totalCols = 0;
        int solidAtBase = 0;

        for (int dx = -maxReach; dx <= maxReach; dx++) {
            for (int dz = -maxReach; dz <= maxReach; dz++) {
                if (computeBaseFraction(dx, dz, geo) > 1.0) {
                    continue;
                }
                int bx = origin.getX() + dx;
                int bz = origin.getZ() + dz;
                if (!isInsideWritableChunks(centerChunkX, centerChunkZ, bx, bz)) {
                    return false;
                }
                BlockPos col = origin.offset(dx, 0, dz);
                if (!level.ensureCanWrite(col)) {
                    return false;
                }
                totalCols++;
                if (!FeatureHelper.isOpenSpace(col, level) || !FeatureHelper.isOpenSpace(col.below(), level)) {
                    solidAtBase++;
                    continue;
                }

                boolean foundSupport = false;
                for (int dy = 2; dy <= MAX_SKIRT_DEPTH; dy++) {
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

        return totalCols > 0 && (solidAtBase / (double) totalCols) >= 0.70;
    }

    private static void placeAsymmetricVolcano(
            WorldGenLevel level, BlockPos origin, int centerChunkX, int centerChunkZ,
            VolcanoGeometry geo, int maxReach, RandomSource random
    ) {
        Block stone = Krasyrum.BLOCKMAP.get("krasyrum_stone").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block magma = Krasyrum.BLOCKMAP.get("krasyrum_magma").get();
        Block obsidian = Blocks.OBSIDIAN;
        Block sulfurStone = Krasyrum.BLOCKMAP.get("sulfur_crusted_reibedite").get();
        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block marble = Krasyrum.BLOCKMAP.get("marble").get();
        Block fumarole = Krasyrum.BLOCKMAP.get("fumarole").get();

        boolean hasActiveFlow = geo.hasBreach
                && (geo.archetype == VolcanoArchetype.ACTIVE_BREACHED_FLOW
                || geo.archetype == VolcanoArchetype.SMOLDERING_SCORIA_CALDERA);

        int craterLavaLevel = geo.spec.height - geo.spec.craterDepth + (geo.spec.craterDepth >= 4 ? 2 : 1);
        double craterInnerR = Math.max(1.0, geo.spec.craterRadius - 1.1);
        double breachDepth = geo.spec.height - craterLavaLevel + 1.4;
        double ventBaseR = geo.spec.tier == HotspotSizeTier.EXTRA_LARGE ? 3.5 : 2.7;
        double channelHalfWidth = geo.spec.tier == HotspotSizeTier.SMALL ? 0.78 : 1.05;
        double leveeOuterWidth = channelHalfWidth + 1.35;

        for (int dx = -maxReach; dx <= maxReach; dx++) {
            for (int dz = -maxReach; dz <= maxReach; dz++) {
                double fracBase = computeBaseFraction(dx, dz, geo);
                double cdx = dx - geo.craterOffX;
                double cdz = dz - geo.craterOffZ;
                double distCrater = Math.hypot(cdx, cdz);
                double angCrater = Math.atan2(cdz, cdx);

                double breachFactor = computeBreachFactor(angCrater, geo);
                boolean inToeExtension = geo.hasBreach && breachFactor > 0.20 && fracBase <= 1.14;
                if (fracBase > 1.0 && !inToeExtension) {
                    continue;
                }
                if (!isInsideWritableChunks(centerChunkX, centerChunkZ, origin.getX() + dx, origin.getZ() + dz)) {
                    continue;
                }

                // 1. Solid dark-rock foundation skirt downward to terrain (never magma/lava underneath)
                placeSkirtColumn(level, origin, dx, dz, stone, cobble);

                // Compute smooth u in [0, 1] and perpendicular metric distance to meandering channel
                double distFromRim = Math.max(0.0, distCrater - geo.spec.craterRadius);
                double distInsideToe = Math.max(0.0, (1.0 - fracBase) * geo.spec.baseRadius);
                double u = Mth.clamp(distFromRim / Math.max(0.001, distFromRim + distInsideToe), 0.0, 1.0);
                double meanderCenter = geo.breachAngle + 0.16 * Math.sin(u * Math.PI * 3.0 + geo.meanderPhase);
                double riverDiff = Math.abs(Mth.wrapDegrees(Math.toDegrees(angCrater - meanderCenter))) * Mth.DEG_TO_RAD;
                double perpDist = distCrater * riverDiff;
                boolean inChannel = geo.hasBreach && perpDist <= channelHalfWidth;
                boolean onLevee = geo.hasBreach && !inChannel && perpDist <= leveeOuterWidth && u <= 0.98;

                // Contained foot catch-basin + cooled magma/obsidian dam ring at channel toe
                if (inToeExtension && fracBase > 1.0) {
                    if (inChannel && fracBase <= 1.07) {
                        FeatureHelper.setBlockSafe(level, origin.offset(dx, -1, dz), magma.defaultBlockState());
                        placeFlowingOrCooledChannelBlock(level, origin.offset(dx, 0, dz), hasActiveFlow, true, magma);
                        FeatureHelper.setBlockSafe(level, origin.offset(dx, 1, dz), Blocks.AIR.defaultBlockState());
                    } else {
                        Block rimWall = hasActiveFlow && breachFactor > 0.65 ? magma : obsidian;
                        FeatureHelper.setBlockSafe(level, origin.offset(dx, 0, dz), rimWall.defaultBlockState());
                        if (onLevee || fracBase > 1.06) {
                            FeatureHelper.setBlockSafe(level, origin.offset(dx, 1, dz), cobble.defaultBlockState());
                        }
                    }
                    continue;
                }

                // 2. Crater rim & interior lava pool (with direct spillover bridge across breach lip)
                double rimTargetY = geo.spec.height + computeRimHeightOffset(angCrater, geo);
                double notchDrop = breachDepth * breachFactor;

                if (distCrater <= geo.spec.craterRadius) {
                    int rimY = (int) Math.round(rimTargetY - notchDrop);
                    int craterFloorY = geo.spec.height - geo.spec.craterDepth;
                    int lavaTop = Math.min(craterLavaLevel, rimY);

                    boolean inCalderaIsland = geo.spec.tier == HotspotSizeTier.EXTRA_LARGE
                            && distCrater <= 1.35 && geo.archetype != VolcanoArchetype.ACTIVE_BREACHED_FLOW;

                    if (inCalderaIsland) {
                        int islandTop = craterLavaLevel + (distCrater < 0.8 ? 2 : 1);
                        for (int y = 0; y <= islandTop; y++) {
                            Block b = y >= craterLavaLevel ? (y == islandTop ? sulfurStone : obsidian) : magma;
                            FeatureHelper.setBlockSafe(level, origin.offset(dx, y, dz), b.defaultBlockState());
                        }
                    } else if (distCrater <= craterInnerR) {
                        for (int y = 0; y < craterFloorY; y++) {
                            FeatureHelper.setBlockSafe(level, origin.offset(dx, y, dz),
                                    y < craterFloorY - 1 && distCrater <= 1.1 ? Blocks.LAVA.defaultBlockState() : stone.defaultBlockState());
                        }
                        FeatureHelper.setBlockSafe(level, origin.offset(dx, craterFloorY, dz), magma.defaultBlockState());
                        for (int y = craterFloorY + 1; y <= lavaTop; y++) {
                            placeLavaAndSchedule(level, origin.offset(dx, y, dz));
                        }
                        for (int y = lavaTop + 1; y <= geo.spec.height + 4; y++) {
                            FeatureHelper.setBlockSafe(level, origin.offset(dx, y, dz), Blocks.AIR.defaultBlockState());
                        }
                    } else if (inChannel) {
                        // Breach notch lip connecting crater pool directly into the recessed slope trench
                        int lipBedY = Math.max(1, craterLavaLevel - 1);
                        for (int y = 0; y <= lipBedY; y++) {
                            FeatureHelper.setBlockSafe(level, origin.offset(dx, y, dz),
                                    y == lipBedY ? magma.defaultBlockState() : stone.defaultBlockState());
                        }
                        placeFlowingOrCooledChannelBlock(level, origin.offset(dx, craterLavaLevel, dz), hasActiveFlow, true, magma);
                        for (int y = craterLavaLevel + 1; y <= geo.spec.height + 4; y++) {
                            FeatureHelper.setBlockSafe(level, origin.offset(dx, y, dz), Blocks.AIR.defaultBlockState());
                        }
                    } else {
                        int collarTop = onLevee ? Math.max(rimY, craterLavaLevel + 1) : rimY;
                        placeColumnWithArchetype(level, origin, dx, dz, collarTop, 0.0, angCrater, true,
                                onLevee, false, geo, stone, cobble, magma, obsidian, sulfurStone, travertine, marble);
                        for (int y = collarTop + 1; y <= geo.spec.height + 4; y++) {
                            FeatureHelper.setBlockSafe(level, origin.offset(dx, y, dz), Blocks.AIR.defaultBlockState());
                        }
                    }
                    continue;
                }

                // 3. Concave slope profile + parasitic vent
                double concaveY = Math.max(0.0, rimTargetY - notchDrop * (1.0 - 0.55 * u)) * Math.pow(1.0 - u, 1.65);

                boolean isVentCrater = false;
                if (geo.hasParasiticVent) {
                    double vDist = Math.hypot(dx - geo.ventDx, dz - geo.ventDz);
                    if (vDist < ventBaseR) {
                        double vu = vDist / ventBaseR;
                        double moundAdd = 3.6 * (1.0 - vu * vu);
                        concaveY = Math.max(concaveY, concaveY * 0.75 + moundAdd);
                        if (vDist < 0.85) {
                            isVentCrater = true;
                        }
                    }
                }

                int localHeight = Math.max(0, (int) Math.round(concaveY));

                if (inChannel) {
                    // 1-block-deep recessed trench guaranteed to step monotonically down from craterLavaLevel
                    int maxSlopeBedY = (int) Math.floor((craterLavaLevel - 1) * (1.0 - u));
                    int bedY = Math.max(-1, Math.min(localHeight - 1, maxSlopeBedY));
                    for (int y = 0; y <= bedY; y++) {
                        FeatureHelper.setBlockSafe(level, origin.offset(dx, y, dz),
                                y == bedY ? magma.defaultBlockState() : stone.defaultBlockState());
                    }
                    if (bedY < 0) {
                        FeatureHelper.setBlockSafe(level, origin.offset(dx, -1, dz), magma.defaultBlockState());
                    }
                    int lavaY = bedY + 1;
                    boolean steppedSource = distFromRim < 1.8 || ((int) Math.floor(distFromRim)) % 4 == 0;
                    if (hasActiveFlow) {
                        if (u > 0.90) {
                            // Recessed foot catch-basin holding the terminating pool
                            placeLavaAndSchedule(level, origin.offset(dx, lavaY, dz));
                        } else if (steppedSource) {
                            placeLavaAndSchedule(level, origin.offset(dx, lavaY, dz));
                        } else {
                            // Leave air inside recessed trough so scheduled upstream lava cascades into it
                            FeatureHelper.setBlockSafe(level, origin.offset(dx, lavaY, dz), Blocks.AIR.defaultBlockState());
                        }
                    } else {
                        // Dormant / sulfur-vented cones keep cooled magma/obsidian inside the dry trench
                        FeatureHelper.setBlockSafe(level, origin.offset(dx, lavaY, dz),
                                (u < 0.45 ? magma : obsidian).defaultBlockState());
                    }
                    for (int y = lavaY + 1; y <= lavaY + 4; y++) {
                        FeatureHelper.setBlockSafe(level, origin.offset(dx, y, dz), Blocks.AIR.defaultBlockState());
                    }
                } else {
                    int columnTop = onLevee ? localHeight + 1 : localHeight;
                    placeColumnWithArchetype(level, origin, dx, dz, columnTop, u, angCrater, u < 0.14,
                            onLevee, isVentCrater, geo, stone, cobble, magma, obsidian, sulfurStone, travertine, marble);

                    if (geo.archetype == VolcanoArchetype.SULFUR_VENTED_HYDROTHERMAL
                            && !onLevee && u > 0.25 && u < 0.75
                            && Math.cos(angCrater - geo.windAngle) > 0.55
                            && random.nextFloat() < 0.045F) {
                        FeatureHelper.setBlockSafe(level, origin.offset(dx, columnTop, dz), fumarole.defaultBlockState());
                    }
                }
            }
        }
    }

    private static void placeLavaAndSchedule(WorldGenLevel level, BlockPos pos) {
        if (level.ensureCanWrite(pos)) {
            level.setBlock(pos, Blocks.LAVA.defaultBlockState(), 2);
            level.scheduleTick(pos, Fluids.LAVA, 0);
        }
    }

    private static void placeFlowingOrCooledChannelBlock(
            WorldGenLevel level, BlockPos pos, boolean activeFlow, boolean isSource, Block cooledFallback
    ) {
        if (activeFlow && isSource) {
            placeLavaAndSchedule(level, pos);
        } else {
            FeatureHelper.setBlockSafe(level, pos, cooledFallback.defaultBlockState());
        }
    }

    private static void placeSkirtColumn(
            WorldGenLevel level, BlockPos origin, int dx, int dz, Block stone, Block cobble
    ) {
        for (int dy = 0; dy <= MAX_SKIRT_DEPTH; dy++) {
            BlockPos pos = origin.offset(dx, -dy, dz);
            if (!level.ensureCanWrite(pos)) {
                break;
            }
            if (!FeatureHelper.isOpenSpace(pos, level) && dy > 0) {
                break;
            }
            BlockState skirt = ((dx * 17 + dz * 31 + dy) & 3) == 0
                    ? cobble.defaultBlockState()
                    : (((dx + dz + dy) & 5) == 0 ? Blocks.BASALT.defaultBlockState() : stone.defaultBlockState());
            FeatureHelper.setBlockSafe(level, pos, skirt);
        }
    }

    private static void placeColumnWithArchetype(
            WorldGenLevel level, BlockPos origin, int dx, int dz, int topY, double u,
            double angCrater, boolean isRim, boolean onLevee, boolean isVentCrater,
            VolcanoGeometry geo, Block stone, Block cobble, Block magma, Block obsidian,
            Block sulfurStone, Block travertine, Block marble
    ) {
        for (int y = 0; y <= topY; y++) {
            BlockPos pos = origin.offset(dx, y, dz);
            boolean isSurface = y >= topY - 1;

            if (isVentCrater && y == topY) {
                FeatureHelper.setBlockSafe(level, pos, magma.defaultBlockState());
                continue;
            }

            if (onLevee && y == topY) {
                Block bankBlock = ((dx + dz) & 1) == 0 ? cobble : stone;
                FeatureHelper.setBlockSafe(level, pos, bankBlock.defaultBlockState());
                continue;
            }

            if (!isSurface) {
                BlockState interior = ((dx * 13 + y * 29 + dz * 7) & 3) == 0
                        ? cobble.defaultBlockState()
                        : stone.defaultBlockState();
                FeatureHelper.setBlockSafe(level, pos, interior);
                continue;
            }

            Block surfaceBlock = chooseArchetypeSurface(
                    dx, y, dz, u, angCrater, isRim, geo,
                    stone, cobble, magma, obsidian, sulfurStone, travertine, marble
            );
            FeatureHelper.setBlockSafe(level, pos, surfaceBlock.defaultBlockState());
        }
    }

    private static Block chooseArchetypeSurface(
            int dx, int y, int dz, double u, double angCrater, boolean isRim, VolcanoGeometry geo,
            Block stone, Block cobble, Block magma, Block obsidian,
            Block sulfurStone, Block travertine, Block marble
    ) {
        double warp = warpedNoise(dx, y, dz, geo.materialSeed);
        double windBias = Math.cos(angCrater - geo.windAngle); // [-1, 1] asymmetric windward/leeward side

        return switch (geo.archetype) {
            case ACTIVE_BREACHED_FLOW -> {
                if (isRim && warp > 0.10) yield magma;
                if (isRim && windBias > 0.20) yield sulfurStone;
                double flowBias = Math.cos(angCrater - geo.flowDirAngle);
                if (flowBias > 0.65 && u > 0.68 && warp > 0.05) yield magma;
                if (flowBias > 0.45 && warp > 0.20) yield obsidian;
                yield warp < -0.15 ? Blocks.BASALT : (warp > 0.30 ? cobble : stone);
            }
            case STRATIFIED_BANDED_CONE -> {
                // Tilted, wavy geological strata across slopes
                double tiltPlane = 0.20 * (dx * Math.cos(geo.tiltAngle) + dz * Math.sin(geo.tiltAngle));
                double strata = Math.sin((y + tiltPlane) * 1.15 + warp * 1.8);
                if (isRim && strata > 0.45) yield sulfurStone;
                if (strata > 0.42) yield Blocks.BASALT;
                if (strata < -0.45) yield cobble;
                if (u > 0.72 && warp < -0.25) yield obsidian;
                yield stone;
            }
            case SULFUR_VENTED_HYDROTHERMAL -> {
                // Sulfur, travertine, and marble pockets strictly biased to downwind flank
                if (windBias > 0.22) {
                    if (isRim || warp > 0.18) yield sulfurStone;
                    if (u > 0.35 && warp < -0.22) yield (warp < -0.48 ? marble : travertine);
                }
                if (isRim && warp > 0.35) yield magma;
                yield warp < -0.20 ? Blocks.BASALT : (warp > 0.28 ? cobble : stone);
            }
            case SMOLDERING_SCORIA_CALDERA -> {
                if (isRim && warp > 0.0) yield magma;
                if (u < 0.30 && warp > 0.38) yield Blocks.MAGMA_BLOCK;
                if (u > 0.60 && warp < -0.20) yield obsidian;
                yield warp < 0.15 ? cobble : Blocks.BASALT;
            }
        };
    }

    /**
     * Smooth domain-warped 3D trig-hash noise in [-1, 1] for continuous, non-confetti patches.
     */
    private static double warpedNoise(int x, int y, int z, int seed) {
        double s = (seed & 0xFFFF) * 0.0017;
        double wx = x * 0.22 + 1.4 * Math.sin(z * 0.15 + y * 0.18 + s);
        double wy = y * 0.26 + 1.1 * Math.cos(x * 0.17 - z * 0.13 + s * 1.3);
        double wz = z * 0.22 + 1.4 * Math.sin(x * 0.14 - y * 0.16 + s * 0.7);
        double v = Math.sin(wx + Math.cos(wz * 0.85)) * 0.55
                + Math.cos(wy * 0.9 - Math.sin(wx * 0.7)) * 0.30
                + Math.sin((wx + wz) * 0.6 + wy) * 0.15;
        return Mth.clamp(v, -1.0, 1.0);
    }

    private static void placeSurroundingPools(
            WorldGenLevel level, BlockPos origin, int centerChunkX, int centerChunkZ,
            VolcanoGeometry geo, RandomSource random
    ) {
        FeatureHelper.PoolStyle innerLavaStyle = new FeatureHelper.PoolStyle(
                Blocks.LAVA,
                Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get(),
                Blocks.OBSIDIAN,
                Krasyrum.BLOCKMAP.get("krasyrum_magma").get(),
                null, null, null, 0.0F, false,
                geo.spec.tier == HotspotSizeTier.SMALL ? 1 : 2,
                geo.spec.tier == HotspotSizeTier.EXTRA_LARGE ? 3 : 2,
                3.4 * geo.spec.poolScale
        );
        for (int i = 0; i < geo.spec.lavaPoolCount; i++) {
            double angle = geo.flowDirAngle + (i - (geo.spec.lavaPoolCount - 1) * 0.5) * 1.15 + (random.nextDouble() - 0.5) * 0.5;
            double dist = geo.spec.baseRadius + 4.5 + random.nextInt(4);
            int px = origin.getX() + (int) Math.round(Math.cos(angle) * dist);
            int pz = origin.getZ() + (int) Math.round(Math.sin(angle) * dist);
            if (!isPoolBoxWritable(centerChunkX, centerChunkZ, px, pz, innerLavaStyle.baseRadius())) {
                continue;
            }
            BlockPos poolSurface = FeatureHelper.findSurfaceNear(level, px, origin.getY(), pz, 8);
            if (poolSurface != null) {
                FeatureHelper.placeContainedPool(level, poolSurface, random, innerLavaStyle);
            }
        }

        float geyserChance = geo.archetype == VolcanoArchetype.SULFUR_VENTED_HYDROTHERMAL
                ? 0.55F : (geo.spec.tier == HotspotSizeTier.EXTRA_LARGE ? 0.45F : 0.25F);
        FeatureHelper.PoolStyle outerSpringStyle = new FeatureHelper.PoolStyle(
                ModBlocks.BOILING_WATER_BLOCK.get(),
                Krasyrum.BLOCKMAP.get("travertine").get(),
                Krasyrum.BLOCKMAP.get("marble").get(),
                Krasyrum.BLOCKMAP.get("krasyrum_sand").get(),
                Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get(),
                Krasyrum.BLOCKMAP.get("rust_microbial_crust").get(),
                Krasyrum.BLOCKMAP.get("geyser").get(),
                geyserChance,
                geo.spec.tier == HotspotSizeTier.EXTRA_LARGE ? 2 : 1,
                true,
                geo.spec.tier == HotspotSizeTier.SMALL ? 1 : 2,
                geo.spec.tier == HotspotSizeTier.LARGE || geo.spec.tier == HotspotSizeTier.EXTRA_LARGE ? 4 : 3,
                4.2 * geo.spec.poolScale
        );
        for (int i = 0; i < geo.spec.springCount; i++) {
            double biasAngle = geo.archetype == VolcanoArchetype.SULFUR_VENTED_HYDROTHERMAL ? geo.windAngle : geo.windAngle + Math.PI * 0.5;
            double angle = biasAngle + (Math.PI * 2.0 * i / Math.max(1, geo.spec.springCount)) * 0.75 + (random.nextDouble() - 0.5) * 0.5;
            double dist = geo.spec.baseRadius + 6.5 + random.nextInt(4);
            int sx = origin.getX() + (int) Math.round(Math.cos(angle) * dist);
            int sz = origin.getZ() + (int) Math.round(Math.sin(angle) * dist);
            if (!isPoolBoxWritable(centerChunkX, centerChunkZ, sx, sz, outerSpringStyle.baseRadius())) {
                continue;
            }
            BlockPos springSurface = FeatureHelper.findSurfaceNear(level, sx, origin.getY(), sz, 8);
            if (springSurface != null) {
                FeatureHelper.placeContainedPool(level, springSurface, random, outerSpringStyle);
            }
        }
    }
}
