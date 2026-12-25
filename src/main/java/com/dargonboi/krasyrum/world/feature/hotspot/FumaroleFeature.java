package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.SteamMossBlock;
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
 * Generates small dry fumarole cracks that vent thin sulfur-tinted steam
 * surrounded by sulfur-crusted reibedite and cobbled reibedite.
 */
public class FumaroleFeature extends Feature<NoneFeatureConfiguration> {

    public FumaroleFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        BlockPos origin = context.origin().below();
        WorldGenLevel level = context.level();
        RandomSource random = context.random();

        if (origin.getY() < 96 || origin.getY() > 162) {
            return false;
        }
        if (FeatureHelper.isOpenSpace(origin, level) || !FeatureHelper.airTest(origin.above(), level)) {
            return false;
        }

        Block fumarole = Krasyrum.BLOCKMAP.get("fumarole").get();
        Block sulfurStone = Krasyrum.BLOCKMAP.get("sulfur_crusted_reibedite").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();

        FeatureHelper.setBlockSafe(level, origin, fumarole.defaultBlockState());

        // Optional second vent block along a short crack
        if (random.nextBoolean()) {
            BlockPos crackNext = origin.offset(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
            if (!crackNext.equals(origin) && level.ensureCanWrite(crackNext)
                    && !FeatureHelper.isOpenSpace(crackNext, level) && FeatureHelper.airTest(crackNext.above(), level)) {
                FeatureHelper.setBlockSafe(level, crackNext, fumarole.defaultBlockState());
            }
        }

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                BlockPos rim = origin.offset(dx, 0, dz);
                if (!level.ensureCanWrite(rim) || FeatureHelper.isOpenSpace(rim, level)) {
                    continue;
                }
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    Block collar = random.nextInt(3) == 0 ? cobble : sulfurStone;
                    FeatureHelper.setBlockSafe(level, rim, collar.defaultBlockState());
                } else if (FeatureHelper.airTest(rim.above(), level)
                        && SteamMossBlock.isValidSubstrate(level.getBlockState(rim))
                        && random.nextFloat() < 0.25F) {
                    FeatureHelper.setBlockSafe(level, rim.above(), steamMoss.defaultBlockState());
                }
            }
        }

        return true;
    }
}
