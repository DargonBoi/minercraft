package com.dargonboi.krasyrum.world.feature.karst;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.KarstFernBlock;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GlowLichenBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Places generous creeping {@code pale_cavern_lichen} mats across Alabaster Karst
 * valley creases, shoreline slopes, and column bases, paired with sparse clumps of
 * {@code karst_fern} and occasional sheltered cenote bridge flora.
 */
public class CavernLichenFeature extends Feature<NoneFeatureConfiguration> {

    public CavernLichenFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        GlowLichenBlock lichen = (GlowLichenBlock) Krasyrum.BLOCKMAP.get("pale_cavern_lichen").get();
        Block slate = Krasyrum.BLOCKMAP.get("karst_slate").get();
        Block volcanicSlate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block alabaster = Krasyrum.BLOCKMAP.get("weathered_alabaster").get();
        Block stone = Krasyrum.BLOCKMAP.get("krasyrum_stone").get();

        int placed = 0;
        long seed = random.nextLong();
        BlockPos centerAir = findAirAdjacentToRock(level, origin, random);
        if (centerAir == null) {
            return false;
        }

        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -5; dz <= 5; dz++) {
                    if (dx * dx + dy * dy + dz * dz > 28) {
                        continue;
                    }
                    BlockPos pos = centerAir.offset(dx, dy, dz);
                    if (!level.ensureCanWrite(pos)) {
                        continue;
                    }
                    double n = FeatureHelper.smoothNoise2D((pos.getX() + dy * 0.5) * 0.40, (pos.getZ() - dy * 0.5) * 0.40, seed);
                    if (n < -0.06) {
                        continue;
                    }
                    BlockState cur = level.getBlockState(pos);
                    if (!cur.isAir() && !cur.is(lichen)) {
                        continue;
                    }
                    BlockState candidate = cur.is(lichen) ? cur : lichen.defaultBlockState();
                    boolean anyAttached = false;
                    for (Direction dir : Direction.values()) {
                        BlockPos hostPos = pos.relative(dir);
                        if (!level.ensureCanWrite(hostPos)) {
                            continue;
                        }
                        BlockState host = level.getBlockState(hostPos);
                        if (!(host.is(slate) || host.is(volcanicSlate) || host.is(travertine) || host.is(alabaster) || host.is(stone))) {
                            continue;
                        }
                        if (MultifaceBlock.canAttachTo(level, dir, hostPos, host)) {
                            candidate = candidate.setValue(MultifaceBlock.getFaceProperty(dir), true);
                            anyAttached = true;
                        }
                    }
                    if (anyAttached) {
                        FeatureHelper.setBlockSafe(level, pos, candidate);
                        placed++;
                    }
                }
            }
        }

        // Sparse sheltered bridge flora only when touching water (cenote / rotunda shores)
        boolean nearWater = isNearWater(level, centerAir, 6);
        if (placed > 0 && nearWater) {
            placeShelteredBridgeFlora(level, random, centerAir);
        }

        return placed > 0;
    }

    private BlockPos findAirAdjacentToRock(WorldGenLevel level, BlockPos origin, RandomSource random) {
        for (int i = 0; i < 8; i++) {
            BlockPos p = origin.offset(random.nextInt(5) - 2, random.nextInt(5) - 2, random.nextInt(5) - 2);
            if (!level.ensureCanWrite(p) || !level.isEmptyBlock(p)) {
                continue;
            }
            for (Direction dir : Direction.values()) {
                BlockPos host = p.relative(dir);
                if (level.ensureCanWrite(host) && level.getBlockState(host).isFaceSturdy(level, host, dir.getOpposite())) {
                    return p;
                }
            }
        }
        return null;
    }

    private boolean isNearWater(WorldGenLevel level, BlockPos center, int r) {
        for (int dx = -r; dx <= r; dx += 2) {
            for (int dy = -4; dy <= 2; dy += 2) {
                for (int dz = -r; dz <= r; dz += 2) {
                    BlockPos p = center.offset(dx, dy, dz);
                    if (level.ensureCanWrite(p) && level.getFluidState(p).is(FluidTags.WATER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void placeShelteredBridgeFlora(WorldGenLevel level, RandomSource random, BlockPos center) {
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();
        for (int i = 0; i < 5; i++) {
            BlockPos probe = center.offset(random.nextInt(7) - 3, random.nextInt(5) - 2, random.nextInt(7) - 3);
            BlockPos floor = FeatureHelper.findSurfaceNear(level, probe.getX(), probe.getY(), probe.getZ(), 3);
            if (floor == null || !level.isEmptyBlock(floor.above())) {
                continue;
            }
            if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) {
                continue;
            }
            if (i < 3) {
                FeatureHelper.setBlockSafe(level, floor.above(), steamMoss.defaultBlockState());
            } else {
                Block mush = random.nextFloat() < 0.65f
                        ? ModBlocks.RED_KRASYRUM_MUSHROOM.get()
                        : ModBlocks.ORANGE_KRASYRUM_MUSHROOM.get();
                FeatureHelper.setBlockSafe(level, floor.above(), mush.defaultBlockState());
            }
        }
    }
}
