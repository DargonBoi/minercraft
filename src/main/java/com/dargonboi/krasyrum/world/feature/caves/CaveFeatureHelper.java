package com.dargonboi.krasyrum.world.feature.caves;

import com.dargonboi.krasyrum.block.CaveSpikeBlock;
import com.dargonboi.krasyrum.block.FluidLoggedSupport;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

/**
 * Shared chunk-safe vertical cave scanning and monotonically tapered speleothem builders
 * for all 8 Cathedral Underground cave biomes.
 */
public final class CaveFeatureHelper {

    public static final int CAVE_MIN_Y = -114;
    public static final int CAVE_MAX_Y = 48;

    private CaveFeatureHelper() {
    }

    public static @Nullable BlockPos findCaveFloor(WorldGenLevel level, int x, int startY, int z, int maxSteps) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, startY, z);
        if (!FeatureHelper.isInsideWriteBounds(level, p) || !level.getBlockState(p).isAir()) {
            return null;
        }
        for (int dy = 1; dy <= maxSteps; dy++) {
            int y = startY - dy;
            if (y < CAVE_MIN_Y - 6) {
                return null;
            }
            p.set(x, y, z);
            if (!FeatureHelper.isInsideWriteBounds(level, p)) {
                return null;
            }
            BlockState st = level.getBlockState(p);
            if (!st.isAir() && st.isFaceSturdy(level, p, Direction.UP)) {
                return p.immutable();
            }
        }
        return null;
    }

    public static @Nullable BlockPos findCaveCeiling(WorldGenLevel level, int x, int startY, int z, int maxSteps) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, startY, z);
        if (!FeatureHelper.isInsideWriteBounds(level, p) || !level.getBlockState(p).isAir()) {
            return null;
        }
        for (int dy = 1; dy <= maxSteps; dy++) {
            int y = startY + dy;
            if (y > CAVE_MAX_Y + 6) {
                return null;
            }
            p.set(x, y, z);
            if (!FeatureHelper.isInsideWriteBounds(level, p)) {
                return null;
            }
            BlockState st = level.getBlockState(p);
            if (!st.isAir() && st.isFaceSturdy(level, p, Direction.DOWN)) {
                return p.immutable();
            }
        }
        return null;
    }

    public static void setSafe(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (pos.getY() >= CAVE_MIN_Y - 12 && pos.getY() <= CAVE_MAX_Y + 8 && FeatureHelper.isInsideWriteBounds(level, pos)) {
            level.setBlock(pos, state, 2);
        }
    }

    public static boolean isContainedForFluid(WorldGenLevel level, BlockPos pos) {
        if (!FeatureHelper.isInsideWriteBounds(level, pos) || !FeatureHelper.isInsideWriteBounds(level, pos.below())) {
            return false;
        }
        BlockState below = level.getBlockState(pos.below());
        if (below.isAir() || below.is(Blocks.BEDROCK)) {
            return false;
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos side = pos.relative(d);
            if (!FeatureHelper.isInsideWriteBounds(level, side)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Anchors a stalactite 2 blocks deep into solid ceiling rock and tapers monotonically
     * from {@code baseRadius} down to a narrow 1x1 tip, optionally finishing in a pointed spike.
     */
    public static @Nullable BlockPos placeTaperedStalactite(
            WorldGenLevel level, BlockPos ceilingAnchor, int length, double baseRadius,
            Function<Integer, BlockState> matAtStep, @Nullable Block tipSpike,
            boolean allowInWater, RandomSource random
    ) {
        if (length < 2) {
            return null;
        }
        // Anchor into solid ceiling; only replace the deeper block if it is already solid rock
        // so thin 1-block shelves never get a stray glowing/stone block poked into open air below/above.
        for (int up = 0; up <= 1; up++) {
            BlockPos root = ceilingAnchor.above(up);
            if (level.ensureCanWrite(root) && (up == 0 || !level.getBlockState(root).isAir())) {
                setSafe(level, root, matAtStep.apply(0));
            }
        }

        BlockPos tip = ceilingAnchor;
        for (int step = 1; step <= length; step++) {
            double t = (double) step / (double) length;
            double rad = baseRadius * Math.pow(1.0 - t, 1.35);
            int rInt = (int) Math.floor(rad);
            if (step == length) {
                rInt = 0;
            }
            BlockPos center = ceilingAnchor.below(step);
            if (!level.ensureCanWrite(center)) {
                break;
            }
            BlockState existing = level.getBlockState(center);
            boolean canReplace = existing.isAir() || (allowInWater && FluidLoggedSupport.isFluidBlock(existing.getFluidState()));
            if (!canReplace) {
                break;
            }

            if (rInt == 0) {
                setSafe(level, center, matAtStep.apply(step));
            } else {
                for (int dx = -rInt; dx <= rInt; dx++) {
                    for (int dz = -rInt; dz <= rInt; dz++) {
                        double dist = Math.sqrt(dx * dx + dz * dz);
                        if (dist > rad + 0.15) {
                            continue;
                        }
                        BlockPos pos = center.offset(dx, 0, dz);
                        if (!level.ensureCanWrite(pos)) continue;
                        BlockState cur = level.getBlockState(pos);
                        if (cur.isAir() || (allowInWater && FluidLoggedSupport.isFluidBlock(cur.getFluidState()))) {
                            setSafe(level, pos, matAtStep.apply(step));
                        }
                    }
                }
            }
            tip = center;
        }

        // Finish with pointed downward needle spike
        if (tipSpike != null) {
            BlockPos sp = tip.below();
            if (level.ensureCanWrite(sp)) {
                BlockState cur = level.getBlockState(sp);
                if (cur.isAir() || (allowInWater && FluidLoggedSupport.isFluidBlock(cur.getFluidState()))) {
                    FluidLoggedSupport.SubmergedFluid fluid = allowInWater
                            ? FluidLoggedSupport.fromFluidState(cur.getFluidState())
                            : FluidLoggedSupport.SubmergedFluid.NONE;
                    setSafe(level, sp, tipSpike.defaultBlockState()
                            .setValue(CaveSpikeBlock.VERTICAL_DIRECTION, Direction.DOWN)
                            .setValue(FluidLoggedSupport.FLUID, fluid));
                }
            }
        }
        return tip;
    }

    /**
     * Anchors a stalagmite 2 blocks deep into solid floor rock and tapers monotonically
     * upward to a narrow 1x1 tip, optionally finishing in a pointed spike.
     */
    public static @Nullable BlockPos placeTaperedStalagmite(
            WorldGenLevel level, BlockPos floorAnchor, int length, double baseRadius,
            Function<Integer, BlockState> matAtStep, @Nullable Block tipSpike,
            boolean allowInWater, RandomSource random
    ) {
        if (length < 2) {
            return null;
        }
        for (int down = 0; down <= 1; down++) {
            BlockPos root = floorAnchor.below(down);
            if (level.ensureCanWrite(root) && (down == 0 || !level.getBlockState(root).isAir())) {
                setSafe(level, root, matAtStep.apply(0));
            }
        }

        BlockPos tip = floorAnchor;
        for (int step = 1; step <= length; step++) {
            double t = (double) step / (double) length;
            double rad = baseRadius * Math.pow(1.0 - t, 1.35);
            int rInt = (int) Math.floor(rad);
            if (step == length) {
                rInt = 0;
            }
            BlockPos center = floorAnchor.above(step);
            if (!level.ensureCanWrite(center)) {
                break;
            }
            BlockState existing = level.getBlockState(center);
            boolean canReplace = existing.isAir() || (allowInWater && FluidLoggedSupport.isFluidBlock(existing.getFluidState()));
            if (!canReplace) {
                break;
            }

            if (rInt == 0) {
                setSafe(level, center, matAtStep.apply(step));
            } else {
                for (int dx = -rInt; dx <= rInt; dx++) {
                    for (int dz = -rInt; dz <= rInt; dz++) {
                        double dist = Math.sqrt(dx * dx + dz * dz);
                        if (dist > rad + 0.15) {
                            continue;
                        }
                        BlockPos pos = center.offset(dx, 0, dz);
                        if (!level.ensureCanWrite(pos)) continue;
                        BlockState cur = level.getBlockState(pos);
                        if (cur.isAir() || (allowInWater && FluidLoggedSupport.isFluidBlock(cur.getFluidState()))) {
                            setSafe(level, pos, matAtStep.apply(step));
                        }
                    }
                }
            }
            tip = center;
        }

        if (tipSpike != null) {
            BlockPos sp = tip.above();
            if (level.ensureCanWrite(sp)) {
                BlockState cur = level.getBlockState(sp);
                if (cur.isAir() || (allowInWater && FluidLoggedSupport.isFluidBlock(cur.getFluidState()))) {
                    FluidLoggedSupport.SubmergedFluid fluid = allowInWater
                            ? FluidLoggedSupport.fromFluidState(cur.getFluidState())
                            : FluidLoggedSupport.SubmergedFluid.NONE;
                    setSafe(level, sp, tipSpike.defaultBlockState()
                            .setValue(CaveSpikeBlock.VERTICAL_DIRECTION, Direction.UP)
                            .setValue(FluidLoggedSupport.FLUID, fluid));
                }
            }
        }
        return tip;
    }

    /**
     * Connects a floor and ceiling with a smoothly flared hourglass column anchored 2 blocks into both ends.
     */
    public static void placeTaperedColumn(
            WorldGenLevel level, BlockPos floorAnchor, BlockPos ceilingAnchor,
            double endRadius, Function<Integer, BlockState> matAtY, boolean allowInWater
    ) {
        int minY = floorAnchor.getY() - 1;
        int maxY = ceilingAnchor.getY() + 1;
        int span = Math.max(1, ceilingAnchor.getY() - floorAnchor.getY());
        for (int y = minY; y <= maxY; y++) {
            double norm = Math.max(0.0, Math.min(1.0, (double) (y - floorAnchor.getY()) / span));
            double flare = Math.pow(Math.abs(norm * 2.0 - 1.0), 1.8); // 1 at ends, 0 at middle
            double rad = 0.6 + (endRadius - 0.6) * flare;
            int rInt = (int) Math.floor(rad);
            for (int dx = -rInt; dx <= rInt; dx++) {
                for (int dz = -rInt; dz <= rInt; dz++) {
                    if (dx * dx + dz * dz > rad * rad + 0.35) continue;
                    BlockPos p = new BlockPos(floorAnchor.getX() + dx, y, floorAnchor.getZ() + dz);
                    if (!level.ensureCanWrite(p)) continue;
                    BlockState cur = level.getBlockState(p);
                    boolean isAnchorRow = (y < floorAnchor.getY() || y > ceilingAnchor.getY());
                    if (isAnchorRow) {
                        if (!cur.isAir()) {
                            setSafe(level, p, matAtY.apply(y));
                        }
                    } else if (y == floorAnchor.getY() || y == ceilingAnchor.getY() || cur.isAir()
                            || (allowInWater && FluidLoggedSupport.isFluidBlock(cur.getFluidState()))) {
                        setSafe(level, p, matAtY.apply(y));
                    }
                }
            }
        }
    }

    /**
     * Cathedral-scale fluted hourglass column anchored into solid floor and ceiling,
     * with a sturdy minimum mid-shaft radius and gentle carved vertical fluting.
     */
    public static void placeFlutedCathedralColumn(
            WorldGenLevel level, BlockPos floorAnchor, BlockPos ceilingAnchor,
            double endRadius, double midRadius, int flutes, double phase,
            Function<Integer, BlockState> matAtY
    ) {
        int minY = floorAnchor.getY() - 2;
        int maxY = ceilingAnchor.getY() + 2;
        int span = Math.max(1, ceilingAnchor.getY() - floorAnchor.getY());
        double twistRate = 0.04;
        for (int y = minY; y <= maxY; y++) {
            double norm = Math.max(0.0, Math.min(1.0, (double) (y - floorAnchor.getY()) / span));
            double flare = Math.pow(Math.abs(norm * 2.0 - 1.0), 1.9);
            double baseRad = midRadius + (endRadius - midRadius) * flare;
            double fluteAmp = 0.22 + 0.25 * flare;
            int rInt = (int) Math.ceil(baseRad + fluteAmp + 0.5);
            boolean isDeepAnchor = (y < floorAnchor.getY() || y > ceilingAnchor.getY());
            for (int dx = -rInt; dx <= rInt; dx++) {
                for (int dz = -rInt; dz <= rInt; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    double angle = Math.atan2(dz, dx);
                    double fluted = baseRad + fluteAmp * Math.cos(flutes * angle + phase + y * twistRate);
                    if (dist > fluted + 0.15) continue;
                    BlockPos p = new BlockPos(floorAnchor.getX() + dx, y, floorAnchor.getZ() + dz);
                    if (!level.ensureCanWrite(p)) continue;
                    BlockState cur = level.getBlockState(p);
                    if (isDeepAnchor) {
                        if (!cur.isAir() && !cur.is(Blocks.BEDROCK)) {
                            setSafe(level, p, matAtY.apply(y));
                        }
                    } else if (y == floorAnchor.getY() || y == ceilingAnchor.getY() || cur.isAir()) {
                        setSafe(level, p, matAtY.apply(y));
                    }
                }
            }
        }
    }

    public static boolean isDryFluidFreeAir(WorldGenLevel level, BlockPos pos) {
        if (!level.ensureCanWrite(pos)) return false;
        BlockState st = level.getBlockState(pos);
        return st.isAir() && st.getFluidState().isEmpty();
    }

    public static boolean isSolidNonFluidRock(WorldGenLevel level, BlockPos pos) {
        if (!level.ensureCanWrite(pos)) return false;
        BlockState st = level.getBlockState(pos);
        return !st.isAir() && st.getFluidState().isEmpty() && st.isFaceSturdy(level, pos, Direction.UP);
    }
}
