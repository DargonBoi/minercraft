package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates contained lava pools across four weighted size tiers
 * (Small 43%, Medium 40%, Large 14%, Extra Large caldera basin 3%).
 */
public class LavaPoolFeature extends Feature<NoneFeatureConfiguration> {

    public LavaPoolFeature(Codec<NoneFeatureConfiguration> codec, int poolMaxRadius) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        BlockPos origin = context.origin().below();
        WorldGenLevel level = context.level();
        RandomSource random = context.random();

        HotspotSizeTier tier = HotspotSizeTier.roll(random);
        FeatureHelper.PoolStyle style = switch (tier) {
            case SMALL -> lavaPool(2.4, 1, 2);
            case MEDIUM -> lavaPool(4.6, 2, 3);
            case LARGE -> lavaPool(6.8, 3, 4);
            case EXTRA_LARGE -> lavaPool(9.4, 3, 5);
        };

        return FeatureHelper.placeContainedPool(level, origin, random, style);
    }

    private static FeatureHelper.PoolStyle lavaPool(double baseRadius, int minDepth, int maxDepth) {
        return new FeatureHelper.PoolStyle(
                Blocks.LAVA,
                Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get(),
                Blocks.OBSIDIAN,
                Krasyrum.BLOCKMAP.get("krasyrum_magma").get(),
                null, null, null, 0.0F, false, minDepth, maxDepth, baseRadius
        );
    }
}
