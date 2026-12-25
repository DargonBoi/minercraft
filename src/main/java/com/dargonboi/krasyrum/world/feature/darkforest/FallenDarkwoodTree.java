package com.dargonboi.krasyrum.world.feature.darkforest;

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
 * Generates horizontal 4–8 block fallen Dark Forest trunks resting on loam and
 * overgrown stone, topped with small glowing mushrooms and crimson bracken along banks.
 */
public class FallenDarkwoodTree<N> extends Feature<NoneFeatureConfiguration> {

    public FallenDarkwoodTree(Codec<NoneFeatureConfiguration> pCodec) {
        super(pCodec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> pContext) {
        WorldGenLevel level = pContext.level();
        RandomSource random = pContext.random();
        BlockPos startGround = DarkForestHelper.findForestGround(
                level, pContext.origin().getX(), pContext.origin().getY(), pContext.origin().getZ(), 4);
        if (startGround == null || startGround.getY() < 102 || startGround.getY() > 146) {
            return false;
        }
        if (!DarkForestHelper.isForestTerrain(level.getBlockState(startGround))) {
            return false;
        }
        if (DarkForestHelper.hasNearbyWater(level, startGround, 8)) {
            return false;
        }

        Direction[] dirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        Direction dir = dirs[random.nextInt(dirs.length)];
        Direction sideDir = dir.getClockWise();
        int trunkLength = 4 + random.nextInt(5);
        int logY = startGround.getY() + (random.nextFloat() < 0.30F ? 0 : 1);
        int kinkIdx = (trunkLength >= 6 && random.nextFloat() < 0.4F) ? (2 + random.nextInt(trunkLength - 3)) : 99;
        int kinkSign = random.nextBoolean() ? 1 : -1;

        List<BlockPos> segments = new ArrayList<>();
        BlockPos cursor = new BlockPos(startGround.getX(), logY, startGround.getZ());

        for (int i = 0; i < trunkLength; i++) {
            if (i == kinkIdx) {
                cursor = cursor.relative(sideDir, kinkSign);
            }
            BlockPos seg = i == 0 ? cursor : cursor.relative(dir, i);
            if (!level.ensureCanWrite(seg) || !level.ensureCanWrite(seg.above())) {
                return false;
            }
            BlockState existing = level.getBlockState(seg);
            if (DarkForestHelper.isProtectedForestStructure(existing)) {
                return false;
            }
            if (!DarkForestHelper.canPlaceForestWoodOrLeaf(level, seg) && !DarkForestHelper.canReplaceFloorWithLoam(existing)) {
                return false;
            }
            BlockPos below = seg.below();
            if (!level.ensureCanWrite(below)
                    || FeatureHelper.isOpenSpace(below, level)
                    || !level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                    || !level.getFluidState(below).isEmpty()) {
                return false;
            }
            segments.add(seg);
        }

        BlockState logState = Krasyrum.BLOCKMAP.get("darkwood_log").get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, dir.getAxis());
        Block bracken = Krasyrum.BLOCKMAP.get("crimson_bracken").get();
        Block duskCap = Krasyrum.BLOCKMAP.get("dusk_cap").get();
        Block redShroom = Krasyrum.BLOCKMAP.get("red_krasyrum_mushroom").get();
        Block orangeShroom = Krasyrum.BLOCKMAP.get("orange_krasyrum_mushroom").get();
        Block darkFungus = Krasyrum.BLOCKMAP.get("dark_fungus").get();

        for (BlockPos pos : segments) {
            FeatureHelper.setBlockSafe(level, pos, logState);
            BlockPos top = pos.above();
            if (level.ensureCanWrite(top) && level.isEmptyBlock(top) && level.getFluidState(top).isEmpty() && random.nextFloat() < 0.28F) {
                Block accent = switch (random.nextInt(4)) {
                    case 0 -> duskCap;
                    case 1 -> redShroom;
                    case 2 -> orangeShroom;
                    default -> darkFungus;
                };
                BlockState s = accent.defaultBlockState();
                if (s.hasProperty(HorizontalDirectionalBlock.FACING)) {
                    s = s.setValue(HorizontalDirectionalBlock.FACING, dirs[random.nextInt(4)]);
                }
                FeatureHelper.setBlockSafe(level, top, s);
            }

            for (int side : new int[]{-1, 1}) {
                if (random.nextFloat() < 0.28F) {
                    BlockPos sg = DarkForestHelper.findForestGround(level, pos.relative(sideDir, side).getX(), pos.getY(), pos.relative(sideDir, side).getZ(), 2);
                    if (sg == null || !DarkForestHelper.isForestTerrain(level.getBlockState(sg))) {
                        continue;
                    }
                    BlockPos floraPos = sg.above();
                    if (level.ensureCanWrite(floraPos) && level.isEmptyBlock(floraPos) && level.getFluidState(floraPos).isEmpty()) {
                        BlockState floraState = random.nextFloat() < 0.62F
                                ? bracken.defaultBlockState()
                                : duskCap.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, dirs[random.nextInt(4)]);
                        FeatureHelper.setBlockSafe(level, floraPos, floraState);
                    }
                }
            }
        }
        return true;
    }
}
