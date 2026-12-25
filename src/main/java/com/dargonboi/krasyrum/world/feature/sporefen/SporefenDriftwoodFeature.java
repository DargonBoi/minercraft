package com.dargonboi.krasyrum.world.feature.sporefen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Places mossy fallen {@code calcified_log} driftwood trunks (4–8 blocks long)
 * half-buried along flat bog shorelines and peat hummocks, draped with moss carpets
 * and small fungal growths without floating over deep water or open cliffs.
 */
public class SporefenDriftwoodFeature extends Feature<NoneFeatureConfiguration> {

    public SporefenDriftwoodFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos startGround = SporefenFeatureHelper.findSporefenGround(
                level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 4);
        if (startGround == null || startGround.getY() < 101 || startGround.getY() > 134) {
            return false;
        }

        Direction[] horizontals = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        Direction dir = horizontals[random.nextInt(horizontals.length)];
        Direction sideDir = dir.getClockWise();
        int length = 4 + random.nextInt(5); // 4..8 blocks long
        int logY = startGround.getY() + (random.nextFloat() < 0.35F ? 0 : 1); // half-buried vs resting on surface
        int kinkStep = (length >= 6 && random.nextFloat() < 0.45F) ? (2 + random.nextInt(length - 3)) : 99;
        int kinkDir = random.nextBoolean() ? 1 : -1;

        List<BlockPos> placedPositions = new ArrayList<>();
        BlockPos cursor = new BlockPos(startGround.getX(), logY, startGround.getZ());

        // Pass 1: validate entire footprint along length so no segment floats or collides with mushrooms
        for (int i = 0; i < length; i++) {
            if (i == kinkStep) {
                cursor = cursor.relative(sideDir, kinkDir);
            }
            BlockPos seg = i == 0 ? cursor : cursor.relative(dir, i);
            if (!level.ensureCanWrite(seg) || !level.ensureCanWrite(seg.above())) {
                return false;
            }
            BlockState existing = level.getBlockState(seg);
            if (SporefenFeatureHelper.isProtectedFungalOrWood(existing)) {
                return false;
            }
            boolean validSpot = SporefenFeatureHelper.canPlaceFungalBlock(level, seg)
                    || SporefenFeatureHelper.canReplaceTerrainWithMossOrPeat(existing);
            if (!validSpot) {
                return false;
            }
            // Must rest directly on sturdy dry terrain (or at most 1 block sunk in peat)
            BlockPos below1 = seg.below();
            if (!level.ensureCanWrite(below1)
                    || FeatureHelper.isOpenSpace(below1, level)
                    || !level.getBlockState(below1).isFaceSturdy(level, below1, Direction.UP)
                    || !level.getFluidState(below1).isEmpty()) {
                return false;
            }
            placedPositions.add(seg);
        }

        Block logBlock = Krasyrum.BLOCKMAP.get("calcified_log").get();
        BlockState logState = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, dir.getAxis());
        Block karstCarpet = Krasyrum.BLOCKMAP.get("karst_moss_carpet").get();
        Block fenFern = Krasyrum.BLOCKMAP.get("fen_fern").get();
        Block[] smallShrooms = {
                Krasyrum.BLOCKMAP.get("teal_mushroom").get(),
                Krasyrum.BLOCKMAP.get("red_krasyrum_mushroom").get(),
                Krasyrum.BLOCKMAP.get("orange_krasyrum_mushroom").get()
        };

        // Pass 2: place log + drape moss carpets + accent banks with small mushrooms & ferns
        for (BlockPos pos : placedPositions) {
            FeatureHelper.setBlockSafe(level, pos, logState);
            BlockPos above = pos.above();
            if (level.ensureCanWrite(above) && level.isEmptyBlock(above) && level.getFluidState(above).isEmpty()) {
                float r = random.nextFloat();
                if (r < 0.28F) {
                    SporefenFeatureHelper.tryPlaceSteamMossAbove(level, pos);
                } else if (r < 0.42F) {
                    FeatureHelper.setBlockSafe(level, above, karstCarpet.defaultBlockState());
                } else if (r > 0.90F) {
                    Block shroom = smallShrooms[random.nextInt(smallShrooms.length)];
                    FeatureHelper.setBlockSafe(level, above,
                            shroom.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, horizontals[random.nextInt(4)]));
                }
            }

            // Occasional flora tucked right alongside the mossy log
            for (int side : new int[]{-1, 1}) {
                if (random.nextFloat() < 0.22F) {
                    BlockPos sideGround = SporefenFeatureHelper.findSporefenGround(
                            level, pos.relative(sideDir, side).getX(), pos.getY(), pos.relative(sideDir, side).getZ(), 2);
                    if (sideGround == null) {
                        continue;
                    }
                    BlockPos floraPos = sideGround.above();
                    if (level.ensureCanWrite(floraPos) && level.isEmptyBlock(floraPos) && level.getFluidState(floraPos).isEmpty()) {
                        if (random.nextFloat() < 0.55F) {
                            Block shroom = smallShrooms[random.nextInt(smallShrooms.length)];
                            FeatureHelper.setBlockSafe(level, floraPos,
                                    shroom.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, horizontals[random.nextInt(4)]));
                        } else {
                            FeatureHelper.setBlockSafe(level, floraPos, fenFern.defaultBlockState());
                        }
                    }
                }
            }
        }

        return true;
    }
}
