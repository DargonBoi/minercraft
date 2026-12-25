package com.dargonboi.krasyrum.world.feature.sporefen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Scans upward from cavern air pockets (never Heightmap) to locate sturdy Sunken
 * Sporefen ceiling arches and hangs clustered 4–16 block {@code mycelial_curtain}
 * vines alongside glowing {@code luminous_spore_pod}s near vine roots while preserving
 * open sightlines above terrain below.
 */
public class SporefenCeilingCurtainFeature extends Feature<NoneFeatureConfiguration> {

    public SporefenCeilingCurtainFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        Block pod = Krasyrum.BLOCKMAP.get("luminous_spore_pod").get();
        Block curtainHead = Krasyrum.BLOCKMAP.get("mycelial_curtain").get();
        Block curtainBody = Krasyrum.BLOCKMAP.get("mycelial_curtain_plant").get();

        int clusterAttempts = 4 + random.nextInt(5); // 4..8 clustered strands
        boolean placedAny = false;

        for (int i = 0; i < clusterAttempts; i++) {
            int px = origin.getX() + (i == 0 ? 0 : random.nextInt(7) - 3);
            int pz = origin.getZ() + (i == 0 ? 0 : random.nextInt(7) - 3);
            int startAirY = origin.getY();

            BlockPos startAir = new BlockPos(px, startAirY, pz);
            if (!level.ensureCanWrite(startAir) || !level.isEmptyBlock(startAir) || !level.getFluidState(startAir).isEmpty()) {
                continue;
            }

            // Scan upward from cavern air pocket to real ceiling (never Heightmap)
            BlockPos roof = FeatureHelper.findCeilingAbove(level, px, startAirY, pz, 115);
            if (roof == null) {
                continue;
            }
            BlockState roofState = level.getBlockState(roof);
            if (roofState.is(curtainHead)
                    || roofState.is(curtainBody)
                    || roofState.is(pod)
                    || !level.getFluidState(roof).isEmpty()
                    || !roofState.isFaceSturdy(level, roof, Direction.DOWN)
                    || !hasSubstantialRoofAnchor(level, roof)) {
                continue;
            }

            // Measure contiguous air gap downward; enforce >= 5 blocks above floor so sightlines stay open
            int airBelow = 0;
            for (int d = 1; d <= 24; d++) {
                BlockPos below = roof.below(d);
                if (!level.ensureCanWrite(below) || !level.isEmptyBlock(below) || !level.getFluidState(below).isEmpty()) {
                    break;
                }
                airBelow++;
            }
            int maxSafeLen = airBelow - 6;
            if (maxSafeLen < 6) {
                continue;
            }

            int vineLen = Math.min(maxSafeLen, 8 + random.nextInt(15)); // 8..22 blocks
            SporefenFeatureHelper.placeHangingCurtainStrand(level, roof.below(), vineLen, random);
            placedAny = true;

            // Cluster 1-3 Luminous Spore-Pods near curtain roots in adjacent roof pockets
            int pods = 0;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (pods >= 3 || random.nextFloat() >= 0.48F) {
                    continue;
                }
                BlockPos adjRoof = roof.relative(side);
                if (!level.ensureCanWrite(adjRoof)
                        || !level.getFluidState(adjRoof).isEmpty()
                        || !level.getBlockState(adjRoof).isFaceSturdy(level, adjRoof, Direction.DOWN)) {
                    continue;
                }
                BlockPos podPos = adjRoof.below();
                if (!level.ensureCanWrite(podPos)
                        || !level.isEmptyBlock(podPos)
                        || !level.getFluidState(podPos).isEmpty()) {
                    continue;
                }
                if (level.ensureCanWrite(podPos.below(2))
                        && level.isEmptyBlock(podPos.below())
                        && level.isEmptyBlock(podPos.below(2))) {
                    if (random.nextFloat() < 0.45F && level.isEmptyBlock(podPos.below(3))) {
                        FeatureHelper.setBlockSafe(level, podPos, curtainBody.defaultBlockState());
                        FeatureHelper.setBlockSafe(level, podPos.below(), pod.defaultBlockState());
                    } else {
                        FeatureHelper.setBlockSafe(level, podPos, pod.defaultBlockState());
                    }
                    pods++;
                }
            }
        }

        return placedAny;
    }

    private static boolean hasSubstantialRoofAnchor(WorldGenLevel level, BlockPos roof) {
        BlockPos above = roof.above();
        if (level.ensureCanWrite(above) && !level.isEmptyBlock(above) && level.getFluidState(above).isEmpty()) {
            return true;
        }
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos side = roof.relative(dir);
            if (level.ensureCanWrite(side) && level.getBlockState(side).isFaceSturdy(level, side, dir.getOpposite())) {
                return true;
            }
        }
        return false;
    }
}
