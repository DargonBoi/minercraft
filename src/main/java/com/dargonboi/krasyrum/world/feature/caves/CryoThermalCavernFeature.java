package com.dargonboi.krasyrum.world.feature.caves;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Populates {@code cryo_thermal_caverns} with strictly ceiling-anchored translucent
 * {@code thermal_ice} stalactites, compact and hero-scale (10–20 block) tapered ice spires
 * finishing in sharp {@code thermal_ice_spike} tips, joined glacial hourglass columns,
 * and contained boiling thermal pools beside fumaroles.
 */
public class CryoThermalCavernFeature extends Feature<NoneFeatureConfiguration> {

    private static final ResourceKey<Biome> CRYO_THERMAL_CAVERNS = ResourceKey.create(
            Registries.BIOME,
            Identifier.fromNamespaceAndPath(Krasyrum.MODID, "cryo_thermal_caverns")
    );

    public CryoThermalCavernFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static boolean isInCryoCavern(WorldGenLevel level, BlockPos pos) {
        return FeatureHelper.isSafeBiomeRead(level, pos) && level.getBiome(pos).is(CRYO_THERMAL_CAVERNS);
    }

    /**
     * Validates that a hanging ice formation has 2 solid ceiling blocks directly above
     * so icicles never detach or poke through thin shelves into mid-air.
     */
    private static boolean hasSolidCeilingAnchor(WorldGenLevel level, BlockPos ceiling) {
        return isInCryoCavern(level, ceiling)
                && level.ensureCanWrite(ceiling.above())
                && level.getBlockState(ceiling).isFaceSturdy(level, ceiling, Direction.DOWN)
                && level.getBlockState(ceiling.above()).isFaceSturdy(level, ceiling.above(), Direction.DOWN);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (origin.getY() > CaveFeatureHelper.CAVE_MAX_Y || origin.getY() < CaveFeatureHelper.CAVE_MIN_Y) {
            return false;
        }
        if (!isInCryoCavern(level, origin) || !CaveFeatureHelper.isDryFluidFreeAir(level, origin)) {
            return false;
        }

        Block frostSlate = Krasyrum.BLOCKMAP.get("frost_crusted_slate").get();
        Block ice = Krasyrum.BLOCKMAP.get("thermal_ice").get();
        Block iceSpike = Krasyrum.BLOCKMAP.get("thermal_ice_spike").get();
        Block magma = Krasyrum.BLOCKMAP.get("krasyrum_magma").get();
        Block fumarole = Krasyrum.BLOCKMAP.get("fumarole").get();
        Block boilingWater = ModBlocks.BOILING_WATER_BLOCK.get();

        BlockPos ceiling = CaveFeatureHelper.findCaveCeiling(level, origin.getX(), origin.getY(), origin.getZ(), 40);
        BlockPos floor = CaveFeatureHelper.findCaveFloor(level, origin.getX(), origin.getY(), origin.getZ(), 40);
        boolean placedAny = false;

        // Hero-scale joined floor-to-ceiling glacial hourglass column (anchored 2 blocks into both ends)
        if (ceiling != null && floor != null && hasSolidCeilingAnchor(level, ceiling)
                && isInCryoCavern(level, floor) && CaveFeatureHelper.isSolidNonFluidRock(level, floor)) {
            int clearance = ceiling.getY() - floor.getY();
            if (clearance >= 10 && clearance <= 46 && random.nextFloat() < 0.28F) {
                double endRad = clearance >= 22 ? (2.6 + random.nextDouble() * 0.8) : (2.0 + random.nextDouble() * 0.6);
                double midRad = clearance >= 22 ? (1.25 + random.nextDouble() * 0.35) : 0.95;
                CaveFeatureHelper.placeFlutedCathedralColumn(level, floor, ceiling, endRad, midRad,
                        4 + random.nextInt(3), random.nextDouble() * Math.PI * 2.0,
                        y -> ice.defaultBlockState());
                return true;
            }
        }

        // Strictly ceiling-anchored translucent ice stalactite chandelier finishing in sharp thermal_ice_spike
        if (ceiling != null && hasSolidCeilingAnchor(level, ceiling)) {
            int clearance = floor != null ? (ceiling.getY() - floor.getY()) : 24;
            int len = clearance >= 20
                    ? (7 + random.nextInt(12))
                    : Math.max(4, Math.min(clearance - 3, 4 + random.nextInt(7)));
            double baseR = len >= 12 ? 2.6 : (len >= 8 ? 2.0 : 1.2);
            CaveFeatureHelper.placeTaperedStalactite(level, ceiling, len, baseR,
                    step -> ice.defaultBlockState(), iceSpike, false, random);
            placedAny = true;

            // Companion icicles — strictly validated for 2-block solid ceiling rock support
            for (int i = 0; i < 2; i++) {
                BlockPos sc = CaveFeatureHelper.findCaveCeiling(level,
                        origin.getX() + random.nextInt(5) - 2, origin.getY(),
                        origin.getZ() + random.nextInt(5) - 2, 36);
                if (sc != null && hasSolidCeilingAnchor(level, sc)) {
                    CaveFeatureHelper.placeTaperedStalactite(level, sc, 2 + random.nextInt(4), 0.75,
                            step -> ice.defaultBlockState(), iceSpike, false, random);
                }
            }
        }

        // Floor: boiling thermal pool OR compact/hero-scale tapered ice spire framing a fumarole
        if (floor != null && isInCryoCavern(level, floor) && CaveFeatureHelper.isSolidNonFluidRock(level, floor)) {
            if (random.nextFloat() < 0.24F) {
                int pr = 2 + random.nextInt(2);
                boolean canPool = true;
                for (int dx = -pr; dx <= pr && canPool; dx++) {
                    for (int dz = -pr; dz <= pr; dz++) {
                        if (dx * dx + dz * dz > pr * pr) continue;
                        BlockPos p = floor.offset(dx, 0, dz);
                        if (!CaveFeatureHelper.isContainedForFluid(level, p)
                                || level.getBlockState(p).isAir()
                                || level.getBlockState(p.below()).isAir()) {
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
                                CaveFeatureHelper.setSafe(level, p, boilingWater.defaultBlockState());
                                if (!level.getBlockState(p.below()).isAir()) {
                                    CaveFeatureHelper.setSafe(level, p.below(), (d2 < 1.5 ? magma : frostSlate).defaultBlockState());
                                }
                            } else if (!level.getBlockState(p).isAir()) {
                                CaveFeatureHelper.setSafe(level, p, (random.nextFloat() < 0.40F ? ice : frostSlate).defaultBlockState());
                            }
                            placedAny = true;
                        }
                    }
                }
            } else {
                int clearance = ceiling != null ? (ceiling.getY() - floor.getY()) : 24;
                boolean heroSpire = clearance >= 14 && random.nextFloat() < 0.38F;
                int len;
                double baseR;
                if (heroSpire) {
                    len = Math.min(clearance - 3, 10 + random.nextInt(11)); // 10–20 block hero spire
                    baseR = 2.25 + random.nextDouble() * 0.65; // 3x3 flared base
                } else {
                    len = Math.max(3, Math.min(clearance - 3, 3 + random.nextInt(4))); // 3–6 block compact stalagmite
                    baseR = 1.05 + random.nextDouble() * 0.35;
                }
                CaveFeatureHelper.placeTaperedStalagmite(level, floor, len, baseR,
                        step -> ice.defaultBlockState(), iceSpike, false, random);
                placedAny = true;

                if (random.nextFloat() < 0.40F) {
                    BlockPos ventFloor = floor.offset(random.nextBoolean() ? 3 : -3, 0, random.nextInt(3) - 1);
                    if (level.ensureCanWrite(ventFloor)
                            && CaveFeatureHelper.isSolidNonFluidRock(level, ventFloor)
                            && level.ensureCanWrite(ventFloor.above()) && level.getBlockState(ventFloor.above()).isAir()) {
                        CaveFeatureHelper.setSafe(level, ventFloor, magma.defaultBlockState());
                        CaveFeatureHelper.setSafe(level, ventFloor.above(), fumarole.defaultBlockState());
                    }
                }
            }
        }

        return placedAny;
    }
}
