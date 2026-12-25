package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.AshKelpBlock;
import com.dargonboi.krasyrum.block.FluidLoggedSupport;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight aquatic blend for {@code sporewood_thicket} bays combining small amounts of:
 * <ul>
 *   <li>Sunken Sporefen flora: sparse glowing {@code submerged_spore_bulb} and {@code thermal_seagrass}</li>
 *   <li>Dark Forest flora: sparse {@code dusk_kelp}, {@code sunken_lantern_bulb}, and occasional
 *       tiny surface clusters of {@code dusk_lily_pad} / {@code ember_lily_pad}</li>
 * </ul>
 * Strictly chunk-safe (checks {@link WorldGenLevel#ensureCanWrite(BlockPos)} on every read/write)
 * and dynamically scans water surfaces across {@code y = 104..92}.
 */
public class SporewoodUnderwaterFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SEA_LEVEL = 102;
    private static final int SCAN_MAX_Y = SEA_LEVEL + 2;
    private static final int SCAN_MIN_Y = SEA_LEVEL - 10;

    public SporewoodUnderwaterFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static int findFluidSurfaceY(WorldGenLevel level, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = SCAN_MAX_Y; y >= SCAN_MIN_Y; y--) {
            p.set(x, y, z);
            if (!level.ensureCanWrite(p) || !level.ensureCanWrite(p.above())) {
                continue;
            }
            BlockState above = level.getBlockState(p.above());
            boolean clearAbove = above.isAir()
                    || above.is(Krasyrum.BLOCKMAP.get("dusk_lily_pad").get())
                    || above.is(Krasyrum.BLOCKMAP.get("ember_lily_pad").get());
            if (FluidLoggedSupport.isFluidBlock(level.getFluidState(p)) && clearAbove) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int chunkX = (context.origin().getX() >> 4) << 4;
        int chunkZ = (context.origin().getZ() >> 4) << 4;

        BlockPos center = null;
        for (int attempt = 0; attempt < 6; attempt++) {
            int cx = (attempt == 0) ? context.origin().getX() : (chunkX + 3 + random.nextInt(10));
            int cz = (attempt == 0) ? context.origin().getZ() : (chunkZ + 3 + random.nextInt(10));
            int surfaceY = findFluidSurfaceY(level, cx, cz);
            if (surfaceY == Integer.MIN_VALUE) {
                continue;
            }
            BlockPos bed = FeatureHelper.findSeabedBelow(level, cx, surfaceY, cz, 32);
            if (bed != null) {
                center = bed;
                break;
            }
        }
        if (center == null) {
            return false;
        }

        Block silt = Krasyrum.BLOCKMAP.get("thermal_silt").get();
        Block peat = Krasyrum.BLOCKMAP.get("mycelial_peat").get();
        Block sporeSlate = Krasyrum.BLOCKMAP.get("spore_crusted_slate").get();
        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block stone = Krasyrum.BLOCKMAP.get("krasyrum_stone").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();

        Block seagrass = Krasyrum.BLOCKMAP.get("thermal_seagrass").get();
        Block sporeBulb = Krasyrum.BLOCKMAP.get("submerged_spore_bulb").get();
        Block duskKelp = Krasyrum.BLOCKMAP.get("dusk_kelp").get();
        Block lanternBulb = Krasyrum.BLOCKMAP.get("sunken_lantern_bulb").get();
        Block duskPad = Krasyrum.BLOCKMAP.get("dusk_lily_pad").get();
        Block emberPad = Krasyrum.BLOCKMAP.get("ember_lily_pad").get();

        long seed = level.getSeed();
        int radius = 4 + random.nextInt(2); // compact 4..5 radius
        boolean placedAny = false;
        List<BlockPos> padSpots = new ArrayList<>();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                int wx = center.getX() + dx;
                int wz = center.getZ() + dz;
                int surfaceY = findFluidSurfaceY(level, wx, wz);
                if (surfaceY == Integer.MIN_VALUE) {
                    continue;
                }

                BlockPos padPos = new BlockPos(wx, surfaceY + 1, wz);
                if (level.ensureCanWrite(padPos) && level.isEmptyBlock(padPos)) {
                    padSpots.add(padPos);
                }

                BlockPos floor = FeatureHelper.findSeabedBelow(level, wx, surfaceY, wz, 32);
                if (floor == null || floor.getY() >= surfaceY) {
                    continue;
                }
                BlockState fState = level.getBlockState(floor);
                if (!fState.isFaceSturdy(level, floor, Direction.UP)) {
                    continue;
                }
                if (!fState.is(silt)
                        && !fState.is(peat)
                        && !fState.is(sporeSlate)
                        && !fState.is(slate)
                        && !fState.is(cobble)
                        && !fState.is(stone)
                        && !fState.is(overgrown)) {
                    continue;
                }

                BlockPos cell = floor.above();
                if (!level.ensureCanWrite(cell) || !FluidLoggedSupport.isFluidBlock(level.getFluidState(cell))) {
                    continue;
                }

                int depth = surfaceY - floor.getY();
                double blendN = FeatureHelper.smoothNoise2D(wx * 0.28, wz * 0.28, seed + 8819L);
                double grassN = FeatureHelper.smoothNoise2D(wx * 0.36, wz * 0.36, seed + 9127L);
                double kelpN = FeatureHelper.smoothNoise2D(wx * 0.32, wz * 0.32, seed + 9431L);

                // Subtle dual-biome mix: Sporefen glowing teal spore bulbs + seagrass,
                // paired with Dark Forest amber lantern bulbs + sparse dusk kelp.
                if (blendN > 0.22 && random.nextFloat() < 0.20F) {
                    Block bulb = random.nextFloat() < 0.55F ? sporeBulb : lanternBulb;
                    FeatureHelper.setBlockSafe(level, cell, FeatureHelper.withOceanFluid(level, cell, bulb.defaultBlockState()));
                    placedAny = true;
                } else if (depth >= 3 && kelpN > 0.26 && random.nextFloat() < 0.14F) {
                    int maxH = Math.min(4, depth - 1);
                    int height = 1 + random.nextInt(Math.max(1, maxH));
                    for (int h = 0; h < height; h++) {
                        BlockPos kp = cell.above(h);
                        if (!level.ensureCanWrite(kp) || !FluidLoggedSupport.isFluidBlock(level.getFluidState(kp))) {
                            break;
                        }
                        boolean isTop = (h == height - 1)
                                || kp.getY() >= surfaceY
                                || !FluidLoggedSupport.isFluidBlock(level.getFluidState(kp.above()));
                        BlockState kState = FeatureHelper.withOceanFluid(level, kp, duskKelp.defaultBlockState())
                                .setValue(AshKelpBlock.TIP, isTop);
                        FeatureHelper.setBlockSafe(level, kp, kState);
                        placedAny = true;
                        if (isTop) {
                            break;
                        }
                    }
                } else if (depth <= 8 && grassN > 0.12 && random.nextFloat() < 0.28F) {
                    FeatureHelper.setBlockSafe(level, cell, FeatureHelper.withOceanFluid(level, cell, seagrass.defaultBlockState()));
                    placedAny = true;
                }
            }
        }

        // Occasional tiny Dark Forest lily pad cluster (2–4 pads) on calm bay surfaces
        if (!padSpots.isEmpty() && random.nextFloat() < 0.30F) {
            BlockPos anchor = padSpots.get(random.nextInt(padSpots.size()));
            int goal = 2 + random.nextInt(3);
            int placedPads = 0;
            for (int tries = 0; tries < 14 && placedPads < goal; tries++) {
                BlockPos pp = anchor.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
                if (!level.ensureCanWrite(pp) || !level.ensureCanWrite(pp.below())) {
                    continue;
                }
                if (!level.isEmptyBlock(pp) || !FluidLoggedSupport.isFluidBlock(level.getFluidState(pp.below()))) {
                    continue;
                }
                Block pad = random.nextFloat() < 0.25F ? emberPad : duskPad;
                BlockState state = pad.defaultBlockState();
                if (state.canSurvive(level, pp)) {
                    FeatureHelper.setBlockSafe(level, pp, state);
                    placedPads++;
                    placedAny = true;
                }
            }
        }

        return placedAny;
    }
}
