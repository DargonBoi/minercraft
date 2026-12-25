package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.world.feature.sporefen.GiantSporefenMushroomFeature;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates interspersed Dark Forest crimson trees (Small/Medium/Large) and
 * Sunken Sporefen parasol mushrooms (Small/Medium) side-by-side inside
 * {@code krasyrum:sporewood_thicket} with shared 7-block canopy spacing.
 */
public class SporewoodThicketCanopyFeature extends Feature<NoneFeatureConfiguration> {

    private final DarkwoodTreeFeature treeDelegate = new DarkwoodTreeFeature(NoneFeatureConfiguration.CODEC);
    private final GiantSporefenMushroomFeature mushroomDelegate = new GiantSporefenMushroomFeature(NoneFeatureConfiguration.CODEC);

    public SporewoodThicketCanopyFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos ground = DarkForestHelper.findForestGround(
                level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 5);
        if (ground == null || ground.getY() < 102 || ground.getY() > 154) {
            return false;
        }
        if (!DarkForestHelper.isForestTerrain(level.getBlockState(ground))) {
            return false;
        }

        if (random.nextFloat() < 0.54F) {
            return this.treeDelegate.placeTreeForThicket(level, ground, random);
        }
        return this.mushroomDelegate.placeParasolForThicket(level, ground, random);
    }
}
