package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.KarstFernBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Places noise-clumped {@code crimson_bracken}, glowing {@code dusk_cap},
 * {@code red}/{@code orange} mushrooms, and {@code dark_fungus} around tree roots,
 * fallen logs, boulders, and clearings in Dark Forest.
 */
public class DarkForestUndergrowthFeature extends Feature<NoneFeatureConfiguration> {

    public DarkForestUndergrowthFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos center = DarkForestHelper.findForestGround(
                level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 5);
        if (center == null || center.getY() < 102 || center.getY() > 154) {
            return false;
        }
        if (DarkForestHelper.hasNearbyWater(level, center, 6)) {
            return false;
        }

        Block bracken = Krasyrum.BLOCKMAP.get("crimson_bracken").get();
        Block fenFern = Krasyrum.BLOCKMAP.get("fen_fern").get();
        Block duskCap = Krasyrum.BLOCKMAP.get("dusk_cap").get();
        Block tealShroom = Krasyrum.BLOCKMAP.get("teal_mushroom").get();
        Block redSingle = Krasyrum.BLOCKMAP.get("red_krasyrum_mushroom").get();
        Block orangeSingle = Krasyrum.BLOCKMAP.get("orange_krasyrum_mushroom").get();
        Block darkFungus = Krasyrum.BLOCKMAP.get("dark_fungus").get();
        Block darkClump = Krasyrum.BLOCKMAP.get("dark_fungus_clump").get();

        boolean inThicket = com.dargonboi.krasyrum.util.world.feature.FeatureHelper.isSafeBiomeRead(level, center)
                && level.getBiome(center).unwrapKey()
                .map(k -> "sporewood_thicket".equals(k.identifier().getPath()))
                .orElse(false);

        long seed = level.getSeed();
        int radius = 5;
        boolean allowMushroomClump = inThicket ? (random.nextFloat() < 0.42F) : (random.nextFloat() < 0.32F);
        int shroomCap = inThicket ? (3 + random.nextInt(3)) : (2 + random.nextInt(2));
        int shroomsPlaced = 0;
        boolean placedAny = false;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                int wx = center.getX() + dx;
                int wz = center.getZ() + dz;
                BlockPos ground = (dx == 0 && dz == 0) ? center : DarkForestHelper.findForestGround(level, wx, center.getY(), wz, 3);
                if (ground == null) {
                    continue;
                }
                BlockState groundState = level.getBlockState(ground);
                if (!DarkForestHelper.isForestTerrain(groundState) || !groundState.isFaceSturdy(level, ground, Direction.UP)) {
                    continue;
                }
                BlockPos above = ground.above();
                if (!level.ensureCanWrite(above) || !level.isEmptyBlock(above) || !level.getFluidState(above).isEmpty()) {
                    continue;
                }

                double fernNoise = FeatureHelper.smoothNoise2D(wx * 0.34, wz * 0.34, seed + 8111L);
                double shroomNoise = FeatureHelper.smoothNoise2D(wx * 0.46, wz * 0.46, seed + 8837L);
                double shroomThreshold = inThicket ? 0.30 : 0.32;
                float shroomChance = inThicket ? 0.26F : 0.25F;

                if (allowMushroomClump && shroomsPlaced < shroomCap && shroomNoise > shroomThreshold && random.nextFloat() < shroomChance) {
                    Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                    float r = random.nextFloat();
                    Block shroom;
                    if (inThicket) {
                        shroom = (r < 0.28F) ? tealShroom
                                : (r < 0.50F ? duskCap : (r < 0.70F ? redSingle : (r < 0.88F ? orangeSingle : darkFungus)));
                    } else {
                        shroom = (r < 0.34F) ? duskCap
                                : (r < 0.56F ? redSingle : (r < 0.72F ? orangeSingle : (r < 0.86F ? darkClump : darkFungus)));
                    }
                    BlockState s = shroom.defaultBlockState();
                    if (s.hasProperty(HorizontalDirectionalBlock.FACING)) {
                        s = s.setValue(HorizontalDirectionalBlock.FACING, facing);
                    }
                    FeatureHelper.setBlockSafe(level, above, s);
                    shroomsPlaced++;
                    placedAny = true;
                } else if (fernNoise > 0.08 && KarstFernBlock.isValidSubstrate(groundState) && random.nextFloat() < 0.52F) {
                    Block fern = (inThicket && random.nextFloat() < 0.48F) ? fenFern : bracken;
                    FeatureHelper.setBlockSafe(level, above, fern.defaultBlockState());
                    placedAny = true;
                }
            }
        }
        return placedAny;
    }
}
