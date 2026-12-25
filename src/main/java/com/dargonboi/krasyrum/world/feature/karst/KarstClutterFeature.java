package com.dargonboi.krasyrum.world.feature.karst;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Populates bare Alabaster Karst slopes and valley floors with anchored mini
 * stalagmite/sinter cone clusters (2–5 cones, 1–4 blocks tall) and low stepped
 * limestone/karst-slate pavement boulders (2–5 wide, 1–2 tall).
 */
public class KarstClutterFeature extends Feature<NoneFeatureConfiguration> {

    public KarstClutterFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        BlockPos centerFloor = FeatureHelper.findSurfaceNear(level, origin.getX(), origin.getY(), origin.getZ(), 8);
        if (centerFloor == null || centerFloor.getY() < 103 || centerFloor.getY() > 178) {
            return false;
        }
        if (!level.getFluidState(centerFloor.above()).isEmpty()) {
            return false;
        }

        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block alabaster = Krasyrum.BLOCKMAP.get("weathered_alabaster").get();
        Block marble = Krasyrum.BLOCKMAP.get("marble").get();
        Block slate = Krasyrum.BLOCKMAP.get("karst_slate").get();
        Block karstFern = Krasyrum.BLOCKMAP.get("karst_fern").get();

        if (random.nextFloat() < 0.55f) {
            return placeMiniConeCluster(level, random, centerFloor, travertine, alabaster, marble, karstFern);
        } else {
            return placeLowPavementOutcrop(level, random, centerFloor, travertine, marble, slate, karstFern);
        }
    }

    private boolean placeMiniConeCluster(
            WorldGenLevel level, RandomSource random, BlockPos center,
            Block travertine, Block alabaster, Block marble, Block karstFern
    ) {
        int cones = 2 + random.nextInt(4); // 2..5 cones
        boolean placed = false;

        for (int i = 0; i < cones; i++) {
            int ox = i == 0 ? 0 : random.nextInt(7) - 3;
            int oz = i == 0 ? 0 : random.nextInt(7) - 3;
            BlockPos coneBase = FeatureHelper.findSurfaceNear(level, center.getX() + ox, center.getY(), center.getZ() + oz, 3);
            if (coneBase == null || !level.getFluidState(coneBase.above()).isEmpty()) {
                continue;
            }
            if (FeatureHelper.isOpenSpace(coneBase.below(), level)) {
                continue;
            }

            int h = 1 + random.nextInt(4); // 1..4 blocks tall
            if (h >= 3) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (Math.abs(dx) + Math.abs(dz) > 1) {
                            continue;
                        }
                        BlockPos bPos = coneBase.offset(dx, 0, dz);
                        if (level.ensureCanWrite(bPos) && !FeatureHelper.isOpenSpace(bPos.below(), level)) {
                            FeatureHelper.setBlockSafe(level, bPos, travertine.defaultBlockState());
                            if (dx == 0 || dz == 0) {
                                BlockPos stepUp = bPos.above();
                                if (level.isEmptyBlock(stepUp) && (dx == 0 && dz == 0 || random.nextFloat() < 0.45f)) {
                                    FeatureHelper.setBlockSafe(level, stepUp, alabaster.defaultBlockState());
                                }
                            }
                        }
                    }
                }
            }

            for (int y = 0; y <= h; y++) {
                BlockPos target = coneBase.above(y);
                if (!level.ensureCanWrite(target)) {
                    break;
                }
                if (y > 0 && !level.isEmptyBlock(target)) {
                    break;
                }
                Block mat = y == h ? marble : (y <= 1 ? travertine : alabaster);
                FeatureHelper.setBlockSafe(level, target, mat.defaultBlockState());
                placed = true;
            }
        }

        if (placed && random.nextFloat() < 0.50f) {
            placeFernAccent(level, random, center, karstFern);
        }
        return placed;
    }

    private boolean placeLowPavementOutcrop(
            WorldGenLevel level, RandomSource random, BlockPos center,
            Block travertine, Block marble, Block slate, Block karstFern
    ) {
        double rx = 1.6 + random.nextDouble() * 1.1; // 3..5 blocks wide
        double rz = 1.2 + random.nextDouble() * 0.9;
        double yaw = random.nextDouble() * Math.PI;
        double cosY = Math.cos(yaw);
        double sinY = Math.sin(yaw);
        long seed = random.nextLong();
        boolean placed = false;

        int b = Mth.ceil(Math.max(rx, rz) + 1.0);
        for (int dx = -b; dx <= b; dx++) {
            for (int dz = -b; dz <= b; dz++) {
                double lx = (dx * cosY + dz * sinY) / rx;
                double lz = (-dx * sinY + dz * cosY) / rz;
                double norm = Math.hypot(lx, lz);
                if (norm > 1.0) {
                    continue;
                }
                BlockPos localGround = FeatureHelper.findSurfaceNear(level, center.getX() + dx, center.getY(), center.getZ() + dz, 3);
                if (localGround == null || !level.getFluidState(localGround.above()).isEmpty()) {
                    continue;
                }
                if (FeatureHelper.isOpenSpace(localGround.below(), level)) {
                    continue;
                }
                int h = norm < 0.45 ? 2 : 1;
                double n = FeatureHelper.smoothNoise2D((center.getX() + dx) * 0.45, (center.getZ() + dz) * 0.45, seed);
                Block mat = n > 0.25 ? marble : (n < -0.22 ? slate : travertine);

                for (int y = -1; y <= h; y++) {
                    BlockPos p = localGround.above(y);
                    if (!level.ensureCanWrite(p)) {
                        continue;
                    }
                    if (y > 0 && !level.isEmptyBlock(p)) {
                        continue;
                    }
                    FeatureHelper.setBlockSafe(level, p, (y <= 0 ? slate : mat).defaultBlockState());
                    placed = true;
                }
            }
        }

        if (placed && random.nextFloat() < 0.45f) {
            placeFernAccent(level, random, center, karstFern);
        }
        return placed;
    }

    private void placeFernAccent(WorldGenLevel level, RandomSource random, BlockPos center, Block karstFern) {
        int count = 2 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            BlockPos probe = FeatureHelper.findSurfaceNear(
                    level,
                    center.getX() + random.nextInt(7) - 3,
                    center.getY(),
                    center.getZ() + random.nextInt(7) - 3,
                    2
            );
            if (probe != null && level.ensureCanWrite(probe.above()) && level.isEmptyBlock(probe.above())) {
                if (com.dargonboi.krasyrum.block.KarstFernBlock.isValidSubstrate(level.getBlockState(probe))) {
                    FeatureHelper.setBlockSafe(level, probe.above(), karstFern.defaultBlockState());
                }
            }
        }
    }
}
