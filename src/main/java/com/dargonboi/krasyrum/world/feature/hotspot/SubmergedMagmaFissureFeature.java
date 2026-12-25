package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.FluidLoggedSupport;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates sparse, narrow glowing magma seams recessed into deep Krasyrum seabeds,
 * bordered by fractured volcanic cobble, sulfur crust, and scattered Vent Tube Worms.
 */
public class SubmergedMagmaFissureFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SEA_LEVEL = 102;

    public SubmergedMagmaFissureFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        BlockPos seabed = FeatureHelper.findSeabedBelow(level, origin.getX(), SEA_LEVEL - 1, origin.getZ(), 32);
        if (seabed == null || seabed.getY() > SEA_LEVEL - 5) {
            return false;
        }

        Block magma = Krasyrum.BLOCKMAP.get("krasyrum_magma").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block sulfur = Krasyrum.BLOCKMAP.get("sulfur_crusted_reibedite").get();
        Block tubeWorms = Krasyrum.BLOCKMAP.get("vent_tube_worms").get();

        double angle = random.nextDouble() * Mth.TWO_PI;
        double dirX = Math.cos(angle);
        double dirZ = Math.sin(angle);
        int steps = 7 + random.nextInt(8); // 7 - 14 blocks long
        boolean wideCenter = random.nextBoolean();

        double cx = seabed.getX();
        double cz = seabed.getZ();
        boolean placedAny = false;
        int wormsPlaced = 0;

        for (int s = 0; s < steps; s++) {
            double progress = (double) s / Math.max(1, steps - 1);
            int bx = Mth.floor(cx);
            int bz = Mth.floor(cz);
            BlockPos floor = FeatureHelper.findSeabedBelow(level, bx, SEA_LEVEL - 1, bz, 32);
            if (floor != null && floor.getY() <= SEA_LEVEL - 4 && !level.getBlockState(floor).is(Blocks.BEDROCK)) {
                FeatureHelper.setBlockSafe(level, floor, magma.defaultBlockState());
                placedAny = true;

                // Optional 2-block-wide heart in the middle third of the fissure
                if (wideCenter && progress > 0.28 && progress < 0.72) {
                    int sx = bx + (int) Math.round(-dirZ);
                    int sz = bz + (int) Math.round(dirX);
                    BlockPos sideFloor = FeatureHelper.findSeabedBelow(level, sx, SEA_LEVEL - 1, sz, 32);
                    if (sideFloor != null && !level.getBlockState(sideFloor).is(Blocks.BEDROCK)) {
                        FeatureHelper.setBlockSafe(level, sideFloor, magma.defaultBlockState());
                    }
                }

                // Scorched mineral lip border + occasional tube worms along the edge
                for (Direction hdir : Direction.Plane.HORIZONTAL) {
                    BlockPos rim = FeatureHelper.findSeabedBelow(level, bx + hdir.getStepX(), SEA_LEVEL - 1, bz + hdir.getStepZ(), 32);
                    if (rim == null || level.getBlockState(rim).is(magma) || level.getBlockState(rim).is(Blocks.BEDROCK)) {
                        continue;
                    }
                    Block rimBlock = random.nextFloat() < 0.28F ? sulfur : (random.nextBoolean() ? cobble : slate);
                    FeatureHelper.setBlockSafe(level, rim, rimBlock.defaultBlockState());

                    if (wormsPlaced < 4 && random.nextFloat() < 0.14F) {
                        BlockPos wormPos = rim.above();
                        if (level.ensureCanWrite(wormPos)
                                && FluidLoggedSupport.isFluidBlock(level.getFluidState(wormPos))
                                && level.getBlockState(rim).isFaceSturdy(level, rim, Direction.UP)) {
                            FeatureHelper.setBlockSafe(level, wormPos, FeatureHelper.withOceanFluid(level, wormPos, tubeWorms.defaultBlockState()));
                            wormsPlaced++;
                        }
                    }
                }
            }

            // Gentle winding curvature along seam strike
            double turn = (random.nextDouble() - 0.5) * 0.42;
            double nextX = dirX * Math.cos(turn) - dirZ * Math.sin(turn);
            double nextZ = dirX * Math.sin(turn) + dirZ * Math.cos(turn);
            dirX = nextX;
            dirZ = nextZ;
            cx += dirX;
            cz += dirZ;
        }

        return placedAny;
    }
}
