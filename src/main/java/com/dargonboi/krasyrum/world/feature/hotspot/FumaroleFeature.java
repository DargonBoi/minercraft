package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.KrasyrumMushroomBlock;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.block.SteamMossBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates standalone fumarole cracks and raised 1-3 block sinter/sulfur chimney mounds
 * venting thin low-opacity steam across hotspot plains and slopes.
 */
public class FumaroleFeature extends Feature<NoneFeatureConfiguration> {

    public FumaroleFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        BlockPos origin = context.origin().below();
        WorldGenLevel level = context.level();
        RandomSource random = context.random();

        if (origin.getY() < 102 || origin.getY() > 176) {
            return false;
        }
        if (FeatureHelper.isOpenSpace(origin, level) || !FeatureHelper.airTest(origin.above(), level)) {
            return false;
        }

        Block fumarole = Krasyrum.BLOCKMAP.get("fumarole").get();
        Block sulfurStone = Krasyrum.BLOCKMAP.get("sulfur_crusted_reibedite").get();
        Block cobble = Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get();
        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();

        // Avoid spawning inside open water/lava or right atop a geyser vent
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos c = origin.offset(dx, 0, dz);
                if (!level.ensureCanWrite(c)) {
                    return false;
                }
                BlockState st = level.getBlockState(c);
                if (st.is(ModBlocks.BOILING_WATER_BLOCK.get()) || st.is(Blocks.LAVA)
                        || st.is(Krasyrum.BLOCKMAP.get("geyser").get())) {
                    return false;
                }
            }
        }

        boolean raisedMound = random.nextFloat() < 0.65F;
        if (raisedMound) {
            return placeSinterChimneyMound(level, origin, random, fumarole, sulfurStone, cobble, travertine);
        }

        // Flat ground fumarole crack
        FeatureHelper.setBlockSafe(level, origin, fumarole.defaultBlockState());
        if (random.nextBoolean()) {
            BlockPos crackNext = origin.offset(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
            if (!crackNext.equals(origin) && level.ensureCanWrite(crackNext)
                    && !FeatureHelper.isOpenSpace(crackNext, level) && FeatureHelper.airTest(crackNext.above(), level)) {
                FeatureHelper.setBlockSafe(level, crackNext, fumarole.defaultBlockState());
            }
        }

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                BlockPos rim = FeatureHelper.findSurfaceNear(level, origin.getX() + dx, origin.getY(), origin.getZ() + dz, 1);
                if (rim == null || !level.ensureCanWrite(rim) || FeatureHelper.isOpenSpace(rim, level)) {
                    continue;
                }
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    Block collar = random.nextInt(3) == 0 ? cobble : (random.nextInt(3) == 0 ? travertine : sulfurStone);
                    FeatureHelper.setBlockSafe(level, rim, collar.defaultBlockState());
                } else if (FeatureHelper.airTest(rim.above(), level)
                        && SteamMossBlock.isValidSubstrate(level.getBlockState(rim))
                        && random.nextFloat() < 0.25F) {
                    FeatureHelper.setBlockSafe(level, rim.above(), steamMoss.defaultBlockState());
                }
            }
        }

        return true;
    }

    private static boolean placeSinterChimneyMound(
            WorldGenLevel level, BlockPos origin, RandomSource random,
            Block fumarole, Block sulfurStone, Block cobble, Block travertine
    ) {
        int moundHeight = 1 + random.nextInt(3); // 1 - 3 blocks tall
        int radius = moundHeight >= 2 ? 2 : 1;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > radius + 0.45) {
                    continue;
                }
                BlockPos colSurface = FeatureHelper.findSurfaceNear(level, origin.getX() + dx, origin.getY(), origin.getZ() + dz, 2);
                if (colSurface == null || FeatureHelper.isOpenSpace(colSurface, level)) {
                    continue;
                }

                int colHeight;
                if (dx == 0 && dz == 0) {
                    colHeight = moundHeight;
                } else if (dist <= 1.25) {
                    colHeight = Math.max(0, moundHeight - 1 - (random.nextFloat() < 0.35F ? 1 : 0));
                } else {
                    if (random.nextFloat() < 0.30F) {
                        continue;
                    }
                    colHeight = 0;
                }

                // Anchor 2 blocks down into slope so sinter mound never floats
                for (int y = -2; y <= colHeight; y++) {
                    BlockPos pos = colSurface.above(y);
                    if (!level.ensureCanWrite(pos)) {
                        continue;
                    }
                    if (dx == 0 && dz == 0 && y == colHeight) {
                        if (level.isEmptyBlock(pos.above())) {
                            FeatureHelper.setBlockSafe(level, pos, fumarole.defaultBlockState());
                        } else {
                            FeatureHelper.setBlockSafe(level, pos, sulfurStone.defaultBlockState());
                        }
                    } else if (y == colHeight) {
                        Block crown = dist <= 1.3
                                ? (random.nextBoolean() ? sulfurStone : travertine)
                                : (random.nextBoolean() ? cobble : travertine);
                        FeatureHelper.setBlockSafe(level, pos, crown.defaultBlockState());
                    } else {
                        Block base = random.nextInt(3) == 0 ? travertine : cobble;
                        FeatureHelper.setBlockSafe(level, pos, base.defaultBlockState());
                    }
                }
            }
        }

        // Occasional mushroom growing near warm fumarole mound base
        if (random.nextFloat() < 0.25F) {
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockPos mGround = FeatureHelper.findSurfaceNear(level,
                    origin.getX() + side.getStepX() * (radius + 1),
                    origin.getY(),
                    origin.getZ() + side.getStepZ() * (radius + 1), 2);
            if (mGround != null && level.ensureCanWrite(mGround.above()) && level.isEmptyBlock(mGround.above())
                    && level.getBlockState(mGround).isFaceSturdy(level, mGround, Direction.UP)) {
                Block mushroom = (random.nextBoolean() ? ModBlocks.RED_KRASYRUM_MUSHROOM : ModBlocks.ORANGE_KRASYRUM_MUSHROOM).get();
                FeatureHelper.setBlockSafe(level, mGround.above(),
                        mushroom.defaultBlockState().setValue(KrasyrumMushroomBlock.FACING, side));
            }
        }

        return true;
    }
}
