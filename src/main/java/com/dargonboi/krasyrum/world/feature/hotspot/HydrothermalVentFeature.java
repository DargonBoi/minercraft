package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.FluidLoggedSupport;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates deep seafloor "black smoker" hydrothermal chimneys (3-8 blocks tall in water
 * >= 5 blocks deep), capped with a submerged {@code hydrothermal_vent} and ringed by
 * magma, microbial crust, and Vent Tube Worms.
 */
public class HydrothermalVentFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SEA_LEVEL = 102;

    public HydrothermalVentFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        BlockPos seabed = FeatureHelper.findSeabedBelow(level, origin.getX(), SEA_LEVEL - 1, origin.getZ(), 32);
        if (seabed == null) {
            return false;
        }

        int waterDepth = SEA_LEVEL - 1 - seabed.getY();
        if (waterDepth < 5) {
            return false;
        }

        int chimneyHeight = Math.min(waterDepth - 1, 3 + random.nextInt(6)); // 3 - 8 tall, always below water surface
        if (chimneyHeight < 3) {
            return false;
        }

        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block sulfur = Krasyrum.BLOCKMAP.get("sulfur_crusted_reibedite").get();
        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block magma = Krasyrum.BLOCKMAP.get("krasyrum_magma").get();
        Block ochre = Krasyrum.BLOCKMAP.get("ochre_microbial_crust").get();
        Block rust = Krasyrum.BLOCKMAP.get("rust_microbial_crust").get();
        Block ventCap = Krasyrum.BLOCKMAP.get("hydrothermal_vent").get();
        Block tubeWorms = Krasyrum.BLOCKMAP.get("vent_tube_worms").get();

        // Check no overlapping chimney/geyser/bedrock in base bounds
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                BlockPos check = seabed.offset(dx, 0, dz);
                if (!level.ensureCanWrite(check)) {
                    return false;
                }
                if (level.getBlockState(check).is(ventCap)) {
                    return false;
                }
            }
        }

        // Tapered asymmetric chimney mound
        double baseRadX = 1.6 + random.nextDouble() * 1.1;
        double baseRadZ = 1.5 + random.nextDouble() * 1.1;
        double rot = random.nextDouble() * Mth.TWO_PI;
        double cos = Math.cos(rot);
        double sin = Math.sin(rot);
        double phase = random.nextDouble() * Mth.TWO_PI;
        long seed = level.getSeed();

        int bound = 4;
        for (int dx = -bound; dx <= bound; dx++) {
            for (int dz = -bound; dz <= bound; dz++) {
                BlockPos colFloor = FeatureHelper.findSeabedBelow(level, seabed.getX() + dx, SEA_LEVEL - 1, seabed.getZ() + dz, 32);
                int floorY = colFloor != null ? colFloor.getY() : seabed.getY();
                int startY = floorY - 2;

                for (int y = startY; y < seabed.getY() + chimneyHeight; y++) {
                    double t = Mth.clamp((double) (y - seabed.getY()) / chimneyHeight, 0.0, 1.0);
                    double radiusScale = Math.max(0.24, 1.0 - 0.72 * t);
                    double rx = dx * cos - dz * sin;
                    double rz = dx * sin + dz * cos;
                    double theta = Math.atan2(rz, rx);
                    double warp = 0.85 + 0.22 * Math.sin(2.0 * theta + phase);
                    double distNorm = Math.hypot(rx / (baseRadX * radiusScale), rz / (baseRadZ * radiusScale)) / warp;

                    if (distNorm <= 1.0) {
                        BlockPos p = new BlockPos(seabed.getX() + dx, y, seabed.getZ() + dz);
                        if (!level.ensureCanWrite(p) || level.getBlockState(p).is(Blocks.BEDROCK)) {
                            continue;
                        }
                        double n = FeatureHelper.smoothNoise2D((p.getX() + y) * 0.35, p.getZ() * 0.35, seed + 613L);
                        Block chosen;
                        if (t > 0.65) {
                            chosen = n > 0.15 ? travertine : (n < -0.20 ? sulfur : cobble);
                        } else if (n > 0.32) {
                            chosen = sulfur;
                        } else if (n < -0.25) {
                            chosen = travertine;
                        } else {
                            chosen = cobble;
                        }
                        FeatureHelper.setBlockSafe(level, p, chosen.defaultBlockState());
                    }
                }
            }
        }

        // Solid central chimney flue + crowning submerged Hydrothermal Vent cap
        for (int y = seabed.getY() - 1; y < seabed.getY() + chimneyHeight; y++) {
            BlockPos flue = new BlockPos(seabed.getX(), y, seabed.getZ());
            if (level.ensureCanWrite(flue)) {
                Block flueBlock = (y == seabed.getY() + chimneyHeight - 1) ? sulfur : cobble;
                FeatureHelper.setBlockSafe(level, flue, flueBlock.defaultBlockState());
            }
        }
        BlockPos capPos = new BlockPos(seabed.getX(), seabed.getY() + chimneyHeight, seabed.getZ());
        if (level.ensureCanWrite(capPos) && FluidLoggedSupport.isFluidBlock(level.getFluidState(capPos))) {
            FeatureHelper.setBlockSafe(level, capPos, FeatureHelper.withOceanFluid(level, capPos, ventCap.defaultBlockState()));
        }

        // Mineral & magma apron + Vent Tube Worms around the chimney base
        int wormsPlaced = 0;
        int maxWorms = 5 + random.nextInt(7);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist < 1.2 || dist > 4.6) {
                    continue;
                }
                double clump = FeatureHelper.smoothNoise2D((seabed.getX() + dx) * 0.42, (seabed.getZ() + dz) * 0.42, seed + 709L);
                if (dist > 3.2 && clump < -0.05) {
                    continue;
                }
                BlockPos floor = FeatureHelper.findSeabedBelow(level, seabed.getX() + dx, SEA_LEVEL - 1, seabed.getZ() + dz, 32);
                if (floor == null || !level.ensureCanWrite(floor) || level.getBlockState(floor).is(Blocks.BEDROCK)) {
                    continue;
                }

                Block apronBlock;
                if (dist < 2.3 && clump < -0.15) {
                    apronBlock = magma;
                } else if (clump > 0.35) {
                    apronBlock = travertine;
                } else if (clump > 0.05) {
                    apronBlock = rust;
                } else {
                    apronBlock = ochre;
                }
                FeatureHelper.setBlockSafe(level, floor, apronBlock.defaultBlockState());

                if (wormsPlaced < maxWorms && dist >= 1.5 && dist <= 3.8 && random.nextFloat() < 0.32F) {
                    BlockPos wormPos = floor.above();
                    if (level.ensureCanWrite(wormPos)
                            && FluidLoggedSupport.isFluidBlock(level.getFluidState(wormPos))
                            && floor.getY() < SEA_LEVEL - 2
                            && level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) {
                        FeatureHelper.setBlockSafe(level, wormPos, FeatureHelper.withOceanFluid(level, wormPos, tubeWorms.defaultBlockState()));
                        wormsPlaced++;
                    }
                }
            }
        }

        return true;
    }
}
