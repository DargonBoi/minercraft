package com.dargonboi.krasyrum.world.feature.caves;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.FluidLoggedSupport;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Populates {@code abyssal_mycelium_grottoes} with tapered {@code spore_crusted_slate}
 * stalactites/stalagmites studded with glowing {@code luminous_spore_pod} tips, softer
 * clustered {@code mycelial_curtain} fringes, glowing teal mushrooms, and shallow spore pools.
 */
public class CaveMyceliumGrottoFeature extends Feature<NoneFeatureConfiguration> {

    public CaveMyceliumGrottoFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (origin.getY() > CaveFeatureHelper.CAVE_MAX_Y || origin.getY() < CaveFeatureHelper.CAVE_MIN_Y) {
            return false;
        }
        if (!level.ensureCanWrite(origin) || !level.getBlockState(origin).isAir()) {
            return false;
        }

        Block peat = Krasyrum.BLOCKMAP.get("mycelial_peat").get();
        Block sporeSlate = Krasyrum.BLOCKMAP.get("spore_crusted_slate").get();
        Block slateSpike = Krasyrum.BLOCKMAP.get("slate_spike").get();
        Block curtainHead = Krasyrum.BLOCKMAP.get("mycelial_curtain").get();
        Block curtainBody = Krasyrum.BLOCKMAP.get("mycelial_curtain_plant").get();
        Block sporePod = Krasyrum.BLOCKMAP.get("luminous_spore_pod").get();
        Block bulb = Krasyrum.BLOCKMAP.get("submerged_spore_bulb").get();
        Block tealShroom = Krasyrum.BLOCKMAP.get("teal_mushroom").get();

        BlockPos ceiling = CaveFeatureHelper.findCaveCeiling(level, origin.getX(), origin.getY(), origin.getZ(), 30);
        BlockPos floor = CaveFeatureHelper.findCaveFloor(level, origin.getX(), origin.getY(), origin.getZ(), 30);
        boolean placedAny = false;

        if (ceiling != null) {
            if (random.nextFloat() < 0.50F) {
                int len = 3 + random.nextInt(8);
                BlockPos tip = CaveFeatureHelper.placeTaperedStalactite(level, ceiling, len, len >= 7 ? 1.8 : 1.0,
                        step -> sporeSlate.defaultBlockState(), null, false, random);
                placedAny = true;
                if (tip != null) {
                    BlockPos podPos = tip.below();
                    if (level.ensureCanWrite(podPos) && level.getBlockState(podPos).isAir()) {
                        CaveFeatureHelper.setSafe(level, podPos,
                                (random.nextFloat() < 0.65F ? sporePod : slateSpike).defaultBlockState());
                    }
                }
            } else {
                int strands = 1 + random.nextInt(3);
                for (int s = 0; s < strands; s++) {
                    BlockPos root = ceiling.offset(s == 0 ? 0 : (random.nextInt(3) - 1), 0, s == 0 ? 0 : (random.nextInt(3) - 1));
                    if (!level.ensureCanWrite(root) || !level.getBlockState(root).isFaceSturdy(level, root, Direction.DOWN)) continue;
                    int len = 3 + random.nextInt(8);
                    for (int dy = 1; dy <= len; dy++) {
                        BlockPos vp = root.below(dy);
                        if (!level.ensureCanWrite(vp) || !level.getBlockState(vp).isAir()) break;
                        boolean isTip = (dy == len) || !level.ensureCanWrite(vp.below()) || !level.getBlockState(vp.below()).isAir();
                        CaveFeatureHelper.setSafe(level, vp, (isTip ? curtainHead : curtainBody).defaultBlockState());
                        placedAny = true;
                        if (isTip) break;
                    }
                }
            }
        }

        if (floor != null) {
            if (random.nextFloat() < 0.25F) {
                int pr = 2 + random.nextInt(2);
                boolean canPool = true;
                for (int dx = -pr; dx <= pr && canPool; dx++) {
                    for (int dz = -pr; dz <= pr; dz++) {
                        if (dx * dx + dz * dz > pr * pr) continue;
                        if (!CaveFeatureHelper.isContainedForFluid(level, floor.offset(dx, 0, dz))) {
                            canPool = false;
                            break;
                        }
                    }
                }
                if (canPool) {
                    for (int dx = -pr; dx <= pr; dx++) {
                        for (int dz = -pr; dz <= pr; dz++) {
                            double d2 = dx * dx + dz * dz;
                            if (d2 > pr * pr + 0.5) continue;
                            BlockPos p = floor.offset(dx, 0, dz);
                            if (d2 <= (pr - 1) * (pr - 1)) {
                                if (random.nextFloat() < 0.35F) {
                                    CaveFeatureHelper.setSafe(level, p, bulb.defaultBlockState()
                                            .setValue(FluidLoggedSupport.FLUID, FluidLoggedSupport.SubmergedFluid.WATER));
                                } else {
                                    CaveFeatureHelper.setSafe(level, p, Blocks.WATER.defaultBlockState());
                                }
                                CaveFeatureHelper.setSafe(level, p.below(), peat.defaultBlockState());
                            } else {
                                CaveFeatureHelper.setSafe(level, p, sporeSlate.defaultBlockState());
                            }
                            placedAny = true;
                        }
                    }
                }
            } else if (random.nextFloat() < 0.48F) {
                CaveFeatureHelper.placeTaperedStalagmite(level, floor, 3 + random.nextInt(6), 1.2,
                        step -> sporeSlate.defaultBlockState(), slateSpike, false, random);
                placedAny = true;
            } else {
                CaveFeatureHelper.setSafe(level, floor, peat.defaultBlockState());
                BlockPos above = floor.above();
                if (level.ensureCanWrite(above) && level.getBlockState(above).isAir()) {
                    BlockState ms = tealShroom.defaultBlockState();
                    if (ms.hasProperty(HorizontalDirectionalBlock.FACING)) {
                        ms = ms.setValue(HorizontalDirectionalBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random));
                    }
                    CaveFeatureHelper.setSafe(level, above, ms);
                    placedAny = true;
                }
            }
        }

        return placedAny;
    }
}
