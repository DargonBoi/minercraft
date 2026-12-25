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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Anchors clusters of downward-hanging {@code drip_root_vine} strands onto
 * verified sturdy Alabaster Karst cavern ceilings, column arches, and cenote
 * overhangs while enforcing at least 4 blocks of air clearance above any floor below.
 */
public class DripRootVineFeature extends Feature<NoneFeatureConfiguration> {

    public DripRootVineFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        Block vine = Krasyrum.BLOCKMAP.get("drip_root_vine").get();
        int clusters = 3 + random.nextInt(5);
        boolean placedAny = false;

        for (int i = 0; i < clusters; i++) {
            int px = origin.getX() + (i == 0 ? 0 : random.nextInt(7) - 3);
            int pz = origin.getZ() + (i == 0 ? 0 : random.nextInt(7) - 3);

            int startAirY = origin.getY();
            BlockPos startPos = new BlockPos(px, startAirY, pz);
            if (!level.ensureCanWrite(startPos) || !level.isEmptyBlock(startPos)) {
                continue;
            }
            BlockPos roof = FeatureHelper.findCeilingAbove(level, px, startAirY, pz, 115);
            if (roof == null) {
                continue;
            }
            BlockState roofState = level.getBlockState(roof);
            if (roofState.is(vine)
                    || !level.getFluidState(roof).isEmpty()
                    || !roofState.isFaceSturdy(level, roof, Direction.DOWN)
                    || !hasSubstantialRoofAnchor(level, roof)) {
                continue;
            }

            // Confirm contiguous air directly below roof + 4+ blocks above floor
            int airBelow = 0;
            for (int d = 1; d <= 20; d++) {
                BlockPos belowPos = roof.below(d);
                if (!level.ensureCanWrite(belowPos) || !level.isEmptyBlock(belowPos)) {
                    break;
                }
                airBelow++;
            }
            int maxSafeLen = airBelow - 4;
            if (maxSafeLen < 3) {
                continue;
            }
            int targetLen = Math.min(maxSafeLen, 3 + random.nextInt(10));
            for (int step = 1; step <= targetLen; step++) {
                BlockPos vinePos = roof.below(step);
                if (!level.isEmptyBlock(vinePos)) {
                    if (step > 1) {
                        BlockPos prev = roof.below(step - 1);
                        FeatureHelper.setBlockSafe(level, prev, vine.defaultBlockState().setValue(DripRootVineBlock.TIP, true));
                    }
                    break;
                }
                FeatureHelper.setBlockSafe(level, vinePos, vine.defaultBlockState().setValue(DripRootVineBlock.TIP, step == targetLen));
            }
            placedAny = true;
        }
        return placedAny;
    }

    private boolean hasSubstantialRoofAnchor(WorldGenLevel level, BlockPos roof) {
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
