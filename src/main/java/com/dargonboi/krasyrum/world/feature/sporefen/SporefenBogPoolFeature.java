package com.dargonboi.krasyrum.world.feature.sporefen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.CinderReedsBlock;
import com.dargonboi.krasyrum.block.FluidLoggedSupport;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Generates contained shallow 1–2 block deep peat-water puddles on validated flat
 * lowland Sporefen ground, ringed with cohesive peat, steam moss, glowing submerged
 * spore-bulbs, and strictly dry-bank Cinder Reeds.
 */
public class SporefenBogPoolFeature extends Feature<NoneFeatureConfiguration> {

    public SporefenBogPoolFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos surfaceCenter = SporefenFeatureHelper.findSporefenGround(
                level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 4);
        if (surfaceCenter == null || surfaceCenter.getY() < 102 || surfaceCenter.getY() > 118) {
            return false;
        }

        double baseRadius = 2.6 + random.nextDouble() * 2.6; // ~5..10 blocks wide
        double aspect = 0.78 + random.nextDouble() * 0.42;
        double rot = random.nextDouble() * Mth.TWO_PI;
        double cosR = Math.cos(rot);
        double sinR = Math.sin(rot);
        int haloRadius = (int) Math.ceil(baseRadius * 1.45) + 4;

        FeatureHelper.BasinBounds bounds = FeatureHelper.validateDryBasinFootprint(
                level,
                surfaceCenter.getX(),
                surfaceCenter.getY(),
                surfaceCenter.getZ(),
                baseRadius + 2.5,
                baseRadius + 2.5,
                2,
                2
        );
        if (bounds == null) {
            return false;
        }

        // Verify open air headroom across the water basin so cliffs never slice the pool
        int waterSurfaceY = bounds.minY();
        int maxDepth = random.nextFloat() < 0.55F ? 2 : 1;
        long seed = Mth.getSeed(surfaceCenter) ^ random.nextLong();
        boolean[][] inWater = new boolean[haloRadius * 2 + 1][haloRadius * 2 + 1];
        double[][] normDist = new double[haloRadius * 2 + 1][haloRadius * 2 + 1];

        for (int dx = -haloRadius; dx <= haloRadius; dx++) {
            for (int dz = -haloRadius; dz <= haloRadius; dz++) {
                double rx = dx * cosR - dz * sinR;
                double rz = (dx * sinR + dz * cosR) * aspect;
                double dist = Math.sqrt(rx * rx + rz * rz);
                double theta = Math.atan2(rz, rx);
                double warp = 1.0 + 0.16 * Math.sin(2.0 * theta + seed) + 0.10 * Math.cos(3.0 * theta - seed);
                double frac = dist / Math.max(1.8, baseRadius * warp);
                int ix = dx + haloRadius;
                int iz = dz + haloRadius;
                normDist[ix][iz] = frac;

                if (frac <= 1.0) {
                    inWater[ix][iz] = true;
                    for (int h = 1; h <= 4; h++) {
                        BlockPos check = new BlockPos(surfaceCenter.getX() + dx, waterSurfaceY + h, surfaceCenter.getZ() + dz);
                        if (!level.ensureCanWrite(check) || !FeatureHelper.isOpenSpace(check, level)) {
                            return false;
                        }
                    }
                    // Verify solid containment beneath basin floor & 1-block rim
                    for (int d = 1; d <= maxDepth + 1; d++) {
                        BlockPos below = new BlockPos(surfaceCenter.getX() + dx, waterSurfaceY - d, surfaceCenter.getZ() + dz);
                        if (!level.ensureCanWrite(below) || FeatureHelper.isOpenSpace(below, level)) {
                            return false;
                        }
                    }
                }
            }
        }

        Block peat = Krasyrum.BLOCKMAP.get("mycelial_peat").get();
        Block slate = Krasyrum.BLOCKMAP.get("spore_crusted_slate").get();
        Block silt = Krasyrum.BLOCKMAP.get("thermal_silt").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        Block bulb = Krasyrum.BLOCKMAP.get("submerged_spore_bulb").get();
        Block reeds = Krasyrum.BLOCKMAP.get("cinder_reeds").get();

        // Carve contained pool + line floor and rims
        List<BlockPos> dryBankSpots = new ArrayList<>();
        List<BlockPos> waterFloorAirSpots = new ArrayList<>();

        for (int dx = -haloRadius; dx <= haloRadius; dx++) {
            for (int dz = -haloRadius; dz <= haloRadius; dz++) {
                int ix = dx + haloRadius;
                int iz = dz + haloRadius;
                double frac = normDist[ix][iz];
                int wx = surfaceCenter.getX() + dx;
                int wz = surfaceCenter.getZ() + dz;
                double n = FeatureHelper.smoothNoise2D(wx * 0.32, wz * 0.32, seed);

                if (inWater[ix][iz]) {
                    int depth = (maxDepth == 2 && frac <= 0.56) ? 2 : 1;
                    int floorY = waterSurfaceY - depth;

                    // Carve above water surface so pool rests cleanly open
                    for (int y = waterSurfaceY + 1; y <= bounds.maxY() + 1; y++) {
                        BlockPos airPos = new BlockPos(wx, y, wz);
                        if (level.ensureCanWrite(airPos) && !SporefenFeatureHelper.isProtectedFungalOrWood(level.getBlockState(airPos))) {
                            FeatureHelper.setBlockSafe(level, airPos, Blocks.AIR.defaultBlockState());
                        }
                    }
                    // Seal horizontal pool perimeter at fluid levels
                    for (int y = floorY + 1; y <= waterSurfaceY; y++) {
                        BlockPos fluidPos = new BlockPos(wx, y, wz);
                        FeatureHelper.setBlockSafe(level, fluidPos, Blocks.WATER.defaultBlockState());
                    }
                    BlockPos floorPos = new BlockPos(wx, floorY, wz);
                    Block bedMat = n > 0.20 ? peat : (frac <= 0.45 ? silt : slate);
                    FeatureHelper.setBlockSafe(level, floorPos, bedMat.defaultBlockState());
                    if (frac <= 0.72) {
                        waterFloorAirSpots.add(floorPos.above());
                    }

                    // Ensure solid horizontal rim wall exists around every fluid cell
                    for (int[] card : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        int nx = ix + card[0];
                        int nz = iz + card[1];
                        if (nx >= 0 && nx < inWater.length && nz >= 0 && nz < inWater.length && !inWater[nx][nz]) {
                            for (int y = floorY; y <= waterSurfaceY; y++) {
                                BlockPos wallPos = new BlockPos(wx + card[0], y, wz + card[1]);
                                if (SporefenFeatureHelper.canReplaceTerrainWithMossOrPeat(level.getBlockState(wallPos))
                                        || FeatureHelper.isOpenSpace(wallPos, level)) {
                                    FeatureHelper.setBlockSafe(level, wallPos, (n > 0.10 ? peat : slate).defaultBlockState());
                                }
                            }
                        }
                    }
                } else {
                    // Outer bog apron (1..haloRadius beyond pool rim)
                    double rimBand = 1.0 + 3.2 / Math.max(2.0, baseRadius);
                    if (frac > rimBand) {
                        continue;
                    }
                    BlockPos dryGround = SporefenFeatureHelper.findSporefenGround(level, wx, waterSurfaceY, wz, 2);
                    if (dryGround == null || !SporefenFeatureHelper.canReplaceTerrainWithMossOrPeat(level.getBlockState(dryGround))) {
                        continue;
                    }
                    Block topBlock = (frac <= 1.25 && n > 0.18) ? overgrown : peat;
                    FeatureHelper.setBlockSafe(level, dryGround, topBlock.defaultBlockState());
                    if (n > 0.0) {
                        SporefenFeatureHelper.tryPlaceSteamMossAbove(level, dryGround);
                    }
                    if (frac <= 1.38) {
                        dryBankSpots.add(dryGround);
                    }
                }
            }
        }

        // Plant 1–3 submerged glowing spore bulbs inside shallow pool floor
        int bulbTarget = 1 + random.nextInt(3);
        for (int i = 0; i < bulbTarget && !waterFloorAirSpots.isEmpty(); i++) {
            BlockPos spot = waterFloorAirSpots.remove(random.nextInt(waterFloorAirSpots.size()));
            if (level.ensureCanWrite(spot) && level.getBlockState(spot).is(Blocks.WATER)) {
                FeatureHelper.setBlockSafe(
                        level,
                        spot,
                        bulb.defaultBlockState().setValue(FluidLoggedSupport.FLUID, FluidLoggedSupport.SubmergedFluid.WATER)
                );
            }
        }

        // Spawn a tight clump of Cinder Reeds strictly on dry solid banks with open air & no fluid
        if (!dryBankSpots.isEmpty()) {
            BlockPos clumpCenter = dryBankSpots.get(random.nextInt(dryBankSpots.size()));
            int reedsPlaced = 0;
            for (BlockPos bank : dryBankSpots) {
                if (reedsPlaced >= 4) {
                    break;
                }
                if (bank.distSqr(clumpCenter) > 6.25 || random.nextFloat() < 0.35F) {
                    continue;
                }
                BlockPos reedRoot = bank.above();
                BlockState cur = level.getBlockState(reedRoot);
                Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();
                if (!level.ensureCanWrite(reedRoot)
                        || !(cur.isAir() || cur.is(steamMoss))
                        || !level.getFluidState(reedRoot).isEmpty()) {
                    continue;
                }
                int h = 1 + random.nextInt(2);
                for (int dy = 0; dy < h; dy++) {
                    BlockPos seg = reedRoot.above(dy);
                    BlockState segState = level.getBlockState(seg);
                    if (!level.ensureCanWrite(seg)
                            || !(segState.isAir() || (dy == 0 && segState.is(steamMoss)))
                            || !level.getFluidState(seg).isEmpty()) {
                        break;
                    }
                    boolean isTip = (dy == h - 1)
                            || !level.ensureCanWrite(seg.above())
                            || !level.isEmptyBlock(seg.above())
                            || !level.getFluidState(seg.above()).isEmpty();
                    FeatureHelper.setBlockSafe(level, seg, reeds.defaultBlockState().setValue(CinderReedsBlock.TIP, isTip));
                }
                reedsPlaced++;
            }
        }

        return true;
    }
}
