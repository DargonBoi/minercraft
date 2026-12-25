package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.SteamMossBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Places small damp 2-5 block Steam Moss pockets tucked into low valley creases
 * and sheltered stone shelves away from hot springs.
 */
public class HotspotMossPatchFeature extends Feature<NoneFeatureConfiguration> {

    public HotspotMossPatchFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = FeatureHelper.findSurfaceNear(level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 2);
        if (origin == null) {
            return false;
        }

        if (origin.getY() < 102 || origin.getY() > 134) {
            return false;
        }

        // Prefer low valley creases where neighboring terrain rises slightly on >= 1 side
        int raisedWalls = 0;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (!FeatureHelper.isOpenSpace(origin.relative(dir).above(), level)) {
                raisedWalls++;
            }
        }
        if (raisedWalls == 0 && random.nextFloat() < 0.65F) {
            return false;
        }

        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();
        int targetCount = 2 + random.nextInt(4); // 2 - 5 blocks
        int placed = 0;

        for (int i = 0; i < targetCount * 2 && placed < targetCount; i++) {
            int dx = i == 0 ? 0 : random.nextInt(5) - 2;
            int dz = i == 0 ? 0 : random.nextInt(5) - 2;
            BlockPos ground = i == 0
                    ? origin
                    : FeatureHelper.findSurfaceNear(level, origin.getX() + dx, origin.getY(), origin.getZ() + dz, 2);
            if (ground == null) {
                continue;
            }
            BlockPos above = ground.above();
            if (!level.ensureCanWrite(above) || !level.isEmptyBlock(above) || !level.getFluidState(above).isEmpty()) {
                continue;
            }
            if (level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
                    && SteamMossBlock.isValidSubstrate(level.getBlockState(ground))) {
                FeatureHelper.setBlockSafe(level, above, steamMoss.defaultBlockState());
                placed++;
            }
        }

        return placed > 0;
    }
}
