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
 * Generates geothermal geyser pools across four weighted size tiers
 * (Small 43%, Medium 40%, Large 14%, Extra Large multi-geyser cauldron 3%).
 */
public class GeyserVentFeature extends Feature<NoneFeatureConfiguration> {

    public GeyserVentFeature(Codec<NoneFeatureConfiguration> codec) {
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
                    ModBlocks.BOILING_WATER_BLOCK.get(),
                    Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get(),
                    Krasyrum.BLOCKMAP.get("marble").get(),
                    Krasyrum.BLOCKMAP.get("travertine").get(),
                    Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("rust_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("geyser").get(),
                    1.0F, 1, true, 1, 2, 2.2
            );
            case MEDIUM -> new FeatureHelper.PoolStyle(
                    ModBlocks.BOILING_WATER_BLOCK.get(),
                    Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get(),
                    Krasyrum.BLOCKMAP.get("marble").get(),
                    Krasyrum.BLOCKMAP.get("travertine").get(),
                    Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("rust_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("geyser").get(),
                    1.0F, 1, true, 2, 4, 4.2
            );
            case LARGE -> new FeatureHelper.PoolStyle(
                    ModBlocks.BOILING_WATER_BLOCK.get(),
                    Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get(),
                    Krasyrum.BLOCKMAP.get("marble").get(),
                    Krasyrum.BLOCKMAP.get("travertine").get(),
                    Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("rust_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("geyser").get(),
                    1.0F, 1, true, 3, 4, 6.2
            );
            case EXTRA_LARGE -> new FeatureHelper.PoolStyle(
                    ModBlocks.BOILING_WATER_BLOCK.get(),
                    Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get(),
                    Krasyrum.BLOCKMAP.get("marble").get(),
                    Krasyrum.BLOCKMAP.get("travertine").get(),
                    Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("rust_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("geyser").get(),
                    1.0F, 3, true, 4, 5, 8.4
            );
        };

        return FeatureHelper.placeContainedPool(level, origin, random, style);
    }
}
