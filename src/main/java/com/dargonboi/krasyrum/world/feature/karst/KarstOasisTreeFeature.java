package com.dargonboi.krasyrum.world.feature.karst;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.KarstFernBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Generates three lush, fully connected oasis tree & shrub silhouettes strictly
 * inside {@code verdant_karst_spires} (running in VEGETAL_DECORATION after stone spires):
 * 1) Lush Karst Shrubs (45%, 2–4 wide, 1–3 tall),
 * 2) Gnarled Karst Trees (38%, 4–7 tall with umbrella/dome canopies & drooping corners),
 * 3) Tall Oasis Canopy Trees (17%, 7–11 tall with multi-tiered leafy crowns).
 */
public class KarstOasisTreeFeature extends Feature<NoneFeatureConfiguration> {

    public KarstOasisTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        BlockPos floor = FeatureHelper.findSurfaceNear(level, origin.getX(), origin.getY(), origin.getZ(), 8);
        if (floor == null || floor.getY() < 103 || floor.getY() > 173) {
            return false;
        }
        BlockState floorState = level.getBlockState(floor);
        BlockState belowFloorState = level.getBlockState(floor.below());
        if (!level.getFluidState(floor.above()).isEmpty()
                || FeatureHelper.isOpenSpace(floor.below(), level)
                || floorState.is(BlockTags.LOGS)
                || floorState.is(BlockTags.LEAVES)
                || belowFloorState.is(BlockTags.LOGS)
                || belowFloorState.is(BlockTags.LEAVES)
                || (!FeatureHelper.canReplaceWithKarstMoss(floorState) && !floorState.is(Krasyrum.BLOCKMAP.get("karst_moss").get()))) {
            return false;
        }

        Block log = Krasyrum.BLOCKMAP.get("calcified_log").get();
        Block leaves = Krasyrum.BLOCKMAP.get("karst_leaves").get();
        Block moss = Krasyrum.BLOCKMAP.get("karst_moss").get();
        Block carpet = Krasyrum.BLOCKMAP.get("karst_moss_carpet").get();
        Block fern = Krasyrum.BLOCKMAP.get("karst_fern").get();
        Block blossom = Krasyrum.BLOCKMAP.get("karst_blossom").get();

        // Measure open headroom directly above base
        int headroom = 0;
        for (int dy = 1; dy <= 14; dy++) {
            BlockPos check = floor.above(dy);
            if (!level.ensureCanWrite(check) || (!isFloraReplaceable(level.getBlockState(check), carpet, fern, blossom) && !level.isEmptyBlock(check))) {
                break;
            }
            headroom++;
        }
        if (headroom < 3) {
            return false;
        }

        float silhouetteRoll = random.nextFloat();
        boolean placed;
        if (headroom >= 9 && silhouetteRoll < 0.17f) {
            placed = placeTallOasisTree(level, random, floor, headroom, log, leaves, carpet, fern, blossom, moss);
        } else if (headroom >= 6 && silhouetteRoll < 0.55f) {
            placed = placeGnarledKarstTree(level, random, floor, headroom, log, leaves, carpet, fern, blossom, moss);
        } else {
            placed = placeLeafyShrub(level, random, floor, log, leaves, carpet, fern, blossom, moss);
        }

        if (!placed) {
            return false;
        }

        // Lush moss, carpet & blossom groundcover underneath roots
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz > 10) {
                    continue;
                }
                BlockPos g = FeatureHelper.findSurfaceNear(level, floor.getX() + dx, floor.getY(), floor.getZ() + dz, 3);
                if (g == null || !level.getFluidState(g.above()).isEmpty()) {
                    continue;
                }
                BlockState gState = level.getBlockState(g);
                if (gState.is(BlockTags.LOGS) || gState.is(BlockTags.LEAVES)) {
                    continue;
                }
                if (random.nextFloat() < 0.78f && FeatureHelper.canReplaceWithKarstMoss(gState)) {
                    FeatureHelper.setBlockSafe(level, g, moss.defaultBlockState());
                }
                BlockPos above = g.above();
                if (level.ensureCanWrite(above) && level.isEmptyBlock(above)) {
                    float fRoll = random.nextFloat();
                    if (fRoll < 0.28f) {
                        FeatureHelper.setBlockSafe(level, above, carpet.defaultBlockState());
                    } else if (fRoll < 0.45f && KarstFernBlock.isValidSubstrate(level.getBlockState(g))) {
                        FeatureHelper.setBlockSafe(level, above, fern.defaultBlockState());
                    } else if (fRoll < 0.58f) {
                        FeatureHelper.setBlockSafe(level, above, blossom.defaultBlockState());
                    }
                }
            }
        }
        return true;
    }

    private boolean placeLeafyShrub(
            WorldGenLevel level, RandomSource random, BlockPos floor,
            Block log, Block leaves, Block carpet, Block fern, Block blossom, Block moss
    ) {
        List<BlockPos> logPositions = new ArrayList<>();
        anchorBaseLog(level, floor, log, moss, logPositions);
        if (random.nextFloat() < 0.55f) {
            BlockPos upper = floor.above(2);
            if (canPlaceLog(level, upper, carpet, fern, blossom)) {
                FeatureHelper.setBlockSafe(level, upper, log.defaultBlockState());
                logPositions.add(upper);
            }
        }

        double rx = 1.5 + random.nextDouble() * 0.9; // 2..4 wide
        int maxH = 1 + random.nextInt(3);            // 1..3 tall
        BlockPos moundCenter = floor.above(1);
        for (int dy = 0; dy < maxH; dy++) {
            double r = rx * (dy == maxH - 1 && maxH > 1 ? 0.62 : 1.0);
            int b = Mth.ceil(r);
            for (int dx = -b; dx <= b; dx++) {
                for (int dz = -b; dz <= b; dz++) {
                    if (dx * dx + dz * dz > r * r + 0.35) {
                        continue;
                    }
                    placeConnectedLeaf(level, moundCenter.offset(dx, dy, dz), logPositions, leaves, carpet, fern, blossom);
                }
            }
        }
        return true;
    }

    private boolean placeGnarledKarstTree(
            WorldGenLevel level, RandomSource random, BlockPos floor, int headroom,
            Block log, Block leaves, Block carpet, Block fern, Block blossom, Block moss
    ) {
        int height = Math.min(headroom - 2, 4 + random.nextInt(4)); // 4..7 tall
        if (height < 4) {
            return false;
        }
        Direction leanDir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        List<BlockPos> logPositions = new ArrayList<>();
        anchorBaseLog(level, floor, log, moss, logPositions);

        // Pass 1: Place complete trunk & side branches BEFORE placing leaves (prevents self-collision)
        BlockPos cur = floor.above();
        for (int y = 2; y <= height; y++) {
            if ((y == 3 || y == 5) && random.nextFloat() < 0.72f) {
                cur = cur.relative(leanDir);
            }
            cur = cur.above();
            if (!canPlaceLog(level, cur, carpet, fern, blossom)) {
                break;
            }
            BlockState st = (y == height && random.nextFloat() < 0.45f)
                    ? log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, leanDir.getAxis())
                    : log.defaultBlockState();
            FeatureHelper.setBlockSafe(level, cur, st);
            logPositions.add(cur);
        }

        BlockPos crownCenter = cur;
        int branchCount = 1 + random.nextInt(2);
        List<BlockPos> canopyCenters = new ArrayList<>();
        canopyCenters.add(crownCenter);

        for (int b = 0; b < branchCount; b++) {
            Direction branchDir = b == 0 ? leanDir.getClockWise() : leanDir.getCounterClockWise();
            BlockPos start = logPositions.get(Math.max(1, logPositions.size() - 2 - b));
            BlockPos bPos1 = start.relative(branchDir);
            BlockPos bPos2 = bPos1.relative(branchDir).above();
            if (canPlaceLog(level, bPos1, carpet, fern, blossom)) {
                FeatureHelper.setBlockSafe(level, bPos1, log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, branchDir.getAxis()));
                logPositions.add(bPos1);
                if (random.nextFloat() < 0.7f && canPlaceLog(level, bPos2, carpet, fern, blossom)) {
                    FeatureHelper.setBlockSafe(level, bPos2, log.defaultBlockState());
                    logPositions.add(bPos2);
                    canopyCenters.add(bPos2);
                } else {
                    canopyCenters.add(bPos1.above());
                }
            }
        }

        // Pass 2: Wrap top & branches in a full layered umbrella/dome canopy with drooping edges
        for (int i = 0; i < canopyCenters.size(); i++) {
            BlockPos center = canopyCenters.get(i);
            double radXZ = i == 0 ? (2.2 + random.nextDouble() * 0.7) : (1.5 + random.nextDouble() * 0.5);
            int thickY = i == 0 ? 3 : 2;
            placeDomeCanopy(level, random, center, radXZ, thickY, true, logPositions, leaves, carpet, fern, blossom);
        }
        return true;
    }

    private boolean placeTallOasisTree(
            WorldGenLevel level, RandomSource random, BlockPos floor, int headroom,
            Block log, Block leaves, Block carpet, Block fern, Block blossom, Block moss
    ) {
        int height = Math.min(headroom - 2, 7 + random.nextInt(5)); // 7..11 tall
        if (height < 7) {
            return false;
        }
        Direction leanDir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        Direction sideDir = leanDir.getClockWise();
        List<BlockPos> logPositions = new ArrayList<>();
        anchorBaseLog(level, floor, log, moss, logPositions);

        // Pass 1: Crooked slender trunk rising between spires
        BlockPos cur = floor.above();
        for (int y = 2; y <= height; y++) {
            if (y == 3 || y == 6) {
                cur = cur.relative(leanDir);
            } else if (y == 8 && random.nextFloat() < 0.65f) {
                cur = cur.relative(sideDir);
            }
            cur = cur.above();
            if (!canPlaceLog(level, cur, carpet, fern, blossom)) {
                break;
            }
            FeatureHelper.setBlockSafe(level, cur, log.defaultBlockState());
            logPositions.add(cur);
        }

        // Side boughs generating 2–3 overlapping tiered crowns
        List<BlockPos> tierCenters = new ArrayList<>();
        tierCenters.add(cur);
        int midIdx1 = Math.max(2, (int) (logPositions.size() * 0.55));
        int midIdx2 = Math.max(2, (int) (logPositions.size() * 0.78));

        BlockPos b1 = logPositions.get(midIdx1).relative(sideDir);
        if (canPlaceLog(level, b1, carpet, fern, blossom)) {
            FeatureHelper.setBlockSafe(level, b1, log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, sideDir.getAxis()));
            logPositions.add(b1);
            BlockPos b1Tip = b1.relative(sideDir).above();
            if (canPlaceLog(level, b1Tip, carpet, fern, blossom)) {
                FeatureHelper.setBlockSafe(level, b1Tip, log.defaultBlockState());
                logPositions.add(b1Tip);
                tierCenters.add(b1Tip);
            } else {
                tierCenters.add(b1.above());
            }
        }

        BlockPos b2 = logPositions.get(midIdx2).relative(leanDir.getOpposite());
        if (canPlaceLog(level, b2, carpet, fern, blossom)) {
            FeatureHelper.setBlockSafe(level, b2, log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, leanDir.getAxis()));
            logPositions.add(b2);
            tierCenters.add(b2.above());
        }

        // Pass 2: Full multi-tiered leafy crowns wrapping every trunk tip
        for (int i = 0; i < tierCenters.size(); i++) {
            BlockPos c = tierCenters.get(i);
            double radXZ = i == 0 ? (2.4 + random.nextDouble() * 0.6) : (1.8 + random.nextDouble() * 0.5);
            placeDomeCanopy(level, random, c, radXZ, i == 0 ? 3 : 2, true, logPositions, leaves, carpet, fern, blossom);
        }
        return true;
    }

    private void anchorBaseLog(WorldGenLevel level, BlockPos floor, Block log, Block moss, List<BlockPos> logPositions) {
        // Anchor trunk cleanly into terrain stone/moss without ever touching neighboring logs/leaves
        BlockPos subPos = floor.below();
        if (level.ensureCanWrite(subPos) && FeatureHelper.canReplaceWithKarstMoss(level.getBlockState(subPos))) {
            FeatureHelper.setBlockSafe(level, subPos, moss.defaultBlockState());
        }
        FeatureHelper.setBlockSafe(level, floor, log.defaultBlockState());
        FeatureHelper.setBlockSafe(level, floor.above(), log.defaultBlockState());
        logPositions.add(floor);
        logPositions.add(floor.above());
    }

    private void placeDomeCanopy(
            WorldGenLevel level, RandomSource random, BlockPos center,
            double radXZ, int layersUp, boolean droopEdges,
            List<BlockPos> logPositions, Block leaves, Block carpet, Block fern, Block blossom
    ) {
        // Include dy = 0 so top log sits directly inside the canopy dome
        for (int dy = -1; dy <= layersUp; dy++) {
            double layerScale = dy == layersUp ? 0.55 : (dy == layersUp - 1 ? 0.85 : (dy < 0 ? 0.92 : 1.0));
            double r = radXZ * layerScale;
            int b = Mth.ceil(r + 0.5);
            for (int dx = -b; dx <= b; dx++) {
                for (int dz = -b; dz <= b; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (dy < 0) {
                        // Sparse drooping leaf skirt along outer canopy rim
                        if (!droopEdges || d < r * 0.55 || d > r + 0.25 || random.nextFloat() > 0.45f) {
                            continue;
                        }
                    } else if (d > r + (random.nextDouble() - 0.3) * 0.45) {
                        continue;
                    }
                    placeConnectedLeaf(level, center.offset(dx, dy, dz), logPositions, leaves, carpet, fern, blossom);
                }
            }
        }
        // Guarantee a leaf cap directly above the top center log
        placeConnectedLeaf(level, center.above(), logPositions, leaves, carpet, fern, blossom);
    }

    private void placeConnectedLeaf(
            WorldGenLevel level, BlockPos pos, List<BlockPos> logPositions,
            Block leaves, Block carpet, Block fern, Block blossom
    ) {
        if (!level.ensureCanWrite(pos)) {
            return;
        }
        BlockState existing = level.getBlockState(pos);
        if (!existing.isAir() && !isFloraReplaceable(existing, carpet, fern, blossom)) {
            return;
        }
        int minDist = 7;
        for (BlockPos logPos : logPositions) {
            int manhattan = pos.distManhattan(logPos);
            if (manhattan < minDist) {
                minDist = manhattan;
            }
        }
        int clampedDist = Mth.clamp(minDist, 1, 6);
        BlockState leafState = leaves.defaultBlockState()
                .setValue(LeavesBlock.PERSISTENT, false)
                .setValue(LeavesBlock.DISTANCE, clampedDist);
        FeatureHelper.setBlockSafe(level, pos, leafState);
    }

    private boolean canPlaceLog(WorldGenLevel level, BlockPos pos, Block carpet, Block fern, Block blossom) {
        if (!level.ensureCanWrite(pos)) {
            return false;
        }
        BlockState cur = level.getBlockState(pos);
        return cur.isAir() || isFloraReplaceable(cur, carpet, fern, blossom);
    }

    private boolean isFloraReplaceable(BlockState state, Block carpet, Block fern, Block blossom) {
        return state.is(carpet) || state.is(fern) || state.is(blossom);
    }
}
