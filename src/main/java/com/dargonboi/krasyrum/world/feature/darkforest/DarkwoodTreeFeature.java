package com.dargonboi.krasyrum.world.feature.darkforest;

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
import net.minecraft.world.level.block.GlowLichenBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Multi-tiered Dark Forest tree generator with root-anchored curved trunks,
 * valid leaf {@code DISTANCE} connectivity, and glowing {@code crimson_lantern_vine}s:
 * <ul>
 *   <li><b>Small (~30%)</b>: Dense 2–4 wide × 1–3 tall crimson undergrowth bushes & saplings.</li>
 *   <li><b>Medium (~45%)</b>: 6–10 tall leaning/curved woodland trees with 2–3 boughs & umbrella canopies.</li>
 *   <li><b>Large (~20%)</b>: 12–18 tall 2×2 buttressed emergent trees breaking the skyline (>= 10 spacing).</li>
 *   <li><b>Extra Large (~5% — Ancient Hollow Elder)</b>: Monumental 3×3 gnarled hollow-root elder with sprawling boughs, glowing dusk-cap/moss heart, and lantern vine drapery (>= 20 spacing).</li>
 * </ul>
 */
public class DarkwoodTreeFeature extends Feature<NoneFeatureConfiguration> {

    public enum TreeTier {
        SMALL(30),
        MEDIUM(45),
        LARGE(20),
        EXTRA_LARGE(5);

        private final int weight;

        TreeTier(int weight) {
            this.weight = weight;
        }

        public static TreeTier roll(RandomSource random) {
            int pick = random.nextInt(100);
            int acc = 0;
            for (TreeTier tier : values()) {
                acc += tier.weight;
                if (pick < acc) {
                    return tier;
                }
            }
            return MEDIUM;
        }
    }

    public DarkwoodTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos ground = DarkForestHelper.findForestGround(
                level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 5);
        if (ground == null || ground.getY() < 102 || ground.getY() > 154) {
            return false;
        }
        if (!DarkForestHelper.isForestTerrain(level.getBlockState(ground))) {
            return false;
        }
        if (DarkForestHelper.hasNearbyWater(level, ground, 7)) {
            return false;
        }

        TreeTier tier = TreeTier.roll(random);
        if (tier == TreeTier.EXTRA_LARGE) {
            if (placeAncientHollowElder(level, ground, random)) {
                return true;
            }
            tier = TreeTier.LARGE;
        }
        if (tier == TreeTier.LARGE) {
            if (placeEmergentTree(level, ground, random)) {
                return true;
            }
            tier = TreeTier.MEDIUM;
        }
        if (tier == TreeTier.MEDIUM) {
            if (placeWoodlandTree(level, ground, random, false)) {
                return true;
            }
            return placeUndergrowthBush(level, ground, random);
        }
        return placeUndergrowthBush(level, ground, random);
    }

    /**
     * Shared entry point for {@code sporewood_thicket}: generates Small, Medium, or
     * Large crimson trees with 7-block spacing against both logs and fungal stems,
     * mixing {@code crimson_lantern_vine} and short {@code mycelial_curtain} drapery.
     */
    public boolean placeTreeForThicket(WorldGenLevel level, BlockPos ground, RandomSource random) {
        float roll = random.nextFloat();
        if (roll < 0.25F && placeEmergentTree(level, ground, random, true)) {
            return true;
        }
        if (roll < 0.72F && placeWoodlandTree(level, ground, random, true)) {
            return true;
        }
        return placeUndergrowthBush(level, ground, random);
    }

    private boolean placeUndergrowthBush(WorldGenLevel level, BlockPos ground, RandomSource random) {
        BlockPos stemBase = ground.above();
        if (!DarkForestHelper.canPlaceForestWoodOrLeaf(level, stemBase) || !hasVerticalAir(level, stemBase, 4)) {
            return false;
        }
        BlockState logY = Krasyrum.BLOCKMAP.get("darkwood_log").get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        List<BlockPos> anchors = new ArrayList<>();
        FeatureHelper.setBlockSafe(level, stemBase, logY);
        anchors.add(stemBase);
        if (random.nextFloat() < 0.45F && DarkForestHelper.canPlaceForestWoodOrLeaf(level, stemBase.above())) {
            FeatureHelper.setBlockSafe(level, stemBase.above(), logY);
            anchors.add(stemBase.above());
        }
        double rx = 1.4 + random.nextDouble() * 0.9;
        double rz = 1.4 + random.nextDouble() * 0.9;
        double ry = 1.2 + random.nextDouble() * 1.1;
        DarkForestHelper.placeCanopyCluster(level, stemBase.above(anchors.size() - 1), rx, rz, ry, anchors, random, false);
        return true;
    }

    private boolean placeWoodlandTree(WorldGenLevel level, BlockPos ground, RandomSource random, boolean inThicket) {
        if (DarkForestHelper.hasNearbyLogOrStem(level, ground, inThicket ? 7 : 5, inThicket)) {
            return false;
        }
        int height = 6 + random.nextInt(5); // 6..10 tall
        if (!hasVerticalAir(level, ground.above(), height + 4)) {
            return false;
        }

        Block logBlock = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        List<BlockPos> logAnchors = new ArrayList<>();

        double leanAngle = random.nextDouble() * Mth.TWO_PI;
        double leanMag = 1.0 + random.nextDouble() * 1.1;
        BlockPos trunkTop = buildCurvedTrunk(level, ground, height, leanAngle, leanMag, false, 3, logAnchors, random);
        if (trunkTop == null) {
            return false;
        }

        int branchCount = 2 + random.nextInt(2);
        List<BlockPos> canopyTips = new ArrayList<>();
        canopyTips.add(trunkTop);

        double baseAzimuth = random.nextDouble() * Mth.TWO_PI;
        for (int b = 0; b < branchCount; b++) {
            double angle = baseAzimuth + (Mth.TWO_PI * b) / branchCount + (random.nextDouble() - 0.5) * 0.55;
            int startDy = Math.max(3, height - 3 + random.nextInt(2));
            BlockPos startNode = findLogNearY(logAnchors, ground.getY() + startDy, trunkTop);
            BlockPos tip = buildBough(level, startNode, angle, 2 + random.nextInt(2), 1 + random.nextInt(2), logBlock, logAnchors);
            canopyTips.add(tip);
        }

        for (int i = 0; i < canopyTips.size(); i++) {
            BlockPos tip = canopyTips.get(i);
            boolean primary = i == 0;
            double rx = (primary ? 2.8 : 2.1) + random.nextDouble() * 0.9;
            double rz = (primary ? 2.6 : 2.0) + random.nextDouble() * 0.8;
            DarkForestHelper.placeCanopyCluster(level, tip.above(), rx, rz, primary ? 2.2 : 1.7, logAnchors, random, true, inThicket);
        }
        return true;
    }

    private boolean placeEmergentTree(WorldGenLevel level, BlockPos ground, RandomSource random) {
        return placeEmergentTree(level, ground, random, false);
    }

    private boolean placeEmergentTree(WorldGenLevel level, BlockPos ground, RandomSource random, boolean inThicket) {
        if (DarkForestHelper.hasNearbyLogOrStem(level, ground, 10, inThicket)) {
            return false;
        }
        FeatureHelper.BasinBounds bounds = FeatureHelper.validateDryBasinFootprint(
                level, ground.getX(), ground.getY(), ground.getZ(), 3.2, 3.2, 3, 3);
        if (bounds == null) {
            return false;
        }
        int height = 12 + random.nextInt(7); // 12..18 tall
        if (!hasVerticalAir(level, ground.above(), height + 5)) {
            return false;
        }

        Block logBlock = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        List<BlockPos> logAnchors = new ArrayList<>();
        double leanAngle = random.nextDouble() * Mth.TWO_PI;
        double leanMag = 1.4 + random.nextDouble() * 1.4;

        BlockPos trunkTop = buildCurvedTrunk(level, ground, height, leanAngle, leanMag, true, 4, logAnchors, random);
        if (trunkTop == null) {
            return false;
        }

        placeSprawlingRoots(level, ground, 4, 2.8, logBlock, logAnchors, random);

        int boughs = 3 + random.nextInt(2);
        double azimuth = random.nextDouble() * Mth.TWO_PI;
        DarkForestHelper.placeCanopyCluster(level, trunkTop.above(), 4.4 + random.nextDouble() * 1.2, 4.1 + random.nextDouble() * 1.1, 2.8, logAnchors, random, true, inThicket);

        for (int b = 0; b < boughs; b++) {
            double angle = azimuth + (Mth.TWO_PI * b) / boughs + (random.nextDouble() - 0.5) * 0.45;
            int startY = ground.getY() + Math.max(6, height - 5 + (b % 3));
            BlockPos startNode = findLogNearY(logAnchors, startY, trunkTop);
            BlockPos tip = buildBough(level, startNode, angle, 3 + random.nextInt(2), 2 + random.nextInt(2), logBlock, logAnchors);
            DarkForestHelper.placeCanopyCluster(level, tip.above(), 2.9 + random.nextDouble() * 0.9, 2.7 + random.nextDouble() * 0.9, 2.1, logAnchors, random, true, inThicket);
        }
        return true;
    }

    private boolean placeAncientHollowElder(WorldGenLevel level, BlockPos ground, RandomSource random) {
        if (ground.getY() < 102 || ground.getY() > 126) {
            return false;
        }
        if (DarkForestHelper.hasNearbyLog(level, ground, 20)) {
            return false;
        }
        FeatureHelper.BasinBounds bounds = FeatureHelper.validateDryBasinFootprint(
                level, ground.getX(), ground.getY(), ground.getZ(), 6.5, 6.5, 3, 3);
        if (bounds == null) {
            return false;
        }
        int height = 14 + random.nextInt(5); // 14..18 tall
        if (!hasVerticalAir(level, ground.above(), height + 6)) {
            return false;
        }

        Block logBlock = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        BlockState logY = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        Block loam = Krasyrum.BLOCKMAP.get("crimson_forest_loam").get();
        Block duskCap = Krasyrum.BLOCKMAP.get("dusk_cap").get();
        Block bracken = Krasyrum.BLOCKMAP.get("crimson_bracken").get();
        GlowLichenBlock lichen = (GlowLichenBlock) Krasyrum.BLOCKMAP.get("pale_cavern_lichen").get();
        Direction[] dirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

        int baseY = bounds.minY();
        BlockPos center = new BlockPos(ground.getX(), baseY, ground.getZ());
        List<BlockPos> logAnchors = new ArrayList<>();

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > 5) {
                    continue;
                }
                BlockPos floorPos = new BlockPos(center.getX() + dx, baseY, center.getZ() + dz);
                if (DarkForestHelper.canReplaceFloorWithLoam(level.getBlockState(floorPos))) {
                    FeatureHelper.setBlockSafe(level, floorPos, loam.defaultBlockState());
                }
                for (int airY = 1; airY <= 4; airY++) {
                    BlockPos clearPos = floorPos.above(airY);
                    if (level.ensureCanWrite(clearPos) && !level.getBlockState(clearPos).is(logBlock)) {
                        FeatureHelper.setBlockSafe(level, clearPos, Blocks.AIR.defaultBlockState());
                    }
                }
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && random.nextFloat() < 0.42F) {
                    BlockPos floraPos = floorPos.above();
                    BlockState accent = random.nextFloat() < 0.60F
                            ? duskCap.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, dirs[random.nextInt(4)])
                            : bracken.defaultBlockState();
                    FeatureHelper.setBlockSafe(level, floraPos, accent);
                }
            }
        }

        int[][] corners = {{-2, -2}, {2, -2}, {2, 2}, {-2, 2}};
        for (int[] c : corners) {
            for (int stepY = 0; stepY <= 5; stepY++) {
                double t = stepY / 5.0;
                int rx = (int) Math.round(Mth.lerp(t, c[0], Integer.signum(c[0])));
                int rz = (int) Math.round(Mth.lerp(t, c[1], Integer.signum(c[1])));
                BlockPos legPos = center.offset(rx, stepY, rz);
                placeColumnPair(level, legPos, logY, logAnchors);
                if (stepY == 0) {
                    DarkForestHelper.anchorLogDownward(level, legPos, logY, 4);
                }
            }
        }

        for (int dy = 5; dy <= height; dy++) {
            double t = (double) (dy - 5) / Math.max(1, height - 5);
            int halfW = t < 0.65 ? 1 : 0;
            for (int dx = -halfW; dx <= halfW; dx++) {
                for (int dz = -halfW; dz <= halfW; dz++) {
                    if (halfW == 1 && Math.abs(dx) == 1 && Math.abs(dz) == 1 && dy > height - 3) {
                        continue;
                    }
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (DarkForestHelper.canPlaceForestWoodOrLeaf(level, pos)) {
                        FeatureHelper.setBlockSafe(level, pos, logY);
                        logAnchors.add(pos);
                        if (dy <= 7 && Math.abs(dx) + Math.abs(dz) == 1 && random.nextFloat() < 0.25F) {
                            BlockPos glowFace = pos.below();
                            if (level.isEmptyBlock(glowFace)) {
                                FeatureHelper.setBlockSafe(level, glowFace, lichen.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.UP), true));
                            }
                        }
                    }
                }
            }
        }

        placeSprawlingRoots(level, center, 5, 4.2, logBlock, logAnchors, random);

        BlockPos trunkTop = center.above(height);
        DarkForestHelper.placeCanopyCluster(level, trunkTop.above(), 5.8 + random.nextDouble() * 1.4, 5.5 + random.nextDouble() * 1.4, 3.2, logAnchors, random, true);

        int boughs = 5;
        double azimuth = random.nextDouble() * Mth.TWO_PI;
        for (int b = 0; b < boughs; b++) {
            double angle = azimuth + (Mth.TWO_PI * b) / boughs + (random.nextDouble() - 0.5) * 0.35;
            BlockPos startNode = center.above(height - 5 + (b % 3));
            BlockPos tip = buildBough(level, startNode, angle, 4 + random.nextInt(3), 2 + random.nextInt(2), logBlock, logAnchors);
            DarkForestHelper.placeCanopyCluster(level, tip.above(), 3.4 + random.nextDouble() * 1.1, 3.2 + random.nextDouble() * 1.0, 2.3, logAnchors, random, true);
        }
        return true;
    }

    private BlockPos buildCurvedTrunk(
            WorldGenLevel level,
            BlockPos baseGround,
            int height,
            double leanAngle,
            double leanMag,
            boolean twoByTwo,
            int rootDepth,
            List<BlockPos> logAnchors,
            RandomSource random
    ) {
        Block logBlock = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        BlockState logY = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        if (!DarkForestHelper.canPlaceForestWoodOrLeaf(level, baseGround.above())) {
            return null;
        }
        FeatureHelper.setBlockSafe(level, baseGround, logY);
        DarkForestHelper.anchorLogDownward(level, baseGround, logY, rootDepth);
        logAnchors.add(baseGround);

        double dirX = Math.cos(leanAngle);
        double dirZ = Math.sin(leanAngle);
        BlockPos prev = baseGround;
        BlockPos top = baseGround;

        for (int dy = 1; dy <= height; dy++) {
            double t = (double) dy / height;
            double curve = Math.pow(t, 1.35) * leanMag;
            int ox = (int) Math.round(dirX * curve);
            int oz = (int) Math.round(dirZ * curve);
            BlockPos curr = baseGround.offset(ox, dy, oz);
            if (!DarkForestHelper.canPlaceForestWoodOrLeaf(level, curr)) {
                return dy >= 4 ? prev : null;
            }
            FeatureHelper.setBlockSafe(level, curr, logY);
            logAnchors.add(curr);

            if (twoByTwo && t < 0.78) {
                for (int[] off : new int[][]{{1, 0}, {0, 1}, {1, 1}}) {
                    BlockPos n = curr.offset(off[0], 0, off[1]);
                    if (DarkForestHelper.canPlaceForestWoodOrLeaf(level, n)) {
                        FeatureHelper.setBlockSafe(level, n, logY);
                        logAnchors.add(n);
                        if (dy == 1) {
                            DarkForestHelper.anchorLogDownward(level, n, logY, rootDepth);
                        }
                    }
                }
            }
            if (prev.getX() != curr.getX() && prev.getZ() != curr.getZ()) {
                BlockPos bridge = new BlockPos(curr.getX(), prev.getY(), prev.getZ());
                if (DarkForestHelper.canPlaceForestWoodOrLeaf(level, bridge)) {
                    FeatureHelper.setBlockSafe(level, bridge, logY);
                    logAnchors.add(bridge);
                }
            }
            prev = curr;
            top = curr;
        }
        return top;
    }

    private BlockPos buildBough(
            WorldGenLevel level,
            BlockPos start,
            double angle,
            int horizLen,
            int riseY,
            Block logBlock,
            List<BlockPos> logAnchors
    ) {
        Direction.Axis axis = Math.abs(Math.cos(angle)) >= Math.abs(Math.sin(angle)) ? Direction.Axis.X : Direction.Axis.Z;
        BlockState boughState = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
        BlockPos curr = start;
        double dx = Math.cos(angle);
        double dz = Math.sin(angle);

        for (int s = 1; s <= horizLen; s++) {
            double t = (double) s / horizLen;
            BlockPos next = start.offset((int) Math.round(dx * s), (int) Math.round(t * riseY), (int) Math.round(dz * s));
            if (DarkForestHelper.canPlaceForestWoodOrLeaf(level, next)) {
                FeatureHelper.setBlockSafe(level, next, boughState);
                logAnchors.add(next);
                curr = next;
            } else {
                break;
            }
        }
        return curr;
    }

    private void placeSprawlingRoots(
            WorldGenLevel level, BlockPos center, int count, double reach, Block logBlock, List<BlockPos> logAnchors, RandomSource random
    ) {
        double rot = random.nextDouble() * Mth.TWO_PI;
        for (int i = 0; i < count; i++) {
            double a = rot + (Mth.TWO_PI * i) / count + (random.nextDouble() - 0.5) * 0.4;
            Direction.Axis axis = Math.abs(Math.cos(a)) >= Math.abs(Math.sin(a)) ? Direction.Axis.X : Direction.Axis.Z;
            BlockState rootState = logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
            for (int r = 1; r <= (int) Math.round(reach); r++) {
                int ox = (int) Math.round(Math.cos(a) * r);
                int oz = (int) Math.round(Math.sin(a) * r);
                BlockPos g = DarkForestHelper.findForestGround(level, center.getX() + ox, center.getY(), center.getZ() + oz, 2);
                if (g == null) {
                    continue;
                }
                BlockPos placePos = (r == 1) ? g.above() : g;
                if (DarkForestHelper.canPlaceForestWoodOrLeaf(level, placePos) || DarkForestHelper.canReplaceFloorWithLoam(level.getBlockState(placePos))) {
                    FeatureHelper.setBlockSafe(level, placePos, rootState);
                    DarkForestHelper.anchorLogDownward(level, placePos, rootState, 3);
                    logAnchors.add(placePos);
                }
            }
        }
    }

    private void placeColumnPair(WorldGenLevel level, BlockPos pos, BlockState state, List<BlockPos> logAnchors) {
        if (DarkForestHelper.canPlaceForestWoodOrLeaf(level, pos) || DarkForestHelper.canReplaceFloorWithLoam(level.getBlockState(pos))) {
            FeatureHelper.setBlockSafe(level, pos, state);
            logAnchors.add(pos);
        }
        BlockPos side = pos.east();
        if (DarkForestHelper.canPlaceForestWoodOrLeaf(level, side)) {
            FeatureHelper.setBlockSafe(level, side, state);
            logAnchors.add(side);
        }
    }

    private static BlockPos findLogNearY(List<BlockPos> logs, int targetY, BlockPos fallback) {
        for (BlockPos p : logs) {
            if (p.getY() == targetY) {
                return p;
            }
        }
        return fallback;
    }

    private static boolean hasVerticalAir(WorldGenLevel level, BlockPos start, int height) {
        for (int dy = 0; dy < height; dy++) {
            BlockPos check = start.above(dy);
            if (!level.ensureCanWrite(check) || !level.isEmptyBlock(check) || !level.getFluidState(check).isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
