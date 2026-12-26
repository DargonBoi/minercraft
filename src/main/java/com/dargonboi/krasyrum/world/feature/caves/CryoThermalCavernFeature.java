package com.dargonboi.krasyrum.world.feature.caves;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.block.ThermalIceSpikeBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Overhauls {@code cryo_thermal_caverns} around high-pressure "Hot Ice" (Ice VII) physics:
 * heavy stratified encasement (~65–80% coverage across ceiling, walls, and floor),
 * hanging wall crystal draperies, and four anchored landforms:
 * <ol>
 *   <li>Massive asymmetric fluted floor-to-ceiling load-bearing ice pillars</li>
 *   <li>Dense variable-length (1–7 block) {@code thermal_ice_spike} curtains &amp; {@code TIP_MERGE} tension needles</li>
 *   <li>Recessed, 100%-enclosed {@code boiling_water} phase-transition melt pools</li>
 *   <li>Pressurized steam blowhole chimneys &amp; recessed {@code krasyrum_magma} thermal-shock fissures</li>
 * </ol>
 * Every offset read/write and biome lookup is strictly guarded by
 * {@link FeatureHelper#isInsideWriteBounds} and {@link FeatureHelper#isSafeBiomeRead}.
 */
public class CryoThermalCavernFeature extends Feature<NoneFeatureConfiguration> {

    private static final int CRYO_MIN_Y = -120;
    private static final int CRYO_MAX_Y = -66;

    private static final ResourceKey<Biome> CRYO_THERMAL_CAVERNS = ResourceKey.create(
            Registries.BIOME,
            Identifier.fromNamespaceAndPath(Krasyrum.MODID, "cryo_thermal_caverns")
    );

    public CryoThermalCavernFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static boolean isInCryoCavern(WorldGenLevel level, BlockPos pos) {
        return FeatureHelper.isSafeBiomeRead(level, pos) && level.getBiome(pos).is(CRYO_THERMAL_CAVERNS);
    }

    private static boolean canWriteAndAir(WorldGenLevel level, BlockPos pos) {
        return FeatureHelper.isInsideWriteBounds(level, pos)
                && level.getBlockState(pos).isAir()
                && level.getBlockState(pos).getFluidState().isEmpty();
    }

    private static boolean isSolidHost(WorldGenLevel level, BlockPos pos) {
        if (!FeatureHelper.isInsideWriteBounds(level, pos)) {
            return false;
        }
        BlockState st = level.getBlockState(pos);
        return !st.isAir() && st.getFluidState().isEmpty() && !st.is(Blocks.BEDROCK)
                && st.isSolid();
    }

    private static boolean hasSolidCeilingAnchor(WorldGenLevel level, BlockPos ceiling) {
        return isInCryoCavern(level, ceiling)
                && FeatureHelper.isInsideWriteBounds(level, ceiling.above())
                && level.getBlockState(ceiling).isFaceSturdy(level, ceiling, Direction.DOWN)
                && level.getBlockState(ceiling.above()).isFaceSturdy(level, ceiling.above(), Direction.DOWN);
    }

    private static boolean hasSolidFloorAnchor(WorldGenLevel level, BlockPos floor) {
        return isInCryoCavern(level, floor)
                && FeatureHelper.isInsideWriteBounds(level, floor.below())
                && level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                && level.getBlockState(floor.below()).isSolid();
    }

    private static void setIceSafe(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (pos.getY() >= CaveFeatureHelper.CAVE_MIN_Y - 12
                && pos.getY() <= CaveFeatureHelper.CAVE_MAX_Y + 8
                && FeatureHelper.isInsideWriteBounds(level, pos)) {
            BlockState existing = level.getBlockState(pos);
            if (!existing.is(Blocks.BEDROCK)) {
                level.setBlock(pos, state, 2);
            }
        }
    }

    private static boolean canPlaceCrystalOn(WorldGenLevel level, BlockPos airPos, Direction facing) {
        if (!canWriteAndAir(level, airPos)) {
            return false;
        }
        BlockPos supportPos = airPos.relative(facing.getOpposite());
        if (!FeatureHelper.isInsideWriteBounds(level, supportPos)) {
            return false;
        }
        return level.getBlockState(supportPos).isFaceSturdy(level, supportPos, facing);
    }

    private static void placeCrystal(WorldGenLevel level, BlockPos airPos, Direction facing, Block crystalBlock) {
        if (canPlaceCrystalOn(level, airPos, facing)) {
            setIceSafe(level, airPos, crystalBlock.defaultBlockState()
                    .setValue(AmethystClusterBlock.FACING, facing)
                    .setValue(AmethystClusterBlock.WATERLOGGED, false));
        }
    }

    private static void extendFoundationSkirt(WorldGenLevel level, int x, int startY, int z, int maxDepth, BlockState skirtBlock) {
        for (int d = 1; d <= maxDepth; d++) {
            BlockPos below = new BlockPos(x, startY - d, z);
            if (!FeatureHelper.isInsideWriteBounds(level, below)) {
                break;
            }
            BlockState st = level.getBlockState(below);
            if (st.is(Blocks.BEDROCK)) {
                break;
            }
            if (st.isAir() || !st.isSolid() || !st.getFluidState().isEmpty()) {
                setIceSafe(level, below, skirtBlock);
            } else {
                break;
            }
        }
    }

    private record Palette(
            Block ice,
            Block packedIce,
            Block pressurizedIce,
            Block spike,
            Block crystal,
            Block smallCrystal,
            Block frostSlate,
            Block volcanicSlate,
            Block magma,
            Block fumarole,
            Block boilingWater
    ) {
        Block strataBlock(double patchNoise, double seamNoise, double heatNoise, boolean exposeHeat, boolean isFloor) {
            if (exposeHeat && heatNoise > 0.56) {
                return magma;
            }
            if (heatNoise > 0.46) {
                return volcanicSlate;
            }
            if (seamNoise > 0.34) {
                return pressurizedIce;
            }
            double packedThreshold = isFloor ? 0.24 : 0.02;
            double iceThreshold = isFloor ? -0.48 : -0.44;
            if (patchNoise > packedThreshold) {
                return packedIce;
            }
            if (patchNoise > iceThreshold) {
                return ice;
            }
            return frostSlate;
        }
    }

    private enum FangTier {
        SMALL(10, 13, 2.2, 3.0, 2.5, 3.5),
        MEDIUM(14, 18, 2.8, 3.8, 3.5, 4.6),
        LARGE(19, 22, 3.5, 4.6, 4.4, 5.6),
        EXTRA_LARGE(23, 26, 4.2, 5.4, 5.2, 6.5);

        final int minH;
        final int maxH;
        final double minR;
        final double maxR;
        final double minLean;
        final double maxLean;

        FangTier(int minH, int maxH, double minR, double maxR, double minLean, double maxLean) {
            this.minH = minH;
            this.maxH = maxH;
            this.minR = minR;
            this.maxR = maxR;
            this.minLean = minLean;
            this.maxLean = maxLean;
        }

        static FangTier roll(RandomSource random) {
            float r = random.nextFloat();
            if (r < 0.40F) return SMALL;       // ~40%
            if (r < 0.78F) return MEDIUM;      // ~38%
            if (r < 0.95F) return LARGE;       // ~17%
            return EXTRA_LARGE;                // ~5%
        }
    }

    private static boolean hasSolidSurroundingFloor(WorldGenLevel level, BlockPos pos) {
        int solidSides = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos side = pos.relative(d);
            if (isSolidHost(level, side)) {
                solidSides++;
            }
        }
        return solidSides >= 3;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (origin.getY() > CRYO_MAX_Y || origin.getY() < CRYO_MIN_Y) {
            return false;
        }
        if (!isInCryoCavern(level, origin) || !canWriteAndAir(level, origin)) {
            return false;
        }

        Palette pal = new Palette(
                Krasyrum.BLOCKMAP.get("thermal_ice").get(),
                Krasyrum.BLOCKMAP.get("packed_thermal_ice").get(),
                Krasyrum.BLOCKMAP.get("pressurized_thermal_ice").get(),
                Krasyrum.BLOCKMAP.get("thermal_ice_spike").get(),
                Krasyrum.BLOCKMAP.get("thermal_ice_crystal").get(),
                Krasyrum.BLOCKMAP.get("small_thermal_ice_crystal").get(),
                Krasyrum.BLOCKMAP.get("frost_crusted_slate").get(),
                Krasyrum.BLOCKMAP.get("volcanic_slate").get(),
                Krasyrum.BLOCKMAP.get("krasyrum_magma").get(),
                Krasyrum.BLOCKMAP.get("fumarole").get(),
                ModBlocks.BOILING_WATER_BLOCK.get()
        );

        long seed = level.getSeed() ^ 0x494345564949L; // "ICEVII"
        BlockPos ceiling = CaveFeatureHelper.findCaveCeiling(level, origin.getX(), origin.getY(), origin.getZ(), 42);
        BlockPos floor = CaveFeatureHelper.findCaveFloor(level, origin.getX(), origin.getY(), origin.getZ(), 42);
        boolean placedAny = false;

        // Always perform a cohesive stratified Ice VII encasement pass around local ceiling, floor & walls
        if (encaseLocalSurfaces(level, origin, seed, random, pal)) {
            placedAny = true;
        }

        // Occasional steep-wall crystal drapery & buttress curtains (3–9 blocks tall)
        if (random.nextFloat() < 0.55F && placeWallDraperies(level, origin, seed, random, pal)) {
            placedAny = true;
        }

        // Select one primary high-pressure landform per feature invocation
        float roll = random.nextFloat();
        if (ceiling != null && floor != null && hasSolidCeilingAnchor(level, ceiling) && hasSolidFloorAnchor(level, floor)) {
            int clearance = ceiling.getY() - floor.getY();
            if (roll < 0.22F && clearance >= 10 && clearance <= 46) {
                if (placeLoadBearingPillar(level, floor, ceiling, seed, random, pal)) {
                    return true;
                }
            }
            if (roll >= 0.22F && roll < 0.48F && clearance >= 16) {
                if (placePressureFangStalagmite(level, floor, ceiling, seed, random, pal)) {
                    return true;
                }
            }
            if (roll < 0.56F && clearance >= 5 && clearance <= 14) {
                if (placeTensionNeedleCluster(level, floor, ceiling, random, pal)) {
                    return true;
                }
            }
        }

        if (floor != null && hasSolidFloorAnchor(level, floor)) {
            if (roll >= 0.56F && roll < 0.74F) {
                if (placeMeltPool(level, floor, seed, random, pal)) {
                    placedAny = true;
                }
            } else if (roll >= 0.74F && roll < 0.88F) {
                if (placeSteamBlowhole(level, floor, random, pal)) {
                    placedAny = true;
                }
            } else if (roll >= 0.88F) {
                if (placeThermalShockFissure(level, floor, random, pal)) {
                    placedAny = true;
                }
            }
        }

        // Dense variable-length spike curtains across ceiling & floor
        if (ceiling != null && hasSolidCeilingAnchor(level, ceiling)) {
            int clearance = floor != null ? (ceiling.getY() - floor.getY()) : 24;
            if (placeSpikeCurtain(level, ceiling, Direction.DOWN, clearance, random, pal)) {
                placedAny = true;
            }
        }
        if (floor != null && hasSolidFloorAnchor(level, floor) && random.nextFloat() < 0.65F) {
            int clearance = ceiling != null ? (ceiling.getY() - floor.getY()) : 24;
            if (placeSpikeCurtain(level, floor, Direction.UP, clearance, random, pal)) {
                placedAny = true;
            }
        }

        return placedAny;
    }

    /**
     * Heavy stratified 1–3 block cladding across local ceiling, floor, and walls driven by
     * low-frequency {@link FeatureHelper#smoothNoise2D}, targeting ~65–80% Ice VII coverage
     * with glowing {@code pressurized_thermal_ice} pressure seams studded with crystals.
     */
    private boolean encaseLocalSurfaces(
            WorldGenLevel level, BlockPos origin, long seed, RandomSource random, Palette pal
    ) {
        boolean any = false;
        int radius = 3 + random.nextInt(3);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius + 1) {
                    continue;
                }
                int wx = origin.getX() + dx;
                int wz = origin.getZ() + dz;
                double patch = FeatureHelper.smoothNoise2D(wx * 0.062, wz * 0.062, seed + 17L);
                double seam = FeatureHelper.smoothNoise2D(wx * 0.14 + 5.2, wz * 0.14 - 3.7, seed + 89L);
                double heat = FeatureHelper.smoothNoise2D(wx * 0.12 - 9.1, wz * 0.12 + 4.3, seed + 197L);

                // Floor cladding (1–3 blocks deep into solid host rock)
                BlockPos f = CaveFeatureHelper.findCaveFloor(level, wx, origin.getY(), wz, 28);
                if (f != null && isInCryoCavern(level, f) && isSolidHost(level, f)) {
                    // Never replace perched chimney rims or pillar caps with exposed magma
                    boolean canExposeMagma = hasSolidSurroundingFloor(level, f);
                    Block topBlock = pal.strataBlock(patch, seam, heat, canExposeMagma, true);
                    Block coreBlock = (topBlock == pal.magma) ? pal.volcanicSlate
                            : (seam > 0.30 ? pal.pressurizedIce : (patch > 0.18 ? pal.packedIce : pal.ice));
                    int depth = (topBlock == pal.ice || topBlock == pal.packedIce || topBlock == pal.pressurizedIce)
                            ? (1 + (Math.abs(patch) > 0.25 ? 2 : 1)) : 1;
                    for (int d = 0; d < depth; d++) {
                        BlockPos bp = f.below(d);
                        if (!isSolidHost(level, bp)) {
                            break;
                        }
                        Block chosen = (d == 0) ? topBlock : coreBlock;
                        setIceSafe(level, bp, chosen.defaultBlockState());
                        any = true;
                    }
                    // Stud pressurized seams with crystals
                    if (topBlock == pal.pressurizedIce && random.nextFloat() < 0.32F) {
                        Block cr = random.nextFloat() < 0.55F ? pal.crystal : pal.smallCrystal;
                        placeCrystal(level, f.above(), Direction.UP, cr);
                    } else if ((topBlock == pal.packedIce || topBlock == pal.ice) && random.nextFloat() < 0.07F) {
                        placeCrystal(level, f.above(), Direction.UP, pal.smallCrystal);
                    }
                }

                // Ceiling cladding (1–3 blocks deep upward into solid roof)
                BlockPos c = CaveFeatureHelper.findCaveCeiling(level, wx, origin.getY(), wz, 28);
                if (c != null && isInCryoCavern(level, c) && isSolidHost(level, c)) {
                    Block outerBlock = pal.strataBlock(patch + 0.08, seam, heat, false, false);
                    Block coreBlock = seam > 0.28 ? pal.pressurizedIce : pal.packedIce;
                    int depth = (outerBlock == pal.ice || outerBlock == pal.packedIce || outerBlock == pal.pressurizedIce)
                            ? (1 + (patch > 0.15 ? 2 : 1)) : 1;
                    for (int d = 0; d < depth; d++) {
                        BlockPos bp = c.above(d);
                        if (!isSolidHost(level, bp)) {
                            break;
                        }
                        setIceSafe(level, bp, (d == 0 ? outerBlock : coreBlock).defaultBlockState());
                        any = true;
                    }
                    if (outerBlock == pal.pressurizedIce && random.nextFloat() < 0.28F) {
                        Block cr = random.nextFloat() < 0.50F ? pal.crystal : pal.smallCrystal;
                        placeCrystal(level, c.below(), Direction.DOWN, cr);
                    }
                }
            }
        }
        return any;
    }

    /**
     * Scans horizontally for steep cavern walls, cladding wall pockets and draping
     * 3–9 block hanging curtains of {@code thermal_ice} / {@code packed_thermal_ice}
     * tipped with variable-length {@code thermal_ice_spike} fringes.
     */
    private boolean placeWallDraperies(
            WorldGenLevel level, BlockPos origin, long seed, RandomSource random, Palette pal
    ) {
        boolean any = false;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos wallHit = null;
            for (int step = 1; step <= 9; step++) {
                BlockPos probe = origin.relative(dir, step);
                if (!FeatureHelper.isInsideWriteBounds(level, probe)) {
                    break;
                }
                if (isSolidHost(level, probe)) {
                    wallHit = probe;
                    break;
                }
                if (!level.getBlockState(probe).isAir()) {
                    break;
                }
            }
            if (wallHit == null || !isInCryoCavern(level, wallHit)) {
                continue;
            }
            Direction faceDir = dir.getOpposite();
            double patch = FeatureHelper.smoothNoise2D(wallHit.getX() * 0.11, wallHit.getZ() * 0.11, seed + 307L);
            double seam = FeatureHelper.smoothNoise2D(wallHit.getX() * 0.16, wallHit.getZ() * 0.16, seed + 409L);
            int width = 1 + random.nextInt(3);
            Direction perp = dir.getClockWise();
            for (int w = -width; w <= width; w++) {
                int drapeH = 3 + random.nextInt(7); // 3–9 blocks tall
                int topY = drapeH / 2;
                int botY = -drapeH / 2;
                boolean placeCurtain = (Math.abs(w) <= 1);
                BlockPos lastCurtainIce = null;
                boolean curtainBroken = false;

                // Walk strictly top-down so hanging curtains stay 100% contiguous with zero mid-air gaps
                for (int yOff = topY; yOff >= botY; yOff--) {
                    BlockPos wp = wallHit.relative(perp, w).offset(0, yOff, 0);
                    if (!isSolidHost(level, wp) || !isInCryoCavern(level, wp)) {
                        curtainBroken = true;
                        continue;
                    }
                    BlockPos airFace = wp.relative(faceDir);
                    if (!canWriteAndAir(level, airFace)) {
                        curtainBroken = true;
                        continue;
                    }
                    Block wallMat = seam > 0.32 ? pal.pressurizedIce : (patch > -0.1 ? pal.packedIce : pal.ice);
                    setIceSafe(level, wp, wallMat.defaultBlockState());

                    // Contiguous wall curtain anchored horizontally into solid wall & vertically above
                    if (placeCurtain && !curtainBroken && yOff >= 0) {
                        Block drapeMat = (yOff == topY) ? pal.packedIce : pal.ice;
                        setIceSafe(level, airFace, drapeMat.defaultBlockState());
                        lastCurtainIce = airFace;
                    } else if (wallMat == pal.pressurizedIce && random.nextFloat() < 0.35F) {
                        placeCrystal(level, airFace, faceDir, random.nextFloat() < 0.55F ? pal.crystal : pal.smallCrystal);
                    } else if (random.nextFloat() < 0.12F) {
                        placeCrystal(level, airFace, faceDir, pal.smallCrystal);
                    }
                    any = true;
                }

                // Only hang a spike chain from the single lowest solid block of a finished contiguous curtain
                if (lastCurtainIce != null && FeatureHelper.isInsideWriteBounds(level, lastCurtainIce.below())) {
                    BlockState anchorState = level.getBlockState(lastCurtainIce);
                    if (anchorState.isFaceSturdy(level, lastCurtainIce, Direction.DOWN)
                            && canWriteAndAir(level, lastCurtainIce.below())) {
                        ThermalIceSpikeBlock.placeSpikeColumn(level, lastCurtainIce.below(), Direction.DOWN,
                                1 + random.nextInt(4), false);
                    }
                }
            }
        }
        return any;
    }

    /**
     * Landform 1: Massive asymmetric fluted floor-to-ceiling load-bearing Ice VII pillar.
     * Flared radius 2.5–5.0 at floor/ceiling, tapering to 1.4–2.6 mid-shaft, layered
     * pressurized core -> packed shaft -> thermal_ice shell, solid downward skirt,
     * overhanging spike fringes, and flank-mounted crystal clusters.
     */
    private boolean placeLoadBearingPillar(
            WorldGenLevel level, BlockPos floor, BlockPos ceiling, long seed, RandomSource random, Palette pal
    ) {
        int span = ceiling.getY() - floor.getY();
        if (span < 10 || span > 46) {
            return false;
        }
        double endRad = Mth.clamp(2.5 + (span >= 22 ? 1.0 : 0.0) + random.nextDouble() * 1.5, 2.5, 5.0);
        double midRad = Mth.clamp(1.4 + (span >= 24 ? 0.5 : 0.0) + random.nextDouble() * 0.7, 1.4, 2.6);
        int flutes = 4 + random.nextInt(4);
        double phase1 = random.nextDouble() * Mth.TWO_PI;
        double phase2 = random.nextDouble() * Mth.TWO_PI;
        double twist = 0.045 + random.nextDouble() * 0.025;
        double leanX = (random.nextDouble() - 0.5) * 1.4;
        double leanZ = (random.nextDouble() - 0.5) * 1.4;

        // Pre-validate that center column stays inside chunk write bounds & cavern biome
        for (int y = floor.getY() - 2; y <= ceiling.getY() + 2; y += 3) {
            double norm = Mth.clamp((double) (y - floor.getY()) / Math.max(1, span), 0.0, 1.0);
            int cx = floor.getX() + (int) Math.round(leanX * Math.sin(norm * Math.PI));
            int cz = floor.getZ() + (int) Math.round(leanZ * Math.sin(norm * Math.PI));
            BlockPos check = new BlockPos(cx, y, cz);
            if (!FeatureHelper.isInsideWriteBounds(level, check)) {
                return false;
            }
        }

        List<BlockPos> capitalFringeStarts = new ArrayList<>();
        List<BlockPos> flankCrystalSpots = new ArrayList<>();
        List<Direction> flankCrystalDirs = new ArrayList<>();

        for (int y = floor.getY() - 2; y <= ceiling.getY() + 2; y++) {
            double norm = Mth.clamp((double) (y - floor.getY()) / Math.max(1, span), 0.0, 1.0);
            double flare = Math.pow(Math.abs(norm * 2.0 - 1.0), 1.85);
            double baseRad = midRad + (endRad - midRad) * flare;
            double fluteAmp = 0.30 + 0.35 * flare;
            int cx = floor.getX() + (int) Math.round(leanX * Math.sin(norm * Math.PI));
            int cz = floor.getZ() + (int) Math.round(leanZ * Math.sin(norm * Math.PI));
            int rCeil = (int) Math.ceil(baseRad + fluteAmp + 0.6);
            boolean isDeepAnchor = y < floor.getY() || y > ceiling.getY();

            for (int dx = -rCeil; dx <= rCeil; dx++) {
                for (int dz = -rCeil; dz <= rCeil; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    double angle = Math.atan2(dz, dx);
                    double asym = fluteAmp * Math.cos(flutes * angle + phase1 + y * twist)
                            + 0.22 * Math.sin((flutes + 2) * angle + phase2 - y * 0.06);
                    double effectiveR = baseRad + asym;
                    if (dist > effectiveR + 0.12) {
                        continue;
                    }
                    BlockPos p = new BlockPos(cx + dx, y, cz + dz);
                    if (!FeatureHelper.isInsideWriteBounds(level, p)) {
                        continue;
                    }
                    BlockState cur = level.getBlockState(p);
                    if (isDeepAnchor && (cur.isAir() || cur.is(Blocks.BEDROCK))) {
                        continue;
                    }
                    if (!isDeepAnchor && y != floor.getY() && y != ceiling.getY() && !cur.isAir()) {
                        continue;
                    }

                    // Layered high-pressure core -> structural packed shaft -> outer thermal_ice shell
                    double shellDepth = effectiveR - dist;
                    double seam = FeatureHelper.smoothNoise2D(p.getX() * 0.18 + y * 0.06, p.getZ() * 0.18, seed + 521L);
                    Block mat;
                    if (dist < Math.max(0.95, midRad * 0.45) || (seam > 0.42 && shellDepth >= 0.4)) {
                        mat = pal.pressurizedIce;
                    } else if (shellDepth > 0.95 || norm < 0.14 || norm > 0.86) {
                        mat = pal.packedIce;
                    } else {
                        mat = pal.ice;
                    }
                    setIceSafe(level, p, mat.defaultBlockState());

                    // Solid downward foundation skirt under overhanging floor flare
                    if (y == floor.getY() && dist > 1.0) {
                        extendFoundationSkirt(level, p.getX(), y, p.getZ(), 6,
                                (shellDepth > 0.8 ? pal.packedIce : pal.ice).defaultBlockState());
                    }

                    // Record overhanging ceiling capital positions for hanging 1–5 block spike fringes
                    if (norm >= 0.80 && norm <= 0.96 && shellDepth <= 0.95 && random.nextFloat() < 0.24F) {
                        capitalFringeStarts.add(p.below());
                    }

                    // Record outer flank spots for wall-mounted crystal clusters
                    if (!isDeepAnchor && norm > 0.18 && norm < 0.82 && shellDepth <= 0.85 && random.nextFloat() < 0.08F) {
                        Direction outDir = Math.abs(dx) >= Math.abs(dz)
                                ? (dx >= 0 ? Direction.EAST : Direction.WEST)
                                : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
                        flankCrystalSpots.add(p.relative(outDir));
                        flankCrystalDirs.add(outDir);
                    }
                }
            }
        }

        // Rim overhanging capitals with clean 1–5 block hanging thermal_ice_spike fringes (verified solid full-block anchor)
        for (BlockPos start : capitalFringeStarts) {
            BlockPos above = start.above();
            if (FeatureHelper.isInsideWriteBounds(level, above)
                    && FeatureHelper.isInsideWriteBounds(level, start)
                    && level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN)
                    && canWriteAndAir(level, start)) {
                ThermalIceSpikeBlock.placeSpikeColumn(level, start, Direction.DOWN, 1 + random.nextInt(5), false);
            }
        }

        // Stud flanks with directional crystal clusters
        for (int i = 0; i < flankCrystalSpots.size(); i++) {
            Block cr = random.nextFloat() < 0.55F ? pal.crystal : pal.smallCrystal;
            placeCrystal(level, flankCrystalSpots.get(i), flankCrystalDirs.get(i), cr);
        }

        return true;
    }

    /**
     * Landform 2a: Dense variable-length (1–7 block) spike curtains anchored on ceiling or floor.
     */
    private boolean placeSpikeCurtain(
            WorldGenLevel level, BlockPos anchor, Direction growDir, int clearance, RandomSource random, Palette pal
    ) {
        boolean any = false;
        int count = 3 + random.nextInt(5);
        int maxAllowed = Math.max(1, Math.min(7, clearance - 2));
        for (int i = 0; i < count; i++) {
            int ox = anchor.getX() + random.nextInt(5) - 2;
            int oz = anchor.getZ() + random.nextInt(5) - 2;
            BlockPos colAnchor = growDir == Direction.DOWN
                    ? CaveFeatureHelper.findCaveCeiling(level, ox, anchor.getY() - 1, oz, 12)
                    : CaveFeatureHelper.findCaveFloor(level, ox, anchor.getY() + 1, oz, 12);
            if (colAnchor == null || !isInCryoCavern(level, colAnchor)) {
                continue;
            }
            if (growDir == Direction.DOWN && !hasSolidCeilingAnchor(level, colAnchor)) {
                continue;
            }
            if (growDir == Direction.UP && !hasSolidFloorAnchor(level, colAnchor)) {
                continue;
            }
            // Keep anchor solid ice so spikes grow seamlessly out of the Ice VII shell
            setIceSafe(level, colAnchor, (random.nextFloat() < 0.45F ? pal.packedIce : pal.ice).defaultBlockState());
            int len = 1 + random.nextInt(maxAllowed);
            if (ThermalIceSpikeBlock.placeSpikeColumn(level, colAnchor.relative(growDir), growDir, len, true) > 0) {
                any = true;
            }
        }
        return any;
    }

    /**
     * Landform 2b: Fused {@code TIP_MERGE} tension needles bridging narrower gaps (5–14 blocks).
     */
    private boolean placeTensionNeedleCluster(
            WorldGenLevel level, BlockPos floor, BlockPos ceiling, RandomSource random, Palette pal
    ) {
        boolean any = false;
        int needles = 1 + random.nextInt(3);
        for (int n = 0; n < needles; n++) {
            int ox = floor.getX() + (n == 0 ? 0 : random.nextInt(5) - 2);
            int oz = floor.getZ() + (n == 0 ? 0 : random.nextInt(5) - 2);
            int midY = (floor.getY() + ceiling.getY()) / 2;
            BlockPos f = CaveFeatureHelper.findCaveFloor(level, ox, midY, oz, 10);
            BlockPos c = CaveFeatureHelper.findCaveCeiling(level, ox, midY, oz, 10);
            if (f == null || c == null || !hasSolidCeilingAnchor(level, c) || !hasSolidFloorAnchor(level, f)) {
                continue;
            }
            int gap = c.getY() - f.getY() - 1;
            if (gap < 2 || gap > 14) {
                continue;
            }
            setIceSafe(level, f, pal.packedIce.defaultBlockState());
            setIceSafe(level, c, pal.packedIce.defaultBlockState());
            int downLen = Math.max(1, (gap + 1) / 2 + (random.nextBoolean() ? 0 : 1));
            int upLen = Math.max(1, gap - downLen + 1);
            int placedDown = ThermalIceSpikeBlock.placeSpikeColumn(level, c.below(), Direction.DOWN, downLen, true);
            int placedUp = ThermalIceSpikeBlock.placeSpikeColumn(level, f.above(), Direction.UP, upLen, true);
            if (placedDown > 0 || placedUp > 0) {
                any = true;
            }
        }
        return any;
    }

    /**
     * Landform 3: Asymmetric, 100%-enclosed recessed {@code boiling_water} phase-transition
     * melt pool carved into {@code thermal_ice} floor shelves ({@code waterY = minRimY - 1})
     * with mandatory 8-neighbor solid rim check, solid downward foundation skirt, dark wet
     * thawed slate lining, and 1–3 submerged {@code krasyrum_magma} / {@code fumarole} hot spots.
     */
    private boolean placeMeltPool(
            WorldGenLevel level, BlockPos floor, long seed, RandomSource random, Palette pal
    ) {
        int radX = 3 + random.nextInt(2);
        int radZ = 3 + random.nextInt(2);
        double rot = random.nextDouble() * Mth.TWO_PI;
        double cosR = Math.cos(rot);
        double sinR = Math.sin(rot);
        double p1 = random.nextDouble() * Mth.TWO_PI;

        List<BlockPos> poolCols = new ArrayList<>();
        List<BlockPos> rimCols = new ArrayList<>();
        int minRimY = Integer.MAX_VALUE;

        // First scan footprint to classify pool vs rim and compute safe recessed minRimY
        for (int dx = -(radX + 1); dx <= radX + 1; dx++) {
            for (int dz = -(radZ + 1); dz <= radZ + 1; dz++) {
                double rx = dx * cosR - dz * sinR;
                double rz = dx * sinR + dz * cosR;
                double theta = Math.atan2(rz, rx);
                double warp = 1.0 + 0.16 * Math.sin(2.0 * theta + p1);
                double norm = Math.sqrt((rx * rx) / (radX * radX) + (rz * rz) / (radZ * radZ)) / warp;
                if (norm > 1.38) {
                    continue;
                }
                int wx = floor.getX() + dx;
                int wz = floor.getZ() + dz;
                BlockPos col = CaveFeatureHelper.findCaveFloor(level, wx, floor.getY() + 3, wz, 7);
                if (col == null || !isInCryoCavern(level, col) || !isSolidHost(level, col)) {
                    return false;
                }
                if (!FeatureHelper.isInsideWriteBounds(level, col.below(2))) {
                    return false;
                }
                if (norm <= 0.86) {
                    poolCols.add(col);
                } else {
                    rimCols.add(col);
                    minRimY = Math.min(minRimY, col.getY());
                }
            }
        }
        if (poolCols.size() < 4 || rimCols.isEmpty() || minRimY == Integer.MAX_VALUE) {
            return false;
        }

        int waterY = minRimY - 1;
        // Mandatory 8-neighbor solid rim enclosure check so boiling water NEVER leaks!
        for (BlockPos col : poolCols) {
            int wx = col.getX();
            int wz = col.getZ();
            BlockPos waterPos = new BlockPos(wx, waterY, wz);
            if (!FeatureHelper.isInsideWriteBounds(level, waterPos)
                    || !FeatureHelper.isInsideWriteBounds(level, waterPos.below())
                    || !isSolidHost(level, waterPos.below())) {
                return false;
            }
            for (int ox = -1; ox <= 1; ox++) {
                for (int oz = -1; oz <= 1; oz++) {
                    if (ox == 0 && oz == 0) {
                        continue;
                    }
                    BlockPos neighbor = new BlockPos(wx + ox, waterY, wz + oz);
                    if (!FeatureHelper.isInsideWriteBounds(level, neighbor)
                            || !isSolidHost(level, neighbor)) {
                        return false;
                    }
                }
            }
        }

        // Write thawed slate rim + downward foundation skirts + outer ice transition
        for (BlockPos rim : rimCols) {
            Block rimMat = random.nextFloat() < 0.65F ? pal.frostSlate : pal.volcanicSlate;
            setIceSafe(level, new BlockPos(rim.getX(), waterY, rim.getZ()), rimMat.defaultBlockState());
            setIceSafe(level, rim, (random.nextFloat() < 0.55F ? pal.ice : pal.frostSlate).defaultBlockState());
            extendFoundationSkirt(level, rim.getX(), Math.min(rim.getY(), waterY), rim.getZ(), 5,
                    pal.frostSlate.defaultBlockState());
            // Outer ice transition lip
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos outer = rim.relative(d);
                if (isSolidHost(level, outer) && canWriteAndAir(level, outer.above())
                        && FeatureHelper.smoothNoise2D(outer.getX() * 0.25, outer.getZ() * 0.25, seed + 613L) > -0.15) {
                    setIceSafe(level, outer, (random.nextFloat() < 0.40F ? pal.packedIce : pal.ice).defaultBlockState());
                }
            }
        }

        // Carve recessed boiling water + 1–3 submerged magma/fumarole hot spots
        int hotSpots = 1 + random.nextInt(3);
        for (int i = 0; i < poolCols.size(); i++) {
            BlockPos col = poolCols.get(i);
            BlockPos waterPos = new BlockPos(col.getX(), waterY, col.getZ());
            // Carve open headroom above water level
            for (int y = waterY + 1; y <= col.getY() + 1; y++) {
                BlockPos above = new BlockPos(col.getX(), y, col.getZ());
                if (FeatureHelper.isInsideWriteBounds(level, above)) {
                    setIceSafe(level, above, Blocks.AIR.defaultBlockState());
                }
            }
            setIceSafe(level, waterPos, pal.boilingWater.defaultBlockState());
            Block floorMat;
            if (i < hotSpots) {
                floorMat = (i == 0 && random.nextFloat() < 0.50F) ? pal.fumarole : pal.magma;
            } else {
                floorMat = random.nextFloat() < 0.65F ? pal.frostSlate : pal.volcanicSlate;
            }
            setIceSafe(level, waterPos.below(), floorMat.defaultBlockState());
            extendFoundationSkirt(level, waterPos.getX(), waterY - 1, waterPos.getZ(), 4,
                    pal.frostSlate.defaultBlockState());
        }
        return true;
    }

    /**
     * Landform 4a: Hollow, crusty 5–9 block {@code packed_thermal_ice} / {@code thermal_ice}
     * pressurized steam blowhole chimney with {@code krasyrum_magma} and {@code fumarole}
     * strictly recessed inside the hollow lower throat (never exposed on the outer cap/rim).
     */
    private boolean placeSteamBlowhole(
            WorldGenLevel level, BlockPos floor, RandomSource random, Palette pal
    ) {
        int height = 5 + random.nextInt(5); // 5–9 blocks tall for a deep recessed throat
        // Ensure open headroom directly above chimney
        for (int y = 1; y <= height + 2; y++) {
            if (!canWriteAndAir(level, floor.above(y))) {
                return false;
            }
        }
        // Build solid base apron + downward foundation skirts (3x3 footprint)
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 2.25) {
                    continue;
                }
                BlockPos base = floor.offset(dx, 0, dz);
                if (!FeatureHelper.isInsideWriteBounds(level, base)) {
                    return false;
                }
                if (d <= 1.6) {
                    Block mat = d < 0.5 ? pal.magma : (random.nextFloat() < 0.65F ? pal.packedIce : pal.ice);
                    setIceSafe(level, base, mat.defaultBlockState());
                    extendFoundationSkirt(level, base.getX(), base.getY(), base.getZ(), 6,
                            pal.packedIce.defaultBlockState());
                } else if (isSolidHost(level, base)) {
                    setIceSafe(level, base, pal.ice.defaultBlockState());
                }
            }
        }

        // Recessed fumarole core at floor+1 (magma stays strictly below it at floor)
        setIceSafe(level, floor.above(), pal.fumarole.defaultBlockState());

        // Hollow tapered crusty chimney walls built strictly from packed_thermal_ice & thermal_ice
        int buttressTop = Math.max(2, (height * 3) / 5);
        for (int h = 1; h <= height; h++) {
            boolean topRim = (h == height);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos wall = floor.above(h).relative(d);
                if (!FeatureHelper.isInsideWriteBounds(level, wall)) {
                    continue;
                }
                // Keep uneven jagged rim notches at the very top (never exposing magma)
                if (topRim && random.nextFloat() < 0.35F) {
                    continue;
                }
                Block mat;
                if (topRim) {
                    mat = random.nextFloat() < 0.68F ? pal.ice : pal.packedIce;
                } else if (h <= 2) {
                    mat = pal.packedIce;
                } else {
                    mat = random.nextFloat() < 0.58F ? pal.packedIce : pal.ice;
                }
                setIceSafe(level, wall, mat.defaultBlockState());

                // Close diagonal corner gaps along the lower chimney body so it reads as a tapered cone
                if (h <= buttressTop) {
                    BlockPos buttress = wall.relative(d.getClockWise());
                    if (FeatureHelper.isInsideWriteBounds(level, buttress) && (h <= 2 || random.nextFloat() < 0.65F)) {
                        setIceSafe(level, buttress, (h <= 2 ? pal.packedIce : pal.ice).defaultBlockState());
                        if (h == 1) {
                            extendFoundationSkirt(level, buttress.getX(), buttress.getY(), buttress.getZ(), 6,
                                    pal.packedIce.defaultBlockState());
                        }
                    }
                }

                // Re-crystallized rim clusters on upper blowhole flank
                if (h >= height - 2 && random.nextFloat() < 0.32F) {
                    placeCrystal(level, wall.relative(d), d, pal.smallCrystal);
                }
            }
            // Keep vent bore completely hollow above the fumarole core so steam blasts straight upward
            if (h >= 2) {
                setIceSafe(level, floor.above(h), Blocks.AIR.defaultBlockState());
            }
        }
        return true;
    }

    /**
     * Landform 5: Massive curved, tooth-like freestanding Ice VII stalagmite ("Pressure Fang")
     * with 4 weighted size tiers, strict freestanding ceiling clearance ({@code >= height + 6}),
     * quadratic spine bend, elliptical ridged cross-section, solid downward skirts, upward
     * {@code thermal_ice_spike} apex, and occasional angled secondary base tooth spurs.
     */
    private boolean placePressureFangStalagmite(
            WorldGenLevel level, BlockPos floor, BlockPos ceiling, long seed, RandomSource random, Palette pal
    ) {
        FangTier tier = FangTier.roll(random);
        int targetH = tier.minH + random.nextInt(tier.maxH - tier.minH + 1);
        double baseRad = tier.minR + random.nextDouble() * (tier.maxR - tier.minR);
        double leanDist = tier.minLean + random.nextDouble() * (tier.maxLean - tier.minLean);
        double bendAngle = random.nextDouble() * Mth.TWO_PI;
        double dirX = Math.cos(bendAngle);
        double dirZ = Math.sin(bendAngle);
        double perpX = -dirZ;
        double perpZ = dirX;
        double flutePhase = random.nextDouble() * Mth.TWO_PI;

        // Clamp lean distance so the curved apex stays cleanly inside write bounds
        while (leanDist > 1.0) {
            BlockPos testApex = floor.offset(
                    (int) Math.round(dirX * leanDist),
                    1,
                    (int) Math.round(dirZ * leanDist)
            );
            if (FeatureHelper.isInsideWriteBounds(level, testApex) && isInCryoCavern(level, testApex)) {
                break;
            }
            leanDist -= 0.75;
        }
        if (leanDist < 1.2) {
            return false;
        }

        // Strict freestanding clearance check at both center floor and curved apex projection
        int apexX = floor.getX() + (int) Math.round(dirX * leanDist);
        int apexZ = floor.getZ() + (int) Math.round(dirZ * leanDist);
        BlockPos apexCeil = CaveFeatureHelper.findCaveCeiling(level, apexX, floor.getY() + 2, apexZ, 52);
        int safeCeilingY = ceiling.getY();
        if (apexCeil != null) {
            safeCeilingY = Math.min(safeCeilingY, apexCeil.getY());
        }
        int cavernHeight = safeCeilingY - floor.getY();
        int height = Math.min(targetH, cavernHeight - 6);
        if (height < 10) {
            return false;
        }

        // Place main curved tooth fang (no vertical spike cap — tapers to a sculpted 1-block apex)
        BlockPos mainApex = buildCurvedTooth(
                level, floor, height, baseRad, leanDist, dirX, dirZ, perpX, perpZ,
                flutePhase, seed, random, pal, true
        );
        if (mainApex == null) {
            return false;
        }

        // Occasional 1–2 smaller angled secondary tooth spurs sprouting off the flared lower base
        int spurs = random.nextFloat() < 0.75F ? (1 + (tier != FangTier.SMALL && random.nextFloat() < 0.48F ? 1 : 0)) : 0;
        for (int s = 0; s < spurs; s++) {
            double sideSign = (s == 0 ? (random.nextBoolean() ? 1.0 : -1.0) : -1.0);
            double spurAngle = bendAngle + sideSign * (1.2 + random.nextDouble() * 1.1);
            double sdx = Math.cos(spurAngle);
            double sdz = Math.sin(spurAngle);
            double spx = -sdz;
            double spz = sdx;
            int spurOffDist = Math.max(1, (int) Math.round(baseRad * 0.62));
            BlockPos spurBase = floor.offset((int) Math.round(sdx * spurOffDist), 0, (int) Math.round(sdz * spurOffDist));
            if (!FeatureHelper.isInsideWriteBounds(level, spurBase)) {
                continue;
            }
            BlockPos spurGround = CaveFeatureHelper.findCaveFloor(level, spurBase.getX(), floor.getY() + 3, spurBase.getZ(), 7);
            if (spurGround == null || !isInCryoCavern(level, spurGround) || !isSolidHost(level, spurGround)) {
                spurGround = spurBase;
            }
            int spurH = 4 + random.nextInt(5); // 4–8 blocks tall
            double spurR = 1.2 + random.nextDouble() * 0.7;
            double spurLean = Math.min(spurH * 0.36, 1.0 + random.nextDouble() * 1.2);
            buildCurvedTooth(
                    level, spurGround, Math.min(spurH, Math.max(4, height - 4)),
                    spurR, spurLean, sdx, sdz, spx, spz,
                    flutePhase + s * 1.9, seed + 131L + s * 41L, random, pal, false
            );
        }

        return true;
    }

    private BlockPos buildCurvedTooth(
            WorldGenLevel level,
            BlockPos basePos,
            int height,
            double baseRad,
            double leanDist,
            double dirX, double dirZ,
            double perpX, double perpZ,
            double flutePhase,
            long seed,
            RandomSource random,
            Palette pal,
            boolean addCrystals
    ) {
        // Cap horizontal curvature so |dx/dy| + |dz/dy| never outruns the local radius or disconnects into beads
        double safeLean = Math.min(leanDist, height * 0.38);
        BlockPos apex = basePos;
        BlockPos prevCenter = null;

        // Sub-block interpolation (3 steps per Y-level) guarantees a continuous sculpted spine
        final int subSteps = 3;
        int totalSamples = height * subSteps;
        for (int sample = 0; sample <= totalSamples; sample++) {
            double yFloat = (double) sample / (double) subSteps;
            double t = yFloat / (double) Math.max(1, height);
            double offset = safeLean * t * t; // Quadratic parabolic bend
            int cx = basePos.getX() + (int) Math.round(dirX * offset);
            int cz = basePos.getZ() + (int) Math.round(dirZ * offset);
            int cy = basePos.getY() + (int) Math.floor(yFloat + 0.001);

            BlockPos center = new BlockPos(cx, cy, cz);
            if (!FeatureHelper.isInsideWriteBounds(level, center)) {
                break;
            }

            // Enforce continuous 6-connected voxel bridge if consecutive spine samples step diagonally
            if (prevCenter != null && center.distManhattan(prevCenter) > 1) {
                BlockPos bridge = (center.getX() != prevCenter.getX())
                        ? new BlockPos(center.getX(), prevCenter.getY(), prevCenter.getZ())
                        : new BlockPos(prevCenter.getX(), prevCenter.getY(), center.getZ());
                if (FeatureHelper.isInsideWriteBounds(level, bridge)) {
                    BlockState bs = level.getBlockState(bridge);
                    if (bs.isAir() || bs.is(pal.ice) || bs.is(pal.packedIce) || bs.is(pal.pressurizedIce)) {
                        setIceSafe(level, bridge, (t > 0.72 ? pal.ice : pal.packedIce).defaultBlockState());
                    }
                }
            }

            // Concave flared base tapering cleanly to a sculpted 1-block apex (NO vertical spike block!)
            double profile = 0.55 + (baseRad - 0.55) * Math.pow(1.0 - t, 1.35);
            if (sample == totalSamples) {
                setIceSafe(level, center, pal.ice.defaultBlockState());
                apex = center;
                break;
            }

            double radAlong = profile * 1.18;
            double radPerp = profile * 0.84;
            int rBound = Math.max(1, (int) Math.ceil(radAlong + 0.6));
            boolean isBaseRow = (cy == basePos.getY());
            boolean isPrimarySlice = (sample % subSteps == 0);

            for (int dx = -rBound; dx <= rBound; dx++) {
                for (int dz = -rBound; dz <= rBound; dz++) {
                    double projAlong = dx * dirX + dz * dirZ;
                    double projPerp = dx * perpX + dz * perpZ;
                    double theta = Math.atan2(projPerp, projAlong);
                    double flute = 1.0 + (0.14 + 0.14 * (1.0 - t)) * Math.cos(3.0 * theta + flutePhase)
                            + 0.08 * Math.cos(2.0 * theta);
                    double norm = Math.sqrt(
                            (projAlong * projAlong) / Math.max(0.25, radAlong * radAlong)
                                    + (projPerp * projPerp) / Math.max(0.25, radPerp * radPerp)
                    ) / flute;
                    if (norm > 1.0) {
                        continue;
                    }
                    BlockPos p = new BlockPos(cx + dx, cy, cz + dz);
                    if (!FeatureHelper.isInsideWriteBounds(level, p)) {
                        continue;
                    }
                    BlockState cur = level.getBlockState(p);
                    if (!isBaseRow && !cur.isAir() && !cur.is(pal.ice) && !cur.is(pal.packedIce) && !cur.is(pal.pressurizedIce)) {
                        continue;
                    }

                    // Stratified tooth materials: glowing pressurized core -> packed shaft -> translucent thermal_ice edge
                    double seam = FeatureHelper.smoothNoise2D(p.getX() * 0.22 + cy * 0.10, p.getZ() * 0.22, seed + 709L);
                    Block mat;
                    if (norm < 0.40 && t < 0.82 || (seam > 0.44 && norm < 0.68 && t < 0.72)) {
                        mat = pal.pressurizedIce;
                    } else if (norm < 0.74 && t < 0.88) {
                        mat = pal.packedIce;
                    } else {
                        mat = pal.ice;
                    }
                    setIceSafe(level, p, mat.defaultBlockState());

                    // Solid downward foundation skirt under the entire flared base footprint
                    if (isBaseRow && isPrimarySlice) {
                        extendFoundationSkirt(level, p.getX(), p.getY(), p.getZ(), 8,
                                (norm < 0.65 ? pal.packedIce : pal.ice).defaultBlockState());
                    }

                    // Occasional flank-mounted crystals near lower tooth ridges
                    if (addCrystals && isPrimarySlice && !isBaseRow && t >= 0.06 && t <= 0.48
                            && norm >= 0.76 && random.nextFloat() < 0.065F) {
                        Direction outDir = Math.abs(dx) >= Math.abs(dz)
                                ? (dx >= 0 ? Direction.EAST : Direction.WEST)
                                : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
                        placeCrystal(level, p.relative(outDir), outDir,
                                random.nextFloat() < 0.45F ? pal.crystal : pal.smallCrystal);
                    }
                }
            }
            prevCenter = center;
            apex = center;
        }

        // Also sculpt a clean 1-block tapered tip with no vertical spike attached
        return apex;
    }

    /**
     * Landform 4b: Recessed winding {@code krasyrum_magma} thermal-shock fracture channel
     * bordered directly by {@code #krasyrum:thermal_ice} so players can naturally perform
     * Stage 1 Thermal Shock inside the cavern.
     */
    private boolean placeThermalShockFissure(
            WorldGenLevel level, BlockPos floor, RandomSource random, Palette pal
    ) {
        double angle = random.nextDouble() * Mth.TWO_PI;
        double dx = Math.cos(angle);
        double dz = Math.sin(angle);
        int length = 5 + random.nextInt(5); // 5–9 blocks
        boolean any = false;

        for (int step = 0; step < length; step++) {
            double wobble = Math.sin(step * 0.9) * 0.7;
            int wx = floor.getX() + (int) Math.round(dx * step - dz * wobble);
            int wz = floor.getZ() + (int) Math.round(dz * step + dx * wobble);
            BlockPos col = CaveFeatureHelper.findCaveFloor(level, wx, floor.getY() + 2, wz, 5);
            if (col == null || !isInCryoCavern(level, col) || !isSolidHost(level, col)
                    || !hasSolidSurroundingFloor(level, col)) {
                continue;
            }
            if (!FeatureHelper.isInsideWriteBounds(level, col.below())) {
                continue;
            }
            // Place glowing magma core flush in the floor (1 block deep, bordered directly by thermal ice!)
            setIceSafe(level, col, pal.magma.defaultBlockState());
            setIceSafe(level, col.below(), pal.volcanicSlate.defaultBlockState());
            if (random.nextFloat() < 0.25F && canWriteAndAir(level, col.above())) {
                setIceSafe(level, col.above(), pal.fumarole.defaultBlockState());
            }
            // Border directly with #krasyrum:thermal_ice on both sides for instant Stage 1 Thermal Shock
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos side = col.relative(d);
                if (isSolidHost(level, side) && !level.getBlockState(side).is(pal.magma)) {
                    float r = random.nextFloat();
                    Block border = r < 0.22F ? pal.pressurizedIce : (r < 0.62F ? pal.packedIce : pal.ice);
                    setIceSafe(level, side, border.defaultBlockState());
                    if (border == pal.pressurizedIce && random.nextFloat() < 0.30F) {
                        placeCrystal(level, side.above(), Direction.UP, pal.smallCrystal);
                    }
                }
            }
            any = true;
        }
        return any;
    }
}
