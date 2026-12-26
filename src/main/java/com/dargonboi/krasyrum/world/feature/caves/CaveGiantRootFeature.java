package com.dargonboi.krasyrum.world.feature.caves;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.BarkShelfFungusBlock;
import com.dargonboi.krasyrum.block.HollowRootBushBlock;
import com.dargonboi.krasyrum.block.ModBlocks;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Overhauls {@code root_bound_hollows} into a warm, overgrown subterranean giant-root rhizosphere:
 * <ul>
 *   <li>Massive arching &amp; burrowing serpentine floor roots (14–28 blocks, sub-stepped, crowned with bushes/tendrils)</li>
 *   <li>Cathedral braided buttress taproots (flared roof crown, 3–5 sprawling legs, walkable {@code amber_polypore} shelves)</li>
 *   <li>Ceiling root knots, dense {@code amber_sap_tendril} curtains (3–14 blocks), &amp; curved aerial root bridges</li>
 *   <li>Overgrown {@code hollow_root_bush} thickets &amp; rare 100%-enclosed recessed root-cradle seepage pools</li>
 * </ul>
 * Removes all old 1-block-wide straight stumps, stone spikes, and broken single-block strings.
 * Every offset read/write and biome lookup is strictly guarded by
 * {@link FeatureHelper#isInsideWriteBounds} and {@link FeatureHelper#isSafeBiomeRead}.
 */
public class CaveGiantRootFeature extends Feature<NoneFeatureConfiguration> {

    private static final int ROOT_MIN_Y = -114;
    private static final int ROOT_MAX_Y = 48;

    private static final ResourceKey<Biome> ROOT_HOLLOW_BIOME = ResourceKey.create(
            Registries.BIOME,
            Identifier.fromNamespaceAndPath(Krasyrum.MODID, "root_bound_hollows")
    );

    public CaveGiantRootFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private record Palette(
            Block log,
            Block sapRoot,
            Block rootSoil,
            Block loam,
            Block moss,
            Block mossCarpet,
            Block bush,
            Block fern,
            Block duskCap,
            Block polyporeCap,
            Block polyporeGills,
            Block shelfFungus,
            Block tendrilHead,
            Block tendrilBody,
            Block slate
    ) {
        Block barkAt(double sapNoise) {
            // Sparse ~10-15% glowing amber sap crevice veins (no big orange stripes!)
            return sapNoise > 0.56 ? sapRoot : log;
        }
    }

    /**
     * Smooth pseudo-3D noise combining two orthogonal quintic 2D slices so amber sap
     * veins cluster organically along curved root joints and inner bark creases.
     */
    private static double smoothNoise3D(double x, double y, double z, long seed) {
        double a = FeatureHelper.smoothNoise2D(x, z + y * 0.65, seed);
        double b = FeatureHelper.smoothNoise2D(x * 0.75 + y * 0.9, z * 0.75 - y * 0.4, seed + 97L);
        return (a + b) * 0.5;
    }

    private static boolean isCurveFullyInBounds(
            WorldGenLevel level, BlockPos start, BlockPos end, double archHeight,
            double maxRad, double perpX, double perpZ, double maxWobble, double wobblePhase
    ) {
        int pad = (int) Math.ceil(maxRad) + 1;
        for (int i = 0; i <= 8; i++) {
            double t = (double) i / 8.0;
            double wob = maxWobble * Math.sin(t * Math.PI * 2.0 + wobblePhase) * Math.sin(t * Math.PI);
            int cx = (int) Math.round(Mth.lerp(t, start.getX(), end.getX()) + perpX * wob);
            int cz = (int) Math.round(Mth.lerp(t, start.getZ(), end.getZ()) + perpZ * wob);
            int cy = (int) Math.round(Mth.lerp(t, start.getY(), end.getY()) + Math.sin(t * Math.PI) * archHeight);
            if (cy - pad < ROOT_MIN_Y - 8 || cy + pad > ROOT_MAX_Y + 8) {
                return false;
            }
            if (!FeatureHelper.isInsideWriteBounds(level, new BlockPos(cx - pad, cy, cz - pad))
                    || !FeatureHelper.isInsideWriteBounds(level, new BlockPos(cx + pad, cy, cz + pad))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isInRootHollow(WorldGenLevel level, BlockPos pos) {
        return FeatureHelper.isSafeBiomeRead(level, pos) && level.getBiome(pos).is(ROOT_HOLLOW_BIOME);
    }

    private static boolean canWriteAir(WorldGenLevel level, BlockPos pos) {
        return FeatureHelper.isInsideWriteBounds(level, pos)
                && level.getBlockState(pos).isAir()
                && level.getBlockState(pos).getFluidState().isEmpty();
    }

    private static boolean isSolidHost(WorldGenLevel level, BlockPos pos) {
        if (!FeatureHelper.isInsideWriteBounds(level, pos)) return false;
        BlockState st = level.getBlockState(pos);
        return !st.isAir() && st.getFluidState().isEmpty() && !st.is(Blocks.BEDROCK) && st.isSolid();
    }

    private static boolean hasSolidCeilingAnchor(WorldGenLevel level, BlockPos ceiling) {
        return isInRootHollow(level, ceiling)
                && FeatureHelper.isInsideWriteBounds(level, ceiling.above())
                && level.getBlockState(ceiling).isFaceSturdy(level, ceiling, Direction.DOWN)
                && level.getBlockState(ceiling.above()).isFaceSturdy(level, ceiling.above(), Direction.DOWN);
    }

    private static boolean hasSolidFloorAnchor(WorldGenLevel level, BlockPos floor) {
        return isInRootHollow(level, floor)
                && FeatureHelper.isInsideWriteBounds(level, floor.below())
                && level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                && level.getBlockState(floor.below()).isSolid();
    }

    private static void setSafe(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (pos.getY() >= ROOT_MIN_Y - 12
                && pos.getY() <= ROOT_MAX_Y + 12
                && FeatureHelper.isInsideWriteBounds(level, pos)) {
            BlockState existing = level.getBlockState(pos);
            if (!existing.is(Blocks.BEDROCK)) {
                level.setBlock(pos, state, 2);
            }
        }
    }

    private static void extendFoundationSkirt(WorldGenLevel level, int x, int startY, int z, int maxDepth, BlockState skirt) {
        for (int d = 1; d <= maxDepth; d++) {
            BlockPos below = new BlockPos(x, startY - d, z);
            if (!FeatureHelper.isInsideWriteBounds(level, below)) break;
            BlockState st = level.getBlockState(below);
            if (st.is(Blocks.BEDROCK)) break;
            if (st.isAir() || !st.isSolid() || !st.getFluidState().isEmpty()) {
                setSafe(level, below, skirt);
            } else {
                break;
            }
        }
    }

    private static void placeTendrilStrand(WorldGenLevel level, BlockPos startAir, int maxLen, Palette pal) {
        if (!FeatureHelper.isInsideWriteBounds(level, startAir.above())
                || !level.getBlockState(startAir.above()).isFaceSturdy(level, startAir.above(), Direction.DOWN)) {
            return;
        }
        int len = 0;
        for (int i = 0; i < maxLen; i++) {
            if (!canWriteAir(level, startAir.below(i))) break;
            len++;
        }
        for (int i = 0; i < len; i++) {
            setSafe(level, startAir.below(i), (i == len - 1 ? pal.tendrilHead : pal.tendrilBody).defaultBlockState());
        }
    }

    private static void placeShelfIfValid(WorldGenLevel level, BlockPos airPos, Direction facing, Palette pal) {
        if (!canWriteAir(level, airPos)) return;
        BlockPos supportPos = airPos.relative(facing.getOpposite());
        if (!FeatureHelper.isInsideWriteBounds(level, supportPos)) return;
        BlockState sup = level.getBlockState(supportPos);
        if ((sup.is(pal.log) || sup.is(pal.sapRoot)) && sup.isFaceSturdy(level, supportPos, facing)) {
            setSafe(level, airPos, pal.shelfFungus.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, facing));
        }
    }

    private static void placeBushIfValid(WorldGenLevel level, BlockPos airPos, Palette pal) {
        if (!canWriteAir(level, airPos)) return;
        BlockPos below = airPos.below();
        if (!FeatureHelper.isInsideWriteBounds(level, below)) return;
        BlockState ground = level.getBlockState(below);
        if (HollowRootBushBlock.isValidSubstrate(ground) && ground.isFaceSturdy(level, below, Direction.UP)) {
            setSafe(level, airPos, pal.bush.defaultBlockState());
        }
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (origin.getY() > ROOT_MAX_Y || origin.getY() < ROOT_MIN_Y) {
            return false;
        }
        if (!isInRootHollow(level, origin) || !canWriteAir(level, origin)) {
            return false;
        }

        Palette pal = new Palette(
                Krasyrum.BLOCKMAP.get("darkwood_wood").get(),
                Krasyrum.BLOCKMAP.get("amber_sap_root").get(),
                Krasyrum.BLOCKMAP.get("mycelial_root_soil").get(),
                Krasyrum.BLOCKMAP.get("crimson_forest_loam").get(),
                Krasyrum.BLOCKMAP.get("karst_moss").get(),
                Krasyrum.BLOCKMAP.get("karst_moss_carpet").get(),
                Krasyrum.BLOCKMAP.get("hollow_root_bush").get(),
                Krasyrum.BLOCKMAP.get("karst_fern").get(),
                Krasyrum.BLOCKMAP.get("dusk_cap").get(),
                Krasyrum.BLOCKMAP.get("amber_polypore_cap").get(),
                Krasyrum.BLOCKMAP.get("amber_polypore_gills").get(),
                Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get(),
                ModBlocks.AMBER_SAP_TENDRIL.get(),
                ModBlocks.AMBER_SAP_TENDRIL_PLANT.get(),
                Krasyrum.BLOCKMAP.get("volcanic_slate").get()
        );

        long seed = level.getSeed() ^ 0x524F4F54484F4CL; // "ROOTHOL"
        BlockPos floor = CaveFeatureHelper.findCaveFloor(level, origin.getX(), origin.getY(), origin.getZ(), 32);
        BlockPos ceiling = CaveFeatureHelper.findCaveCeiling(level, origin.getX(), origin.getY(), origin.getZ(), 38);
        boolean placedAny = false;

        // Sweeping rhizosphere floor cladding, wall moss/bark & glowing amber_sap_tendril canopy
        if (clotheHollowSurfaces(level, origin, seed, random, pal)) {
            placedAny = true;
        }
        if (ceiling != null && hasSolidCeilingAnchor(level, ceiling)) {
            if (placeCeilingRootCanopy(level, ceiling, floor, seed, random, pal)) {
                placedAny = true;
            }
        }
        if (floor == null || !hasSolidFloorAnchor(level, floor)) {
            return placedAny;
        }

        float roll = random.nextFloat();
        if (roll < 0.30F) {
            if (placeArchingFloorRoot(level, floor, seed, random, pal)) {
                return true;
            }
        } else if (roll < 0.56F && ceiling != null && hasSolidCeilingAnchor(level, ceiling)) {
            int clearance = ceiling.getY() - floor.getY();
            if (clearance >= 10 && clearance <= 44) {
                if (placeCathedralButtressTaproot(level, floor, ceiling, seed, random, pal)) {
                    return true;
                }
            }
        } else if (roll < 0.72F && ceiling != null) {
            if (placeAerialRootBridge(level, floor, ceiling.getY() - floor.getY(), seed, random, pal)) {
                return true;
            }
        } else if (roll < 0.88F) {
            if (placeBushAndFungusThicket(level, floor, seed, random, pal)) {
                return true;
            }
        } else if (placeRootCradleSeepagePool(level, floor, seed, random, pal)) {
            return true;
        }

        // Fallback: always add an arching floor root or lush bush clump so hollows stay alive
        if (placeArchingFloorRoot(level, floor, seed, random, pal)) {
            placedAny = true;
        }
        return placedAny;
    }

    private boolean clotheHollowSurfaces(
            WorldGenLevel level, BlockPos origin, long seed, RandomSource random, Palette pal
    ) {
        boolean any = false;
        int radius = 3 + random.nextInt(3);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius + 1) continue;
                int wx = origin.getX() + dx;
                int wz = origin.getZ() + dz;
                double soilN = FeatureHelper.smoothNoise2D(wx * 0.08, wz * 0.08, seed + 17L);
                double mossN = FeatureHelper.smoothNoise2D(wx * 0.14 + 4.0, wz * 0.14 - 3.0, seed + 61L);

                BlockPos f = CaveFeatureHelper.findCaveFloor(level, wx, origin.getY(), wz, 26);
                if (f != null && isInRootHollow(level, f) && isSolidHost(level, f)) {
                    // Restrict mycelial_root_soil to narrow snaking veins (~15-20% of floor)
                    if (Math.abs(soilN) < 0.13) {
                        setSafe(level, f, pal.rootSoil.defaultBlockState());
                        any = true;
                    } else if (mossN > 0.22) {
                        setSafe(level, f, pal.moss.defaultBlockState());
                        any = true;
                    } else if (soilN < -0.13) {
                        setSafe(level, f, pal.loam.defaultBlockState());
                        any = true;
                    }
                    if (mossN > 0.36 && random.nextFloat() < 0.22F && canWriteAir(level, f.above())) {
                        setSafe(level, f.above(), pal.mossCarpet.defaultBlockState());
                    } else if (Math.abs(soilN) < 0.13 && random.nextFloat() < 0.10F) {
                        placeBushIfValid(level, f.above(), pal);
                    }
                }
            }
        }

        // Clothe steep walls with gnarled root/moss patches
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos wallHit = null;
            for (int step = 1; step <= 10; step++) {
                BlockPos probe = origin.relative(dir, step);
                if (!FeatureHelper.isInsideWriteBounds(level, probe)) break;
                if (isSolidHost(level, probe)) {
                    wallHit = probe;
                    break;
                }
                if (!level.getBlockState(probe).isAir()) break;
            }
            if (wallHit == null || !isInRootHollow(level, wallHit)) continue;
            Direction outDir = dir.getOpposite();
            Direction perp = dir.getClockWise();
            for (int w = -2; w <= 2; w++) {
                int hSpan = 3 + random.nextInt(5);
                for (int yOff = -hSpan / 2; yOff <= hSpan / 2; yOff++) {
                    BlockPos wp = wallHit.relative(perp, w).offset(0, yOff, 0);
                    if (!isSolidHost(level, wp) || !isInRootHollow(level, wp)) continue;
                    double n = FeatureHelper.smoothNoise2D(wp.getX() * 0.20, wp.getY() * 0.18 + wp.getZ() * 0.20, seed + 149L);
                    Block mat = n > 0.38 ? pal.sapRoot : (n > 0.05 ? pal.log : pal.moss);
                    setSafe(level, wp, mat.defaultBlockState());
                    if ((mat == pal.log || mat == pal.sapRoot) && random.nextFloat() < 0.14F) {
                        placeShelfIfValid(level, wp.relative(outDir), outDir, pal);
                    }
                    any = true;
                }
            }
        }
        return any;
    }

    /**
     * Landform 1 (Hero): Massive arching &amp; burrowing serpentine floor root (14–28 blocks,
     * radius 1.3–2.8 tapering, sub-stepped so zero broken voxels), topped with {@code hollow_root_bush},
     * moss carpets, {@code bark_shelf_fungus}, and short hanging {@code amber_sap_tendril} fringes.
     */
    private boolean placeArchingFloorRoot(
            WorldGenLevel level, BlockPos startFloor, long seed, RandomSource random, Palette pal
    ) {
        int len = 14 + random.nextInt(15); // 14–28 blocks
        double baseRad = 1.3 + random.nextDouble() * 1.5; // 1.3–2.8
        double archHeight = 2.5 + random.nextDouble() * 4.5; // 2–7 blocks crawl-under loop
        double angle = random.nextDouble() * Mth.TWO_PI;
        double dirX = Math.cos(angle);
        double dirZ = Math.sin(angle);
        double perpX = -dirZ;
        double perpZ = dirX;
        double wobblePhase = random.nextDouble() * Mth.TWO_PI;

        int endX = startFloor.getX() + (int) Math.round(dirX * len);
        int endZ = startFloor.getZ() + (int) Math.round(dirZ * len);
        BlockPos endFloor = CaveFeatureHelper.findCaveFloor(level, endX, startFloor.getY() + 6, endZ, 14);
        // Pre-validate BOTH floor anchors exist & reject deep chasm drop-offs (> 8 blocks)
        if (endFloor == null || !hasSolidFloorAnchor(level, endFloor)
                || Math.abs(endFloor.getY() - startFloor.getY()) > 8) {
            return false;
        }
        // Pre-validate entire bounding curve + radius stays strictly inside write bounds (no half-sliced arches!)
        if (!isCurveFullyInBounds(level, startFloor, endFloor, archHeight, baseRad, perpX, perpZ, 1.6, wobblePhase)) {
            return false;
        }

        int steps = len * 3; // sub-block continuous interpolation
        List<BlockPos> topSpots = new ArrayList<>();
        List<BlockPos> underSpots = new ArrayList<>();
        boolean any = false;

        for (int s = 0; s <= steps; s++) {
            double t = (double) s / (double) steps;
            double wobble = Math.sin(t * Math.PI * 2.0 + wobblePhase) * 1.6 * Math.sin(t * Math.PI);
            double fx = Mth.lerp(t, startFloor.getX(), endFloor.getX()) + perpX * wobble;
            double fz = Mth.lerp(t, startFloor.getZ(), endFloor.getZ()) + perpZ * wobble;
            // Bury endpoints 2 blocks into solid floor so zero root legs ever hover
            double fy = Mth.lerp(t, startFloor.getY() - 1.5, endFloor.getY() - 1.5) + Math.sin(t * Math.PI) * (archHeight + 1.0);
            double rad = Math.max(0.85, baseRad * (1.0 - 0.42 * Math.sin(t * Math.PI * 0.85)));
            int rB = (int) Math.ceil(rad + 0.5);

            int cx = (int) Math.round(fx);
            int cy = (int) Math.round(fy);
            int cz = (int) Math.round(fz);
            if (!FeatureHelper.isInsideWriteBounds(level, new BlockPos(cx, cy, cz))) continue;

            for (int ox = -rB; ox <= rB; ox++) {
                for (int oy = -rB; oy <= rB; oy++) {
                    for (int oz = -rB; oz <= rB; oz++) {
                        double dist = Math.sqrt(ox * ox + oy * oy + oz * oz);
                        if (dist > rad + 0.15) continue;
                        BlockPos p = new BlockPos(cx + ox, cy + oy, cz + oz);
                        if (!FeatureHelper.isInsideWriteBounds(level, p)) continue;
                        double sapN = smoothNoise3D(p.getX() * 0.24, p.getY() * 0.24, p.getZ() * 0.24, seed + 251L);
                        setSafe(level, p, pal.barkAt(sapN).defaultBlockState());
                        any = true;

                        if (s <= 6 || s >= steps - 6) {
                            extendFoundationSkirt(level, p.getX(), p.getY(), p.getZ(), 10, pal.log.defaultBlockState());
                        }
                    }
                }
            }

            if (s % 4 == 0 && t > 0.14 && t < 0.86) {
                topSpots.add(new BlockPos(cx, cy + rB, cz));
                underSpots.add(new BlockPos(cx, cy - rB, cz));
                // Occasional glowing shelf fungus clinging to arch flank
                if (random.nextFloat() < 0.45F) {
                    Direction side = random.nextBoolean()
                            ? (Math.abs(perpX) >= Math.abs(perpZ) ? (perpX > 0 ? Direction.EAST : Direction.WEST) : (perpZ > 0 ? Direction.SOUTH : Direction.NORTH))
                            : (Math.abs(perpX) >= Math.abs(perpZ) ? (perpX > 0 ? Direction.WEST : Direction.EAST) : (perpZ > 0 ? Direction.NORTH : Direction.SOUTH));
                    placeShelfIfValid(level, new BlockPos(cx, cy, cz).relative(side, rB), side, pal);
                }
            }
        }

        // Decorate top of arched root with hollow_root_bush & moss carpets
        for (BlockPos top : topSpots) {
            if (!FeatureHelper.isInsideWriteBounds(level, top)) continue;
            // Find actual top surface of root right here
            BlockPos cur = top;
            while (cur.getY() > startFloor.getY() - 2 && !isSolidHost(level, cur)) {
                cur = cur.below();
            }
            BlockPos above = cur.above();
            if (isSolidHost(level, cur) && canWriteAir(level, above)) {
                float r = random.nextFloat();
                if (r < 0.45F) {
                    placeBushIfValid(level, above, pal);
                } else if (r < 0.82F) {
                    setSafe(level, above, pal.mossCarpet.defaultBlockState());
                }
            }
        }

        // Hang short 1–4 block amber_sap_tendril fringes underneath the arch
        for (BlockPos under : underSpots) {
            if (!FeatureHelper.isInsideWriteBounds(level, under)) continue;
            BlockPos cur = under;
            while (cur.getY() < startFloor.getY() + (int) archHeight + 3 && !isSolidHost(level, cur)) {
                cur = cur.above();
            }
            if (isSolidHost(level, cur) && canWriteAir(level, cur.below()) && random.nextFloat() < 0.52F) {
                placeTendrilStrand(level, cur.below(), 1 + random.nextInt(4), pal);
            }
        }
        return any;
    }

    /**
     * Landform 2: Cathedral braided buttress taproot bridging floor to ceiling:
     * flared roof crown (3.5–5.5), braided mid-trunk (2.2–3.4) with walkable
     * {@code amber_polypore_cap} / {@code amber_polypore_gills} shelves, and 3–5 sprawling buttress legs.
     */
    private boolean placeCathedralButtressTaproot(
            WorldGenLevel level, BlockPos floor, BlockPos ceiling, long seed, RandomSource random, Palette pal
    ) {
        int span = ceiling.getY() - floor.getY();
        if (span < 10 || span > 44) return false;
        double crownRad = 3.5 + random.nextDouble() * 2.0; // 3.5–5.5
        double trunkRad = 2.2 + random.nextDouble() * 1.2; // 2.2–3.4
        int legCount = 3 + random.nextInt(3);              // 3–5 curved legs
        double phase = random.nextDouble() * Mth.TWO_PI;
        int legsTopY = floor.getY() + Math.max(4, Math.min(9, span / 3));
        int crownPad = (int) Math.ceil(crownRad) + 1;
        if (!FeatureHelper.isInsideWriteBounds(level, floor.offset(-crownPad, 0, -crownPad))
                || !FeatureHelper.isInsideWriteBounds(level, floor.offset(crownPad, 0, crownPad))) {
            return false;
        }

        // 1. Braided main trunk from legsTopY up into ceiling crown
        for (int y = legsTopY; y <= ceiling.getY() + 2; y++) {
            double norm = Mth.clamp((double) (y - legsTopY) / Math.max(1, ceiling.getY() - legsTopY), 0.0, 1.0);
            double rad = trunkRad + (crownRad - trunkRad) * Math.pow(norm, 2.0);
            double fluteAmp = 0.28 + 0.32 * norm;
            int rB = (int) Math.ceil(rad + fluteAmp + 0.6);
            boolean isDeep = y > ceiling.getY();

            for (int dx = -rB; dx <= rB; dx++) {
                for (int dz = -rB; dz <= rB; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    double theta = Math.atan2(dz, dx);
                    double effR = rad + fluteAmp * Math.cos(4.0 * theta + phase + y * 0.14);
                    if (dist > effR + 0.12) continue;
                    BlockPos p = new BlockPos(floor.getX() + dx, y, floor.getZ() + dz);
                    if (!FeatureHelper.isInsideWriteBounds(level, p)) continue;
                    BlockState cur = level.getBlockState(p);
                    if (isDeep && (cur.isAir() || cur.is(Blocks.BEDROCK))) continue;
                    double sapN = smoothNoise3D(p.getX() * 0.22, p.getY() * 0.20, p.getZ() * 0.22, seed + 347L);
                    setSafe(level, p, pal.barkAt(sapN).defaultBlockState());

                    // Hang amber_sap_tendrils from overhanging ceiling crown
                    if (!isDeep && norm >= 0.78 && effR - dist <= 0.75 && random.nextFloat() < 0.18F) {
                        placeTendrilStrand(level, p.below(), 3 + random.nextInt(9), pal);
                    }
                    // Sparse glowing bark_shelf_fungus along trunk
                    if (!isDeep && norm > 0.12 && norm < 0.75 && effR - dist <= 0.75 && random.nextFloat() < 0.06F) {
                        Direction out = Math.abs(dx) >= Math.abs(dz)
                                ? (dx >= 0 ? Direction.EAST : Direction.WEST)
                                : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
                        placeShelfIfValid(level, p.relative(out), out, pal);
                    }
                }
            }
        }

        // 2. Spiraling walkable giant amber_polypore_cap / amber_polypore_gills bracket shelves!
        int shelfCount = 2 + random.nextInt(3);
        double shelfAngle = random.nextDouble() * Mth.TWO_PI;
        for (int i = 0; i < shelfCount; i++) {
            int sy = legsTopY + 1 + (int) Math.round((span - (legsTopY - floor.getY()) - 4) * ((i + 0.5) / shelfCount));
            if (sy >= ceiling.getY() - 2) continue;
            double sx = Math.cos(shelfAngle + i * 2.1);
            double sz = Math.sin(shelfAngle + i * 2.1);
            int shelfR = 2 + random.nextInt(3); // radius 2–4 semicircular fan
            int anchorX = floor.getX() + (int) Math.round(sx * (trunkRad * 0.85));
            int anchorZ = floor.getZ() + (int) Math.round(sz * (trunkRad * 0.85));
            for (int ox = -shelfR; ox <= shelfR; ox++) {
                for (int oz = -shelfR; oz <= shelfR; oz++) {
                    double d = Math.hypot(ox, oz);
                    if (d > shelfR + 0.25) continue;
                    // Semicircular fan jutting outward from trunk
                    if (ox * sx + oz * sz < -0.4) continue;
                    BlockPos capPos = new BlockPos(anchorX + ox, sy, anchorZ + oz);
                    if (!FeatureHelper.isInsideWriteBounds(level, capPos)) continue;
                    setSafe(level, capPos, pal.polyporeCap.defaultBlockState());
                    if (d <= shelfR - 0.65 && FeatureHelper.isInsideWriteBounds(level, capPos.below())) {
                        setSafe(level, capPos.below(), pal.polyporeGills.defaultBlockState());
                    }
                }
            }
        }

        // 3. 3–5 sprawling curved buttress legs — pre-validate solid ground & bury 2–3 blocks deep!
        for (int l = 0; l < legCount; l++) {
            double la = phase + l * (Mth.TWO_PI / legCount) + (random.nextDouble() - 0.5) * 0.35;
            double reach = 4.2 + random.nextDouble() * 3.2;
            int endX = floor.getX() + (int) Math.round(Math.cos(la) * reach);
            int endZ = floor.getZ() + (int) Math.round(Math.sin(la) * reach);
            BlockPos legCheck = new BlockPos(endX, floor.getY(), endZ);
            if (!FeatureHelper.isInsideWriteBounds(level, legCheck)) continue;
            BlockPos legFloor = CaveFeatureHelper.findCaveFloor(level, endX, legsTopY, endZ, 18);
            if (legFloor == null || !hasSolidFloorAnchor(level, legFloor)
                    || Math.abs(legFloor.getY() - floor.getY()) > 8) {
                continue;
            }
            int legSteps = 20;
            for (int s = 0; s <= legSteps; s++) {
                double t = (double) s / (double) legSteps;
                double lx = Mth.lerp(t, floor.getX() + Math.cos(la) * (trunkRad * 0.5), legFloor.getX());
                double lz = Mth.lerp(t, floor.getZ() + Math.sin(la) * (trunkRad * 0.5), legFloor.getZ());
                // Bury foot 2 blocks deep into solid terrain
                double ly = Mth.lerp(Math.pow(t, 0.85), legsTopY + 1.5, legFloor.getY() - 2.0);
                double lr = Mth.lerp(t, 1.35, 1.15); // slight root flare at base
                int rB = (int) Math.ceil(lr + 0.3);
                int cx = (int) Math.round(lx);
                int cy = (int) Math.round(ly);
                int cz = (int) Math.round(lz);
                for (int ox = -rB; ox <= rB; ox++) {
                    for (int oy = -rB; oy <= rB; oy++) {
                        for (int oz = -rB; oz <= rB; oz++) {
                            if (ox * ox + oy * oy + oz * oz > lr * lr + 0.25) continue;
                            BlockPos p = new BlockPos(cx + ox, cy + oy, cz + oz);
                            if (!FeatureHelper.isInsideWriteBounds(level, p)) continue;
                            double sapN = smoothNoise3D(p.getX() * 0.24, p.getY() * 0.22, p.getZ() * 0.24, seed + 421L);
                            setSafe(level, p, pal.barkAt(sapN).defaultBlockState());
                            if (s >= legSteps - 5) {
                                extendFoundationSkirt(level, p.getX(), p.getY(), p.getZ(), 10, pal.log.defaultBlockState());
                            }
                        }
                    }
                }
            }
        }
        return true;
    }

    /**
     * Landform 3a: Ceiling root knots, thick tapering hanging root boughs (3–8 blocks, solid!),
     * and dense glowing {@code amber_sap_tendril} curtains (3–14 blocks).
     */
    private boolean placeCeilingRootCanopy(
            WorldGenLevel level, BlockPos ceiling, BlockPos floor, long seed, RandomSource random, Palette pal
    ) {
        boolean any = false;
        int clearance = floor != null ? Math.max(5, ceiling.getY() - floor.getY()) : 24;
        int clusters = 4 + random.nextInt(4);
        for (int i = 0; i < clusters; i++) {
            int ox = ceiling.getX() + random.nextInt(11) - 5;
            int oz = ceiling.getZ() + random.nextInt(11) - 5;
            BlockPos sc = CaveFeatureHelper.findCaveCeiling(level, ox, ceiling.getY() - 2, oz, 14);
            if (sc == null || !hasSolidCeilingAnchor(level, sc)) continue;

            float pick = random.nextFloat();
            if (pick < 0.34F) {
                // Monotonically tapering hanging root bough (3–8 blocks) finishing in a 1-block pointed tip
                int boughLen = Math.min(clearance - 3, 4 + random.nextInt(5));
                if (boughLen >= 4) {
                    BlockPos tip = sc;
                    for (int step = 1; step <= boughLen; step++) {
                        double t = (double) step / (double) boughLen;
                        // Smooth taper from radius 1.45 at ceiling -> single 1-block pointed tip (last 2 blocks)
                        double rad = t >= 0.72 ? 0.0 : (1.45 * (1.0 - t));
                        int rB = (int) Math.floor(rad + 0.2);
                        BlockPos c = sc.below(step);
                        if (!canWriteAir(level, c)) break;
                        for (int dx = -rB; dx <= rB; dx++) {
                            for (int dz = -rB; dz <= rB; dz++) {
                                if (rB >= 1 && Math.sqrt(dx * dx + dz * dz) > rad + 0.15) continue;
                                BlockPos bp = c.offset(dx, 0, dz);
                                if (canWriteAir(level, bp)) {
                                    double sapN = smoothNoise3D(bp.getX() * 0.25, bp.getY() * 0.25, bp.getZ() * 0.25, seed + 511L);
                                    setSafe(level, bp, pal.barkAt(sapN).defaultBlockState());
                                }
                            }
                        }
                        tip = c;
                    }
                    if (tip != sc && canWriteAir(level, tip.below())) {
                        placeTendrilStrand(level, tip.below(), Math.min(clearance - 2, 2 + random.nextInt(7)), pal);
                    }
                    any = true;
                }
            } else {
                // Dense glowing amber_sap_tendril curtain (3–14 blocks long)
                int len = Math.min(clearance - 2, 3 + random.nextInt(12));
                if (len >= 2) {
                    placeTendrilStrand(level, sc.below(), len, pal);
                    any = true;
                }
            }
        }
        return any;
    }

    /**
     * Landform 3b: Sweeping curved aerial root bridge (12–22 blocks span, radius 1.4–2.2,
     * solidly anchored at both ends, draped with {@code hollow_root_bush} &amp; {@code amber_sap_tendril}).
     */
    private boolean placeAerialRootBridge(
            WorldGenLevel level, BlockPos startFloor, int clearance, long seed, RandomSource random, Palette pal
    ) {
        if (clearance < 8) return false;
        int span = 12 + random.nextInt(11); // 12–22 blocks
        int archY = Math.min(clearance - 3, 5 + random.nextInt(7));
        double angle = random.nextDouble() * Mth.TWO_PI;
        double dx = Math.cos(angle);
        double dz = Math.sin(angle);
        BlockPos start = startFloor.above(Math.min(archY, 4));
        BlockPos end = start.offset((int) Math.round(dx * span), 0, (int) Math.round(dz * span));
        if (!FeatureHelper.isInsideWriteBounds(level, end)) return false;
        BlockPos endFloor = CaveFeatureHelper.findCaveFloor(level, end.getX(), end.getY() + 4, end.getZ(), 14);
        // Pre-validate BOTH floor anchors exist, no deep chasm (> 8 blocks), and full curve fits in bounds
        if (endFloor == null || !hasSolidFloorAnchor(level, endFloor)
                || Math.abs(endFloor.getY() - startFloor.getY()) > 8) {
            return false;
        }
        if (!isCurveFullyInBounds(level, startFloor, endFloor, archY, 1.85, 0.0, 0.0, 0.0, 0.0)) {
            return false;
        }

        int steps = span * 3;
        for (int s = 0; s <= steps; s++) {
            double t = (double) s / (double) steps;
            double bx = Mth.lerp(t, startFloor.getX(), endFloor.getX());
            double bz = Mth.lerp(t, startFloor.getZ(), endFloor.getZ());
            // Bury both bridge legs 2 blocks into solid floor
            double by = Mth.lerp(t, startFloor.getY() - 2.0, endFloor.getY() - 2.0) + Math.sin(t * Math.PI) * (archY + 1.5);
            double rad = 1.15 + 0.65 * Math.pow(Math.abs(t * 2.0 - 1.0), 1.4);
            int rB = (int) Math.ceil(rad + 0.4);
            int cx = (int) Math.round(bx);
            int cy = (int) Math.round(by);
            int cz = (int) Math.round(bz);
            if (!FeatureHelper.isInsideWriteBounds(level, new BlockPos(cx, cy, cz))) continue;
            for (int ox = -rB; ox <= rB; ox++) {
                for (int oy = -rB; oy <= rB; oy++) {
                    for (int oz = -rB; oz <= rB; oz++) {
                        if (ox * ox + oy * oy + oz * oz > rad * rad + 0.25) continue;
                        BlockPos p = new BlockPos(cx + ox, cy + oy, cz + oz);
                        if (!FeatureHelper.isInsideWriteBounds(level, p)) continue;
                        double sapN = smoothNoise3D(p.getX() * 0.22, p.getY() * 0.20, p.getZ() * 0.22, seed + 619L);
                        setSafe(level, p, pal.barkAt(sapN).defaultBlockState());
                        if (s <= 5 || s >= steps - 5) {
                            extendFoundationSkirt(level, p.getX(), p.getY(), p.getZ(), 10, pal.log.defaultBlockState());
                        }
                    }
                }
            }
            if (s % 5 == 0 && t > 0.15 && t < 0.85) {
                BlockPos top = new BlockPos(cx, cy + rB, cz);
                if (isSolidHost(level, top.below())) {
                    placeBushIfValid(level, top, pal);
                }
                if (random.nextFloat() < 0.60F) {
                    BlockPos und = new BlockPos(cx, cy - rB, cz);
                    if (isSolidHost(level, und.above())) {
                        placeTendrilStrand(level, und, 2 + random.nextInt(7), pal);
                    }
                }
            }
        }
        return true;
    }

    /**
     * Landform 4a: Organic bush &amp; glowing fungus thicket nestled in rich {@code mycelial_root_soil}.
     */
    private boolean placeBushAndFungusThicket(
            WorldGenLevel level, BlockPos floor, long seed, RandomSource random, Palette pal
    ) {
        int rad = 3 + random.nextInt(3);
        boolean any = false;
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > rad + 0.3) continue;
                BlockPos f = CaveFeatureHelper.findCaveFloor(level, floor.getX() + dx, floor.getY() + 3, floor.getZ() + dz, 7);
                if (f == null || !isInRootHollow(level, f) || !isSolidHost(level, f)) continue;
                double n = FeatureHelper.smoothNoise2D(f.getX() * 0.28, f.getZ() * 0.28, seed + 727L);
                setSafe(level, f, (n > 0.05 ? pal.rootSoil : (n > -0.25 ? pal.moss : pal.loam)).defaultBlockState());
                BlockPos above = f.above();
                if (canWriteAir(level, above)) {
                    float r = random.nextFloat();
                    if (r < 0.38F) {
                        placeBushIfValid(level, above, pal);
                    } else if (r < 0.56F) {
                        setSafe(level, above, pal.duskCap.defaultBlockState());
                    } else if (r < 0.72F) {
                        setSafe(level, above, pal.fern.defaultBlockState());
                    } else if (r < 0.86F) {
                        setSafe(level, above, pal.mossCarpet.defaultBlockState());
                    }
                    any = true;
                }
            }
        }
        return any;
    }

    /**
     * Landform 4b: Rare sheltered root-cradle seepage pool (100% recessed, 8-neighbor solid rim check,
     * ringed with moss, {@code hollow_root_bush}, and glowing fungi).
     */
    private boolean placeRootCradleSeepagePool(
            WorldGenLevel level, BlockPos floor, long seed, RandomSource random, Palette pal
    ) {
        int pr = 2 + random.nextInt(2);
        int minRimY = Integer.MAX_VALUE;
        List<BlockPos> pool = new ArrayList<>();
        List<BlockPos> rim = new ArrayList<>();
        for (int dx = -(pr + 1); dx <= pr + 1; dx++) {
            for (int dz = -(pr + 1); dz <= pr + 1; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > pr + 1.2) continue;
                BlockPos col = CaveFeatureHelper.findCaveFloor(level, floor.getX() + dx, floor.getY() + 2, floor.getZ() + dz, 5);
                if (col == null || !isInRootHollow(level, col) || !isSolidHost(level, col)) return false;
                if (!FeatureHelper.isInsideWriteBounds(level, col.below(2))) return false;
                if (d <= pr - 0.3) {
                    pool.add(col);
                } else {
                    rim.add(col);
                    minRimY = Math.min(minRimY, col.getY());
                }
            }
        }
        if (pool.size() < 4 || rim.isEmpty() || minRimY == Integer.MAX_VALUE) return false;
        int waterY = minRimY - 1;
        for (BlockPos wc : pool) {
            BlockPos wp = new BlockPos(wc.getX(), waterY, wc.getZ());
            if (!FeatureHelper.isInsideWriteBounds(level, wp) || !isSolidHost(level, wp.below())) return false;
            for (int ox = -1; ox <= 1; ox++) {
                for (int oz = -1; oz <= 1; oz++) {
                    if (ox == 0 && oz == 0) continue;
                    BlockPos nb = wp.offset(ox, 0, oz);
                    if (!FeatureHelper.isInsideWriteBounds(level, nb) || !isSolidHost(level, nb)) return false;
                }
            }
        }
        for (BlockPos rc : rim) {
            setSafe(level, new BlockPos(rc.getX(), waterY, rc.getZ()), pal.slate.defaultBlockState());
            setSafe(level, rc, (random.nextFloat() < 0.55F ? pal.moss : pal.rootSoil).defaultBlockState());
            extendFoundationSkirt(level, rc.getX(), Math.min(rc.getY(), waterY), rc.getZ(), 5, pal.slate.defaultBlockState());
            if (random.nextFloat() < 0.35F) {
                placeBushIfValid(level, rc.above(), pal);
            }
        }
        for (BlockPos wc : pool) {
            for (int y = waterY + 1; y <= wc.getY() + 1; y++) {
                setSafe(level, new BlockPos(wc.getX(), y, wc.getZ()), Blocks.AIR.defaultBlockState());
            }
            BlockPos wp = new BlockPos(wc.getX(), waterY, wc.getZ());
            setSafe(level, wp, Blocks.WATER.defaultBlockState());
            setSafe(level, wp.below(), (random.nextFloat() < 0.5F ? pal.rootSoil : pal.slate).defaultBlockState());
            extendFoundationSkirt(level, wp.getX(), waterY - 1, wp.getZ(), 4, pal.slate.defaultBlockState());
        }
        return true;
    }
}
