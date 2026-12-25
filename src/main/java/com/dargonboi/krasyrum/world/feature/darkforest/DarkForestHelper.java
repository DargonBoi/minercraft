package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.dargonboi.krasyrum.world.feature.sporefen.SporefenFeatureHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Shared terrain checks, BFS/distance-safe leaf placement, root anchoring, and
 * hanging lantern vine helpers for the Krasyrum Dark Forest overhaul.
 */
public final class DarkForestHelper {

    private DarkForestHelper() {
    }

    public static boolean isProtectedForestStructure(BlockState state) {
        if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) {
            return true;
        }
        return state.is(Krasyrum.BLOCKMAP.get("crimson_lantern_vine").get())
                || state.is(Krasyrum.BLOCKMAP.get("crimson_lantern_vine_plant").get());
    }

    public static boolean isForestTerrain(BlockState state) {
        return state.is(Krasyrum.BLOCKMAP.get("crimson_forest_loam").get())
                || state.is(Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get())
                || state.is(Krasyrum.BLOCKMAP.get("volcanic_slate").get())
                || state.is(Krasyrum.BLOCKMAP.get("krasyrum_stone").get())
                || state.is(Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get())
                || state.is(Krasyrum.BLOCKMAP.get("mycelial_peat").get())
                || state.is(Krasyrum.BLOCKMAP.get("spore_crusted_slate").get());
    }

    public static boolean canReplaceFloorWithLoam(BlockState state) {
        if (state.isAir() || isProtectedForestStructure(state)) {
            return false;
        }
        return state.is(Krasyrum.BLOCKMAP.get("crimson_forest_loam").get())
                || state.is(Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get())
                || state.is(Krasyrum.BLOCKMAP.get("volcanic_slate").get())
                || state.is(Krasyrum.BLOCKMAP.get("krasyrum_stone").get())
                || state.is(Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get());
    }

    public static boolean canPlaceForestWoodOrLeaf(WorldGenLevel level, BlockPos pos) {
        if (!level.ensureCanWrite(pos)) {
            return false;
        }
        BlockState existing = level.getBlockState(pos);
        if (!level.getFluidState(pos).isEmpty() || existing.is(BlockTags.LOGS)) {
            return false;
        }
        return existing.isAir()
                || existing.is(BlockTags.LEAVES)
                || existing.is(Krasyrum.BLOCKMAP.get("crimson_bracken").get())
                || existing.is(Krasyrum.BLOCKMAP.get("dusk_cap").get())
                || existing.is(Krasyrum.BLOCKMAP.get("dark_fungus").get())
                || existing.is(Krasyrum.BLOCKMAP.get("dark_fungus_clump").get());
    }

    public static @Nullable BlockPos findForestGround(WorldGenLevel level, int x, int refY, int z, int searchRange) {
        Block bracken = Krasyrum.BLOCKMAP.get("crimson_bracken").get();
        Block duskCap = Krasyrum.BLOCKMAP.get("dusk_cap").get();
        Block darkFungus = Krasyrum.BLOCKMAP.get("dark_fungus").get();
        Block darkClump = Krasyrum.BLOCKMAP.get("dark_fungus_clump").get();
        Block vineHead = Krasyrum.BLOCKMAP.get("crimson_lantern_vine").get();
        Block vineBody = Krasyrum.BLOCKMAP.get("crimson_lantern_vine_plant").get();

        for (int dy = searchRange; dy >= -searchRange; dy--) {
            BlockPos pos = new BlockPos(x, refY + dy, z);
            if (!level.ensureCanWrite(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (FeatureHelper.isOpenSpace(pos, level)
                    || state.is(BlockTags.LOGS)
                    || state.is(BlockTags.LEAVES)
                    || state.is(bracken)
                    || state.is(duskCap)
                    || state.is(darkFungus)
                    || state.is(darkClump)
                    || state.is(vineHead)
                    || state.is(vineBody)) {
                continue;
            }
            if (!level.getFluidState(pos).isEmpty() || !state.isFaceSturdy(level, pos, Direction.UP)) {
                continue;
            }
            BlockPos above = pos.above();
            if (!level.ensureCanWrite(above) || !level.getFluidState(above).isEmpty()) {
                continue;
            }
            BlockState aboveState = level.getBlockState(above);
            if (aboveState.isAir() || aboveState.is(bracken) || aboveState.is(BlockTags.LEAVES)) {
                return pos;
            }
        }
        return null;
    }

    public static void anchorLogDownward(WorldGenLevel level, BlockPos start, BlockState logState, int maxDepth) {
        BlockPos.MutableBlockPos cursor = start.mutable();
        for (int d = 0; d < maxDepth; d++) {
            cursor.move(Direction.DOWN);
            if (!level.ensureCanWrite(cursor)) {
                break;
            }
            BlockState existing = level.getBlockState(cursor);
            if (!FeatureHelper.isOpenSpace(cursor, level)
                    && existing.isFaceSturdy(level, cursor, Direction.UP)
                    && level.getFluidState(cursor).isEmpty()) {
                break;
            }
            if (FeatureHelper.isOpenSpace(cursor, level) || canPlaceForestWoodOrLeaf(level, cursor)) {
                FeatureHelper.setBlockSafe(level, cursor, logState);
            } else {
                break;
            }
        }
    }

    /**
     * Places an organic, non-decaying leaf crown centered at {@code crownCenter}
     * with valid {@code DISTANCE} computed from nearby log anchors so canopies
     * remain lush without decaying.
     */
    public static void placeCanopyCluster(
            WorldGenLevel level,
            BlockPos crownCenter,
            double rx,
            double rz,
            double ry,
            List<BlockPos> logAnchors,
            RandomSource random,
            boolean hangLanternVines
    ) {
        placeCanopyCluster(level, crownCenter, rx, rz, ry, logAnchors, random, hangLanternVines, false);
    }

    public static void placeCanopyCluster(
            WorldGenLevel level,
            BlockPos crownCenter,
            double rx,
            double rz,
            double ry,
            List<BlockPos> logAnchors,
            RandomSource random,
            boolean hangLanternVines,
            boolean mixMycelialCurtains
    ) {
        Block leaves = Krasyrum.BLOCKMAP.get("darkwood_leaves").get();
        BlockState baseLeaf = leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, false);
        int crXZ = Mth.ceil(Math.max(rx, rz)) + 1;
        int crY = Mth.ceil(ry);
        long seed = Mth.getSeed(crownCenter) ^ random.nextLong();

        for (int dy = -1; dy <= crY; dy++) {
            for (int dx = -crXZ; dx <= crXZ; dx++) {
                for (int dz = -crXZ; dz <= crXZ; dz++) {
                    double n = FeatureHelper.smoothNoise2D((crownCenter.getX() + dx) * 0.65, (crownCenter.getZ() + dz) * 0.65, seed + dy * 17L);
                    double normXZ = (dx * dx) / (rx * rx) + (dz * dz) / (rz * rz);
                    double normY = dy < 0 ? (dy * dy) / 1.4 : (dy * dy) / (ry * ry + 0.35);
                    if (normXZ + normY > 1.0 + 0.24 * n) {
                        continue;
                    }
                    // Erode sharp outer corners for natural irregular woodland umbrella foliage
                    if (normXZ + normY > 0.85 && random.nextFloat() < 0.32F) {
                        continue;
                    }

                    BlockPos pos = crownCenter.offset(dx, dy, dz);
                    if (!level.ensureCanWrite(pos)) {
                        continue;
                    }
                    BlockState existing = level.getBlockState(pos);
                    if (!existing.isAir() && !existing.is(Krasyrum.BLOCKMAP.get("crimson_bracken").get())) {
                        continue;
                    }

                    int minDist = 6;
                    for (BlockPos logPos : logAnchors) {
                        int manhattan = pos.distManhattan(logPos);
                        if (manhattan < minDist) {
                            minDist = manhattan;
                        }
                    }
                    int validDist = Mth.clamp(minDist, 1, 6);
                    FeatureHelper.setBlockSafe(level, pos, baseLeaf.setValue(LeavesBlock.DISTANCE, validDist));

                    if (hangLanternVines && dy <= 0 && normXZ >= 0.35 && random.nextFloat() < 0.085F) {
                        if (mixMycelialCurtains && random.nextFloat() < 0.40F) {
                            SporefenFeatureHelper.placeHangingCurtainStrand(level, pos.below(), 1 + random.nextInt(3), random);
                        } else {
                            hangLanternVineStrand(level, pos.below(), 1 + random.nextInt(4), random);
                        }
                    }
                }
            }
        }
    }

    public static void hangLanternVineStrand(WorldGenLevel level, BlockPos startAir, int targetLen, RandomSource random) {
        hangLanternVineStrand(level, startAir, targetLen, 2, random);
    }

    public static void hangLanternVineStrand(
            WorldGenLevel level, BlockPos startAir, int targetLen, int minClearanceBelow, RandomSource random
    ) {
        if (!level.ensureCanWrite(startAir) || !level.ensureCanWrite(startAir.above())) {
            return;
        }
        BlockState aboveState = level.getBlockState(startAir.above());
        if (!aboveState.is(BlockTags.LEAVES) && !aboveState.is(BlockTags.LOGS)) {
            return;
        }
        Block head = Krasyrum.BLOCKMAP.get("crimson_lantern_vine").get();
        Block body = Krasyrum.BLOCKMAP.get("crimson_lantern_vine_plant").get();
        int airDepth = 0;
        for (int i = 0; i < targetLen + minClearanceBelow + 1; i++) {
            BlockPos check = startAir.below(i);
            if (!level.ensureCanWrite(check) || !level.isEmptyBlock(check) || !level.getFluidState(check).isEmpty()) {
                break;
            }
            airDepth++;
        }
        int safeLen = Math.min(targetLen, airDepth - minClearanceBelow);
        if (safeLen <= 0) {
            return;
        }
        for (int i = 0; i < safeLen; i++) {
            BlockPos p = startAir.below(i);
            if (i == safeLen - 1) {
                FeatureHelper.setBlockSafe(level, p, head.defaultBlockState().setValue(GrowingPlantHeadBlock.AGE, random.nextInt(18)));
            } else {
                FeatureHelper.setBlockSafe(level, p, body.defaultBlockState());
            }
        }
    }

    public static boolean hasNearbyWater(WorldGenLevel level, BlockPos center, int radius) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -9; dy <= 6; dy++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.ensureCanWrite(cursor) && !level.getFluidState(cursor).isEmpty()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static boolean hasNearbyLog(WorldGenLevel level, BlockPos center, int radius) {
        return hasNearbyLogOrStem(level, center, radius, false);
    }

    public static boolean hasNearbyLogOrStem(WorldGenLevel level, BlockPos center, int radius, boolean includeFungalStem) {
        Block log = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        Block stem = Krasyrum.BLOCKMAP.get("fungal_stem").get();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                for (int dy = -5; dy <= 10; dy += 2) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.ensureCanWrite(cursor)) {
                        BlockState st = level.getBlockState(cursor);
                        if (st.is(log) || (includeFungalStem && st.is(stem))) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }
}
