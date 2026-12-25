package com.dargonboi.krasyrum.world.feature.karst;

import com.dargonboi.krasyrum.Krasyrum;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static com.dargonboi.krasyrum.util.world.feature.FeatureHelper.setBlockSafe;

/**
 * Generates angled, multi-block Selenite crystal spires (3–7 blocks long, 25°–55° pitch)
 * emerging from Karst Slate sockets across cavern floors, cliff walls, and column bases,
 * studded around their bases with directional {@code selenite_cluster} crystals.
 */
public class SeleniteGeodeFeature extends Feature<NoneFeatureConfiguration> {

    public SeleniteGeodeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        SurfaceMatch surface = findExposedRockSurface(level, origin, random);
        if (surface == null) {
            return false;
        }

        Block selenite = Krasyrum.BLOCKMAP.get("selenite_block").get();
        Block cluster = Krasyrum.BLOCKMAP.get("selenite_cluster").get();
        Block slate = Krasyrum.BLOCKMAP.get("karst_slate").get();

        BlockPos socket = surface.hostPos();
        Direction outDir = surface.outwardDir();

        // Build anchored Karst Slate socket cradle slightly embedded into host stone
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 2) {
                        continue;
                    }
                    BlockPos p = socket.offset(dx, dy, dz);
                    if (level.ensureCanWrite(p) && !level.isEmptyBlock(p) && level.getFluidState(p).isEmpty()) {
                        setBlockSafe(level, p, slate.defaultBlockState());
                    }
                }
            }
        }

        int spireCount = 1 + (random.nextFloat() < 0.65f ? 1 : 0) + (random.nextFloat() < 0.25f ? 1 : 0);
        List<BlockPos> placedSelenite = new ArrayList<>();

        for (int s = 0; s < spireCount; s++) {
            int length = 3 + random.nextInt(5); // 3..7 blocks long
            // 25°..55° emergence angle relative to horizontal/tangent plane
            double pitch = Math.toRadians(25.0 + random.nextDouble() * 30.0);
            double azimuth = random.nextDouble() * Math.PI * 2.0;

            double vx;
            double vy;
            double vz;
            if (outDir == Direction.UP || outDir == Direction.DOWN) {
                double horiz = Math.cos(pitch);
                vx = Math.cos(azimuth) * horiz;
                vz = Math.sin(azimuth) * horiz;
                vy = (outDir == Direction.UP ? 1.0 : -1.0) * Math.sin(pitch);
            } else {
                // Tilt outward from vertical wall while pitching 25°..55° up/sideways
                double forward = Math.cos(pitch);
                vx = outDir.getStepX() * forward + Math.cos(azimuth) * 0.35;
                vz = outDir.getStepZ() * forward + Math.sin(azimuth) * 0.35;
                vy = Math.sin(pitch) * (random.nextFloat() < 0.8f ? 1.0 : -0.6);
            }
            double lenNorm = Math.max(0.01, Math.sqrt(vx * vx + vy * vy + vz * vz));
            vx /= lenNorm;
            vy /= lenNorm;
            vz /= lenNorm;

            // Slight offset for secondary shards inside the same slate socket
            double sx0 = socket.getX() + 0.5 + (s == 0 ? 0.0 : (random.nextDouble() - 0.5) * 1.2);
            double sy0 = socket.getY() + 0.5 + (s == 0 ? 0.0 : (random.nextDouble() - 0.5) * 0.8);
            double sz0 = socket.getZ() + 0.5 + (s == 0 ? 0.0 : (random.nextDouble() - 0.5) * 1.2);

            for (double t = 0.0; t <= length; t += 0.45) {
                double px = sx0 + vx * t;
                double py = sy0 + vy * t;
                double pz = sz0 + vz * t;
                double rad = t < 1.2 ? 1.15 : Math.max(0.55, 1.15 - (t / length) * 0.65);
                int rBound = Mth.ceil(rad);
                for (int dx = -rBound; dx <= rBound; dx++) {
                    for (int dy = -rBound; dy <= rBound; dy++) {
                        for (int dz = -rBound; dz <= rBound; dz++) {
                            if (dx * dx + dy * dy + dz * dz > rad * rad) {
                                continue;
                            }
                            BlockPos blockPos = BlockPos.containing(px + dx, py + dy, pz + dz);
                            if (!level.ensureCanWrite(blockPos)) {
                                continue;
                            }
                            BlockState cur = level.getBlockState(blockPos);
                            if (cur.is(Blocks.BEDROCK) || (!cur.isAir() && !cur.is(Blocks.WATER) && !cur.is(slate) && t > 1.5)) {
                                continue;
                            }
                            setBlockSafe(level, blockPos, selenite.defaultBlockState());
                            placedSelenite.add(blockPos);
                        }
                    }
                }
            }
        }

        if (placedSelenite.isEmpty()) {
            return false;
        }

        // Stud spire bases & sides with directional selenite_cluster crystals
        int clusters = 0;
        int maxClusters = 6 + random.nextInt(5);
        for (BlockPos cPos : placedSelenite) {
            if (clusters >= maxClusters) {
                break;
            }
            for (Direction dir : Direction.values()) {
                if (random.nextFloat() > 0.30f) {
                    continue;
                }
                BlockPos adj = cPos.relative(dir);
                if (!level.ensureCanWrite(adj)) {
                    continue;
                }
                BlockState adjState = level.getBlockState(adj);
                boolean water = adjState.is(Blocks.WATER);
                if (adjState.isAir() || water) {
                    setBlockSafe(level, adj, cluster.defaultBlockState()
                            .setValue(AmethystClusterBlock.FACING, dir)
                            .setValue(AmethystClusterBlock.WATERLOGGED, water));
                    clusters++;
                    if (clusters >= maxClusters) {
                        break;
                    }
                }
            }
        }
        return true;
    }

    private record SurfaceMatch(BlockPos hostPos, Direction outwardDir) {}

    private @Nullable SurfaceMatch findExposedRockSurface(WorldGenLevel level, BlockPos origin, RandomSource random) {
        for (int tries = 0; tries < 14; tries++) {
            BlockPos probe = origin.offset(random.nextInt(7) - 3, random.nextInt(9) - 4, random.nextInt(7) - 3);
            if (!level.ensureCanWrite(probe)) {
                continue;
            }
            BlockState st = level.getBlockState(probe);
            if (st.isAir() || !level.getFluidState(probe).isEmpty() || st.is(Blocks.BEDROCK)) {
                continue;
            }
            for (Direction dir : Direction.values()) {
                BlockPos air = probe.relative(dir);
                BlockPos air2 = air.relative(dir);
                if (level.ensureCanWrite(air) && level.ensureCanWrite(air2)
                        && level.isEmptyBlock(air) && level.isEmptyBlock(air2)) {
                    return new SurfaceMatch(probe, dir);
                }
            }
        }
        return null;
    }
}
