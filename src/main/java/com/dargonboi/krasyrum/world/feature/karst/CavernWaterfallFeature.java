package com.dargonboi.krasyrum.world.feature.karst;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import org.jspecify.annotations.Nullable;

/**
 * Generates rare dramatic cavern waterfalls in Alabaster Karst: carves a rimmed
 * travertine spring spout on an elevated cliff/overhang (12–35 blocks above floor),
 * schedules active water flow, and sinks a validated, fully enclosed mirror pool
 * cleanly into flat dry terrain with splash mist.
 */
public class CavernWaterfallFeature extends Feature<NoneFeatureConfiguration> {

    public CavernWaterfallFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        WaterfallSpan span = findWaterfallSpan(level, origin, random);
        if (span == null) {
            return false;
        }

        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block alabaster = Krasyrum.BLOCKMAP.get("weathered_alabaster").get();
        Block marble = Krasyrum.BLOCKMAP.get("marble").get();
        Block slate = Krasyrum.BLOCKMAP.get("karst_slate").get();
        Block selenite = Krasyrum.BLOCKMAP.get("selenite_block").get();
        Block mistStone = Krasyrum.BLOCKMAP.get("waterfall_mist_travertine").get();

        BlockPos poolCenter = span.floorCenter();
        double poolRadius = 3.6 + random.nextDouble() * 1.2;
        long seed = random.nextLong();

        // Full integer-grid flat & dry validation across pool + rim margin (no perched/leaking tubs)
        FeatureHelper.BasinBounds basin = FeatureHelper.validateDryBasinFootprint(
                level, poolCenter.getX(), poolCenter.getY(), poolCenter.getZ(), poolRadius + 1.5, poolRadius + 1.5, 3, 3
        );
        if (basin == null) {
            return false;
        }

        // Sink mirror pool level cleanly to lowest perimeter elevation
        int poolY = Math.min(poolCenter.getY(), basin.minY());
        int bound = Mth.ceil(poolRadius + 1.8);

        for (int dx = -bound; dx <= bound; dx++) {
            for (int dz = -bound; dz <= bound; dz++) {
                double dist = Math.hypot(dx, dz) + FeatureHelper.smoothNoise2D((poolCenter.getX() + dx) * 0.35, (poolCenter.getZ() + dz) * 0.35, seed) * 0.55;
                if (dist <= poolRadius) {
                    int depth = dist <= 1.8 ? 2 : 1;
                    for (int airY = 1; airY <= 6; airY++) {
                        BlockPos airPos = new BlockPos(poolCenter.getX() + dx, poolY + airY, poolCenter.getZ() + dz);
                        if (!level.getBlockState(airPos).isAir() && level.getFluidState(airPos).isEmpty()) {
                            FeatureHelper.setBlockSafe(level, airPos, Blocks.AIR.defaultBlockState());
                        }
                    }
                    FeatureHelper.setBlockSafe(level, new BlockPos(poolCenter.getX() + dx, poolY - depth - 1, poolCenter.getZ() + dz), travertine.defaultBlockState());

                    Block bedMat;
                    if ((dx == 0 && dz == 0) || (Math.abs(dx) + Math.abs(dz) == 1 && (dx + dz) > 0)) {
                        bedMat = mistStone;
                    } else if (dist <= 2.4 && ((Math.abs(dx * 3 + dz * 5) % 5) == 0)) {
                        bedMat = selenite;
                    } else {
                        bedMat = (dx + dz) % 2 == 0 ? marble : travertine;
                    }
                    FeatureHelper.setBlockSafe(level, new BlockPos(poolCenter.getX() + dx, poolY - depth, poolCenter.getZ() + dz), bedMat.defaultBlockState());

                    for (int wy = 0; wy < depth; wy++) {
                        FeatureHelper.setBlockSafe(level, new BlockPos(poolCenter.getX() + dx, poolY - wy, poolCenter.getZ() + dz), Blocks.WATER.defaultBlockState());
                    }
                } else if (dist <= poolRadius + 1.4) {
                    Block rimMat = dist < poolRadius + 0.7 ? travertine : alabaster;
                    FeatureHelper.setBlockSafe(level, new BlockPos(poolCenter.getX() + dx, poolY, poolCenter.getZ() + dz), rimMat.defaultBlockState());
                    FeatureHelper.setBlockSafe(level, new BlockPos(poolCenter.getX() + dx, poolY - 1, poolCenter.getZ() + dz), alabaster.defaultBlockState());
                    FeatureHelper.setBlockSafe(level, new BlockPos(poolCenter.getX() + dx, poolY - 2, poolCenter.getZ() + dz), travertine.defaultBlockState());
                    for (int clearY = 1; clearY <= 3; clearY++) {
                        BlockPos up = new BlockPos(poolCenter.getX() + dx, poolY + clearY, poolCenter.getZ() + dz);
                        if (!level.getBlockState(up).isAir() && level.getFluidState(up).isEmpty()) {
                            FeatureHelper.setBlockSafe(level, up, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }

        BlockPos spout = span.spoutPos();
        Direction outDir = span.outDir();
        Direction sideDir = outDir.getClockWise();
        BlockPos dropLip = spout.relative(outDir);

        FeatureHelper.setBlockSafe(level, spout.below(), slate.defaultBlockState());
        FeatureHelper.setBlockSafe(level, spout.relative(outDir.getOpposite()), travertine.defaultBlockState());
        FeatureHelper.setBlockSafe(level, spout.relative(sideDir), travertine.defaultBlockState());
        FeatureHelper.setBlockSafe(level, spout.relative(sideDir.getOpposite()), travertine.defaultBlockState());
        FeatureHelper.setBlockSafe(level, spout.above(), Blocks.AIR.defaultBlockState());
        FeatureHelper.setBlockSafe(level, dropLip, Blocks.AIR.defaultBlockState());
        FeatureHelper.setBlockSafe(level, dropLip.below(), Blocks.AIR.defaultBlockState());

        FeatureHelper.setBlockSafe(level, spout, Blocks.WATER.defaultBlockState());
        level.scheduleTick(spout, Fluids.WATER, 0);

        return true;
    }

    private record WaterfallSpan(BlockPos spoutPos, Direction outDir, BlockPos floorCenter) {}

    private @Nullable WaterfallSpan findWaterfallSpan(WorldGenLevel level, BlockPos origin, RandomSource random) {
        for (int tries = 0; tries < 10; tries++) {
            BlockPos probe = origin.offset(random.nextInt(7) - 3, random.nextInt(7) - 3, random.nextInt(7) - 3);
            if (!level.ensureCanWrite(probe) || level.isEmptyBlock(probe) || !level.getFluidState(probe).isEmpty()) {
                continue;
            }
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos dropStart = probe.relative(dir);
                if (!level.ensureCanWrite(dropStart) || !level.isEmptyBlock(dropStart)) {
                    continue;
                }
                int airDrop = 0;
                BlockPos hitFloor = null;
                for (int d = 1; d <= 36; d++) {
                    BlockPos cur = dropStart.below(d);
                    if (!level.ensureCanWrite(cur)) {
                        break;
                    }
                    BlockState st = level.getBlockState(cur);
                    if (st.isAir()) {
                        airDrop++;
                    } else if (st.isFaceSturdy(level, cur, Direction.UP) && level.getFluidState(cur).isEmpty()) {
                        hitFloor = cur;
                        break;
                    } else {
                        break;
                    }
                }
                if (hitFloor != null && airDrop >= 12 && airDrop <= 35 && hitFloor.getY() >= 104) {
                    return new WaterfallSpan(probe, dir, hitFloor);
                }
            }
        }
        return null;
    }
}
