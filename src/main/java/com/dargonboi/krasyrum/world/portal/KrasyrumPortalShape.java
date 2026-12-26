package com.dargonboi.krasyrum.world.portal;

import com.dargonboi.krasyrum.block.KrasyrumPortalBlock;
import com.dargonboi.krasyrum.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Validates and fills rectangular vertical Krasyrum Portal frames built from {@code krasyrum_portal_frame}.
 * Interior size must be between 2x3 and 21x21 (corners optional, matching vanilla Nether portals).
 */
public final class KrasyrumPortalShape {

    public static final int MIN_WIDTH = 2;
    public static final int MAX_WIDTH = 21;
    public static final int MIN_HEIGHT = 3;
    public static final int MAX_HEIGHT = 21;

    private final Direction.Axis axis;
    private final Direction rightDir;
    private final @Nullable BlockPos bottomLeft;
    private final int width;
    private final int height;
    private final int portalBlocks;

    private KrasyrumPortalShape(
            Direction.Axis axis,
            Direction.Axis rightAxis,
            @Nullable BlockPos bottomLeft,
            int width,
            int height,
            int portalBlocks
    ) {
        this.axis = axis;
        this.rightDir = Direction.get(Direction.AxisDirection.POSITIVE, rightAxis);
        this.bottomLeft = bottomLeft;
        this.width = width;
        this.height = height;
        this.portalBlocks = portalBlocks;
    }

    public static boolean isFrame(BlockState state) {
        return state.is(ModBlocks.KRASYRUM_PORTAL_FRAME.get());
    }

    public static boolean isEmpty(BlockState state) {
        return state.isAir() || state.is(ModBlocks.KRASYRUM_PORTAL.get());
    }

    public static Optional<KrasyrumPortalShape> findAnyEmptyShape(LevelAccessor level, BlockPos pos) {
        KrasyrumPortalShape xShape = findShape(level, pos, Direction.Axis.X);
        if (xShape.isComplete() && xShape.portalBlocks == 0) {
            return Optional.of(xShape);
        }
        KrasyrumPortalShape zShape = findShape(level, pos, Direction.Axis.Z);
        if (zShape.isComplete() && zShape.portalBlocks == 0) {
            return Optional.of(zShape);
        }
        return Optional.empty();
    }

    public static boolean isCompleteAt(LevelAccessor level, BlockPos pos, Direction.Axis axis) {
        return findShape(level, pos, axis).isComplete();
    }

    public static KrasyrumPortalShape findShape(LevelAccessor level, BlockPos pos, Direction.Axis axis) {
        Direction rightDir = Direction.get(Direction.AxisDirection.POSITIVE, axis);
        Direction leftDir = rightDir.getOpposite();

        BlockPos bottomLeft = calculateBottomLeft(level, pos, leftDir);
        if (bottomLeft == null) {
            return new KrasyrumPortalShape(axis, axis, null, 0, 0, 0);
        }

        int width = calculateWidth(level, bottomLeft, rightDir, leftDir);
        if (width < MIN_WIDTH || width > MAX_WIDTH) {
            return new KrasyrumPortalShape(axis, axis, bottomLeft, width, 0, 0);
        }

        int[] heightAndCount = calculateHeight(level, bottomLeft, rightDir, leftDir, width);
        int height = heightAndCount[0];
        int count = heightAndCount[1];
        return new KrasyrumPortalShape(axis, axis, bottomLeft, width, height, count);
    }

    private static @Nullable BlockPos calculateBottomLeft(LevelAccessor level, BlockPos pos, Direction leftDir) {
        int minY = Math.max(level.getMinY(), pos.getY() - MAX_HEIGHT);
        BlockPos.MutableBlockPos cursor = pos.mutable();
        while (cursor.getY() > minY && isEmpty(level.getBlockState(cursor.below()))) {
            cursor.move(Direction.DOWN);
        }
        if (!isFrame(level.getBlockState(cursor.below()))) {
            return null;
        }
        int dist = getDistanceUntilFrame(level, cursor, leftDir, MAX_WIDTH + 1);
        return dist < 0 ? null : cursor.move(leftDir, dist).immutable();
    }

    private static int getDistanceUntilFrame(LevelAccessor level, BlockPos start, Direction dir, int maxDist) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int i = 0; i <= maxDist; i++) {
            cursor.set(start).move(dir, i);
            BlockState here = level.getBlockState(cursor);
            if (!isEmpty(here)) {
                if (isFrame(here)) {
                    return i - 1;
                }
                return -1;
            }
            if (!isFrame(level.getBlockState(cursor.below()))) {
                return -1;
            }
        }
        return -1;
    }

    private static int calculateWidth(LevelAccessor level, BlockPos bottomLeft, Direction rightDir, Direction leftDir) {
        int dist = getDistanceUntilFrame(level, bottomLeft, rightDir, MAX_WIDTH + 1);
        return dist < 0 ? 0 : dist + 1;
    }

    private static int[] calculateHeight(LevelAccessor level, BlockPos bottomLeft, Direction rightDir, Direction leftDir, int width) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int portalCount = 0;
        for (int y = 0; y <= MAX_HEIGHT; y++) {
            // Check left and right frame pillars at this row
            cursor.set(bottomLeft).move(Direction.UP, y).move(leftDir);
            if (!isFrame(level.getBlockState(cursor))) {
                return new int[]{0, 0};
            }
            cursor.set(bottomLeft).move(Direction.UP, y).move(rightDir, width);
            if (!isFrame(level.getBlockState(cursor))) {
                return new int[]{0, 0};
            }

            // Check interior row: if we hit a frame block spanning the whole width, that's the top!
            boolean allEmpty = true;
            boolean allFrame = true;
            int rowPortals = 0;
            for (int x = 0; x < width; x++) {
                cursor.set(bottomLeft).move(Direction.UP, y).move(rightDir, x);
                BlockState state = level.getBlockState(cursor);
                if (!isFrame(state)) {
                    allFrame = false;
                }
                if (!isEmpty(state)) {
                    allEmpty = false;
                } else if (state.is(ModBlocks.KRASYRUM_PORTAL.get())) {
                    rowPortals++;
                }
            }
            if (allFrame && y >= MIN_HEIGHT) {
                return new int[]{y, portalCount};
            }
            if (!allEmpty) {
                return new int[]{0, 0};
            }
            portalCount += rowPortals;
        }
        return new int[]{0, 0};
    }

    public boolean isComplete() {
        return this.bottomLeft != null
                && this.width >= MIN_WIDTH && this.width <= MAX_WIDTH
                && this.height >= MIN_HEIGHT && this.height <= MAX_HEIGHT;
    }

    public Direction.Axis axis() {
        return this.axis;
    }

    public @Nullable BlockPos bottomLeft() {
        return this.bottomLeft;
    }

    public int width() {
        return this.width;
    }

    public int height() {
        return this.height;
    }

    public void createPortalBlocks(LevelAccessor level) {
        if (!isComplete() || this.bottomLeft == null) {
            return;
        }
        BlockState portalState = ModBlocks.KRASYRUM_PORTAL.get().defaultBlockState()
                .setValue(KrasyrumPortalBlock.AXIS, this.axis);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = 0; y < this.height; y++) {
            for (int x = 0; x < this.width; x++) {
                cursor.set(this.bottomLeft).move(this.rightDir, x).move(Direction.UP, y);
                level.setBlock(cursor, portalState, 18);
            }
        }
    }
}
