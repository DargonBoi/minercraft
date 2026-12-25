package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates sparse, bleached leafless "Bobby Socks" calcified dead trees
 * along the outer edges of thermal basins, anchored with a small mineral base.
 */
public class CalcifiedTreeFeature extends Feature<NoneFeatureConfiguration> {

    public CalcifiedTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        BlockPos ground = FeatureHelper.findSurfaceNear(level, origin.getX(), origin.getY(), origin.getZ(), 2);
        if (ground == null) {
            return false;
        }

        if (ground.getY() < 102 || ground.getY() > 152) {
            return false;
        }
        if (FeatureHelper.isOpenSpace(ground, level) || !FeatureHelper.airTest(ground.above(), level)) {
            return false;
        }
        BlockState groundState = level.getBlockState(ground);
        if (!groundState.isFaceSturdy(level, ground, Direction.UP)
                || groundState.is(ModBlocks.BOILING_WATER_BLOCK.get())
                || groundState.is(Blocks.LAVA)
                || groundState.is(Blocks.BEDROCK)) {
            return false;
        }

        int trunkHeight = 4 + random.nextInt(5); // 4 - 8 blocks tall
        // Ensure open headroom for the twisted trunk and branches
        for (int y = 1; y <= trunkHeight + 1; y++) {
            BlockPos check = ground.above(y);
            if (!level.ensureCanWrite(check) || !level.isEmptyBlock(check)) {
                return false;
            }
        }

        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block calcifiedLog = Krasyrum.BLOCKMAP.get("calcified_log").get();

        // Anchor mineral collar at the trunk root (1-2 base blocks)
        FeatureHelper.setBlockSafe(level, ground, travertine.defaultBlockState());
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (random.nextFloat() < 0.45F) {
                BlockPos rootSide = ground.relative(dir);
                if (level.ensureCanWrite(rootSide) && !FeatureHelper.isOpenSpace(rootSide, level)) {
                    Block collar = random.nextBoolean() ? travertine : cobble;
                    FeatureHelper.setBlockSafe(level, rootSide, collar.defaultBlockState());
                }
            }
        }

        // Small 2-4 block withered overgrowth pocket tucked near the calcified root base on dry stone
        Block withered = Krasyrum.BLOCKMAP.get("withered_overgrown_reibedite").get();
        int witheredTarget = 2 + random.nextInt(3);
        int witheredPlaced = 0;
        for (int dx = -2; dx <= 2 && witheredPlaced < witheredTarget; dx++) {
            for (int dz = -2; dz <= 2 && witheredPlaced < witheredTarget; dz++) {
                int distSq = dx * dx + dz * dz;
                if (distSq < 2 || distSq > 6 || random.nextFloat() > 0.55F) {
                    continue;
                }
                BlockPos soil = FeatureHelper.findSurfaceNear(level, ground.getX() + dx, ground.getY(), ground.getZ() + dz, 1);
                if (soil != null && WitheredOvergrownPatchFeature.isDryReplaceableSurface(level, soil)) {
                    FeatureHelper.setBlockSafe(level, soil, withered.defaultBlockState());
                    witheredPlaced++;
                }
            }
        }

        // Twisted leafless trunk climbing 4-8 blocks
        BlockPos trunkCursor = ground;
        int bendY1 = 2 + random.nextInt(2);
        int bendY2 = trunkHeight >= 6 ? 4 + random.nextInt(2) : -1;
        Direction driftDir = Direction.Plane.HORIZONTAL.getRandomDirection(random);

        BlockState verticalLog = calcifiedLog.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        int branchesPlaced = 0;
        int targetBranches = 1 + random.nextInt(3); // 1 - 3 gnarled stubby branches

        for (int y = 1; y <= trunkHeight; y++) {
            if (y == bendY1 || y == bendY2) {
                BlockPos shifted = trunkCursor.relative(driftDir);
                if (level.ensureCanWrite(shifted.above()) && level.isEmptyBlock(shifted.above())) {
                    trunkCursor = shifted;
                }
            }
            trunkCursor = trunkCursor.above();
            if (!level.ensureCanWrite(trunkCursor)) {
                break;
            }
            FeatureHelper.setBlockSafe(level, trunkCursor, verticalLog);

            // Sprout gnarled stubby branches from upper trunk nodes
            if (y >= 3 && y < trunkHeight && branchesPlaced < targetBranches && random.nextFloat() < 0.65F) {
                Direction branchDir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                BlockPos b1 = trunkCursor.relative(branchDir);
                if (level.ensureCanWrite(b1) && level.isEmptyBlock(b1)) {
                    FeatureHelper.setBlockSafe(level, b1,
                            calcifiedLog.defaultBlockState().setValue(RotatedPillarBlock.AXIS, branchDir.getAxis()));
                    branchesPlaced++;
                    // Optional upturned dead twig segment
                    if (random.nextFloat() < 0.55F) {
                        BlockPos b2 = b1.above();
                        if (level.ensureCanWrite(b2) && level.isEmptyBlock(b2)) {
                            FeatureHelper.setBlockSafe(level, b2, verticalLog);
                        }
                    }
                }
            }
        }

        // Top off with at least 1 stubby crown branch if none placed on trunk
        if (branchesPlaced == 0) {
            Direction branchDir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockPos b1 = trunkCursor.below().relative(branchDir);
            if (level.ensureCanWrite(b1) && level.isEmptyBlock(b1)) {
                FeatureHelper.setBlockSafe(level, b1,
                        calcifiedLog.defaultBlockState().setValue(RotatedPillarBlock.AXIS, branchDir.getAxis()));
            }
        }

        return true;
    }
}
