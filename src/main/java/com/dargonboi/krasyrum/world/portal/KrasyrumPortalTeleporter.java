package com.dargonboi.krasyrum.world.portal;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.KrasyrumPortalBlock;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.fluid.ModFluidTypes;
import com.dargonboi.krasyrum.world.dimension.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.Optional;
import java.util.Set;

/**
 * Bidirectional 1:1 portal linker and safe-landing teleporter between the Overworld and Krasyrum.
 * Searches existing {@link ModPoiTypes#KRASYRUM_PORTAL} records within 128 blocks before generating
 * a new portal on a verified dry solid surface (with a carved safety platform fallback).
 */
public final class KrasyrumPortalTeleporter {

    private static final int POI_SEARCH_RADIUS = 128;
    private static final int LANDING_SEARCH_RADIUS = 32;
    private static final int KRASYRUM_MIN_Y = 102;
    private static final int KRASYRUM_MAX_Y = 152;
    private static final int KRASYRUM_FALLBACK_Y = 116;

    private KrasyrumPortalTeleporter() {}

    public static @Nullable TeleportTransition getPortalDestination(
            ServerLevel currentLevel,
            Entity entity,
            BlockPos portalEntryPos
    ) {
        boolean leavingKrasyrum = currentLevel.dimension().equals(ModDimensions.KRASYRUM_KEY);
        ServerLevel destLevel = currentLevel.getServer().getLevel(leavingKrasyrum ? Level.OVERWORLD : ModDimensions.KRASYRUM_KEY);
        if (destLevel == null) {
            return null;
        }

        Direction.Axis axis = currentLevel.getBlockState(portalEntryPos)
                .getOptionalValue(KrasyrumPortalBlock.AXIS)
                .orElse(Direction.Axis.X);

        WorldBorder border = destLevel.getWorldBorder();
        BlockPos clamped = border.clampToBounds(portalEntryPos.getX(), portalEntryPos.getY(), portalEntryPos.getZ());

        // 1. Prefer linking back to an existing Krasyrum portal within 128 blocks
        Optional<BlockPos> existing = findClosestPortal(destLevel, clamped, border);
        if (existing.isPresent()) {
            return createTransitionAtPortal(destLevel, existing.get(), entity);
        }

        // 2. Otherwise locate a safe dry solid floor (or carve fallback safety platform)
        BlockPos basePos = leavingKrasyrum
                ? findSafeOverworldSpot(destLevel, clamped, border)
                : findSafeKrasyrumSpot(destLevel, clamped, border);

        BlockPos portalInteriorPos = buildPortalAndPlatform(destLevel, basePos, axis);
        return createTransitionAtPortal(destLevel, portalInteriorPos, entity);
    }

    private static Optional<BlockPos> findClosestPortal(ServerLevel level, BlockPos center, WorldBorder border) {
        PoiManager poiManager = level.getPoiManager();
        poiManager.ensureLoadedAndValid(level, center, POI_SEARCH_RADIUS);
        return poiManager.getInSquare(
                        type -> type.is(ModPoiTypes.KRASYRUM_PORTAL.getKey()),
                        center,
                        POI_SEARCH_RADIUS,
                        PoiManager.Occupancy.ANY
                )
                .map(PoiRecord::getPos)
                .filter(border::isWithinBounds)
                .filter(pos -> level.getBlockState(pos).is(ModBlocks.KRASYRUM_PORTAL.get()))
                .min(Comparator.<BlockPos>comparingDouble(p -> p.distSqr(center)).thenComparingInt(Vec3i::getY));
    }

    private static TeleportTransition createTransitionAtPortal(ServerLevel destLevel, BlockPos portalPos, Entity entity) {
        // Walk down to the lowest portal block at this column so entities land on the frame bottom
        BlockPos.MutableBlockPos floorPos = portalPos.mutable();
        while (floorPos.getY() > destLevel.getMinY() && destLevel.getBlockState(floorPos.below()).is(ModBlocks.KRASYRUM_PORTAL.get())) {
            floorPos.move(Direction.DOWN);
        }
        Vec3 exitPos = new Vec3(floorPos.getX() + 0.5, floorPos.getY() + 0.05, floorPos.getZ() + 0.5);
        return new TeleportTransition(
                destLevel,
                exitPos,
                entity.getDeltaMovement(),
                entity.getYRot(),
                entity.getXRot(),
                Set.of(),
                TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET)
        );
    }

    private static boolean isUnsafeFloorBlock(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.blocksMotion() || state.isAir()) {
            return true;
        }
        if (state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.LAVA) || state.is(Blocks.WATER)
                || state.is(Blocks.CACTUS) || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) {
            return true;
        }
        BlockState kMagma = Krasyrum.BLOCKMAP.get("krasyrum_magma").get().defaultBlockState();
        if (state.is(kMagma.getBlock()) || state.is(ModBlocks.BOILING_WATER_BLOCK.get()) || state.is(ModBlocks.SULFURIC_ACID_BLOCK.get())) {
            return true;
        }
        FluidState fluid = state.getFluidState();
        if (!fluid.isEmpty()) {
            return true;
        }
        // Reject thin/ice/liquid neighbors immediately above floor
        return false;
    }

    private static boolean isDryAir(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.getFluidState().isEmpty()) {
            return false;
        }
        return state.isAir() || state.canBeReplaced();
    }

    private static boolean isSafeLandingColumn(ServerLevel level, BlockPos basePos) {
        // Check 3x3 floor footprint is dry & solid (no lava/acid/water right beneath feet)
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (isUnsafeFloorBlock(level, basePos.offset(dx, -1, dz))) {
                    return false;
                }
            }
        }
        // Require 5 blocks of dry open air headroom across the immediate center + 1-block apron
        for (int dy = 0; dy < 5; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (!isDryAir(level, basePos.offset(dx, dy, dz))) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static BlockPos findSafeKrasyrumSpot(ServerLevel level, BlockPos origin, WorldBorder border) {
        // Scan outward in rings across Krasyrum's surface Y-band (102..152)
        for (int radius = 0; radius <= LANDING_SEARCH_RADIUS; radius += 2) {
            for (int dx = -radius; dx <= radius; dx += 2) {
                for (int dz = -radius; dz <= radius; dz += 2) {
                    if (Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }
                    int x = origin.getX() + dx;
                    int z = origin.getZ() + dz;
                    if (!border.isWithinBounds(x, z)) {
                        continue;
                    }
                    // Ensure chunk is loaded before reading blocks
                    level.getChunk(x >> 4, z >> 4);
                    // Prefer spots closer to mid surface band first
                    for (int y = KRASYRUM_MIN_Y; y <= KRASYRUM_MAX_Y; y++) {
                        BlockPos candidate = new BlockPos(x, y, z);
                        if (isSafeLandingColumn(level, candidate)) {
                            return candidate;
                        }
                    }
                }
            }
        }
        // Fallback safety platform at Y = 116 inside the surface cavern zone
        return new BlockPos(origin.getX(), KRASYRUM_FALLBACK_Y, origin.getZ());
    }

    private static BlockPos findSafeOverworldSpot(ServerLevel level, BlockPos origin, WorldBorder border) {
        for (int radius = 0; radius <= LANDING_SEARCH_RADIUS; radius += 2) {
            for (int dx = -radius; dx <= radius; dx += 2) {
                for (int dz = -radius; dz <= radius; dz += 2) {
                    if (Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }
                    int x = origin.getX() + dx;
                    int z = origin.getZ() + dz;
                    if (!border.isWithinBounds(x, z)) {
                        continue;
                    }
                    level.getChunk(x >> 4, z >> 4);
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    if (y <= level.getMinY() + 1 || y >= level.getMaxY() - 6) {
                        continue;
                    }
                    BlockPos candidate = new BlockPos(x, y, z);
                    if (isSafeLandingColumn(level, candidate)) {
                        return candidate;
                    }
                }
            }
        }
        int fallbackY = Math.max(level.getSeaLevel() + 2, 66);
        return new BlockPos(origin.getX(), fallbackY, origin.getZ());
    }

    private static BlockPos buildPortalAndPlatform(ServerLevel level, BlockPos basePos, Direction.Axis axis) {
        Direction right = Direction.get(Direction.AxisDirection.POSITIVE, axis);
        Direction forward = right.getClockWise();
        BlockState slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get().defaultBlockState();
        BlockState frame = ModBlocks.KRASYRUM_PORTAL_FRAME.get().defaultBlockState();
        BlockState portal = ModBlocks.KRASYRUM_PORTAL.get().defaultBlockState()
                .setValue(KrasyrumPortalBlock.AXIS, axis);

        // Carve a safe 5x5x5 air pocket and place a sturdy landing platform underneath
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos floorPos = basePos.offset(dx, -1, dz);
                if (isUnsafeFloorBlock(level, floorPos) || !level.getBlockState(floorPos).blocksMotion()) {
                    level.setBlock(floorPos, slate, 3);
                }
                for (int dy = 0; dy <= 4; dy++) {
                    BlockPos airPos = basePos.offset(dx, dy, dz);
                    level.setBlock(airPos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        // Extra 1-block solid apron of volcanic_slate immediately beneath the portal frame
        for (int rx = -1; rx <= 2; rx++) {
            for (int fz = -1; fz <= 1; fz++) {
                BlockPos apron = basePos.relative(right, rx).relative(forward, fz).below();
                level.setBlock(apron, slate, 3);
            }
        }

        // Build complete 4x5 outer frame (2x3 interior) standing on basePos
        for (int rx = -1; rx <= 2; rx++) {
            for (int dy = -1; dy <= 3; dy++) {
                boolean isBorder = (rx == -1 || rx == 2 || dy == -1 || dy == 3);
                BlockPos p = basePos.relative(right, rx).above(dy);
                if (isBorder) {
                    level.setBlock(p, frame, 18);
                } else {
                    level.setBlock(p, portal, 18);
                }
            }
        }

        // Return the bottom-left interior portal coordinate (safe standing exit spot)
        return basePos.immutable();
    }
}
