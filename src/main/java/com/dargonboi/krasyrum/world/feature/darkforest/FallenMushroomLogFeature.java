package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.BarkShelfFungusBlock;
import com.dargonboi.krasyrum.block.SteamMossBlock;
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
 * Generates grounded fallen logs ({@code darkwood_log} 1x1 / 2x2 or rare pale
 * {@code calcified_log}) oriented along X or Z in {@code krasyrum:krasyrum_dark_forest},
 * optionally paired with an upright broken stump, {@code bark_shelf_fungus} on both
 * sides, top-growing mixed mushrooms (Red, Orange, Dusk Cap, Teal), and mossy rot.
 */
public class FallenMushroomLogFeature extends Feature<NoneFeatureConfiguration> {

    public FallenMushroomLogFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos startGround = DarkForestHelper.findForestGround(
                level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 4);
        if (startGround == null || startGround.getY() < 102 || startGround.getY() > 148) {
            return false;
        }
        if (!DarkForestHelper.isForestTerrain(level.getBlockState(startGround))) {
            return false;
        }
        if (DarkForestHelper.hasNearbyWater(level, startGround, 8)) {
            return false;
        }

        boolean isCalcified = random.nextFloat() < 0.18F;
        boolean twoByTwo = !isCalcified && random.nextFloat() < 0.25F;
        int len = isCalcified ? (5 + random.nextInt(4)) : (5 + random.nextInt(5)); // 5..9 blocks

        Direction[] cardinals = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        Direction dir = cardinals[random.nextInt(cardinals.length)];
        Direction sideDir = dir.getClockWise();
        Direction.Axis axis = dir.getAxis();

        // Pre-validate every column: require >= 75% direct solid terrain grounding (no floating across ravines)
        List<BlockPos> baseLine = new ArrayList<>();
        int solidSupportCols = 0;
        int totalCols = 0;

        for (int i = 0; i < len; i++) {
            BlockPos colGround = DarkForestHelper.findForestGround(
                    level,
                    startGround.getX() + dir.getStepX() * i,
                    startGround.getY(),
                    startGround.getZ() + dir.getStepZ() * i,
                    2
            );
            int targetY = (colGround != null) ? (colGround.getY() + 1) : (startGround.getY() + 1);
            // Step down slightly on gentle slopes without bridging tall drops
            if (Math.abs(targetY - (startGround.getY() + 1)) > 1) {
                return false;
            }
            BlockPos seg = new BlockPos(startGround.getX() + dir.getStepX() * i, targetY, startGround.getZ() + dir.getStepZ() * i);
            int width = twoByTwo ? 2 : 1;
            for (int w = 0; w < width; w++) {
                BlockPos cell = w == 0 ? seg : seg.relative(sideDir, w);
                if (!level.ensureCanWrite(cell) || !level.ensureCanWrite(cell.above()) || !level.ensureCanWrite(cell.below())) {
                    return false;
                }
                BlockState existing = level.getBlockState(cell);
                if (DarkForestHelper.isProtectedForestStructure(existing) || !level.getFluidState(cell).isEmpty()) {
                    return false;
                }
                if (!DarkForestHelper.canPlaceForestWoodOrLeaf(level, cell) && !DarkForestHelper.canReplaceFloorWithLoam(existing)) {
                    return false;
                }
                totalCols++;
                BlockPos below = cell.below();
                if (!FeatureHelper.isOpenSpace(below, level)
                        && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                        && level.getFluidState(below).isEmpty()) {
                    solidSupportCols++;
                }
            }
            baseLine.add(seg);
        }

        if (totalCols == 0 || (solidSupportCols * 4) < (totalCols * 3)) {
            return false; // Require >= 75% grounded directly on solid terrain
        }

        Block logBlock = Krasyrum.BLOCKMAP.get(isCalcified ? "calcified_log" : "darkwood_log").get();
        BlockState horizLog = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
        BlockState vertLog = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();
        Block redShroom = Krasyrum.BLOCKMAP.get("red_krasyrum_mushroom").get();
        Block orangeShroom = Krasyrum.BLOCKMAP.get("orange_krasyrum_mushroom").get();
        Block duskCap = Krasyrum.BLOCKMAP.get("dusk_cap").get();
        Block tealShroom = Krasyrum.BLOCKMAP.get("teal_mushroom").get();
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();
        Block karstCarpet = Krasyrum.BLOCKMAP.get("karst_moss_carpet").get();

        // Optional upright broken stump (1-2 blocks tall) 1-2 blocks behind start end
        if (random.nextFloat() < 0.45F) {
            int gap = 1 + random.nextInt(2);
            BlockPos stumpGround = DarkForestHelper.findForestGround(
                    level,
                    startGround.getX() - dir.getStepX() * gap,
                    startGround.getY(),
                    startGround.getZ() - dir.getStepZ() * gap,
                    2
            );
            if (stumpGround != null && DarkForestHelper.isForestTerrain(level.getBlockState(stumpGround))) {
                int stumpH = 1 + random.nextInt(2);
                for (int h = 1; h <= stumpH; h++) {
                    BlockPos sp = stumpGround.above(h);
                    if (level.ensureCanWrite(sp) && level.isEmptyBlock(sp)) {
                        FeatureHelper.setBlockSafe(level, sp, vertLog);
                    }
                }
                DarkForestHelper.anchorLogDownward(level, stumpGround.above(), vertLog, 2);
            }
        }

        List<BlockPos> placedLogs = new ArrayList<>();
        List<BlockPos> topLogs = new ArrayList<>();

        for (BlockPos seg : baseLine) {
            int width = twoByTwo ? 2 : 1;
            int height = twoByTwo ? 2 : 1;
            for (int w = 0; w < width; w++) {
                for (int h = 0; h < height; h++) {
                    BlockPos p = seg.relative(sideDir, w).above(h);
                    if (!level.ensureCanWrite(p)) {
                        continue;
                    }
                    FeatureHelper.setBlockSafe(level, p, horizLog);
                    placedLogs.add(p);
                    if (h == height - 1) {
                        topLogs.add(p);
                    }
                }
            }
        }

        // 1) Attach bark_shelf_fungus along both vertical sides of the log
        Direction[] sides = {sideDir, sideDir.getOpposite()};
        int shelves = 0;
        for (BlockPos lp : placedLogs) {
            for (Direction sd : sides) {
                if (random.nextFloat() < 0.34F) {
                    BlockPos attach = lp.relative(sd);
                    if (level.ensureCanWrite(attach) && level.isEmptyBlock(attach) && level.getFluidState(attach).isEmpty()) {
                        BlockState ss = shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, sd);
                        if (ss.canSurvive(level, attach)) {
                            FeatureHelper.setBlockSafe(level, attach, ss);
                            shelves++;
                        }
                    }
                }
            }
        }
        // Ensure at least one shelf bracket when possible so fallen mushroom logs read unmistakably
        if (shelves == 0 && !placedLogs.isEmpty()) {
            BlockPos lp = placedLogs.get(placedLogs.size() / 2);
            for (Direction sd : sides) {
                BlockPos attach = lp.relative(sd);
                if (level.ensureCanWrite(attach) && level.isEmptyBlock(attach) && level.getFluidState(attach).isEmpty()) {
                    BlockState ss = shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, sd);
                    if (ss.canSurvive(level, attach)) {
                        FeatureHelper.setBlockSafe(level, attach, ss);
                        break;
                    }
                }
            }
        }

        // 2) Top-growing diverse mushrooms (Red, Orange, Dusk Cap, occasional Teal) + mossy rot
        int mossPlaced = 0;
        int shroomsPlaced = 0;
        for (BlockPos lp : topLogs) {
            BlockPos above = lp.above();
            if (!level.ensureCanWrite(above) || !level.isEmptyBlock(above) || !level.getFluidState(above).isEmpty()) {
                continue;
            }
            float roll = random.nextFloat();
            if (roll < 0.38F) {
                Block m = pickTopMushroom(random, redShroom, orangeShroom, duskCap, tealShroom);
                BlockState ms = m.defaultBlockState();
                if (ms.hasProperty(HorizontalDirectionalBlock.FACING)) {
                    ms = ms.setValue(HorizontalDirectionalBlock.FACING, cardinals[random.nextInt(4)]);
                }
                FeatureHelper.setBlockSafe(level, above, ms);
                shroomsPlaced++;
            } else if (roll < 0.56F && mossPlaced < 2) {
                Block moss = random.nextBoolean() && SteamMossBlock.isValidSubstrate(horizLog) ? steamMoss : karstCarpet;
                FeatureHelper.setBlockSafe(level, above, moss.defaultBlockState());
                mossPlaced++;
            }
        }
        if (shroomsPlaced == 0 && !topLogs.isEmpty()) {
            BlockPos above = topLogs.get(random.nextInt(topLogs.size())).above();
            if (level.ensureCanWrite(above) && level.isEmptyBlock(above) && level.getFluidState(above).isEmpty()) {
                Block m = pickTopMushroom(random, redShroom, orangeShroom, duskCap, tealShroom);
                BlockState ms = m.defaultBlockState();
                if (ms.hasProperty(HorizontalDirectionalBlock.FACING)) {
                    ms = ms.setValue(HorizontalDirectionalBlock.FACING, cardinals[random.nextInt(4)]);
                }
                FeatureHelper.setBlockSafe(level, above, ms);
            }
        }

        return true;
    }

    private static Block pickTopMushroom(RandomSource random, Block red, Block orange, Block dusk, Block teal) {
        float r = random.nextFloat();
        if (r < 0.30F) return dusk;
        if (r < 0.58F) return red;
        if (r < 0.84F) return orange;
        return teal;
    }
}
