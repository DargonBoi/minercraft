package com.dargonboi.krasyrum.world.feature.karst;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.DripRootVineBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GlowLichenBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jspecify.annotations.Nullable;

/**
 * Detects tall vertical walls (6+ blocks high) in Alabaster Karst and drapes
 * ribbed mineral flowstone curtains (3–8 wide, 5–14 tall) tapering from thick
 * upper travertine lips into uneven stalactite drips, accented with drip-root
 * vines and pale cavern lichen.
 */
public class FlowstoneCurtainFeature extends Feature<NoneFeatureConfiguration> {

    public FlowstoneCurtainFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        WallAnchor wall = findVerticalWallTop(level, origin, random);
        if (wall == null) {
            return false;
        }

        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block alabaster = Krasyrum.BLOCKMAP.get("weathered_alabaster").get();
        Block marble = Krasyrum.BLOCKMAP.get("marble").get();
        Block vine = Krasyrum.BLOCKMAP.get("drip_root_vine").get();
        GlowLichenBlock lichen = (GlowLichenBlock) Krasyrum.BLOCKMAP.get("pale_cavern_lichen").get();

        Direction out = wall.outDir();
        Direction perp = out.getClockWise();
        BlockPos lip = wall.lipPos();

        int width = 3 + random.nextInt(6); // 3..8 blocks wide
        int maxH = 5 + random.nextInt(10); // 5..14 blocks tall
        int halfLeft = width / 2;
        int halfRight = width - 1 - halfLeft;
        long seed = random.nextLong();
        boolean placedAny = false;

        for (int w = -halfLeft; w <= halfRight; w++) {
            double ribFactor = 0.50 + 0.50 * (0.5 + 0.5 * FeatureHelper.smoothNoise2D((lip.getX() + w * 1.4) * 0.65, (lip.getZ() + w * 1.4) * 0.65, seed));
            int colLen = Math.max(4, Math.min(maxH, (int) Math.round(maxH * ribFactor)));

            // Anchor each horizontal column to wall or adjacent curtain
            BlockPos colTop = lip.relative(perp, w);
            if (!level.ensureCanWrite(colTop) || level.isEmptyBlock(colTop) || !level.isEmptyBlock(colTop.relative(out))) {
                continue;
            }

            BlockPos bottomDripPos = null;
            boolean hasUpper = true;

            for (int d = 0; d < colLen; d++) {
                BlockPos wallBehind = colTop.below(d);
                if (!level.ensureCanWrite(wallBehind)) {
                    break;
                }
                boolean backedByWall = !level.isEmptyBlock(wallBehind) && level.getFluidState(wallBehind).isEmpty();
                int depthOut;
                if (d <= 2) {
                    depthOut = 2; // Thick upper ledge shelf
                } else if (d < colLen - 2) {
                    depthOut = (Math.abs(w) + d) % 3 == 0 ? 2 : 1;
                } else {
                    depthOut = 1; // Tapering stalactite drip tip
                }

                if (!backedByWall && !hasUpper) {
                    break;
                }

                for (int outStep = 1; outStep <= depthOut; outStep++) {
                    BlockPos placePos = wallBehind.relative(out, outStep);
                    if (!level.ensureCanWrite(placePos)) {
                        continue;
                    }
                    if (!level.isEmptyBlock(placePos)) {
                        continue;
                    }
                    // Verify flush backing or continuous vertical hanging connection (zero floating specs)
                    boolean supported = backedByWall || !level.isEmptyBlock(placePos.above());
                    if (!supported) {
                        continue;
                    }
                    double n = FeatureHelper.smoothNoise2D((placePos.getX() + d * 0.25) * 0.35, (placePos.getZ() - d * 0.25) * 0.35, seed + w * 13L);
                    Block mat = n > 0.30 ? marble : (d <= 2 || n < -0.15 ? travertine : alabaster);
                    FeatureHelper.setBlockSafe(level, placePos, mat.defaultBlockState());
                    placedAny = true;
                    if (outStep == 1) {
                        bottomDripPos = placePos;
                    }
                }
                hasUpper = bottomDripPos != null;
            }

            // Hang occasional Drip-Root Vines from drip icicle tips (with 4+ blocks air clearance)
            if (bottomDripPos != null && random.nextFloat() < 0.35f) {
                int airBelow = 0;
                for (int k = 1; k <= 8; k++) {
                    BlockPos check = bottomDripPos.below(k);
                    if (!level.ensureCanWrite(check) || !level.isEmptyBlock(check)) {
                        break;
                    }
                    airBelow++;
                }
                if (airBelow >= 6) {
                    int vineLen = Math.min(airBelow - 4, 2 + random.nextInt(3));
                    for (int step = 1; step <= vineLen; step++) {
                        FeatureHelper.setBlockSafe(level, bottomDripPos.below(step),
                                vine.defaultBlockState().setValue(DripRootVineBlock.TIP, step == vineLen));
                    }
                }
            }

            // Damp margin lichen along outer edge columns
            if (Math.abs(w) == halfLeft || Math.abs(w) == halfRight) {
                for (int d = 1; d < colLen; d += 2) {
                    BlockPos edgeWall = colTop.below(d);
                    BlockPos sideAir = edgeWall.relative(out, 2);
                    BlockPos adjacentBlock = edgeWall.relative(out, 1);
                    if (level.ensureCanWrite(sideAir) && level.isEmptyBlock(sideAir)
                            && level.ensureCanWrite(adjacentBlock) && level.getBlockState(adjacentBlock).isFaceSturdy(level, adjacentBlock, out)
                            && random.nextFloat() < 0.32f) {
                        FeatureHelper.setBlockSafe(level, sideAir,
                                lichen.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(out.getOpposite()), true));
                    }
                }
            }
        }
        return placedAny;
    }

    private record WallAnchor(BlockPos lipPos, Direction outDir) {}

    private @Nullable WallAnchor findVerticalWallTop(WorldGenLevel level, BlockPos origin, RandomSource random) {
        for (int tries = 0; tries < 12; tries++) {
            BlockPos probe = origin.offset(random.nextInt(9) - 4, random.nextInt(9) - 4, random.nextInt(9) - 4);
            if (!level.ensureCanWrite(probe) || level.isEmptyBlock(probe) || !level.getFluidState(probe).isEmpty()) {
                continue;
            }
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos front = probe.relative(dir);
                if (!level.ensureCanWrite(front) || !level.isEmptyBlock(front)) {
                    continue;
                }
                // Climb upward to find top lip of wall
                BlockPos top = probe;
                for (int up = 1; up <= 8; up++) {
                    BlockPos cand = probe.above(up);
                    BlockPos candFront = cand.relative(dir);
                    if (!level.ensureCanWrite(cand) || level.isEmptyBlock(cand) || !level.isEmptyBlock(candFront)) {
                        break;
                    }
                    top = cand;
                }
                // Verify at least 6 vertical blocks of solid cliff face with open air in front
                int tall = 0;
                for (int down = 0; down < 10; down++) {
                    BlockPos wPos = top.below(down);
                    BlockPos fPos = wPos.relative(dir);
                    BlockPos fPos2 = fPos.relative(dir);
                    if (!level.ensureCanWrite(wPos) || !level.ensureCanWrite(fPos2)) {
                        break;
                    }
                    if (!level.isEmptyBlock(wPos) && level.getFluidState(wPos).isEmpty()
                            && level.isEmptyBlock(fPos) && level.isEmptyBlock(fPos2)) {
                        tall++;
                    } else {
                        break;
                    }
                }
                if (tall >= 6) {
                    return new WallAnchor(top, dir);
                }
            }
        }
        return null;
    }
}
