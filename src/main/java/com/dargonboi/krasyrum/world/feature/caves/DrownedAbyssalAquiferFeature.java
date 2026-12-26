package com.dargonboi.krasyrum.world.feature.caves;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.CaveSpikeBlock;
import com.dargonboi.krasyrum.block.FluidLoggedSupport;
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
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.List;

/**
 * Showstopper overhaul of {@code drowned_abyssal_aquifers} combining:
 * <ul>
 *   <li>Bright porous {@code mineral_tufa} floor/ceiling/wall seepage cladding studded with {@code bioluminescent_fan}</li>
 *   <li>Luminous terraced cenotes (recessed 100%-enclosed basins, stepped 2-level cascades, {@code abyssal_kelp}, submerged vents)</li>
 *   <li>Tall cliffside/ceiling waterfalls (10–28 blocks) with verified {@code mineral_tufa} plunge catch-pools</li>
 *   <li>Waitomo-style glowing ceiling vaults ({@code mineral_tufa}/slate stalactites + {@code abyssal_glow_vine} curtains)</li>
 *   <li>Monumental fluted hourglass columns &amp; sweeping natural flooded stone arches draped in glowing vines</li>
 * </ul>
 * Every offset read/write and biome lookup is strictly guarded by
 * {@link FeatureHelper#isInsideWriteBounds} and {@link FeatureHelper#isSafeBiomeRead}.
 */
public class DrownedAbyssalAquiferFeature extends Feature<NoneFeatureConfiguration> {

    private static final int AQUIFER_MIN_Y = -116;
    private static final int AQUIFER_MAX_Y = -44;

    private static final ResourceKey<Biome> AQUIFER_BIOME = ResourceKey.create(
            Registries.BIOME,
            Identifier.fromNamespaceAndPath(Krasyrum.MODID, "drowned_abyssal_aquifers")
    );

    public DrownedAbyssalAquiferFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private enum BasinTier {
        SMALL(3.5, 5.0, 2, 4, false),
        MEDIUM(6.0, 9.0, 3, 6, false),
        LARGE(9.0, 13.0, 4, 7, true),
        EXTRA_LARGE(13.0, 16.0, 5, 7, true);

        final double minR;
        final double maxR;
        final int minDepth;
        final int maxDepth;
        final boolean hasIslets;

        BasinTier(double minR, double maxR, int minDepth, int maxDepth, boolean hasIslets) {
            this.minR = minR;
            this.maxR = maxR;
            this.minDepth = minDepth;
            this.maxDepth = maxDepth;
            this.hasIslets = hasIslets;
        }

        static BasinTier roll(RandomSource random) {
            float r = random.nextFloat();
            if (r < 0.15F) return SMALL;        // ~15%
            if (r < 0.57F) return MEDIUM;       // ~42%
            if (r < 0.90F) return LARGE;        // ~33%
            return EXTRA_LARGE;                 // ~10%
        }
    }

    private record Palette(
            Block slate,
            Block karstSlate,
            Block cobble,
            Block tufa,
            Block mistTravertine,
            Block slateSpike,
            Block glowVineHead,
            Block glowVineBody,
            Block kelpHead,
            Block kelpBody,
            Block bioFan,
            Block fumarole,
            Block magma,
            Block seleniteBlock,
            Block seleniteCluster
    ) {
    }

    private static boolean isInAquifer(WorldGenLevel level, BlockPos pos) {
        return FeatureHelper.isSafeBiomeRead(level, pos) && level.getBiome(pos).is(AQUIFER_BIOME);
    }

    private static boolean canWriteAir(WorldGenLevel level, BlockPos pos) {
        return FeatureHelper.isInsideWriteBounds(level, pos)
                && level.getBlockState(pos).isAir()
                && level.getBlockState(pos).getFluidState().isEmpty();
    }

    private static boolean isSolidHost(WorldGenLevel level, BlockPos pos) {
        if (!FeatureHelper.isInsideWriteBounds(level, pos)) {
            return false;
        }
        BlockState st = level.getBlockState(pos);
        return !st.isAir() && st.getFluidState().isEmpty() && !st.is(Blocks.BEDROCK) && st.isSolid();
    }

    private static boolean hasSolidCeilingAnchor(WorldGenLevel level, BlockPos ceiling) {
        return isInAquifer(level, ceiling)
                && FeatureHelper.isInsideWriteBounds(level, ceiling.above())
                && level.getBlockState(ceiling).isFaceSturdy(level, ceiling, Direction.DOWN)
                && level.getBlockState(ceiling.above()).isFaceSturdy(level, ceiling.above(), Direction.DOWN);
    }

    private static boolean hasSolidFloorAnchor(WorldGenLevel level, BlockPos floor) {
        return isInAquifer(level, floor)
                && FeatureHelper.isInsideWriteBounds(level, floor.below())
                && level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                && level.getBlockState(floor.below()).isSolid();
    }

    private static void setSafe(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (pos.getY() >= AQUIFER_MIN_Y - 12
                && pos.getY() <= AQUIFER_MAX_Y + 42
                && FeatureHelper.isInsideWriteBounds(level, pos)) {
            BlockState existing = level.getBlockState(pos);
            if (!existing.is(Blocks.BEDROCK)) {
                level.setBlock(pos, state, 2);
            }
        }
    }

    private static void placeFanIfValid(WorldGenLevel level, BlockPos pos, Direction facing, boolean waterlogged, Palette pal) {
        if (!FeatureHelper.isInsideWriteBounds(level, pos)) {
            return;
        }
        BlockPos supportPos = pos.relative(facing.getOpposite());
        if (!FeatureHelper.isInsideWriteBounds(level, supportPos)) {
            return;
        }
        BlockState support = level.getBlockState(supportPos);
        if (!support.isFaceSturdy(level, supportPos, facing)) {
            return;
        }
        BlockState cur = level.getBlockState(pos);
        if (waterlogged ? cur.is(Blocks.WATER) : (cur.isAir() && cur.getFluidState().isEmpty())) {
            setSafe(level, pos, pal.bioFan.defaultBlockState()
                    .setValue(AmethystClusterBlock.FACING, facing)
                    .setValue(AmethystClusterBlock.WATERLOGGED, waterlogged));
        }
    }

    private static void extendFoundationSkirt(WorldGenLevel level, int x, int startY, int z, int maxDepth, BlockState skirt) {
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
                setSafe(level, below, skirt);
            } else {
                break;
            }
        }
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (origin.getY() > AQUIFER_MAX_Y || origin.getY() < AQUIFER_MIN_Y) {
            return false;
        }
        if (!isInAquifer(level, origin) || !canWriteAir(level, origin)) {
            return false;
        }

        Palette pal = new Palette(
                Krasyrum.BLOCKMAP.get("volcanic_slate").get(),
                Krasyrum.BLOCKMAP.get("karst_slate").get(),
                Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get(),
                Krasyrum.BLOCKMAP.get("mineral_tufa").get(),
                Krasyrum.BLOCKMAP.get("waterfall_mist_travertine").get(),
                Krasyrum.BLOCKMAP.get("slate_spike").get(),
                ModBlocks.ABYSSAL_GLOW_VINE.get(),
                ModBlocks.ABYSSAL_GLOW_VINE_PLANT.get(),
                ModBlocks.ABYSSAL_KELP.get(),
                ModBlocks.ABYSSAL_KELP_PLANT.get(),
                Krasyrum.BLOCKMAP.get("bioluminescent_fan").get(),
                Krasyrum.BLOCKMAP.get("fumarole").get(),
                Blocks.MAGMA_BLOCK,
                Krasyrum.BLOCKMAP.get("selenite_block").get(),
                Krasyrum.BLOCKMAP.get("selenite_cluster").get()
        );

        long seed = level.getSeed() ^ 0x41515549464552L; // "AQUIFER"
        BlockPos floor = CaveFeatureHelper.findCaveFloor(level, origin.getX(), origin.getY(), origin.getZ(), 34);
        BlockPos ceiling = CaveFeatureHelper.findCaveCeiling(level, origin.getX(), origin.getY(), origin.getZ(), 42);
        boolean placedAny = false;

        // Always clad local floor/ceiling/walls with bright mineral_tufa seepage & bioluminescent_fan clusters
        if (encaseAndDrapeWalls(level, origin, seed, random, pal)) {
            placedAny = true;
        }

        // Always dress overhead vaulted ceiling with stalactites & Waitomo abyssal_glow_vine curtains
        if (ceiling != null && hasSolidCeilingAnchor(level, ceiling)) {
            if (decorateVaultCeiling(level, ceiling, floor, random, pal)) {
                placedAny = true;
            }
        }

        if (floor == null || !hasSolidFloorAnchor(level, floor)) {
            return placedAny;
        }

        float roll = random.nextFloat();
        if (ceiling != null && hasSolidCeilingAnchor(level, ceiling)) {
            int clearance = ceiling.getY() - floor.getY();
            if (roll < 0.19F && clearance >= 10 && clearance <= 46) {
                if (placeErodedKarstColumn(level, floor, ceiling, seed, random, pal)) {
                    return true;
                }
            }
            if (roll >= 0.19F && roll < 0.34F && clearance >= 10) {
                if (placeFloodedStoneArch(level, floor, clearance, seed, random, pal)) {
                    return true;
                }
            }
        }

        if (roll >= 0.34F && roll < 0.50F) {
            if (placeTallCliffWaterfall(level, floor, seed, random, pal)) {
                return true;
            }
        }

        if (placeTerracedCenoteBasin(level, floor, seed, random, pal)) {
            placedAny = true;
        }

        return placedAny;
    }

    /**
     * Sweeping low-frequency {@code mineral_tufa} cladding on floor banks, ceiling ribs,
     * and steep wall seepage streaks studded with glowing {@code bioluminescent_fan} brackets.
     */
    private boolean encaseAndDrapeWalls(
            WorldGenLevel level, BlockPos origin, long seed, RandomSource random, Palette pal
    ) {
        boolean any = false;
        int radius = 3 + random.nextInt(3);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius + 1) continue;
                int wx = origin.getX() + dx;
                int wz = origin.getZ() + dz;
                double tufaNoise = FeatureHelper.smoothNoise2D(wx * 0.08, wz * 0.08, seed + 19L);
                double fanNoise = FeatureHelper.smoothNoise2D(wx * 0.19, wz * 0.19, seed + 73L);

                BlockPos f = CaveFeatureHelper.findCaveFloor(level, wx, origin.getY(), wz, 28);
                if (f != null && isInAquifer(level, f) && isSolidHost(level, f)) {
                    if (tufaNoise > -0.10) {
                        setSafe(level, f, pal.tufa.defaultBlockState());
                        any = true;
                    } else if (tufaNoise > -0.35) {
                        setSafe(level, f, pal.karstSlate.defaultBlockState());
                        any = true;
                    }
                    if (fanNoise > 0.38 && random.nextFloat() < 0.18F) {
                        placeFanIfValid(level, f.above(), Direction.UP, false, pal);
                    }
                }

                BlockPos c = CaveFeatureHelper.findCaveCeiling(level, wx, origin.getY(), wz, 30);
                if (c != null && isInAquifer(level, c) && isSolidHost(level, c)) {
                    if (tufaNoise > -0.05) {
                        setSafe(level, c, pal.tufa.defaultBlockState());
                        any = true;
                    }
                    if (fanNoise > 0.42 && random.nextFloat() < 0.14F) {
                        placeFanIfValid(level, c.below(), Direction.DOWN, false, pal);
                    }
                }
            }
        }

        // Steep-wall vertical mineral_tufa seepage streaks + glowing bioluminescent_fan clusters
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos wallHit = null;
            for (int step = 1; step <= 11; step++) {
                BlockPos probe = origin.relative(dir, step);
                if (!FeatureHelper.isInsideWriteBounds(level, probe)) break;
                if (isSolidHost(level, probe)) {
                    wallHit = probe;
                    break;
                }
                if (!level.getBlockState(probe).isAir()) break;
            }
            if (wallHit == null || !isInAquifer(level, wallHit)) continue;
            Direction outDir = dir.getOpposite();
            Direction perp = dir.getClockWise();
            int width = 1 + random.nextInt(3);
            for (int w = -width; w <= width; w++) {
                int streakH = 5 + random.nextInt(9);
                for (int yOff = -streakH / 2; yOff <= streakH / 2; yOff++) {
                    BlockPos wp = wallHit.relative(perp, w).offset(0, yOff, 0);
                    if (!isSolidHost(level, wp) || !isInAquifer(level, wp)) continue;
                    double n = FeatureHelper.smoothNoise2D(wp.getX() * 0.18, wp.getY() * 0.12 + wp.getZ() * 0.18, seed + 193L);
                    setSafe(level, wp, (n > -0.25 ? pal.tufa : pal.karstSlate).defaultBlockState());
                    if (random.nextFloat() < 0.14F) {
                        placeFanIfValid(level, wp.relative(outDir), outDir, false, pal);
                    }
                    any = true;
                }
            }
        }
        return any;
    }

    private record BasinCell(int x, int z, int origFloorY, double normFrac) {
    }

    /**
     * Landform 1: Luminous terraced cenote basin (bright {@code mineral_tufa} rims,
     * stepped 2-level cascade pools, dense {@code abyssal_kelp}, submerged {@code bioluminescent_fan},
     * and 1–3 deep hydrothermal bubble vents).
     */
    private boolean placeTerracedCenoteBasin(
            WorldGenLevel level, BlockPos floor, long seed, RandomSource random, Palette pal
    ) {
        BasinTier tier = BasinTier.roll(random);
        double radBase = tier.minR + random.nextDouble() * (tier.maxR - tier.minR);
        double rot = random.nextDouble() * Mth.TWO_PI;
        double cosR = Math.cos(rot);
        double sinR = Math.sin(rot);
        double aspect = 0.72 + random.nextDouble() * 0.48;
        double p1 = random.nextDouble() * Mth.TWO_PI;
        double p2 = random.nextDouble() * Mth.TWO_PI;
        int deepDepth = tier.minDepth + random.nextInt(tier.maxDepth - tier.minDepth + 1);

        int scanR = (int) Math.ceil(radBase * 1.28) + 2;
        int minRimY = Integer.MAX_VALUE;
        int existingWaterNearCenter = 0;
        List<BasinCell> waterCells = new ArrayList<>();
        List<BasinCell> bankCells = new ArrayList<>();

        for (int dx = -scanR; dx <= scanR; dx++) {
            for (int dz = -scanR; dz <= scanR; dz++) {
                double rx = dx * cosR - dz * sinR;
                double rz = (dx * sinR + dz * cosR) * aspect;
                double dist = Math.sqrt(rx * rx + rz * rz);
                double theta = Math.atan2(rz, rx);
                int wx = floor.getX() + dx;
                int wz = floor.getZ() + dz;

                double angWarp = 1.0 + 0.16 * Math.sin(2.0 * theta + p1) + 0.11 * Math.cos(3.0 * theta + p2);
                double noiseWarp = 0.12 * FeatureHelper.smoothNoise2D(wx * 0.14, wz * 0.14, seed + 31L);
                double norm = dist / Math.max(2.0, radBase * (angWarp + noiseWarp));
                if (norm > 1.28) continue;

                BlockPos probe = new BlockPos(wx, floor.getY(), wz);
                if (!FeatureHelper.isInsideWriteBounds(level, probe)) continue;

                BlockPos col = CaveFeatureHelper.findCaveFloor(level, wx, floor.getY() + 4, wz, 10);
                if (col == null || !isInAquifer(level, col) || !isSolidHost(level, col)) {
                    if (norm <= 0.72) return false;
                    continue;
                }
                if (!FeatureHelper.isInsideWriteBounds(level, col.below(2))) continue;

                if (norm <= 0.35 && level.getBlockState(col.above()).is(Blocks.WATER)) {
                    existingWaterNearCenter++;
                }

                if (norm <= 0.92) {
                    waterCells.add(new BasinCell(wx, wz, col.getY(), norm));
                } else {
                    bankCells.add(new BasinCell(wx, wz, col.getY(), norm));
                    minRimY = Math.min(minRimY, col.getY());
                }
            }
        }

        if (existingWaterNearCenter >= 2 || waterCells.size() < 12 || bankCells.isEmpty() || minRimY == Integer.MAX_VALUE) {
            return false;
        }

        int waterY = minRimY - 1;
        if (waterY <= AQUIFER_MIN_Y - 4) {
            return false;
        }

        boolean[][] mask = new boolean[scanR * 2 + 5][scanR * 2 + 5];
        for (BasinCell wc : waterCells) {
            int ix = wc.x - floor.getX() + scanR + 2;
            int iz = wc.z - floor.getZ() + scanR + 2;
            if (ix >= 0 && ix < mask.length && iz >= 0 && iz < mask.length) mask[ix][iz] = true;
        }

        // Mandatory 8-neighbor solid rim & floor containment check
        for (BasinCell wc : waterCells) {
            BlockPos topWater = new BlockPos(wc.x, waterY, wc.z);
            if (!FeatureHelper.isInsideWriteBounds(level, topWater)
                    || !FeatureHelper.isInsideWriteBounds(level, topWater.below(deepDepth + 1))
                    || level.getBlockState(topWater.below(deepDepth + 1)).isAir()) {
                return false;
            }
            int ix = wc.x - floor.getX() + scanR + 2;
            int iz = wc.z - floor.getZ() + scanR + 2;
            for (int ox = -1; ox <= 1; ox++) {
                for (int oz = -1; oz <= 1; oz++) {
                    if (ox == 0 && oz == 0) continue;
                    int nx = ix + ox;
                    int nz = iz + oz;
                    if (nx >= 0 && nx < mask.length && nz >= 0 && nz < mask.length && mask[nx][nz]) continue;
                    BlockPos nb = new BlockPos(wc.x + ox, waterY, wc.z + oz);
                    if (!FeatureHelper.isInsideWriteBounds(level, nb)) return false;
                    BlockState nbState = level.getBlockState(nb);
                    if (nbState.isAir() || (!nbState.isSolid() && !nbState.is(Blocks.WATER))) return false;
                }
            }
        }

        // Bright mineral_tufa terraced shoreline banks
        for (BasinCell bc : bankCells) {
            double bn = FeatureHelper.smoothNoise2D(bc.x * 0.16, bc.z * 0.16, seed + 107L);
            Block bankMat = bn > -0.25 ? pal.tufa : (bn > -0.55 ? pal.karstSlate : pal.cobble);
            setSafe(level, new BlockPos(bc.x, bc.origFloorY, bc.z), bankMat.defaultBlockState());
            setSafe(level, new BlockPos(bc.x, waterY, bc.z), (bn > -0.10 ? pal.tufa : pal.karstSlate).defaultBlockState());
            extendFoundationSkirt(level, bc.x, Math.min(bc.origFloorY, waterY), bc.z, 6, pal.slate.defaultBlockState());
            if (bn > 0.35 && random.nextFloat() < 0.12F) {
                placeFanIfValid(level, new BlockPos(bc.x, bc.origFloorY + 1, bc.z), Direction.UP, false, pal);
            }
        }

        List<int[]> islets = new ArrayList<>();
        if (tier.hasIslets) {
            int count = tier == BasinTier.EXTRA_LARGE ? (1 + random.nextInt(2)) : 1;
            for (int i = 0; i < count; i++) {
                double ia = rot + i * Math.PI + (random.nextDouble() - 0.5) * 0.9;
                double id = radBase * (0.28 + random.nextDouble() * 0.22);
                islets.add(new int[]{
                        floor.getX() + (int) Math.round(Math.cos(ia) * id),
                        floor.getZ() + (int) Math.round(Math.sin(ia) * id),
                        1 + (random.nextFloat() < 0.45F ? 1 : 0)
                });
            }
        }

        int ventsPlaced = 0;
        int maxVents = 1 + random.nextInt(3); // 1–3 glowing submerged hydrothermal bubble vents
        List<BlockPos> deepBeds = new ArrayList<>();

        for (BasinCell wc : waterCells) {
            double depthNoise = FeatureHelper.smoothNoise2D(wc.x * 0.18 + 7.1, wc.z * 0.18 - 4.3, seed + 211L);
            double bedNoise = FeatureHelper.smoothNoise2D(wc.x * 0.15 - 3.4, wc.z * 0.15 + 9.2, seed + 307L);
            double floraNoise = FeatureHelper.smoothNoise2D(wc.x * 0.22 + 12.0, wc.z * 0.22 - 8.0, seed + 419L);

            boolean onIslet = false;
            int isletTopY = waterY;
            for (int[] isl : islets) {
                double dIsl = Math.hypot(wc.x - isl[0], wc.z - isl[1]);
                if (dIsl <= 1.85 + 0.35 * bedNoise) {
                    onIslet = true;
                    isletTopY = waterY + (dIsl < 0.9 ? isl[2] : 0);
                    break;
                }
            }

            for (int y = waterY + 1; y <= wc.origFloorY + 1; y++) {
                setSafe(level, new BlockPos(wc.x, y, wc.z), Blocks.AIR.defaultBlockState());
            }

            if (onIslet) {
                for (int y = waterY - deepDepth; y <= isletTopY; y++) {
                    setSafe(level, new BlockPos(wc.x, y, wc.z),
                            (y == isletTopY ? pal.tufa : pal.karstSlate).defaultBlockState());
                }
                extendFoundationSkirt(level, wc.x, waterY - deepDepth, wc.z, 5, pal.slate.defaultBlockState());
                if (random.nextFloat() < 0.35F) {
                    placeFanIfValid(level, new BlockPos(wc.x, isletTopY + 1, wc.z), Direction.UP, false, pal);
                }
                continue;
            }

            int colDepth;
            if (wc.normFrac > 0.72) {
                colDepth = Math.max(2, 2 + (depthNoise > 0.2 ? 1 : 0));
            } else if (wc.normFrac > 0.45) {
                colDepth = Math.max(3, (int) Math.round(deepDepth * (0.62 + 0.16 * depthNoise)));
            } else {
                colDepth = Math.max(3, (int) Math.round(deepDepth * (0.88 + 0.18 * depthNoise)));
            }
            colDepth = Mth.clamp(colDepth, 2, deepDepth);
            int bedY = waterY - colDepth;

            Block bedBlock = (wc.normFrac > 0.62 || bedNoise > 0.12) ? pal.tufa
                    : (bedNoise > -0.28 ? pal.karstSlate : pal.slate);
            setSafe(level, new BlockPos(wc.x, bedY, wc.z), bedBlock.defaultBlockState());
            extendFoundationSkirt(level, wc.x, bedY, wc.z, 4, pal.slate.defaultBlockState());

            for (int y = bedY + 1; y <= waterY; y++) {
                setSafe(level, new BlockPos(wc.x, y, wc.z), Blocks.WATER.defaultBlockState());
            }

            if (wc.normFrac <= 0.48 && colDepth >= 3) {
                deepBeds.add(new BlockPos(wc.x, bedY, wc.z));
            }

            BlockPos bedAbove = new BlockPos(wc.x, bedY + 1, wc.z);
            if (colDepth >= 3 && wc.normFrac <= 0.45 && ventsPlaced < maxVents && random.nextFloat() < 0.10F) {
                // Glowing submerged hydrothermal bubble vent
                setSafe(level, new BlockPos(wc.x, bedY, wc.z),
                        (ventsPlaced == 0 ? pal.fumarole : pal.magma).defaultBlockState());
                ventsPlaced++;
            } else if (colDepth >= 2 && floraNoise > -0.05 && random.nextFloat() < 0.46F) {
                // Dense luminous abyssal_kelp stands (2–7 blocks tall) lighting the entire lake from beneath!
                int targetH = Math.min(colDepth - 1, 2 + random.nextInt(6));
                if (targetH >= 1) {
                    int actualH = 0;
                    for (int k = 0; k < targetH; k++) {
                        BlockPos kp = bedAbove.above(k);
                        if (!FeatureHelper.isInsideWriteBounds(level, kp) || !level.getBlockState(kp).is(Blocks.WATER)) {
                            break;
                        }
                        actualH++;
                    }
                    for (int k = 0; k < actualH; k++) {
                        BlockPos kp = bedAbove.above(k);
                        setSafe(level, kp, (k == actualH - 1 ? pal.kelpHead : pal.kelpBody).defaultBlockState());
                    }
                }
            } else if (random.nextFloat() < 0.24F) {
                // Submerged glowing bioluminescent sea-fan coral on tufa shelves
                placeFanIfValid(level, bedAbove, Direction.UP, true, pal);
            } else if (colDepth >= 3 && wc.normFrac <= 0.55 && bedNoise > 0.48) {
                setSafe(level, new BlockPos(wc.x, bedY, wc.z), pal.seleniteBlock.defaultBlockState());
                setSafe(level, bedAbove, pal.seleniteCluster.defaultBlockState()
                        .setValue(AmethystClusterBlock.FACING, Direction.UP)
                        .setValue(AmethystClusterBlock.WATERLOGGED, true));
            }
        }

        // Guarantee at least 1 glowing vent in deeper basins
        if (ventsPlaced == 0 && !deepBeds.isEmpty()) {
            BlockPos ventPos = deepBeds.get(random.nextInt(deepBeds.size()));
            setSafe(level, ventPos, (random.nextBoolean() ? pal.fumarole : pal.magma).defaultBlockState());
        }

        // ~45% of Medium/Large cenotes add a stepped upper mineral_tufa terrace pool cascading into the main lake!
        if ((tier == BasinTier.MEDIUM || tier == BasinTier.LARGE) && random.nextFloat() < 0.45F) {
            tryPlaceUpperTerracePool(level, floor, waterY, radBase, rot, pal, random);
        }

        return true;
    }

    /**
     * Adds an upper enclosed {@code mineral_tufa}-rimmed pool spilling over a 1–3 block lip into a lower cenote.
     */
    private void tryPlaceUpperTerracePool(
            WorldGenLevel level, BlockPos center, int lowerWaterY, double lowerRad, double rot, Palette pal, RandomSource random
    ) {
        int stepUp = 2 + random.nextInt(2);
        int upperWaterY = lowerWaterY + stepUp;
        double dirX = Math.cos(rot);
        double dirZ = Math.sin(rot);
        int ux = center.getX() + (int) Math.round(dirX * (lowerRad + 2.5));
        int uz = center.getZ() + (int) Math.round(dirZ * (lowerRad + 2.5));
        int pr = 2 + random.nextInt(2);

        List<BlockPos> pool = new ArrayList<>();
        for (int dx = -pr; dx <= pr; dx++) {
            for (int dz = -pr; dz <= pr; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > pr + 0.4) continue;
                BlockPos p = new BlockPos(ux + dx, upperWaterY, uz + dz);
                if (!FeatureHelper.isInsideWriteBounds(level, p)
                        || !FeatureHelper.isInsideWriteBounds(level, p.below(2))
                        || !canWriteAir(level, p.above())) {
                    return;
                }
                pool.add(p);
            }
        }
        // Build thick solid mineral_tufa terrace shell & downward skirt so zero water leaks
        for (BlockPos p : pool) {
            double d = Math.hypot(p.getX() - ux, p.getZ() - uz);
            boolean rim = d >= pr - 0.65;
            if (rim) {
                setSafe(level, p, pal.tufa.defaultBlockState());
                setSafe(level, p.below(), pal.tufa.defaultBlockState());
                extendFoundationSkirt(level, p.getX(), p.getY() - 1, p.getZ(), 7, pal.karstSlate.defaultBlockState());
            } else {
                setSafe(level, p, Blocks.WATER.defaultBlockState());
                setSafe(level, p.below(), pal.tufa.defaultBlockState());
                extendFoundationSkirt(level, p.getX(), p.getY() - 1, p.getZ(), 7, pal.slate.defaultBlockState());
                if (random.nextFloat() < 0.30F) {
                    placeFanIfValid(level, p.below(0), Direction.UP, true, pal);
                }
            }
        }
        // Carve a single spillway notch pointing back toward the lower cenote & schedule water flow
        BlockPos lip = new BlockPos(
                ux - (int) Math.round(dirX * (pr - 0.5)),
                upperWaterY,
                uz - (int) Math.round(dirZ * (pr - 0.5))
        );
        if (FeatureHelper.isInsideWriteBounds(level, lip) && FeatureHelper.isInsideWriteBounds(level, lip.below())) {
            setSafe(level, lip.below(), pal.mistTravertine.defaultBlockState());
            setSafe(level, lip, Blocks.WATER.defaultBlockState());
            level.scheduleTick(lip, Fluids.WATER, 0);
        }
    }

    /**
     * Landform 2: Tall cliffside/ceiling waterfall (10–28 blocks) pouring from a damp {@code mineral_tufa}
     * spout rimmed with {@code bioluminescent_fan}s into a verified recessed 4–6 block {@code mineral_tufa} catch pool.
     */
    private boolean placeTallCliffWaterfall(
            WorldGenLevel level, BlockPos floor, long seed, RandomSource random, Palette pal
    ) {
        int height = 10 + random.nextInt(19); // 10–28 blocks tall
        BlockPos spoutAir = floor.above(height);
        if (!canWriteAir(level, spoutAir)) {
            return false;
        }
        Direction wallDir = null;
        BlockPos wallSpring = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos cand = spoutAir.relative(d);
            BlockPos back = cand.relative(d);
            if (FeatureHelper.isInsideWriteBounds(level, cand)
                    && FeatureHelper.isInsideWriteBounds(level, back)
                    && isSolidHost(level, cand)
                    && isSolidHost(level, back)
                    && isSolidHost(level, cand.above())
                    && isSolidHost(level, cand.below())
                    && isSolidHost(level, cand.relative(d.getClockWise()))
                    && isSolidHost(level, cand.relative(d.getCounterClockWise()))) {
                wallDir = d;
                wallSpring = cand;
                break;
            }
        }
        if (wallDir == null || wallSpring == null) {
            return false;
        }
        // Confirm clear drop from spout down to floor
        for (int y = floor.getY() + 1; y <= spoutAir.getY(); y++) {
            if (!canWriteAir(level, new BlockPos(floor.getX(), y, floor.getZ()))) {
                return false;
            }
        }

        // Verify/carve recessed 4–6 block mineral_tufa plunge pool directly underneath
        int pr = 2 + random.nextInt(2); // 4–6 across
        int waterY = floor.getY() - 1;
        for (int dx = -(pr + 1); dx <= pr + 1; dx++) {
            for (int dz = -(pr + 1); dz <= pr + 1; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > pr + 1.2) continue;
                BlockPos check = new BlockPos(floor.getX() + dx, waterY, floor.getZ() + dz);
                if (!FeatureHelper.isInsideWriteBounds(level, check)
                        || !FeatureHelper.isInsideWriteBounds(level, check.below(2))
                        || level.getBlockState(check.below(2)).isAir()) {
                    return false;
                }
            }
        }
        for (int dx = -(pr + 1); dx <= pr + 1; dx++) {
            for (int dz = -(pr + 1); dz <= pr + 1; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > pr + 1.1) continue;
                BlockPos top = new BlockPos(floor.getX() + dx, waterY, floor.getZ() + dz);
                setSafe(level, new BlockPos(top.getX(), floor.getY(), top.getZ()), Blocks.AIR.defaultBlockState());
                if (d <= pr - 0.3) {
                    setSafe(level, top, Blocks.WATER.defaultBlockState());
                    setSafe(level, top.below(), Blocks.WATER.defaultBlockState());
                    Block bed = (dx == 0 && dz == 0) ? pal.mistTravertine : pal.tufa;
                    setSafe(level, top.below(2), bed.defaultBlockState());
                    extendFoundationSkirt(level, top.getX(), waterY - 2, top.getZ(), 5, pal.slate.defaultBlockState());
                    if (d >= 1.2 && random.nextFloat() < 0.38F) {
                        setSafe(level, top.below(), pal.kelpHead.defaultBlockState());
                    }
                } else {
                    setSafe(level, new BlockPos(top.getX(), floor.getY(), top.getZ()), pal.tufa.defaultBlockState());
                    setSafe(level, top, pal.tufa.defaultBlockState());
                    extendFoundationSkirt(level, top.getX(), waterY, top.getZ(), 6, pal.karstSlate.defaultBlockState());
                }
            }
        }

        // Frame damp mineral_tufa spout rimmed with bioluminescent_fans & activate flowing water
        Direction outDir = wallDir.getOpposite();
        setSafe(level, wallSpring.above(), pal.tufa.defaultBlockState());
        setSafe(level, wallSpring.below(), pal.tufa.defaultBlockState());
        setSafe(level, wallSpring.relative(wallDir.getClockWise()), pal.tufa.defaultBlockState());
        setSafe(level, wallSpring.relative(wallDir.getCounterClockWise()), pal.tufa.defaultBlockState());
        placeFanIfValid(level, wallSpring.relative(wallDir.getClockWise()).relative(outDir), outDir, false, pal);
        placeFanIfValid(level, wallSpring.relative(wallDir.getCounterClockWise()).relative(outDir), outDir, false, pal);

        setSafe(level, wallSpring, Blocks.WATER.defaultBlockState());
        level.scheduleTick(wallSpring, Fluids.WATER, 0);
        return true;
    }

    /**
     * Landform 3: Waitomo-style glowing ceiling vaults with asymmetric {@code mineral_tufa}/slate
     * stalactites (3–12 blocks) draped in dense {@code abyssal_glow_vine} curtains (3–15 blocks).
     */
    private boolean decorateVaultCeiling(
            WorldGenLevel level, BlockPos ceiling, BlockPos floor, RandomSource random, Palette pal
    ) {
        boolean any = false;
        int clearance = floor != null ? Math.max(4, ceiling.getY() - floor.getY()) : 24;
        int clusters = 4 + random.nextInt(4);
        for (int i = 0; i < clusters; i++) {
            int ox = ceiling.getX() + random.nextInt(11) - 5;
            int oz = ceiling.getZ() + random.nextInt(11) - 5;
            BlockPos sc = CaveFeatureHelper.findCaveCeiling(level, ox, ceiling.getY() - 2, oz, 14);
            if (sc == null || !hasSolidCeilingAnchor(level, sc)) continue;

            float pick = random.nextFloat();
            if (pick < 0.36F) {
                int len = Math.min(clearance - 3, 3 + random.nextInt(10)); // 3–12 blocks
                if (len >= 3) {
                    double baseR = len >= 9 ? 2.0 : (len >= 6 ? 1.45 : 0.95);
                    if (placeAquiferStalactite(level, sc, len, baseR, random, pal)) {
                        any = true;
                    }
                }
            } else {
                // Dense Waitomo-style hanging abyssal_glow_vine curtain (3–15 blocks long!)
                int maxVine = Math.min(clearance - 2, 3 + random.nextInt(13));
                if (maxVine >= 2 && placeGlowVineStrand(level, sc.below(), maxVine, pal)) {
                    any = true;
                }
                // Secondary neighbor strand to form organic hanging ribbons
                BlockPos nb = sc.offset(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
                if (!nb.equals(sc) && hasSolidCeilingAnchor(level, nb)) {
                    placeGlowVineStrand(level, nb.below(), Math.max(2, maxVine - 2), pal);
                }
            }
        }
        return any;
    }

    private boolean placeAquiferStalactite(
            WorldGenLevel level, BlockPos ceiling, int length, double baseRadius, RandomSource random, Palette pal
    ) {
        double phase = random.nextDouble() * Mth.TWO_PI;
        BlockPos tip = ceiling;
        for (int step = 1; step <= length; step++) {
            double t = (double) step / (double) length;
            double rad = baseRadius * Math.pow(1.0 - t, 1.35);
            int rBound = step == length ? 0 : Math.max(0, (int) Math.ceil(rad + 0.35));
            BlockPos center = ceiling.below(step);
            if (!canWriteAir(level, center)) break;
            Block mat = (step % 2 == 0) ? pal.tufa : (step % 3 == 0 ? pal.karstSlate : pal.slate);
            if (rBound == 0) {
                setSafe(level, center, mat.defaultBlockState());
            } else {
                for (int dx = -rBound; dx <= rBound; dx++) {
                    for (int dz = -rBound; dz <= rBound; dz++) {
                        double dist = Math.sqrt(dx * dx + dz * dz);
                        double effR = rad * (1.0 + 0.16 * Math.cos(3.0 * Math.atan2(dz, dx) + phase));
                        if (dist > effR + 0.15) continue;
                        BlockPos p = center.offset(dx, 0, dz);
                        if (canWriteAir(level, p)) {
                            setSafe(level, p, mat.defaultBlockState());
                        }
                    }
                }
            }
            tip = center;
        }
        if (tip != ceiling && FeatureHelper.isInsideWriteBounds(level, tip)
                && level.getBlockState(tip).isFaceSturdy(level, tip, Direction.DOWN)) {
            if (random.nextFloat() < 0.62F) {
                placeGlowVineStrand(level, tip.below(), 3 + random.nextInt(8), pal);
            } else if (canWriteAir(level, tip.below())) {
                setSafe(level, tip.below(), pal.slateSpike.defaultBlockState()
                        .setValue(CaveSpikeBlock.VERTICAL_DIRECTION, Direction.DOWN)
                        .setValue(FluidLoggedSupport.FLUID, FluidLoggedSupport.SubmergedFluid.NONE));
            }
        }
        return tip != ceiling;
    }

    private boolean placeGlowVineStrand(WorldGenLevel level, BlockPos startAir, int maxLen, Palette pal) {
        if (!FeatureHelper.isInsideWriteBounds(level, startAir.above())
                || !level.getBlockState(startAir.above()).isFaceSturdy(level, startAir.above(), Direction.DOWN)) {
            return false;
        }
        int len = 0;
        for (int i = 0; i < maxLen; i++) {
            if (!canWriteAir(level, startAir.below(i))) break;
            len++;
        }
        if (len == 0) return false;
        for (int i = 0; i < len; i++) {
            setSafe(level, startAir.below(i), (i == len - 1 ? pal.glowVineHead : pal.glowVineBody).defaultBlockState());
        }
        return true;
    }

    /**
     * Landform 4a: Monumental fluted hourglass karst column (base/cap 3.0–5.5, waist 1.8–2.8),
     * studded with {@code bioluminescent_fan} shelves and hanging {@code abyssal_glow_vine} capital fringes.
     */
    private boolean placeErodedKarstColumn(
            WorldGenLevel level, BlockPos floor, BlockPos ceiling, long seed, RandomSource random, Palette pal
    ) {
        int span = ceiling.getY() - floor.getY();
        if (span < 10 || span > 46) return false;
        double baseRad = 3.0 + random.nextDouble() * 2.5;
        double waistRad = 1.8 + random.nextDouble() * 1.0;
        double ceilRad = 3.2 + random.nextDouble() * 2.3;
        int flutes = 4 + random.nextInt(3);
        double phase1 = random.nextDouble() * Mth.TWO_PI;
        double phase2 = random.nextDouble() * Mth.TWO_PI;
        double twist = 0.03 + random.nextDouble() * 0.02;

        List<BlockPos> capVines = new ArrayList<>();
        for (int y = floor.getY() - 2; y <= ceiling.getY() + 2; y++) {
            double norm = Mth.clamp((double) (y - floor.getY()) / Math.max(1, span), 0.0, 1.0);
            double distFromWaist = norm < 0.36 ? (0.36 - norm) / 0.36 : (norm - 0.36) / 0.64;
            double targetEnd = norm < 0.36 ? baseRad : ceilRad;
            double flare = Math.pow(distFromWaist, 1.75);
            double rad = waistRad + (targetEnd - waistRad) * flare;
            double fluteAmp = 0.34 + 0.40 * flare;
            int rBound = (int) Math.ceil(rad + fluteAmp + 0.6);
            boolean isDeepAnchor = y < floor.getY() || y > ceiling.getY();

            for (int dx = -rBound; dx <= rBound; dx++) {
                for (int dz = -rBound; dz <= rBound; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    double theta = Math.atan2(dz, dx);
                    double effR = rad + fluteAmp * Math.cos(flutes * theta + phase1 + y * twist)
                            + 0.24 * Math.sin((flutes + 2) * theta + phase2 - y * 0.05);
                    if (dist > effR + 0.12) continue;
                    BlockPos p = new BlockPos(floor.getX() + dx, y, floor.getZ() + dz);
                    if (!FeatureHelper.isInsideWriteBounds(level, p)) continue;
                    BlockState cur = level.getBlockState(p);
                    if (isDeepAnchor && (cur.isAir() || cur.is(Blocks.BEDROCK))) continue;
                    if (!isDeepAnchor && y != floor.getY() && y != ceiling.getY() && !cur.isAir() && !cur.is(Blocks.WATER)) continue;

                    double band = FeatureHelper.smoothNoise2D(p.getX() * 0.18 + y * 0.12, p.getZ() * 0.18, seed + 577L);
                    Block mat = band > 0.05 ? pal.tufa : (band > -0.25 ? pal.karstSlate : pal.slate);
                    setSafe(level, p, mat.defaultBlockState());

                    if (y == floor.getY() && dist > 1.0) {
                        extendFoundationSkirt(level, p.getX(), y, p.getZ(), 7, pal.slate.defaultBlockState());
                    }
                    if (!isDeepAnchor && norm >= 0.78 && norm <= 0.94 && effR - dist <= 0.8 && random.nextFloat() < 0.24F) {
                        capVines.add(p.below());
                    }
                    if (!isDeepAnchor && norm > 0.16 && norm < 0.82 && effR - dist <= 0.8 && random.nextFloat() < 0.10F) {
                        Direction outDir = Math.abs(dx) >= Math.abs(dz)
                                ? (dx >= 0 ? Direction.EAST : Direction.WEST)
                                : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
                        BlockPos fp = p.relative(outDir);
                        boolean wet = FeatureHelper.isInsideWriteBounds(level, fp) && level.getBlockState(fp).is(Blocks.WATER);
                        placeFanIfValid(level, fp, outDir, wet, pal);
                    }
                }
            }
        }
        for (BlockPos start : capVines) {
            placeGlowVineStrand(level, start, 3 + random.nextInt(9), pal);
        }
        return true;
    }

    /**
     * Landform 4b: Sweeping natural flooded stone/tufa arch (10–18 block span, 5–11 block arch height,
     * 2–4 block asymmetric cross-section), both legs skirted into terrain, draped beneath with glowing
     * {@code abyssal_glow_vine} curtains and {@code bioluminescent_fan} shelves.
     */
    private boolean placeFloodedStoneArch(
            WorldGenLevel level, BlockPos startFloor, int clearance, long seed, RandomSource random, Palette pal
    ) {
        int span = 10 + random.nextInt(9); // 10–18 blocks
        int archH = Math.min(clearance - 4, 5 + random.nextInt(7)); // 5–11 blocks
        if (archH < 5) return false;

        double angle = random.nextDouble() * Mth.TWO_PI;
        double dx = Math.cos(angle);
        double dz = Math.sin(angle);
        int endX = startFloor.getX() + (int) Math.round(dx * span);
        int endZ = startFloor.getZ() + (int) Math.round(dz * span);
        BlockPos endFloor = CaveFeatureHelper.findCaveFloor(level, endX, startFloor.getY() + 6, endZ, 14);
        if (endFloor == null || !isInAquifer(level, endFloor) || !isSolidHost(level, endFloor)) {
            return false;
        }
        if (Math.abs(endFloor.getY() - startFloor.getY()) > 5) {
            return false;
        }

        int steps = span * 3;
        List<BlockPos> undersideVines = new ArrayList<>();
        for (int s = 0; s <= steps; s++) {
            double t = (double) s / (double) steps;
            double baseX = Mth.lerp(t, startFloor.getX(), endFloor.getX());
            double baseZ = Mth.lerp(t, startFloor.getZ(), endFloor.getZ());
            double baseY = Mth.lerp(t, startFloor.getY(), endFloor.getY()) + Math.sin(t * Math.PI) * archH;
            double rad = 1.15 + 0.85 * Math.pow(Math.abs(t * 2.0 - 1.0), 1.6); // thick 2–4 block cross-section, flared legs
            int rB = (int) Math.ceil(rad + 0.5);

            int cx = (int) Math.round(baseX);
            int cy = (int) Math.round(baseY);
            int cz = (int) Math.round(baseZ);
            if (!FeatureHelper.isInsideWriteBounds(level, new BlockPos(cx, cy, cz))) {
                continue;
            }
            for (int ox = -rB; ox <= rB; ox++) {
                for (int oy = -rB; oy <= rB; oy++) {
                    for (int oz = -rB; oz <= rB; oz++) {
                        double dist = Math.sqrt(ox * ox + oy * oy + oz * oz);
                        double n = 0.25 * FeatureHelper.smoothNoise2D((cx + ox) * 0.25, (cz + oz) * 0.25 + cy * 0.15, seed + 811L);
                        if (dist > rad + n) continue;
                        BlockPos p = new BlockPos(cx + ox, cy + oy, cz + oz);
                        if (!FeatureHelper.isInsideWriteBounds(level, p)) continue;
                        Block mat = n > 0.02 ? pal.tufa : (oy >= 0 ? pal.karstSlate : pal.slate);
                        setSafe(level, p, mat.defaultBlockState());

                        if (s <= 3 || s >= steps - 3) {
                            extendFoundationSkirt(level, p.getX(), p.getY(), p.getZ(), 8, pal.slate.defaultBlockState());
                        }
                        if (t > 0.18 && t < 0.82 && oy == -rB && random.nextFloat() < 0.18F) {
                            undersideVines.add(p.below());
                        }
                    }
                }
            }
            if (s % 4 == 0 && t > 0.15 && t < 0.85) {
                Direction side = Math.abs(dx) >= Math.abs(dz)
                        ? (random.nextBoolean() ? Direction.NORTH : Direction.SOUTH)
                        : (random.nextBoolean() ? Direction.EAST : Direction.WEST);
                placeFanIfValid(level, new BlockPos(cx, cy, cz).relative(side, rB), side, false, pal);
            }
        }
        for (BlockPos start : undersideVines) {
            placeGlowVineStrand(level, start, 3 + random.nextInt(8), pal);
        }
        return true;
    }
}
