package com.dargonboi.krasyrum.world.feature.caves;

import com.dargonboi.krasyrum.Krasyrum;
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
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Populates high-weirdness {@code prismatic_geode_rifts} with dark obsidian-like
 * {@code mirror_slate}/{@code volcanic_slate} tapered stalactites and stalagmites
 * (finishing in pointed {@code slate_spike} tips) accented with directional glowing
 * {@code prismatic_crystal_cluster} blooms and feathered {@code prismatic_crystal_block} veins.
 */
public class PrismaticGeodeRiftFeature extends Feature<NoneFeatureConfiguration> {

    private static final ResourceKey<Biome> PRISMATIC_GEODE_RIFTS = ResourceKey.create(
            Registries.BIOME,
            Identifier.fromNamespaceAndPath(Krasyrum.MODID, "prismatic_geode_rifts")
    );

    public PrismaticGeodeRiftFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static boolean isInGeodeRift(WorldGenLevel level, BlockPos pos) {
        return FeatureHelper.isSafeBiomeRead(level, pos) && level.getBiome(pos).is(PRISMATIC_GEODE_RIFTS);
    }

    private static void sproutSideClusters(
            WorldGenLevel level, BlockPos anchor, int steps, int dySign,
            Block crystalCluster, RandomSource random
    ) {
        int attempts = 2 + random.nextInt(3);
        for (int i = 0; i < attempts; i++) {
            int step = 1 + random.nextInt(Math.max(1, steps - 1));
            Direction sideDir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockPos spine = anchor.offset(0, dySign * step, 0);
            // Walk outward horizontally to find the exposed face of the tapered spike
            for (int out = 1; out <= 2; out++) {
                BlockPos candidate = spine.relative(sideDir, out);
                BlockPos host = candidate.relative(sideDir.getOpposite());
                if (!level.ensureCanWrite(candidate) || !level.ensureCanWrite(host)) break;
                if (level.getBlockState(candidate).isAir()
                        && level.getBlockState(host).isFaceSturdy(level, host, sideDir)) {
                    CaveFeatureHelper.setSafe(level, candidate, crystalCluster.defaultBlockState()
                            .setValue(AmethystClusterBlock.FACING, sideDir));
                    break;
                }
            }
        }
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (origin.getY() > CaveFeatureHelper.CAVE_MAX_Y || origin.getY() < CaveFeatureHelper.CAVE_MIN_Y) {
            return false;
        }
        if (!isInGeodeRift(level, origin) || !CaveFeatureHelper.isDryFluidFreeAir(level, origin)) {
            return false;
        }

        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block mirrorSlate = Krasyrum.BLOCKMAP.get("mirror_slate").get();
        Block slateSpike = Krasyrum.BLOCKMAP.get("slate_spike").get();
        Block crystalBlock = Krasyrum.BLOCKMAP.get("prismatic_crystal_block").get();
        Block crystalCluster = Krasyrum.BLOCKMAP.get("prismatic_crystal_cluster").get();

        boolean placedAny = false;
        BlockPos floor = CaveFeatureHelper.findCaveFloor(level, origin.getX(), origin.getY(), origin.getZ(), 36);
        BlockPos ceiling = CaveFeatureHelper.findCaveCeiling(level, origin.getX(), origin.getY(), origin.getZ(), 36);

        if (floor != null && isInGeodeRift(level, floor) && CaveFeatureHelper.isSolidNonFluidRock(level, floor)) {
            // Soft, irregular deep smoky-amethyst geode matrix patch (blends cleanly via connected overlays)
            int rad = 2 + random.nextInt(3);
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    double d2 = dx * dx + dz * dz;
                    if (d2 > rad * rad + 0.5) continue;
                    BlockPos p = floor.offset(dx, 0, dz);
                    if (!isInGeodeRift(level, p) || !CaveFeatureHelper.isSolidNonFluidRock(level, p)) continue;
                    double chance = d2 < (rad - 1) * (rad - 1) ? 0.65 : 0.28;
                    if (random.nextDouble() < chance) {
                        CaveFeatureHelper.setSafe(level, p, crystalBlock.defaultBlockState());
                        BlockPos above = p.above();
                        if (level.ensureCanWrite(above) && level.getBlockState(above).isAir() && random.nextFloat() < 0.34F) {
                            CaveFeatureHelper.setSafe(level, above, crystalCluster.defaultBlockState()
                                    .setValue(AmethystClusterBlock.FACING, Direction.UP));
                        }
                        placedAny = true;
                    }
                }
            }

            // Dark tapered rift-slate stalagmite with directional glowing crystal blooms on flanks (zero candy striping)
            int clearance = ceiling != null ? (ceiling.getY() - floor.getY()) : 20;
            int len = Math.max(4, Math.min(clearance - 3, 4 + random.nextInt(8)));
            double baseR = len >= 8 ? 2.1 : 1.4;
            BlockPos tip = CaveFeatureHelper.placeTaperedStalagmite(level, floor, len, baseR,
                    step -> (step == 0 && random.nextFloat() < 0.45F ? crystalBlock : (random.nextFloat() < 0.65F ? mirrorSlate : slate)).defaultBlockState(),
                    slateSpike, false, random);
            if (tip != null) {
                sproutSideClusters(level, floor, len, 1, crystalCluster, random);
                placedAny = true;
            }
        }

        if (ceiling != null && isInGeodeRift(level, ceiling)
                && level.ensureCanWrite(ceiling.above())
                && level.getBlockState(ceiling).isFaceSturdy(level, ceiling, Direction.DOWN)
                && level.getBlockState(ceiling.above()).isFaceSturdy(level, ceiling.above(), Direction.DOWN)) {
            // Smoothly tapered dark rift-slate stalactite anchored 2 blocks into solid ceiling -> pointed slate_spike tip
            int clearance = floor != null ? (ceiling.getY() - floor.getY()) : 24;
            int len = clearance >= 20 ? (6 + random.nextInt(10)) : Math.max(4, Math.min(clearance - 3, 4 + random.nextInt(6)));
            double baseR = len >= 9 ? 2.2 : 1.45;
            BlockPos tip = CaveFeatureHelper.placeTaperedStalactite(level, ceiling, len, baseR,
                    step -> (random.nextFloat() < 0.72F ? mirrorSlate : slate).defaultBlockState(),
                    slateSpike, false, random);
            if (tip != null) {
                sproutSideClusters(level, ceiling, len, -1, crystalCluster, random);
                if (random.nextFloat() < 0.45F) {
                    Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                    BlockPos side = tip.relative(d);
                    if (level.ensureCanWrite(side) && level.getBlockState(side).isAir()
                            && level.getBlockState(tip).isFaceSturdy(level, tip, d)) {
                        CaveFeatureHelper.setSafe(level, side, crystalCluster.defaultBlockState()
                                .setValue(AmethystClusterBlock.FACING, d));
                    }
                }
                placedAny = true;
            }
        }

        return placedAny;
    }
}
