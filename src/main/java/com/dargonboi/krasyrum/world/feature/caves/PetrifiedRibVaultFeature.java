package com.dargonboi.krasyrum.world.feature.caves;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jspecify.annotations.Nullable;

/**
 * Populates ultra-deep {@code petrified_rib_vaults} with sparse, monumental fossilized
 * {@code calcified_log} rib arches (14–26 blocks wide, 10–20 blocks tall) and occasional
 * paired/broken leviathan ribcage sequences, plus sparse broad-based tapered mineral spires
 * and {@code amber_veined_slate} patches.
 */
public class PetrifiedRibVaultFeature extends Feature<NoneFeatureConfiguration> {

    private static final ResourceKey<Biome> PETRIFIED_RIB_VAULTS = ResourceKey.create(
            Registries.BIOME,
            Identifier.fromNamespaceAndPath(Krasyrum.MODID, "petrified_rib_vaults")
    );

    public PetrifiedRibVaultFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static boolean isInRibVault(WorldGenLevel level, BlockPos pos) {
        return FeatureHelper.isSafeBiomeRead(level, pos) && level.getBiome(pos).is(PETRIFIED_RIB_VAULTS);
    }

    /**
     * Searches within {@code ±maxVerticalDelta} of {@code refY} for a dry, sturdy,
     * non-log, non-fluid floor block whose footprint has solid rock underneath
     * (no cliff drop-off or overhang into air/lava).
     */
    private static @Nullable BlockPos findSolidDryFloorNear(
            WorldGenLevel level, int x, int refY, int z, int maxVerticalDelta, Block calcifiedLog
    ) {
        for (int dy = maxVerticalDelta; dy >= -maxVerticalDelta; dy--) {
            int y = refY + dy;
            if (y < CaveFeatureHelper.CAVE_MIN_Y - 4 || y > -24) continue;
            BlockPos candidate = new BlockPos(x, y, z);
            if (!FeatureHelper.isInsideWriteBounds(level, candidate)
                    || !FeatureHelper.isInsideWriteBounds(level, candidate.above())
                    || !FeatureHelper.isInsideWriteBounds(level, candidate.below())) continue;
            BlockState st = level.getBlockState(candidate);
            if (st.is(calcifiedLog) || st.is(Blocks.BEDROCK)) continue;
            if (!CaveFeatureHelper.isSolidNonFluidRock(level, candidate)) continue;
            if (!CaveFeatureHelper.isDryFluidFreeAir(level, candidate.above())) continue;
            if (!CaveFeatureHelper.isSolidNonFluidRock(level, candidate.below())) continue;

            int supportedNeighbors = 0;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos side = candidate.relative(d);
                if (!FeatureHelper.isInsideWriteBounds(level, side)) return null;
                boolean ok = false;
                for (int sy = 1; sy >= -2; sy--) {
                    BlockPos sp = side.offset(0, sy, 0);
                    if (FeatureHelper.isInsideWriteBounds(level, sp) && CaveFeatureHelper.isSolidNonFluidRock(level, sp)) {
                        ok = true;
                        break;
                    }
                }
                if (ok) supportedNeighbors++;
            }
            if (supportedNeighbors < 4) continue;
            return candidate;
        }
        return null;
    }

    private static Direction.Axis dominantAxis(double tx, double ty, double tz) {
        double ax = Math.abs(tx);
        double ay = Math.abs(ty);
        double az = Math.abs(tz);
        if (ax >= ay && ax >= az) {
            return Direction.Axis.X;
        }
        if (az >= ay) {
            return Direction.Axis.Z;
        }
        return Direction.Axis.Y;
    }

    private static BlockState orientBlock(Block mat, Direction.Axis axis) {
        BlockState st = mat.defaultBlockState();
        return st.hasProperty(RotatedPillarBlock.AXIS) ? st.setValue(RotatedPillarBlock.AXIS, axis) : st;
    }

    /**
     * Stamps a tapered cross-section perpendicular to the curve tangent:
     * tier 3 = heavy {@code 3x3} rooted collar, tier 2 = solid {@code 2x2} haunch,
     * tier 1 = sturdy 2-block face-adjacent spine (never thin diagonal speckles).
     */
    private static void stampRibSegment(
            WorldGenLevel level, BlockPos center, Direction.Axis axis,
            int thicknessTier, boolean isRootStone, Block calcified, Block alabaster
    ) {
        Block mat = isRootStone ? alabaster : calcified;
        BlockState state = orientBlock(mat, axis);

        if (thicknessTier >= 3) {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    BlockPos p = switch (axis) {
                        case Y -> center.offset(a, 0, b);
                        case X -> center.offset(0, a, b);
                        case Z -> center.offset(a, b, 0);
                    };
                    writeRibVoxel(level, p, state, calcified, alabaster, true);
                }
            }
        } else if (thicknessTier == 2) {
            for (int a = 0; a <= 1; a++) {
                for (int b = 0; b <= 1; b++) {
                    BlockPos p = switch (axis) {
                        case Y -> center.offset(a, 0, b);
                        case X -> center.offset(0, a, b);
                        case Z -> center.offset(a, b, 0);
                    };
                    writeRibVoxel(level, p, state, calcified, alabaster, false);
                }
            }
        } else {
            BlockPos extra = (axis == Direction.Axis.Y) ? center.east() : center.above();
            writeRibVoxel(level, center, state, calcified, alabaster, false);
            writeRibVoxel(level, extra, state, calcified, alabaster, false);
        }
    }

    private static void writeRibVoxel(
            WorldGenLevel level, BlockPos p, BlockState state,
            Block calcified, Block alabaster, boolean allowReplaceRock
    ) {
        if (!FeatureHelper.isInsideWriteBounds(level, p)) return;
        BlockState cur = level.getBlockState(p);
        if (cur.is(Blocks.BEDROCK) || !cur.getFluidState().isEmpty()) return;
        if (allowReplaceRock || cur.isAir() || cur.is(calcified) || cur.is(alabaster)) {
            CaveFeatureHelper.setSafe(level, p, state);
        }
    }

    private static void bridgeSixConnected(
            WorldGenLevel level, BlockPos from, BlockPos to, Direction.Axis axis,
            int thicknessTier, boolean isRootStone, Block calcified, Block alabaster
    ) {
        int cx = from.getX(), cy = from.getY(), cz = from.getZ();
        int tx = to.getX(), ty = to.getY(), tz = to.getZ();
        int guard = 0;
        while ((cx != tx || cy != ty || cz != tz) && guard++ < 16) {
            int dx = tx - cx, dy = ty - cy, dz = tz - cz;
            int ax = Math.abs(dx), ay = Math.abs(dy), az = Math.abs(dz);
            if (ax >= ay && ax >= az) {
                cx += Integer.signum(dx);
            } else if (ay >= az) {
                cy += Integer.signum(dy);
            } else {
                cz += Integer.signum(dz);
            }
            stampRibSegment(level, new BlockPos(cx, cy, cz), axis, thicknessTier, isRootStone, calcified, alabaster);
        }
    }

    /**
     * Validates and places a single monumental curved fossil rib arch (14–26 blocks wide,
     * 10–20 blocks tall) rooted 3–4 blocks deep into solid dry rock on both ends.
     * When {@code breakFraction < 1.0}, creates a weathered broken half-rib curving skyward.
     */
    private static boolean tryPlaceSingleRib(
            WorldGenLevel level, BlockPos centerFloor,
            double dirX, double dirZ, int halfSpan, int archHeight,
            double lateralBow, double breakFraction, boolean breakFromEnd,
            Block calcified, Block alabaster
    ) {
        double perpX = -dirZ;
        double perpZ = dirX;

        int startX = (int) Math.round(centerFloor.getX() - dirX * halfSpan);
        int startZ = (int) Math.round(centerFloor.getZ() - dirZ * halfSpan);
        int endX = (int) Math.round(centerFloor.getX() + dirX * halfSpan);
        int endZ = (int) Math.round(centerFloor.getZ() + dirZ * halfSpan);

        BlockPos startProbe = new BlockPos(startX, centerFloor.getY(), startZ);
        BlockPos endProbe = new BlockPos(endX, centerFloor.getY(), endZ);
        if (!isInRibVault(level, centerFloor) || !isInRibVault(level, startProbe) || !isInRibVault(level, endProbe)) {
            return false;
        }

        BlockPos startFloor = findSolidDryFloorNear(level, startX, centerFloor.getY(), startZ, 4, calcified);
        BlockPos endFloor = findSolidDryFloorNear(level, endX, centerFloor.getY(), endZ, 4, calcified);
        if (startFloor == null || endFloor == null) {
            return false;
        }
        if (Math.abs(startFloor.getY() - endFloor.getY()) > 5) {
            return false;
        }
        if (!isInRibVault(level, startFloor) || !isInRibVault(level, endFloor)) {
            return false;
        }

        int peakBaseY = Math.max(startFloor.getY(), endFloor.getY());
        int apexY = peakBaseY + archHeight;
        if (apexY > -14) {
            return false;
        }
        int midX = (int) Math.round(0.5 * (startFloor.getX() + endFloor.getX()) + perpX * lateralBow);
        int midZ = (int) Math.round(0.5 * (startFloor.getZ() + endFloor.getZ()) + perpZ * lateralBow);
        BlockPos apexPos = new BlockPos(midX, apexY, midZ);
        if (!isInRibVault(level, apexPos) || !level.getBlockState(apexPos).getFluidState().isEmpty()) {
            return false;
        }

        // Root both bases 3–4 blocks firmly down into solid floor rock
        int rootDepth = 3;
        for (BlockPos anchor : new BlockPos[]{startFloor, endFloor}) {
            for (int down = 0; down <= rootDepth; down++) {
                BlockPos root = anchor.below(down);
                if (!FeatureHelper.isInsideWriteBounds(level, root)) break;
                BlockState cur = level.getBlockState(root);
                if (cur.is(Blocks.BEDROCK) || !cur.getFluidState().isEmpty()) break;
                stampRibSegment(level, root, Direction.Axis.Y, down <= 1 ? 3 : 2, down >= 1, calcified, alabaster);
            }
        }

        // Fine parametric curve stepping (step <= 0.30 blocks) with strict 6-connected face adjacency
        double spanLen = Math.hypot(endFloor.getX() - startFloor.getX(), endFloor.getZ() - startFloor.getZ());
        double approxArcLen = spanLen + 1.65 * archHeight + Math.abs(lateralBow) * 2.0;
        int steps = Math.max(40, (int) Math.ceil(approxArcLen / 0.30));

        BlockPos prev = null;
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            // Carve a weathered gap partway along broken ribs while keeping both grounded stubs intact
            if (breakFraction < 0.999) {
                if (breakFromEnd && t > breakFraction && t < 0.86) {
                    prev = null;
                    continue;
                }
                if (!breakFromEnd && t > 0.14 && t < (1.0 - breakFraction)) {
                    prev = null;
                    continue;
                }
            }

            double s = 2.0 * t - 1.0;
            double parabola = 1.0 - s * s;

            double x = startFloor.getX() + (endFloor.getX() - startFloor.getX()) * t + perpX * lateralBow * parabola;
            double z = startFloor.getZ() + (endFloor.getZ() - startFloor.getZ()) * t + perpZ * lateralBow * parabola;
            double yBase = startFloor.getY() + (endFloor.getY() - startFloor.getY()) * t;
            double y = yBase + archHeight * parabola;

            double tx = (endFloor.getX() - startFloor.getX()) + perpX * lateralBow * (-4.0 * s);
            double tz = (endFloor.getZ() - startFloor.getZ()) + perpZ * lateralBow * (-4.0 * s);
            double ty = (endFloor.getY() - startFloor.getY()) + archHeight * (-4.0 * s);
            Direction.Axis axis = dominantAxis(tx, ty, tz);

            BlockPos cur = new BlockPos((int) Math.round(x), (int) Math.round(y), (int) Math.round(z));
            if (!FeatureHelper.isInsideWriteBounds(level, cur)) {
                prev = null;
                continue;
            }

            double edgeDist = Math.min(t, 1.0 - t);
            int thicknessTier = edgeDist <= 0.12 ? 3 : (edgeDist <= 0.30 ? 2 : 1);
            boolean isRootStone = edgeDist <= 0.06;

            if (prev == null) {
                stampRibSegment(level, cur, axis, thicknessTier, isRootStone, calcified, alabaster);
            } else if (!cur.equals(prev)) {
                bridgeSixConnected(level, prev, cur, axis, thicknessTier, isRootStone, calcified, alabaster);
            }
            prev = cur;
        }
        return true;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (origin.getY() > -28 || origin.getY() < CaveFeatureHelper.CAVE_MIN_Y) {
            return false;
        }
        if (!isInRibVault(level, origin) || !CaveFeatureHelper.isDryFluidFreeAir(level, origin)) {
            return false;
        }

        Block calcified = Krasyrum.BLOCKMAP.get("calcified_log").get();
        Block alabaster = Krasyrum.BLOCKMAP.get("weathered_alabaster").get();
        Block amberSlate = Krasyrum.BLOCKMAP.get("amber_veined_slate").get();
        Block alabasterSpike = Krasyrum.BLOCKMAP.get("alabaster_spike").get();
        Block slateSpike = Krasyrum.BLOCKMAP.get("slate_spike").get();

        BlockPos floor = CaveFeatureHelper.findCaveFloor(level, origin.getX(), origin.getY(), origin.getZ(), 36);
        BlockPos ceiling = CaveFeatureHelper.findCaveCeiling(level, origin.getX(), origin.getY(), origin.getZ(), 36);
        boolean placedAny = false;

        // Sparse ceiling stalactites (dramatically reduced clutter)
        if (ceiling != null && isInRibVault(level, ceiling) && random.nextFloat() < 0.25F
                && FeatureHelper.isInsideWriteBounds(level, ceiling.above())
                && level.getBlockState(ceiling).isFaceSturdy(level, ceiling, Direction.DOWN)
                && level.getBlockState(ceiling.above()).isFaceSturdy(level, ceiling.above(), Direction.DOWN)) {
            CaveFeatureHelper.placeTaperedStalactite(level, ceiling, 5 + random.nextInt(9), 2.1,
                    step -> (step % 3 == 0 ? amberSlate : alabaster).defaultBlockState(),
                    random.nextBoolean() ? alabasterSpike : slateSpike, false, random);
            placedAny = true;
        }

        if (floor == null || !isInRibVault(level, floor)
                || !CaveFeatureHelper.isSolidNonFluidRock(level, floor)
                || !CaveFeatureHelper.isDryFluidFreeAir(level, floor.above())) {
            return placedAny;
        }

        float roll = random.nextFloat();
        if (roll < 0.65F) {
            // Monumental hero fossil rib arch OR paired/staggered leviathan ribcage sequence (2–4 ribs)
            double angle = random.nextDouble() * Math.PI;
            double dirX = Math.cos(angle);
            double dirZ = Math.sin(angle);
            double spineX = -dirZ;
            double spineZ = dirX;

            int baseHalfSpan = 7 + random.nextInt(7); // 14–26 blocks wide
            int baseHeight = 10 + random.nextInt(11); // 10–20 blocks tall
            int ribCount = random.nextFloat() < 0.45F ? (2 + random.nextInt(3)) : 1; // single hero or 2–4 ribcage
            int spacing = 6 + random.nextInt(4); // 6–9 blocks apart along spine
            double spineCurve = (random.nextDouble() - 0.5) * 0.14;

            int placedRibs = 0;
            for (int r = 0; r < ribCount; r++) {
                double rel = r - (ribCount - 1) * 0.5;
                int offsetX = (int) Math.round(spineX * rel * spacing + dirX * rel * rel * spineCurve * 4.0);
                int offsetZ = (int) Math.round(spineZ * rel * spacing + dirZ * rel * rel * spineCurve * 4.0);
                BlockPos ribFloor = findSolidDryFloorNear(level,
                        floor.getX() + offsetX, floor.getY(), floor.getZ() + offsetZ, 4, calcified);
                if (ribFloor == null) continue;

                // Gently taper end ribs in a ribcage sequence; break 1–2 ribs for ancient skeleton feel
                double scale = ribCount > 1 ? (1.0 - 0.12 * Math.abs(rel)) : 1.0;
                int halfSpan = Math.max(7, (int) Math.round(baseHalfSpan * scale));
                int archHeight = Math.max(10, (int) Math.round(baseHeight * scale));
                double lateralBow = (random.nextDouble() - 0.5) * 2.4;

                boolean weathered = (ribCount >= 2 && random.nextFloat() < 0.42F);
                double breakFrac = weathered ? (0.34 + random.nextDouble() * 0.24) : 1.0;
                boolean breakFromEnd = random.nextBoolean();

                if (tryPlaceSingleRib(level, ribFloor, dirX, dirZ, halfSpan, archHeight,
                        lateralBow, breakFrac, breakFromEnd, calcified, alabaster)) {
                    placedRibs++;
                    placedAny = true;
                }
            }
            if (placedRibs == 0) {
                return placedAny;
            }
        } else if (roll < 0.90F) {
            // Sparse broad-based tapered mineral spire (zero skinny 1x1 fence posts)
            int len = 6 + random.nextInt(10);
            double baseR = len >= 11 ? 2.6 : 2.1;
            CaveFeatureHelper.placeTaperedStalagmite(level, floor, len, baseR,
                    step -> (step == 0 ? amberSlate : alabaster).defaultBlockState(),
                    random.nextBoolean() ? alabasterSpike : slateSpike, false, random);
            placedAny = true;
        }

        // Subtle amber-veined slate footing around anchored formations
        if (placedAny) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (dx * dx + dz * dz > 9 || random.nextFloat() < 0.55F) continue;
                    BlockPos ap = floor.offset(dx, 0, dz);
                    if (isInRibVault(level, ap) && CaveFeatureHelper.isSolidNonFluidRock(level, ap)) {
                        CaveFeatureHelper.setSafe(level, ap, amberSlate.defaultBlockState());
                    }
                }
            }
        }

        return placedAny;
    }
}
