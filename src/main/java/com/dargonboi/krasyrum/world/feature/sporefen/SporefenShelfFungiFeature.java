package com.dargonboi.krasyrum.world.feature.sporefen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jspecify.annotations.Nullable;

/**
 * Generates staggered semicircular bracket-mushroom shelves stepping diagonally
 * up steep {@code spore_crusted_slate} / {@code volcanic_slate} cavern walls in
 * Sunken Sporefen, anchored flush into cliff rock with glowing gill undersides.
 */
public class SporefenShelfFungiFeature extends Feature<NoneFeatureConfiguration> {

    public SporefenShelfFungiFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        WallTarget wall = findSteepSlateWall(level, context.origin(), random);
        if (wall == null) {
            return false;
        }

        Block gills = Krasyrum.BLOCKMAP.get("luminous_gills").get();
        Block pod = Krasyrum.BLOCKMAP.get("luminous_spore_pod").get();
        SporefenFeatureHelper.MushroomPalette primaryPalette = SporefenFeatureHelper.MushroomPalette.roll(random);

        Direction out = wall.outDir();
        Direction perp = out.getClockWise();
        int stepSign = random.nextBoolean() ? 1 : -1;
        int shelfCount = 2 + random.nextInt(3); // 2..4 diagonal parkour tiers
        BlockPos cursor = wall.anchorPos();
        boolean placedAny = false;

        for (int s = 0; s < shelfCount; s++) {
            SporefenFeatureHelper.MushroomPalette palette = (s > 0 && random.nextFloat() < 0.25F)
                    ? SporefenFeatureHelper.MushroomPalette.roll(random)
                    : primaryPalette;
            Block capBlock = palette.capBlock();

            int width = 3 + random.nextInt(5); // 3..7 blocks wide
            int maxProj = 2 + random.nextInt(4); // 2..5 blocks projecting outward
            boolean twoThickRoot = maxProj >= 3 && random.nextBoolean();
            int halfLeft = width / 2;
            int halfRight = width - 1 - halfLeft;

            // Verify rock wall exists behind the shelf center before carving/attaching
            if (!level.ensureCanWrite(cursor)
                    || !isSlateWallRock(level.getBlockState(cursor))
                    || !level.isEmptyBlock(cursor.relative(out))) {
                break;
            }

            long seed = Mth.getSeed(cursor) ^ random.nextLong();
            for (int u = -halfLeft; u <= halfRight; u++) {
                double normU = halfLeft == 0 ? 0.0 : (double) u / Math.max(1.0, Math.max(halfLeft, halfRight) + 0.35);
                double semi = Math.sqrt(Math.max(0.0, 1.0 - normU * normU));
                double wave = 0.85 + 0.28 * FeatureHelper.smoothNoise2D((cursor.getX() + u) * 0.55, (cursor.getZ() + u) * 0.55, seed);
                int proj = Math.max(1, Math.min(maxProj, (int) Math.round(maxProj * semi * wave)));

                BlockPos rootWall = cursor.relative(perp, u);
                if (!level.ensureCanWrite(rootWall) || !isSlateWallRock(level.getBlockState(rootWall))) {
                    continue;
                }

                // Embed cap 1 block into cliff wall face so brackets never look detached
                FeatureHelper.setBlockSafe(level, rootWall, capBlock.defaultBlockState());
                placedAny = true;

                for (int d = 1; d <= proj; d++) {
                    BlockPos pos = rootWall.relative(out, d);
                    if (!SporefenFeatureHelper.canPlaceFungalBlock(level, pos)) {
                        break;
                    }
                    FeatureHelper.setBlockSafe(level, pos, capBlock.defaultBlockState());

                    boolean thickHere = twoThickRoot && d <= Math.max(1, proj - 1);
                    if (thickHere) {
                        BlockPos under = pos.below();
                        if (SporefenFeatureHelper.canPlaceFungalBlock(level, under)) {
                            Block matBelow = (d <= proj - 1 && Math.abs(u) <= Math.max(0, halfLeft - 1)) ? gills : capBlock;
                            FeatureHelper.setBlockSafe(level, under, matBelow.defaultBlockState());

                            // Rare hanging pod or short curtain under large inner shelf pockets
                            if (d == 1 && u == 0 && random.nextFloat() < 0.35F && hasAirClearance(level, under, 4)) {
                                if (random.nextFloat() < 0.55F) {
                                    FeatureHelper.setBlockSafe(level, under.below(), pod.defaultBlockState());
                                } else {
                                    SporefenFeatureHelper.placeHangingCurtainStrand(level, under.below(), 1 + random.nextInt(2), random);
                                }
                            }
                        }
                    } else if (d == 1 && Math.abs(u) <= 1 && random.nextFloat() < 0.65F) {
                        BlockPos under = pos.below();
                        if (SporefenFeatureHelper.canPlaceFungalBlock(level, under)) {
                            FeatureHelper.setBlockSafe(level, under, gills.defaultBlockState());
                        }
                    }
                }
            }

            // Step diagonally along cliff for next bracket shelf
            int dy = 2 + random.nextInt(3); // +2..+4 up
            int du = stepSign * (2 + random.nextInt(3)); // ±2..±4 sideways
            cursor = adjustCursorOntoWall(level, cursor.above(dy).relative(perp, du), out);
            if (cursor == null) {
                break;
            }
        }

        return placedAny;
    }

    private static @Nullable WallTarget findSteepSlateWall(WorldGenLevel level, BlockPos origin, RandomSource random) {
        Direction[] dirs = Direction.Plane.HORIZONTAL.stream().toArray(Direction[]::new);
        int startIdx = random.nextInt(dirs.length);

        for (int attempt = 0; attempt < 8; attempt++) {
            int ox = origin.getX() + random.nextInt(7) - 3;
            int oy = Mth.clamp(origin.getY() + random.nextInt(7) - 3, 103, 160);
            int oz = origin.getZ() + random.nextInt(7) - 3;
            BlockPos candidate = new BlockPos(ox, oy, oz);
            if (!level.ensureCanWrite(candidate) || !isSlateWallRock(level.getBlockState(candidate))) {
                continue;
            }

            for (int i = 0; i < dirs.length; i++) {
                Direction out = dirs[(startIdx + i) % dirs.length];
                // Require >= 4 vertical wall blocks and >= 5 blocks open air outward
                boolean validWall = true;
                for (int dy = -1; dy <= 2; dy++) {
                    BlockPos w = candidate.above(dy);
                    if (!level.ensureCanWrite(w) || !isSlateWallRock(level.getBlockState(w))) {
                        validWall = false;
                        break;
                    }
                    BlockPos front = w.relative(out);
                    if (!level.ensureCanWrite(front) || !level.isEmptyBlock(front) || !level.getFluidState(front).isEmpty()) {
                        validWall = false;
                        break;
                    }
                }
                if (!validWall) {
                    continue;
                }
                for (int d = 1; d <= 5; d++) {
                    BlockPos check = candidate.relative(out, d);
                    if (!level.ensureCanWrite(check) || !level.isEmptyBlock(check) || !level.getFluidState(check).isEmpty()) {
                        validWall = false;
                        break;
                    }
                }
                if (validWall) {
                    return new WallTarget(candidate, out);
                }
            }
        }
        return null;
    }

    private static @Nullable BlockPos adjustCursorOntoWall(WorldGenLevel level, BlockPos target, Direction out) {
        for (int shift = 0; shift <= 2; shift++) {
            for (int sign : shift == 0 ? new int[]{0} : new int[]{-1, 1}) {
                BlockPos test = target.relative(out, shift * sign);
                if (level.ensureCanWrite(test)
                        && isSlateWallRock(level.getBlockState(test))
                        && level.ensureCanWrite(test.relative(out))
                        && level.isEmptyBlock(test.relative(out))
                        && level.getFluidState(test.relative(out)).isEmpty()) {
                    return test;
                }
            }
        }
        return null;
    }

    private static boolean hasAirClearance(WorldGenLevel level, BlockPos pos, int depth) {
        for (int dy = 1; dy <= depth; dy++) {
            BlockPos check = pos.below(dy);
            if (!level.ensureCanWrite(check) || !level.isEmptyBlock(check) || !level.getFluidState(check).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean isSlateWallRock(BlockState state) {
        return state.is(Krasyrum.BLOCKMAP.get("spore_crusted_slate").get())
                || state.is(Krasyrum.BLOCKMAP.get("volcanic_slate").get())
                || state.is(Krasyrum.BLOCKMAP.get("krasyrum_stone").get());
    }

    private record WallTarget(BlockPos anchorPos, Direction outDir) {
    }
}
