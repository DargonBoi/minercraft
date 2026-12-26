package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.BarkShelfFungusBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Attaches {@code bark_shelf_fungus} brackets along vertical tree trunks (1–6 blocks above
 * ground) and horizontal fallen logs in {@code VEGETAL_DECORATION} after trees generate,
 * never overwriting logs or leaves.
 */
public class BarkShelfFungusFeature extends Feature<NoneFeatureConfiguration> {

    public BarkShelfFungusFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();

        // Richer shelf colonization inside Sporewood Thicket vs Dark Forest
        boolean inThicket = com.dargonboi.krasyrum.util.world.feature.FeatureHelper.isSafeBiomeRead(level, origin)
                && level.getBiome(origin).unwrapKey()
                .map(k -> "sporewood_thicket".equals(k.identifier().getPath()))
                .orElse(false);

        int maxShelves = inThicket ? (2 + random.nextInt(4)) : (1 + random.nextInt(3));
        int placed = 0;

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        Direction[] dirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

        for (int attempt = 0; attempt < 28 && placed < maxShelves; attempt++) {
            int dx = random.nextInt(13) - 6;
            int dz = random.nextInt(13) - 6;
            int dy = random.nextInt(8);
            cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
            if (!level.ensureCanWrite(cursor)) {
                continue;
            }
            BlockState logState = level.getBlockState(cursor);
            if (!logState.is(BlockTags.LOGS)) {
                continue;
            }

            // Confirm vertical height above ground is <= 6 blocks for reachable trunk & fallen log shelves
            int aboveGround = 0;
            boolean overGround = false;
            for (int d = 1; d <= 7; d++) {
                BlockPos below = cursor.below(d);
                if (!level.ensureCanWrite(below)) {
                    break;
                }
                BlockState bState = level.getBlockState(below);
                if (!bState.isAir() && !bState.is(BlockTags.LOGS) && !bState.is(BlockTags.LEAVES)) {
                    overGround = true;
                    break;
                }
                if (bState.isAir()) {
                    aboveGround++;
                }
            }
            if (!overGround || aboveGround > 6) {
                continue;
            }

            int startDir = random.nextInt(4);
            for (int i = 0; i < 4; i++) {
                Direction out = dirs[(startDir + i) % 4];
                BlockPos attachPos = cursor.relative(out);
                if (!level.ensureCanWrite(attachPos) || !level.isEmptyBlock(attachPos) || !level.getFluidState(attachPos).isEmpty()) {
                    continue;
                }
                BlockState shelfState = shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, out);
                if (shelfState.canSurvive(level, attachPos)) {
                    FeatureHelper.setBlockSafe(level, attachPos, shelfState);
                    placed++;
                    break;
                }
            }
        }

        return placed > 0;
    }
}
