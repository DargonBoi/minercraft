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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.function.Supplier;

/**
 * Generates small clusters of benign Krasyrum mushrooms (mixing single caps and
 * multi-mushroom clumps) in the hotspot biome.
 */
public class KrasyrumMushroomFeature extends Feature<NoneFeatureConfiguration> {

    private final Supplier<? extends Block> singleBlock;
    private final Supplier<? extends Block> clumpBlock;
    private final int maxClusterSize;

    public KrasyrumMushroomFeature(
            Codec<NoneFeatureConfiguration> codec,
            Supplier<? extends Block> singleBlock,
            Supplier<? extends Block> clumpBlock,
            int maxClusterSize
    ) {
        super(codec);
        this.singleBlock = singleBlock;
        this.clumpBlock = clumpBlock;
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
            BlockPos ground = FeatureHelper.findSurfaceNear(
                    level,
                    origin.getX() + dx,
                    i == 0 ? origin.getY() : origin.getY() - 1,
                    origin.getZ() + dz,
                    3
            );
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
            boolean useClump = (i == 0 && random.nextFloat() < 0.65F) || random.nextFloat() < 0.45F;
            Block chosen = (useClump ? this.clumpBlock : this.singleBlock).get();
            BlockState state = chosen.defaultBlockState();
            if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
                state = state.setValue(HorizontalDirectionalBlock.FACING, facing);
            } else if (state.hasProperty(KrasyrumMushroomBlock.FACING)) {
                state = state.setValue(KrasyrumMushroomBlock.FACING, facing);
            }
            FeatureHelper.setBlockSafe(level, placePos, state);
            placedAny = true;
        }

        return placedAny;
    }
}
