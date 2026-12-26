package com.dargonboi.krasyrum.world.feature.caves;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.AshKelpBlock;
import com.dargonboi.krasyrum.block.FluidLoggedSupport;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Populates ultra-deep {@code drowned_abyssal_aquifers} with strictly contained calm
 * {@code minecraft:water} basins featuring waterlogged {@code volcanic_slate} &
 * {@code krasyrum_cobblestone} stalactites/stalagmites, {@code slate_spike} tips,
 * submerged columns, {@code sunken_lantern_bulb}, {@code submerged_spore_bulb}, and {@code dusk_kelp}.
 */
public class DrownedAbyssalAquiferFeature extends Feature<NoneFeatureConfiguration> {

    public DrownedAbyssalAquiferFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (origin.getY() > -42 || origin.getY() < CaveFeatureHelper.CAVE_MIN_Y + 2) {
            return false;
        }
        if (!level.ensureCanWrite(origin) || !level.getBlockState(origin).isAir()) {
            return false;
        }

        BlockPos floor = CaveFeatureHelper.findCaveFloor(level, origin.getX(), origin.getY(), origin.getZ(), 26);
        if (floor == null) {
            return false;
        }

        int radius = 4 + random.nextInt(3);
        int depth = 3 + random.nextInt(3);

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double d2 = dx * dx + dz * dz;
                if (d2 > (radius + 1) * (radius + 1)) continue;
                BlockPos base = floor.offset(dx, -1, dz);
                if (!level.ensureCanWrite(base) || level.getBlockState(base).isAir()) {
                    return false;
                }
            }
        }

        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block slateSpike = Krasyrum.BLOCKMAP.get("slate_spike").get();
        Block silt = Krasyrum.BLOCKMAP.get("thermal_silt").get();
        Block lanternBulb = Krasyrum.BLOCKMAP.get("sunken_lantern_bulb").get();
        Block sporeBulb = Krasyrum.BLOCKMAP.get("submerged_spore_bulb").get();
        Block duskKelp = Krasyrum.BLOCKMAP.get("dusk_kelp").get();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double d2 = dx * dx + dz * dz;
                if (d2 > radius * radius) continue;
                boolean isRim = d2 > (radius - 1) * (radius - 1);
                for (int dy = 0; dy <= depth; dy++) {
                    BlockPos p = floor.offset(dx, dy - 1, dz);
                    if (!level.ensureCanWrite(p)) continue;
                    if (isRim || dy == 0) {
                        CaveFeatureHelper.setSafe(level, p, (dy == 0 && !isRim ? silt : (random.nextFloat() < 0.35F ? cobble : slate)).defaultBlockState());
                    } else if (dy < depth) {
                        CaveFeatureHelper.setSafe(level, p, Blocks.WATER.defaultBlockState());
                    }
                }
                if (!isRim) {
                    BlockPos cell = floor.offset(dx, 0, dz);
                    if (level.ensureCanWrite(cell) && level.getBlockState(cell).is(Blocks.WATER)) {
                        if (random.nextFloat() < 0.16F) {
                            Block bulb = random.nextBoolean() ? lanternBulb : sporeBulb;
                            CaveFeatureHelper.setSafe(level, cell, bulb.defaultBlockState()
                                    .setValue(FluidLoggedSupport.FLUID, FluidLoggedSupport.SubmergedFluid.WATER));
                        } else if (random.nextFloat() < 0.18F) {
                            int kh = 1 + random.nextInt(Math.max(1, depth - 1));
                            for (int k = 0; k < kh; k++) {
                                BlockPos kp = cell.above(k);
                                if (!level.ensureCanWrite(kp) || !level.getBlockState(kp).is(Blocks.WATER)) break;
                                boolean isTip = (k == kh - 1) || !level.ensureCanWrite(kp.above()) || !level.getBlockState(kp.above()).is(Blocks.WATER);
                                BlockState ks = duskKelp.defaultBlockState()
                                        .setValue(FluidLoggedSupport.FLUID, FluidLoggedSupport.SubmergedFluid.WATER)
                                        .setValue(AshKelpBlock.TIP, isTip);
                                CaveFeatureHelper.setSafe(level, kp, ks);
                                if (isTip) break;
                            }
                        }
                    }
                }
            }
        }

        // Tapered waterlogged stalagmite + ceiling stalactite / hourglass submerged column
        BlockPos colFloor = floor.offset(random.nextBoolean() ? 1 : -1, 0, random.nextBoolean() ? 1 : -1);
        BlockPos ceiling = CaveFeatureHelper.findCaveCeiling(level, colFloor.getX(), origin.getY(), colFloor.getZ(), 28);
        if (ceiling != null && ceiling.getY() - colFloor.getY() <= 34 && random.nextFloat() < 0.5F) {
            CaveFeatureHelper.placeTaperedColumn(level, colFloor, ceiling, 1.5,
                    y -> (y % 2 == 0 ? cobble : slate).defaultBlockState(), true);
        } else {
            CaveFeatureHelper.placeTaperedStalagmite(level, colFloor, 2 + random.nextInt(Math.max(1, depth - 1)), 1.0,
                    step -> (step == 0 ? cobble : slate).defaultBlockState(), slateSpike, true, random);
            if (ceiling != null) {
                CaveFeatureHelper.placeTaperedStalactite(level, ceiling, 3 + random.nextInt(6), 1.2,
                        step -> (step % 2 == 0 ? slate : cobble).defaultBlockState(), slateSpike, true, random);
            }
        }

        return true;
    }
}
