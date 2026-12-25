package com.dargonboi.krasyrum.world.feature.sporefen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.CinderReedsBlock;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Populates Sunken Sporefen peat hummocks, driftwood flanks, giant mushroom bases,
 * and damp shorelines with:
 * <ul>
 *   <li>Small mushroom groves (3–8) combining Red (edible), Orange (Resistance), and glowing Teal mushrooms</li>
 *   <li>Noise-clumped patches of {@code fen_fern}</li>
 *   <li>Tight marsh clusters of dry-bank {@code cinder_reeds} (never underwater)</li>
 * </ul>
 */
public class SporefenBogFloraFeature extends Feature<NoneFeatureConfiguration> {

    public SporefenBogFloraFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos centerGround = SporefenFeatureHelper.findSporefenGround(
                level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 5);
        if (centerGround == null || centerGround.getY() < 101 || centerGround.getY() > 155) {
            return false;
        }

        Block peat = Krasyrum.BLOCKMAP.get("mycelial_peat").get();
        Block slate = Krasyrum.BLOCKMAP.get("spore_crusted_slate").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        Block stem = Krasyrum.BLOCKMAP.get("fungal_stem").get();
        Block log = Krasyrum.BLOCKMAP.get("calcified_log").get();
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();

        Block fenFern = Krasyrum.BLOCKMAP.get("fen_fern").get();
        Block cinderReeds = Krasyrum.BLOCKMAP.get("cinder_reeds").get();
        Block redSingle = Krasyrum.BLOCKMAP.get("red_krasyrum_mushroom").get();
        Block redClump = Krasyrum.BLOCKMAP.get("red_krasyrum_mushroom_clump").get();
        Block orangeSingle = Krasyrum.BLOCKMAP.get("orange_krasyrum_mushroom").get();
        Block orangeClump = Krasyrum.BLOCKMAP.get("orange_krasyrum_mushroom_clump").get();
        Block tealSingle = Krasyrum.BLOCKMAP.get("teal_mushroom").get();

        long seed = level.getSeed();
        int radius = 6;
        boolean nearAnchor = SporefenFeatureHelper.hasNearbyBlock(level, centerGround, 5, stem)
                || SporefenFeatureHelper.hasNearbyBlock(level, centerGround, 5, log);

        List<BlockPos> mushroomSpots = new ArrayList<>();
        List<BlockPos> reedSpots = new ArrayList<>();
        boolean placedAny = false;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                int wx = centerGround.getX() + dx;
                int wz = centerGround.getZ() + dz;
                BlockPos ground = (dx == 0 && dz == 0)
                        ? centerGround
                        : SporefenFeatureHelper.findSporefenGround(level, wx, centerGround.getY(), wz, 3);
                if (ground == null) {
                    continue;
                }
                BlockState groundState = level.getBlockState(ground);
                if (!groundState.isFaceSturdy(level, ground, Direction.UP)
                        || SporefenFeatureHelper.isProtectedFungalOrWood(groundState)) {
                    continue;
                }

                BlockPos above = ground.above();
                BlockState aboveState = level.getBlockState(above);
                if (!level.ensureCanWrite(above)
                        || !(aboveState.isAir() || aboveState.is(steamMoss))
                        || !level.getFluidState(above).isEmpty()) {
                    continue;
                }

                double fernNoise = FeatureHelper.smoothNoise2D(wx * 0.36, wz * 0.36, seed + 5113L);
                double shroomNoise = FeatureHelper.smoothNoise2D(wx * 0.44, wz * 0.44, seed + 6217L);

                // Dry bank Cinder Reeds eligibility (adjacent to open bog water within MOISTURE_RADIUS)
                if (ground.getY() >= 102 && ground.getY() <= 105
                        && CinderReedsBlock.isValidSubstrate(groundState)
                        && hasNearbyWater(level, ground, 3)) {
                    reedSpots.add(ground);
                }

                if (shroomNoise > 0.12 || (nearAnchor && shroomNoise > -0.10)) {
                    mushroomSpots.add(ground);
                }

                // Noise-clumped Fen Ferns across damp peat, overgrown slopes & slate ledges
                if ((groundState.is(peat) || groundState.is(overgrown) || groundState.is(slate))
                        && KarstFernBlock.isValidSubstrate(groundState)
                        && fernNoise > 0.08
                        && aboveState.isAir()
                        && random.nextFloat() < 0.56F) {
                    FeatureHelper.setBlockSafe(level, above, fenFern.defaultBlockState());
                    placedAny = true;
                }
            }
        }

        // Place Small Mushroom Groves (3–8 mushrooms) around giant bases, driftwood & peat hummocks
        if (!mushroomSpots.isEmpty()) {
            int groveTarget = Math.min(mushroomSpots.size(), 3 + random.nextInt(6)); // 3..8
            for (int i = 0; i < groveTarget; i++) {
                BlockPos ground = mushroomSpots.remove(random.nextInt(mushroomSpots.size()));
                BlockPos above = ground.above();
                BlockState cur = level.getBlockState(above);
                if (!level.ensureCanWrite(above) || !(cur.isAir() || cur.is(steamMoss)) || !level.getFluidState(above).isEmpty()) {
                    continue;
                }

                Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                float speciesRoll = random.nextFloat();
                Block chosen;
                if (speciesRoll < 0.34F) {
                    chosen = random.nextFloat() < 0.45F ? redClump : redSingle;
                } else if (speciesRoll < 0.64F) {
                    chosen = random.nextFloat() < 0.40F ? orangeClump : orangeSingle;
                } else {
                    chosen = tealSingle;
                }
                BlockState mState = chosen.defaultBlockState();
                if (mState.hasProperty(HorizontalDirectionalBlock.FACING)) {
                    mState = mState.setValue(HorizontalDirectionalBlock.FACING, facing);
                }
                FeatureHelper.setBlockSafe(level, above, mState);
                placedAny = true;
            }
        }

        // Place tight marsh clusters of Cinder Reeds strictly along dry banks
        if (!reedSpots.isEmpty()) {
            BlockPos clumpCenter = reedSpots.get(random.nextInt(reedSpots.size()));
            int placedReeds = 0;
            for (BlockPos bank : reedSpots) {
                if (placedReeds >= 5) {
                    break;
                }
                if (bank.distSqr(clumpCenter) > 6.25 || random.nextFloat() < 0.30F) {
                    continue;
                }
                BlockPos rootAir = bank.above();
                if (!level.ensureCanWrite(rootAir)
                        || !(level.isEmptyBlock(rootAir) || level.getBlockState(rootAir).is(steamMoss))
                        || !level.getFluidState(rootAir).isEmpty()) {
                    continue;
                }
                int h = 1 + random.nextInt(2);
                for (int dy = 0; dy < h; dy++) {
                    BlockPos seg = rootAir.above(dy);
                    BlockState segState = level.getBlockState(seg);
                    if (!level.ensureCanWrite(seg)
                            || !(segState.isAir() || (dy == 0 && segState.is(steamMoss)))
                            || !level.getFluidState(seg).isEmpty()) {
                        break;
                    }
                    boolean isTip = (dy == h - 1)
                            || !level.ensureCanWrite(seg.above())
                            || !level.isEmptyBlock(seg.above())
                            || !level.getFluidState(seg.above()).isEmpty();
                    FeatureHelper.setBlockSafe(level, seg, cinderReeds.defaultBlockState().setValue(CinderReedsBlock.TIP, isTip));
                    placedAny = true;
                }
                placedReeds++;
            }
        }

        return placedAny;
    }

    private static boolean hasNearbyWater(WorldGenLevel level, BlockPos groundPos, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius + 1) {
                    continue;
                }
                for (int dy = -1; dy <= 0; dy++) {
                    BlockPos p = groundPos.offset(dx, dy, dz);
                    if (level.ensureCanWrite(p) && !level.getFluidState(p).isEmpty()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
