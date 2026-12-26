package com.dargonboi.krasyrum.world.feature.caves;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.DripRootVineBlock;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GlowLichenBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Populates {@code alabaster_crystal_vaults} with cathedral-scale fluted travertine/marble/alabaster
 * columns, massive tapered stalactites/stalagmites finishing in sharp {@code alabaster_spike} tips,
 * selenite nests, pale lichen, and recessed asymmetric cyan drip-pools carved into pale mineral shelves.
 */
public class CaveCrystalSpeleothemFeature extends Feature<NoneFeatureConfiguration> {

    private static final ResourceKey<Biome> ALABASTER_CRYSTAL_VAULTS = ResourceKey.create(
            Registries.BIOME,
            Identifier.fromNamespaceAndPath(Krasyrum.MODID, "alabaster_crystal_vaults")
    );

    public CaveCrystalSpeleothemFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static boolean isInCrystalVault(WorldGenLevel level, BlockPos pos) {
        return FeatureHelper.isSafeBiomeRead(level, pos) && level.getBiome(pos).is(ALABASTER_CRYSTAL_VAULTS);
    }

    private static BlockState choosePaleStone(int step, RandomSource random, Block alabaster, Block travertine, Block marble) {
        int m = Math.floorMod(step, 5);
        if (m == 0) return marble.defaultBlockState();
        return (random.nextFloat() < 0.58F ? alabaster : travertine).defaultBlockState();
    }

    /**
     * Carves an asymmetric, recessed cyan drip-pool (6–14 blocks wide, 1–3 blocks deep)
     * strictly downward into a flat, solid {@code alabaster_crystal_vaults} floor—zero raised rims.
     */
    private static boolean tryPlaceRecessedCyanPool(
            WorldGenLevel level, BlockPos floor, RandomSource random,
            Block travertine, Block alabaster, Block marble, Block seleniteBlock
    ) {
        double majorR = 3.2 + random.nextDouble() * 3.6; // width ~6–14 blocks
        double minorR = majorR * (0.58 + random.nextDouble() * 0.27);
        double rot = random.nextDouble() * Math.PI;
        double cosR = Math.cos(rot);
        double sinR = Math.sin(rot);
        double wavePhase1 = random.nextDouble() * Math.PI * 2.0;
        double wavePhase2 = random.nextDouble() * Math.PI * 2.0;
        int maxDepth = 1 + random.nextInt(3); // 1–3 blocks deep
        int waterY = floor.getY(); // recessed into floor: rim sits at floor.getY(), water fills floor.getY() downward

        int bound = (int) Math.ceil(majorR + 2.2);

        // Pass 1: strict two-pass containment & flatness validation
        for (int dx = -bound; dx <= bound; dx++) {
            for (int dz = -bound; dz <= bound; dz++) {
                double rx = dx * cosR - dz * sinR;
                double rz = dx * sinR + dz * cosR;
                double angle = Math.atan2(rz, rx);
                double wobble = 1.0 + 0.14 * Math.sin(angle * 3.0 + wavePhase1) + 0.09 * Math.cos(angle * 5.0 + wavePhase2);
                double norm = Math.sqrt((rx * rx) / (majorR * majorR) + (rz * rz) / (minorR * minorR)) / wobble;
                if (norm > 1.25) continue;

                BlockPos rimCheck = new BlockPos(floor.getX() + dx, waterY, floor.getZ() + dz);
                if (!level.ensureCanWrite(rimCheck) || !isInCrystalVault(level, rimCheck)) {
                    return false;
                }
                BlockState atRim = level.getBlockState(rimCheck);
                if (!atRim.getFluidState().isEmpty() || atRim.isAir() || !atRim.isFaceSturdy(level, rimCheck, Direction.UP)) {
                    return false;
                }
                if (!level.ensureCanWrite(rimCheck.above()) || !level.getBlockState(rimCheck.above()).getFluidState().isEmpty()) {
                    return false;
                }

                // Every basin cell needs solid containment underneath max local depth
                if (norm <= 1.0) {
                    int localDepth = norm < 0.42 ? maxDepth : (norm < 0.74 ? Math.min(maxDepth, 2) : 1);
                    BlockPos baseFloor = new BlockPos(floor.getX() + dx, waterY - localDepth, floor.getZ() + dz);
                    if (!level.ensureCanWrite(baseFloor) || !CaveFeatureHelper.isSolidNonFluidRock(level, baseFloor)) {
                        return false;
                    }
                    if (!level.ensureCanWrite(baseFloor.below()) || !CaveFeatureHelper.isSolidNonFluidRock(level, baseFloor.below())) {
                        return false;
                    }
                    // Ensure recessed water walls stay sealed inside solid rock on every tier
                    for (int d = 0; d < localDepth; d++) {
                        BlockPos cell = new BlockPos(floor.getX() + dx, waterY - d, floor.getZ() + dz);
                        if (!level.ensureCanWrite(cell) || !CaveFeatureHelper.isSolidNonFluidRock(level, cell)) {
                            return false;
                        }
                        if (d >= 1) {
                            for (Direction h : Direction.Plane.HORIZONTAL) {
                                BlockPos side = cell.relative(h);
                                if (!level.ensureCanWrite(side) || !CaveFeatureHelper.isSolidNonFluidRock(level, side)) {
                                    return false;
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pass 2: carve recessed terraced shelf, line in pale stone, fill with cyan water, add subtle glow
        for (int dx = -bound; dx <= bound; dx++) {
            for (int dz = -bound; dz <= bound; dz++) {
                double rx = dx * cosR - dz * sinR;
                double rz = dx * sinR + dz * cosR;
                double angle = Math.atan2(rz, rx);
                double wobble = 1.0 + 0.14 * Math.sin(angle * 3.0 + wavePhase1) + 0.09 * Math.cos(angle * 5.0 + wavePhase2);
                double norm = Math.sqrt((rx * rx) / (majorR * majorR) + (rz * rz) / (minorR * minorR)) / wobble;
                if (norm > 1.25) continue;

                int wx = floor.getX() + dx;
                int wz = floor.getZ() + dz;

                if (norm <= 1.0) {
                    int localDepth = norm < 0.42 ? maxDepth : (norm < 0.74 ? Math.min(maxDepth, 2) : 1);
                    // Carve water strictly down into the solid floor (never raised above floor.getY())
                    for (int d = 0; d < localDepth; d++) {
                        BlockPos wp = new BlockPos(wx, waterY - d, wz);
                        CaveFeatureHelper.setSafe(level, wp, Blocks.WATER.defaultBlockState());
                    }
                    // Line basin bed in pale stone with sparse glowing selenite accents in deepest center
                    BlockPos bedPos = new BlockPos(wx, waterY - localDepth, wz);
                    Block bedMat;
                    if (norm < 0.35 && random.nextFloat() < 0.28F) {
                        bedMat = seleniteBlock;
                    } else if (norm < 0.65) {
                        bedMat = random.nextFloat() < 0.45F ? marble : alabaster;
                    } else {
                        bedMat = travertine;
                    }
                    CaveFeatureHelper.setSafe(level, bedPos, bedMat.defaultBlockState());
                } else {
                    // Flush mineral shelf apron (same Y as floor, zero raised donut lip)
                    BlockPos shelfPos = new BlockPos(wx, waterY, wz);
                    Block shelfMat = (random.nextFloat() < 0.25F) ? marble : (random.nextFloat() < 0.6F ? travertine : alabaster);
                    CaveFeatureHelper.setSafe(level, shelfPos, shelfMat.defaultBlockState());
                    if (level.ensureCanWrite(shelfPos.above()) && !level.getBlockState(shelfPos.above()).isAir()
                            && level.getBlockState(shelfPos.above()).getFluidState().isEmpty()) {
                        // Gently keep the apron flush rather than leaving stubby 1-block rocks on top
                        if (norm < 1.12 && random.nextFloat() < 0.35F) {
                            CaveFeatureHelper.setSafe(level, shelfPos.above(), Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }
        return true;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (origin.getY() > CaveFeatureHelper.CAVE_MAX_Y || origin.getY() < CaveFeatureHelper.CAVE_MIN_Y) {
            return false;
        }
        if (!isInCrystalVault(level, origin) || !CaveFeatureHelper.isDryFluidFreeAir(level, origin)) {
            return false;
        }

        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block alabaster = Krasyrum.BLOCKMAP.get("weathered_alabaster").get();
        Block marble = Krasyrum.BLOCKMAP.get("marble").get();
        Block seleniteBlock = Krasyrum.BLOCKMAP.get("selenite_block").get();
        Block seleniteCluster = Krasyrum.BLOCKMAP.get("selenite_cluster").get();
        Block alabasterSpike = Krasyrum.BLOCKMAP.get("alabaster_spike").get();
        Block vine = Krasyrum.BLOCKMAP.get("drip_root_vine").get();
        Block lichen = Krasyrum.BLOCKMAP.get("pale_cavern_lichen").get();

        BlockPos ceiling = CaveFeatureHelper.findCaveCeiling(level, origin.getX(), origin.getY(), origin.getZ(), 40);
        BlockPos floor = CaveFeatureHelper.findCaveFloor(level, origin.getX(), origin.getY(), origin.getZ(), 40);
        boolean placedAny = false;

        // Cathedral-scale fluted hourglass column joining floor and ceiling
        if (ceiling != null && floor != null && isInCrystalVault(level, floor) && isInCrystalVault(level, ceiling)) {
            int clearance = ceiling.getY() - floor.getY();
            if (clearance >= 10 && clearance <= 48 && random.nextFloat() < 0.26F) {
                double endRad = clearance >= 22 ? (2.8 + random.nextDouble() * 0.9) : (2.1 + random.nextDouble() * 0.6);
                double midRad = clearance >= 22 ? (1.35 + random.nextDouble() * 0.45) : 1.05;
                int flutes = 4 + random.nextInt(3);
                CaveFeatureHelper.placeFlutedCathedralColumn(level, floor, ceiling, endRad, midRad, flutes,
                        random.nextDouble() * Math.PI * 2.0,
                        y -> choosePaleStone(y, random, alabaster, travertine, marble));
                // Accent lower buttress with selenite clusters
                for (int i = 0; i < 3; i++) {
                    Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                    int off = (int) Math.round(endRad) + 1;
                    BlockPos cp = floor.offset(dir.getStepX() * off, 1, dir.getStepZ() * off);
                    if (level.ensureCanWrite(cp) && level.getBlockState(cp).isAir()
                            && level.getBlockState(cp.below()).isFaceSturdy(level, cp.below(), Direction.UP)) {
                        CaveFeatureHelper.setSafe(level, cp, seleniteCluster.defaultBlockState()
                                .setValue(AmethystClusterBlock.FACING, Direction.UP));
                    }
                }
                return true;
            }
        }

        // Cathedral-scale stalactite hanging from pale vaulted ceiling
        if (ceiling != null && isInCrystalVault(level, ceiling)) {
            int clearance = floor != null ? (ceiling.getY() - floor.getY()) : 24;
            int len;
            double baseR;
            if (clearance >= 22) {
                len = 10 + random.nextInt(15); // 10–24 blocks tall in massive chambers
                baseR = 2.3 + random.nextDouble() * 0.85; // 3x3+ flared anchored base
            } else {
                len = Math.max(4, Math.min(clearance - 3, 5 + random.nextInt(7)));
                baseR = 1.4 + random.nextDouble() * 0.65;
            }
            BlockPos tip = CaveFeatureHelper.placeTaperedStalactite(level, ceiling, len, baseR,
                    step -> choosePaleStone(step, random, alabaster, travertine, marble),
                    alabasterSpike, false, random);
            placedAny = true;
            if (tip != null && random.nextFloat() < 0.35F) {
                BlockPos vpStart = tip.below(2);
                int vLen = 3 + random.nextInt(6);
                for (int i = 0; i < vLen; i++) {
                    BlockPos vp = vpStart.below(i);
                    if (!level.ensureCanWrite(vp) || !level.getBlockState(vp).isAir()) break;
                    boolean isTip = (i == vLen - 1) || !level.ensureCanWrite(vp.below()) || !level.getBlockState(vp.below()).isAir();
                    CaveFeatureHelper.setSafe(level, vp, vine.defaultBlockState().setValue(DripRootVineBlock.TIP, isTip));
                    if (isTip) break;
                }
            }
        }

        if (floor != null && isInCrystalVault(level, floor) && CaveFeatureHelper.isSolidNonFluidRock(level, floor)) {
            if (random.nextFloat() < 0.24F) {
                placedAny |= tryPlaceRecessedCyanPool(level, floor, random, travertine, alabaster, marble, seleniteBlock);
            } else {
                int clearance = ceiling != null ? (ceiling.getY() - floor.getY()) : 24;
                int len;
                double baseR;
                if (clearance >= 22) {
                    len = 8 + random.nextInt(13); // 8–20 blocks tall in massive chambers
                    baseR = 2.0 + random.nextDouble() * 0.85;
                } else {
                    len = Math.max(3, Math.min(clearance - 3, 4 + random.nextInt(6)));
                    baseR = 1.3 + random.nextDouble() * 0.6;
                }
                BlockPos tip = CaveFeatureHelper.placeTaperedStalagmite(level, floor, len, baseR,
                        step -> choosePaleStone(step, random, alabaster, travertine, marble),
                        random.nextFloat() < 0.72F ? alabasterSpike : null, false, random);
                placedAny = true;
                if (tip != null && random.nextFloat() < 0.38F) {
                    BlockPos cp = tip.above();
                    if (level.ensureCanWrite(cp) && level.getBlockState(cp).isAir()) {
                        CaveFeatureHelper.setSafe(level, cp, seleniteCluster.defaultBlockState()
                                .setValue(AmethystClusterBlock.FACING, Direction.UP));
                    }
                }
            }
            BlockPos side = floor.above().relative(Direction.Plane.HORIZONTAL.getRandomDirection(random));
            if (level.ensureCanWrite(side) && level.getBlockState(side).isAir()
                    && level.getBlockState(side.below()).isFaceSturdy(level, side.below(), Direction.UP)) {
                BlockState ls = lichen.defaultBlockState();
                if (ls.hasProperty(GlowLichenBlock.getFaceProperty(Direction.DOWN))) {
                    CaveFeatureHelper.setSafe(level, side, ls.setValue(GlowLichenBlock.getFaceProperty(Direction.DOWN), true));
                }
            }
        }

        return placedAny;
    }
}
