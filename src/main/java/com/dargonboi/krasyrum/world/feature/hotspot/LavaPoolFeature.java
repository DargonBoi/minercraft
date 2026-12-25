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
            case SMALL -> new FeatureHelper.PoolStyle(
                    Blocks.LAVA,
                    Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get(),
                    Krasyrum.BLOCKMAP.get("obsidian_block").get(),
                    Krasyrum.BLOCKMAP.get("krasyrum_magma").get(),
                    null, null, null, 0.0F, false, 1, 2, 2.4
            );
            case MEDIUM -> new FeatureHelper.PoolStyle(
                    Blocks.LAVA,
                    Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get(),
                    Krasyrum.BLOCKMAP.get("obsidian_block").get(),
                    Krasyrum.BLOCKMAP.get("krasyrum_magma").get(),
                    null, null, null, 0.0F, false, 2, 3, 4.6
            );
            case LARGE -> new FeatureHelper.PoolStyle(
                    Blocks.LAVA,
                    Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get(),
                    Krasyrum.BLOCKMAP.get("obsidian_block").get(),
                    Krasyrum.BLOCKMAP.get("krasyrum_magma").get(),
                    null, null, null, 0.0F, false, 3, 4, 6.8
            );
            case EXTRA_LARGE -> new FeatureHelper.PoolStyle(
                    Blocks.LAVA,
                    Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get(),
                    Krasyrum.BLOCKMAP.get("obsidian_block").get(),
                    Krasyrum.BLOCKMAP.get("krasyrum_magma").get(),
                    null, null, null, 0.0F, false, 3, 5, 9.4
            );
        };

        return FeatureHelper.placeContainedPool(level, origin, random, style);
    }
}
