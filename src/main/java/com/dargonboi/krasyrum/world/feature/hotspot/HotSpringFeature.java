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
 * Generates contained boiling-water hot springs across four weighted size tiers
 * (Small 43%, Medium 40%, Large 14%, Extra Large multi-geyser terraced spring 3%).
 */
public class HotSpringFeature extends Feature<NoneFeatureConfiguration> {

    public HotSpringFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        BlockPos origin = context.origin().below();
        WorldGenLevel level = context.level();
        RandomSource random = context.random();

        HotspotSizeTier tier = HotspotSizeTier.roll(random);
        FeatureHelper.PoolStyle style = styleForTier(tier, random);

        if (!FeatureHelper.placeContainedPool(level, origin, random, style)) {
            return false;
        }

        // Extra Large springs also sprout 1-2 lower overflow step-pools alongside the basin
        if (tier == HotspotSizeTier.EXTRA_LARGE) {
            FeatureHelper.PoolStyle overflowStyle = styleForTier(HotspotSizeTier.SMALL, random);
            int terraces = 1 + random.nextInt(2);
            double baseAngle = random.nextDouble() * Math.PI * 2.0;
            for (int i = 0; i < terraces; i++) {
                double angle = baseAngle + i * (Math.PI * 0.8 + random.nextDouble() * 0.5);
                int dist = 11 + random.nextInt(3);
                BlockPos stepPos = FeatureHelper.findSurfaceNear(
                        level,
                        origin.getX() + (int) Math.round(Math.cos(angle) * dist),
                        origin.getY() - 1,
                        origin.getZ() + (int) Math.round(Math.sin(angle) * dist),
                        5
                );
                if (stepPos != null) {
                    FeatureHelper.placeContainedPool(level, stepPos, random, overflowStyle);
                }
            }
        }

        return true;
    }

    private static FeatureHelper.PoolStyle styleForTier(HotspotSizeTier tier, RandomSource random) {
        return switch (tier) {
            case SMALL -> new FeatureHelper.PoolStyle(
                    ModBlocks.BOILING_WATER_BLOCK.get(),
                    Krasyrum.BLOCKMAP.get("travertine").get(),
                    Krasyrum.BLOCKMAP.get("marble").get(),
                    Krasyrum.BLOCKMAP.get("krasyrum_sand").get(),
                    Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("rust_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("geyser").get(),
                    0.10F, 1, true, 1, 2, 2.6
            );
            case MEDIUM -> new FeatureHelper.PoolStyle(
                    ModBlocks.BOILING_WATER_BLOCK.get(),
                    Krasyrum.BLOCKMAP.get("travertine").get(),
                    Krasyrum.BLOCKMAP.get("marble").get(),
                    Krasyrum.BLOCKMAP.get("krasyrum_sand").get(),
                    Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("rust_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("geyser").get(),
                    0.20F, 1, true, 2, 3, 5.4
            );
            case LARGE -> new FeatureHelper.PoolStyle(
                    ModBlocks.BOILING_WATER_BLOCK.get(),
                    Krasyrum.BLOCKMAP.get("travertine").get(),
                    Krasyrum.BLOCKMAP.get("marble").get(),
                    Krasyrum.BLOCKMAP.get("krasyrum_sand").get(),
                    Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("rust_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("geyser").get(),
                    0.45F, 1, true, 3, 4, 7.6
            );
            case EXTRA_LARGE -> new FeatureHelper.PoolStyle(
                    ModBlocks.BOILING_WATER_BLOCK.get(),
                    Krasyrum.BLOCKMAP.get("travertine").get(),
                    Krasyrum.BLOCKMAP.get("marble").get(),
                    Krasyrum.BLOCKMAP.get("krasyrum_sand").get(),
                    Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("rust_microbial_crust").get(),
                    Krasyrum.BLOCKMAP.get("geyser").get(),
                    1.0F, 2 + random.nextInt(2), true, 3, 5, 10.4
            );
        };
    }
}
