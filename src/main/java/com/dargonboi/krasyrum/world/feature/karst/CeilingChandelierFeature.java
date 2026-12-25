package com.dargonboi.krasyrum.world.feature.karst;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.DripRootVineBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates bold hanging stalactite chandeliers (10–24 blocks deep) and vaulted
 * limestone ceiling ribs dipping into view from Alabaster Karst's cavern roof,
 * garnished with drip-root vines and selenite tips.
 */
public class CeilingChandelierFeature extends Feature<NoneFeatureConfiguration> {

    public CeilingChandelierFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        if (!level.isEmptyBlock(origin)) {
            return false;
        }
        BlockPos roof = FeatureHelper.findCeilingAbove(level, origin.getX(), origin.getY(), origin.getZ(), 100);
        if (roof == null || roof.getY() < 156) {
            return false;
        }

        // Measure open air downward so formations loom visually without blocking floor terrain
        int clearance = 0;
        for (int d = 1; d <= 36; d++) {
            BlockPos check = roof.below(d);
            if (!level.ensureCanWrite(check) || !level.isEmptyBlock(check)) {
                break;
            }
            clearance++;
        }
        if (clearance < 20) {
            return false;
        }

        Block alabaster = Krasyrum.BLOCKMAP.get("weathered_alabaster").get();
        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block marble = Krasyrum.BLOCKMAP.get("marble").get();
        Block slate = Krasyrum.BLOCKMAP.get("karst_slate").get();
        Block vine = Krasyrum.BLOCKMAP.get("drip_root_vine").get();
        Block cluster = Krasyrum.BLOCKMAP.get("selenite_cluster").get();

        if (random.nextFloat() < 0.65f) {
            return placeChandelierCluster(level, random, roof, clearance, alabaster, travertine, marble, slate, vine, cluster);
        } else {
            return placeVaultedCeilingRib(level, random, roof, clearance, alabaster, travertine, marble, slate, vine);
        }
    }

    private boolean placeChandelierCluster(
            WorldGenLevel level, RandomSource random, BlockPos roof, int clearance,
            Block alabaster, Block travertine, Block marble, Block slate, Block vine, Block cluster
    ) {
        int maxDrop = Math.min(clearance - 8, 12 + random.nextInt(13)); // 12..24 blocks deep
        if (maxDrop < 10) {
            return false;
        }
        double rootR = 4.2 + random.nextDouble() * 2.0;
        long seed = random.nextLong();
        int spireCount = 3 + random.nextInt(3);

        // Wide flared roof collar anchored upward into cavern ceiling
        int bound = Mth.ceil(rootR + 1.5);
        for (int dy = 2; dy >= -4; dy--) {
            double t = dy >= 0 ? 0.0 : (-dy / 4.0);
            double rad = rootR * (1.0 - t * 0.48);
            for (int dx = -bound; dx <= bound; dx++) {
                for (int dz = -bound; dz <= bound; dz++) {
                    double n = FeatureHelper.smoothNoise2D((roof.getX() + dx) * 0.4, (roof.getZ() + dz) * 0.4, seed) * 0.85;
                    if (Math.hypot(dx, dz) + n > rad) {
                        continue;
                    }
                    BlockPos p = roof.offset(dx, dy, dz);
                    if (dy >= 0 && !level.isEmptyBlock(p)) {
                        FeatureHelper.setBlockSafe(level, p, (dy == 0 ? travertine : slate).defaultBlockState());
                    } else if (dy < 0 && level.isEmptyBlock(p)) {
                        Block chosen = dy == -1 ? travertine : (Math.abs(dx + dz) % 3 == 0 ? marble : alabaster);
                        FeatureHelper.setBlockSafe(level, p, chosen.defaultBlockState());
                    }
                }
            }
        }

        // 3–5 fluted hanging stalactite spires descending 10–24 blocks
        for (int i = 0; i < spireCount; i++) {
            double distOff = i == 0 ? 0.0 : (1.5 + random.nextDouble() * (rootR * 0.55));
            double ang = (Math.PI * 2.0 * i) / spireCount + random.nextDouble() * 0.6;
            int sx = roof.getX() + Mth.floor(Math.cos(ang) * distOff);
            int sz = roof.getZ() + Mth.floor(Math.sin(ang) * distOff);
            int spireLen = i == 0 ? maxDrop : Math.max(8, Mth.floor(maxDrop * (0.52 + random.nextDouble() * 0.35)));
            double baseSpireR = i == 0 ? 2.4 + random.nextDouble() * 0.7 : 1.4 + random.nextDouble() * 0.6;

            for (int d = 1; d <= spireLen; d++) {
                double frac = (double) d / spireLen;
                double rad = Math.max(0.52, baseSpireR * Math.pow(1.0 - frac * 0.82, 0.85));
                int sb = Mth.ceil(rad + 1.0);
                for (int dx = -sb; dx <= sb; dx++) {
                    for (int dz = -sb; dz <= sb; dz++) {
                        double theta = Math.atan2(dz, dx);
                        double flute = 1.0 + 0.14 * Math.cos(5.0 * theta + i);
                        if (Math.hypot(dx, dz) > rad * flute) {
                            continue;
                        }
                        BlockPos target = new BlockPos(sx + dx, roof.getY() - d, sz + dz);
                        if (!level.ensureCanWrite(target) || !level.isEmptyBlock(target)) {
                            continue;
                        }
                        double n = FeatureHelper.smoothNoise2D((target.getX() + d * 0.3) * 0.35, (target.getZ() - d * 0.3) * 0.35, seed + i * 19L);
                        Block chosen = d <= 3 ? travertine : (n > 0.25 ? marble : alabaster);
                        FeatureHelper.setBlockSafe(level, target, chosen.defaultBlockState());
                    }
                }
            }

            // Tip detail: either a downward glowing Selenite tip or a Drip-Root Vine
            BlockPos tipAir = new BlockPos(sx, roof.getY() - spireLen - 1, sz);
            if (level.ensureCanWrite(tipAir) && level.isEmptyBlock(tipAir)) {
                if (random.nextFloat() < 0.38f) {
                    FeatureHelper.setBlockSafe(level, tipAir, cluster.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.DOWN));
                } else {
                    int vineLen = 3 + random.nextInt(5);
                    for (int v = 0; v < vineLen; v++) {
                        BlockPos vp = tipAir.below(v);
                        if (!level.ensureCanWrite(vp) || !level.isEmptyBlock(vp)) {
                            break;
                        }
                        FeatureHelper.setBlockSafe(level, vp, vine.defaultBlockState().setValue(DripRootVineBlock.TIP, v == vineLen - 1));
                    }
                }
            }
        }
        return true;
    }

    private boolean placeVaultedCeilingRib(
            WorldGenLevel level, RandomSource random, BlockPos roof, int clearance,
            Block alabaster, Block travertine, Block marble, Block slate, Block vine
    ) {
        int dip = Math.min(clearance - 8, 8 + random.nextInt(7)); // 8..14 deep sweeping rib
        if (dip < 7) {
            return false;
        }
        double halfLen = 7.0 + random.nextDouble() * 4.0; // 14..22 blocks long
        double yaw = random.nextDouble() * Math.PI;
        double dirX = Math.cos(yaw);
        double dirZ = Math.sin(yaw);
        long seed = random.nextLong();
        boolean placedAny = false;

        for (int s = -Mth.ceil(halfLen); s <= Mth.ceil(halfLen); s++) {
            double frac = Math.abs(s) / halfLen;
            if (frac > 1.0) {
                continue;
            }
            int ribDrop = Mth.floor(dip * (1.0 - frac * frac * 0.85));
            int cx = roof.getX() + Mth.floor(dirX * s);
            int cz = roof.getZ() + Mth.floor(dirZ * s);
            BlockPos localRoof = FeatureHelper.findCeilingAbove(level, cx, roof.getY() - 16, cz, 26);
            if (localRoof == null) {
                continue;
            }

            double thick = 1.6 + (1.0 - frac) * 1.4;
            int b = Mth.ceil(thick);
            for (int dx = -b; dx <= b; dx++) {
                for (int dz = -b; dz <= b; dz++) {
                    if (Math.hypot(dx, dz) > thick) {
                        continue;
                    }
                    for (int d = -1; d <= ribDrop; d++) {
                        BlockPos pos = new BlockPos(cx + dx, localRoof.getY() - d, cz + dz);
                        if (!level.ensureCanWrite(pos)) {
                            continue;
                        }
                        if (d < 0 && level.isEmptyBlock(pos)) {
                            continue;
                        }
                        if (d >= 0 && !level.isEmptyBlock(pos)) {
                            continue;
                        }
                        double n = FeatureHelper.smoothNoise2D((pos.getX() + d * 0.3) * 0.35, pos.getZ() * 0.35, seed);
                        Block chosen = d <= 1 ? slate : (n > 0.25 ? marble : (d < ribDrop - 2 ? travertine : alabaster));
                        FeatureHelper.setBlockSafe(level, pos, chosen.defaultBlockState());
                        placedAny = true;
                    }
                }
            }

            if (s % 3 == 0 && random.nextFloat() < 0.45f) {
                BlockPos dripStart = new BlockPos(cx, localRoof.getY() - ribDrop - 1, cz);
                int vineLen = 2 + random.nextInt(4);
                for (int v = 0; v < vineLen; v++) {
                    BlockPos vp = dripStart.below(v);
                    if (!level.ensureCanWrite(vp) || !level.isEmptyBlock(vp)) {
                        break;
                    }
                    FeatureHelper.setBlockSafe(level, vp, vine.defaultBlockState().setValue(DripRootVineBlock.TIP, v == vineLen - 1));
                }
            }
        }
        return placedAny;
    }
}
