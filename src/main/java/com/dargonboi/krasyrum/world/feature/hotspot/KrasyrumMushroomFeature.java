package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.block.KrasyrumMushroomBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.function.Supplier;

/**
 * Generates small clusters of benign Krasyrum mushrooms across cave tunnels and
 * upper cavern/hotspot surfaces.
 */
public class KrasyrumMushroomFeature extends Feature<NoneFeatureConfiguration> {

    private final Supplier<? extends Block> mushroomBlock;
    private final int maxClusterSize;

    public KrasyrumMushroomFeature(
            Codec<NoneFeatureConfiguration> codec,
            Supplier<? extends Block> mushroomBlock,
            int maxClusterSize
    ) {
        super(codec);
        this.mushroomBlock = mushroomBlock;
        this.maxClusterSize = maxClusterSize;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        BlockPos origin = context.origin();
        WorldGenLevel level = context.level();
        RandomSource random = context.random();

        int targetCount = 1 + random.nextInt(Math.max(1, this.maxClusterSize));
        boolean placedAny = false;

        for (int i = 0; i < targetCount; i++) {
            int dx = i == 0 ? 0 : random.nextInt(7) - 3;
            int dz = i == 0 ? 0 : random.nextInt(7) - 3;
            BlockPos ground = i == 0
                    ? origin.below()
                    : FeatureHelper.findSurfaceNear(level, origin.getX() + dx, origin.getY() - 1, origin.getZ() + dz, 3);
            if (ground == null) {
                continue;
            }

            BlockPos placePos = ground.above();
            if (!level.ensureCanWrite(placePos) || !level.isEmptyBlock(placePos)) {
                continue;
            }
            BlockState belowState = level.getBlockState(ground);
            if (belowState.is(Blocks.BEDROCK) || FeatureHelper.isOpenSpace(ground, level)
                    || !belowState.isFaceSturdy(level, ground, Direction.UP)) {
                continue;
            }

            Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockState state = this.mushroomBlock.get().defaultBlockState().setValue(KrasyrumMushroomBlock.FACING, facing);
            FeatureHelper.setBlockSafe(level, placePos, state);
            placedAny = true;
        }

        return placedAny;
    }
}
