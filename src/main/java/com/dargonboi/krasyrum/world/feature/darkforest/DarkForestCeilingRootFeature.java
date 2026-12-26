package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.dargonboi.krasyrum.world.feature.sporefen.SporefenFeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Scans upward from open Dark Forest cavern air (never Heightmap) to hang sparse
 * dark roots and {@code volcanic_slate} stalactite ribs descending 4–14 blocks into
 * the midnight slate-blue ceiling fog, occasionally tipped with warm lantern vines.
 */
public class DarkForestCeilingRootFeature extends Feature<NoneFeatureConfiguration> {

    public DarkForestCeilingRootFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        if (!level.ensureCanWrite(origin) || !level.isEmptyBlock(origin) || !level.getFluidState(origin).isEmpty()) {
            return false;
        }
        BlockPos roof = FeatureHelper.findCeilingAbove(level, origin.getX(), origin.getY(), origin.getZ(), 115);
        if (roof == null) {
            return false;
        }
        BlockState roofState = level.getBlockState(roof);
        if (!level.getFluidState(roof).isEmpty()
                || !roofState.isFaceSturdy(level, roof, Direction.DOWN)
                || !hasBacking(level, roof)) {
            return false;
        }

        int airBelow = 0;
        for (int d = 1; d <= 26; d++) {
            BlockPos check = roof.below(d);
            if (!level.ensureCanWrite(check) || !level.isEmptyBlock(check) || !level.getFluidState(check).isEmpty()) {
                break;
            }
            airBelow++;
        }
        int maxSafe = airBelow - 10;
        if (maxSafe < 4) {
            return false;
        }

        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block log = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        BlockState logY = log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);

        boolean stoneRib = random.nextFloat() < 0.45F;
        int len = Math.min(maxSafe, 4 + random.nextInt(11)); // 4..14 blocks
        BlockPos tip = roof;

        for (int d = 1; d <= len; d++) {
            BlockPos pos = roof.below(d);
            if (!level.isEmptyBlock(pos)) {
                break;
            }
            if (stoneRib) {
                FeatureHelper.setBlockSafe(level, pos, slate.defaultBlockState());
                if (d <= 3) {
                    for (Direction dir : Direction.Plane.HORIZONTAL) {
                        if (random.nextFloat() < 0.45F && level.isEmptyBlock(pos.relative(dir))) {
                            FeatureHelper.setBlockSafe(level, pos.relative(dir), slate.defaultBlockState());
                        }
                    }
                }
            } else {
                // Organic gently twisting dark ceiling root
                int ox = d > 4 && random.nextFloat() < 0.25F ? (random.nextBoolean() ? 1 : -1) : 0;
                int oz = d > 4 && ox == 0 && random.nextFloat() < 0.25F ? (random.nextBoolean() ? 1 : -1) : 0;
                BlockPos target = (ox != 0 || oz != 0) && level.isEmptyBlock(pos.offset(ox, 0, oz))
                        ? pos.offset(ox, 0, oz) : pos;
                FeatureHelper.setBlockSafe(level, pos, logY);
                if (!target.equals(pos)) {
                    FeatureHelper.setBlockSafe(level, target, logY);
                    pos = target;
                }
                if (d <= 2) {
                    for (Direction dir : Direction.Plane.HORIZONTAL) {
                        if (random.nextFloat() < 0.35F && level.isEmptyBlock(pos.relative(dir))) {
                            FeatureHelper.setBlockSafe(level, pos.relative(dir), logY);
                        }
                    }
                }
            }
            tip = pos;
        }

        boolean inThicket = FeatureHelper.isSafeBiomeRead(level, origin)
                && level.getBiome(origin).unwrapKey()
                .map(k -> "sporewood_thicket".equals(k.identifier().getPath()))
                .orElse(false);

        if (!stoneRib && inThicket && random.nextFloat() < 0.45F) {
            SporefenFeatureHelper.placeHangingCurtainStrand(level, tip.below(), 3 + random.nextInt(5), random);
        } else if (!stoneRib && random.nextFloat() < 0.40F) {
            DarkForestHelper.hangLanternVineStrand(level, tip.below(), 1 + random.nextInt(3), random);
        } else if (inThicket && stoneRib && random.nextFloat() < 0.35F && level.isEmptyBlock(tip.below())) {
            FeatureHelper.setBlockSafe(level, tip.below(), Krasyrum.BLOCKMAP.get("luminous_spore_pod").get().defaultBlockState());
        }
        return true;
    }

    private static boolean hasBacking(WorldGenLevel level, BlockPos roof) {
        BlockPos above = roof.above();
        return level.ensureCanWrite(above) && !level.isEmptyBlock(above) && level.getFluidState(above).isEmpty();
    }
}
