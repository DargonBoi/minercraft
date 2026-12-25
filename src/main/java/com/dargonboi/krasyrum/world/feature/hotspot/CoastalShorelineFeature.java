package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.CinderReedsBlock;
import com.dargonboi.krasyrum.block.FluidLoggedSupport;
import com.dargonboi.krasyrum.block.SteamMossBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Populates Krasyrum shorelines ({@code y = sea_level..sea_level+1}) with tight marsh clusters
 * of Cove Reeds, tide-line Steam Moss patches, and half-submerged Calcified Log driftwood.
 */
public class CoastalShorelineFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SEA_LEVEL = 102;

    public CoastalShorelineFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        BlockPos bank = findShorelineSpot(level, origin.getX(), origin.getZ());
        if (bank == null) {
            return false;
        }

        boolean placedAny = false;
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();
        Block cinderReeds = Krasyrum.BLOCKMAP.get("cinder_reeds").get();
        Block calcifiedLog = Krasyrum.BLOCKMAP.get("calcified_log").get();
        Block thermalSilt = Krasyrum.BLOCKMAP.get("thermal_silt").get();
        long seed = level.getSeed();

        // 1. Tide-line Steam Moss clump (noise-clumped right along the shore edge)
        if (random.nextFloat() < 0.70F) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double n = FeatureHelper.smoothNoise2D((bank.getX() + dx) * 0.45, (bank.getZ() + dz) * 0.45, seed + 901L);
                    if (n < 0.10) {
                        continue;
                    }
                    BlockPos ground = FeatureHelper.findSurfaceNear(level, bank.getX() + dx, SEA_LEVEL, bank.getZ() + dz, 1);
                    if (ground == null || ground.getY() < SEA_LEVEL - 1 || ground.getY() > SEA_LEVEL) {
                        continue;
                    }
                    BlockPos above = ground.above();
                    if (!level.ensureCanWrite(above) || !level.isEmptyBlock(above) || !level.getFluidState(above).isEmpty()) {
                        continue;
                    }
                    BlockState groundState = level.getBlockState(ground);
                    if (groundState.isFaceSturdy(level, ground, Direction.UP)
                            && SteamMossBlock.isValidSubstrate(groundState)
                            && isNearFluid(level, ground, 2)) {
                        FeatureHelper.setBlockSafe(level, above, steamMoss.defaultBlockState());
                        placedAny = true;
                    }
                }
            }
        }

        // 2. Cove Reeds marsh cluster (2-5 tight stalks, 1-2 blocks tall, strictly dry bank)
        if (random.nextFloat() < 0.65F) {
            int clumpTarget = 2 + random.nextInt(4);
            int reedsPlaced = 0;
            for (int attempt = 0; attempt < 16 && reedsPlaced < clumpTarget; attempt++) {
                int rx = bank.getX() + random.nextInt(5) - 2;
                int rz = bank.getZ() + random.nextInt(5) - 2;
                BlockPos ground = FeatureHelper.findSurfaceNear(level, rx, SEA_LEVEL, rz, 1);
                if (ground == null || ground.getY() < SEA_LEVEL - 1 || ground.getY() > SEA_LEVEL) {
                    continue;
                }
                BlockPos airPos = ground.above();
                if (!level.ensureCanWrite(airPos) || !level.getFluidState(airPos).isEmpty()) {
                    continue;
                }
                BlockState curAbove = level.getBlockState(airPos);
                if (!curAbove.isAir() && !curAbove.is(steamMoss)) {
                    continue;
                }
                BlockState groundState = level.getBlockState(ground);
                if (!CinderReedsBlock.isValidSubstrate(groundState) || !isNearFluid(level, ground, 2)) {
                    continue;
                }
                int height = 1 + (random.nextFloat() < 0.45F ? 1 : 0);
                for (int h = 0; h < height; h++) {
                    BlockPos p = airPos.above(h);
                    BlockState s = level.getBlockState(p);
                    if (level.ensureCanWrite(p) && (s.isAir() || (h == 0 && s.is(steamMoss))) && level.getFluidState(p).isEmpty()) {
                        boolean tip = (h == height - 1) || !level.isEmptyBlock(p.above()) || !level.getFluidState(p.above()).isEmpty();
                        FeatureHelper.setBlockSafe(level, p, cinderReeds.defaultBlockState().setValue(CinderReedsBlock.TIP, tip));
                        placedAny = true;
                    } else {
                        break;
                    }
                }
                reedsPlaced++;
            }
        }

        // 3. Occasional fallen Calcified Log driftwood half-submerged along beaches
        if (random.nextFloat() < 0.24F) {
            Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int length = 3 + random.nextInt(4);
            BlockState logState = calcifiedLog.defaultBlockState().setValue(RotatedPillarBlock.AXIS, dir.getAxis());
            BlockPos cursor = new BlockPos(bank.getX(), SEA_LEVEL - 1, bank.getZ());
            int waterCount = 0;
            int landCount = 0;
            for (int i = 0; i < length; i++) {
                BlockPos check = cursor.relative(dir, i);
                if (!level.ensureCanWrite(check) || !level.ensureCanWrite(check.below())) {
                    waterCount = 0;
                    break;
                }
                boolean solidSupport = level.getBlockState(check.below()).isFaceSturdy(level, check.below(), Direction.UP);
                if (!solidSupport) {
                    waterCount = 0;
                    break;
                }
                if (FluidLoggedSupport.isFluidBlock(level.getFluidState(check))) {
                    waterCount++;
                } else if (level.isEmptyBlock(check) || level.getBlockState(check).is(steamMoss)) {
                    landCount++;
                }
            }
            if (waterCount >= 1 && landCount >= 1) {
                for (int i = 0; i < length; i++) {
                    BlockPos place = cursor.relative(dir, i);
                    BlockState cur = level.getBlockState(place);
                    if (cur.isAir() || cur.is(steamMoss) || FluidLoggedSupport.isFluidBlock(level.getFluidState(place))) {
                        FeatureHelper.setBlockSafe(level, place, logState);
                        if (level.isEmptyBlock(place.below())) {
                            FeatureHelper.setBlockSafe(level, place.below(), thermalSilt.defaultBlockState());
                        }
                        placedAny = true;
                    }
                }
            }
        }

        return placedAny;
    }

    private static BlockPos findShorelineSpot(WorldGenLevel level, int x, int z) {
        for (int dx = -4; dx <= 4; dx += 2) {
            for (int dz = -4; dz <= 4; dz += 2) {
                BlockPos ground = FeatureHelper.findSurfaceNear(level, x + dx, SEA_LEVEL, z + dz, 1);
                if (ground != null && ground.getY() >= SEA_LEVEL - 1 && ground.getY() <= SEA_LEVEL
                        && isNearFluid(level, ground, 2)) {
                    return ground;
                }
            }
        }
        return null;
    }

    private static boolean isNearFluid(WorldGenLevel level, BlockPos ground, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                BlockPos p = ground.offset(dx, 0, dz);
                if (level.ensureCanWrite(p) && FluidLoggedSupport.isFluidBlock(level.getFluidState(p))) {
                    return true;
                }
            }
        }
        return false;
    }
}
