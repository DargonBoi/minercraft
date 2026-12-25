package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates shallow terraced travertine step-pools (1-2 tiers) filled with
 * boiling water and bordered by concentric microbial crusts, steam moss, and cinder reeds.
 */
public class TravertineTerraceFeature extends Feature<NoneFeatureConfiguration> {

    public TravertineTerraceFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        BlockPos origin = context.origin().below();
        WorldGenLevel level = context.level();
        RandomSource random = context.random();

        FeatureHelper.PoolStyle terraceStyle = new FeatureHelper.PoolStyle(
                ModBlocks.BOILING_WATER_BLOCK.get(),
                Krasyrum.BLOCKMAP.get("travertine").get(),
                Krasyrum.BLOCKMAP.get("marble").get(),
                Krasyrum.BLOCKMAP.get("krasyrum_sand").get(),
                Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get(),
                Krasyrum.BLOCKMAP.get("rust_microbial_crust").get(),
                null,
                0.0F,
                true,
                1, 1,
                3.6
        );

        boolean upperPlaced = FeatureHelper.placeContainedPool(level, origin, random, terraceStyle);
        if (!upperPlaced) {
            return false;
        }

        double angle = random.nextDouble() * Math.PI * 2.0;
        int dist = 6 + random.nextInt(3);
        BlockPos lowerSurface = FeatureHelper.findSurfaceNear(
                level,
                origin.getX() + (int) Math.round(Math.cos(angle) * dist),
                origin.getY() - 1,
                origin.getZ() + (int) Math.round(Math.sin(angle) * dist),
                4
        );
        if (lowerSurface != null) {
            FeatureHelper.placeContainedPool(level, lowerSurface, random, terraceStyle);
        }

        return true;
    }
}
