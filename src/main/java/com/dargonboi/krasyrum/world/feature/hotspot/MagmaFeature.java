package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Places small, irregular thermal magma fissures feathered into cobbled reibedite
 * and sulfur crust rather than abrupt flat sheets.
 */
public class MagmaFeature extends Feature<NoneFeatureConfiguration> {

    public MagmaFeature(Codec<NoneFeatureConfiguration> pCodec) {
        super(pCodec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> pContext) {
        BlockPos origin = pContext.origin().below();
        WorldGenLevel level = pContext.level();
        RandomSource random = pContext.random();

        if (origin.getY() < 102 || origin.getY() > 166) {
            return false;
        }
        if (FeatureHelper.isOpenSpace(origin, level) || !FeatureHelper.airTest(origin.above(), level)) {
            return false;
        }

        Block magma = Krasyrum.BLOCKMAP.get("krasyrum_magma").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block sulfurStone = Krasyrum.BLOCKMAP.get("sulfur_crusted_reibedite").get();

        double theta = random.nextDouble() * Math.PI * 2.0;
        double cosT = Math.cos(theta);
        double sinT = Math.sin(theta);
        int length = 2 + random.nextInt(3);

        boolean placedAny = false;
        for (int step = -length; step <= length; step++) {
            int cx = origin.getX() + (int) Math.round(cosT * step);
            int cz = origin.getZ() + (int) Math.round(sinT * step);
            BlockPos center = FeatureHelper.findSurfaceNear(level, cx, origin.getY(), cz, 2);
            if (center == null) {
                continue;
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) > 1 && random.nextFloat() < 0.6F) {
                        continue;
                    }
                    BlockPos pos = center.offset(dx, 0, dz);
                    if (!level.ensureCanWrite(pos) || FeatureHelper.isOpenSpace(pos, level)) {
                        continue;
                    }
                    if (dx == 0 && dz == 0) {
                        FeatureHelper.setBlockSafe(level, pos, magma.defaultBlockState());
                        placedAny = true;
                    } else if (random.nextFloat() < 0.35F) {
                        FeatureHelper.setBlockSafe(level, pos, magma.defaultBlockState());
                    } else {
                        Block edge = random.nextInt(5) == 0 ? sulfurStone : cobble;
                        FeatureHelper.setBlockSafe(level, pos, edge.defaultBlockState());
                    }
                }
            }
        }

        return placedAny;
    }
}
