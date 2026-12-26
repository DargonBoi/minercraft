package com.dargonboi.krasyrum.world.feature.karst;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import com.dargonboi.krasyrum.world.feature.hotspot.HotspotSizeTier;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GlowLichenBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Generates monumental limestone & marble karst formations in Alabaster Karst:
 * Small speleothems (43%), Medium jagged fractured pedestals (40%),
 * Large hourglass floor-to-ceiling cathedral columns with 2.2–3+ block minimum
 * mid-shafts and flaring radial buttresses (14%), and super-rare Extra Large
 * sunken crystal-pool rotundas anchored to flat dry terrain (3%).
 */
public class KarstColumnFeature extends Feature<NoneFeatureConfiguration> {

    public KarstColumnFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        BlockPos floorPos = FeatureHelper.findSurfaceNear(level, origin.getX(), origin.getY(), origin.getZ(), 10);
        if (floorPos == null || floorPos.getY() < 104 || floorPos.getY() > 180) {
            return false;
        }
        if (!level.getFluidState(floorPos.above()).isEmpty()) {
            return false;
        }

        HotspotSizeTier tier = HotspotSizeTier.roll(random);
        Block alabaster = Krasyrum.BLOCKMAP.get("weathered_alabaster").get();
        Block slate = Krasyrum.BLOCKMAP.get("karst_slate").get();
        Block travertine = Krasyrum.BLOCKMAP.get("travertine").get();
        Block marble = Krasyrum.BLOCKMAP.get("marble").get();
        Block selenite = Krasyrum.BLOCKMAP.get("selenite_block").get();
        Block seleniteCluster = Krasyrum.BLOCKMAP.get("selenite_cluster").get();
        GlowLichenBlock lichen = (GlowLichenBlock) Krasyrum.BLOCKMAP.get("pale_cavern_lichen").get();

        return switch (tier) {
            case SMALL -> placeSmallSpeleothem(level, random, floorPos, alabaster, travertine, slate);
            case MEDIUM -> placeBrokenColumn(level, random, floorPos, alabaster, travertine, marble, slate);
            case LARGE -> placeCathedralColumn(level, random, floorPos, alabaster, travertine, marble, slate, seleniteCluster, lichen, true);
            case EXTRA_LARGE -> placeCathedralRotunda(level, random, floorPos, alabaster, travertine, marble, slate, selenite, seleniteCluster, lichen);
        };
    }

    private boolean placeSmallSpeleothem(
            WorldGenLevel level, RandomSource random, BlockPos floorPos,
            Block alabaster, Block travertine, Block slate
    ) {
        if (random.nextFloat() < 0.35f) {
            BlockPos ceiling = FeatureHelper.findCeilingAbove(level, floorPos.getX(), floorPos.getY() + 2, floorPos.getZ(), 90);
            if (ceiling != null && ceiling.getY() - floorPos.getY() >= 8) {
                int len = 4 + random.nextInt(5);
                buildTaperedCone(level, random, ceiling, -1, len, 1.4 + random.nextDouble() * 0.9, travertine, alabaster, slate);
                return true;
            }
        }
        int height = 3 + random.nextInt(5);
        buildTaperedCone(level, random, floorPos, 1, height, 1.5 + random.nextDouble() * 1.0, travertine, alabaster, slate);
        return true;
    }

    private void buildTaperedCone(
            WorldGenLevel level, RandomSource random, BlockPos anchor, int dirY,
            int height, double baseRadius, Block primary, Block secondary, Block baseStone
    ) {
        int anchorDepth = 2;
        long seed = random.nextLong();
        if (dirY > 0 && !isBaseFootprintSupported(level, anchor, baseRadius * 1.15, 12)) {
            return;
        }
        for (int step = -anchorDepth; step < height; step++) {
            int yy = anchor.getY() + step * dirY;
            double t = Math.max(0.0, (double) step / height);
            double r = step < 0 ? baseRadius * 1.18 : Math.max(0.55, baseRadius * (1.0 - t * 0.80));
            int bound = Mth.ceil(r + 1.5);
            for (int dx = -bound; dx <= bound; dx++) {
                for (int dz = -bound; dz <= bound; dz++) {
                    double angle = Math.atan2(dz, dx);
                    double flute = 1.0 + 0.14 * Math.cos(5.0 * angle + (seed & 0xFF));
                    double dist = Math.hypot(dx, dz);
                    if (dist <= r * flute) {
                        BlockPos target = new BlockPos(anchor.getX() + dx, yy, anchor.getZ() + dz);
                        if (step < 0 && !FeatureHelper.isOpenSpace(target, level)) {
                            continue;
                        }
                        Block chosen = step <= 1 ? baseStone : ((step + dx + dz) % 3 == 0 ? secondary : primary);
                        FeatureHelper.setBlockSafe(level, target, chosen.defaultBlockState());
                        if (dirY > 0 && step == 0) {
                            extendFoundationSkirt(level, target.getX(), target.getY() - 1, target.getZ(), 14, secondary, primary, baseStone, seed);
                        }
                    }
                }
            }
        }
    }

    private boolean placeBrokenColumn(
            WorldGenLevel level, RandomSource random, BlockPos floorPos,
            Block alabaster, Block travertine, Block marble, Block slate
    ) {
        int height = 8 + random.nextInt(8);
        double baseR = 2.4 + random.nextDouble() * 1.1;
        if (!isBaseFootprintSupported(level, floorPos, baseR * 1.75, 12)) {
            return false;
        }
        long seed = random.nextLong();
        int flutes = 5 + random.nextInt(3);
        int buttresses = 3 + random.nextInt(3);
        double phase = random.nextDouble() * Math.PI * 2.0;
        double tiltAng = random.nextDouble() * Math.PI * 2.0;
        double tiltX = Math.cos(tiltAng);
        double tiltZ = Math.sin(tiltAng);

        for (int dy = -3; dy < height + 2; dy++) {
            double t = dy < 0 ? 0.0 : Mth.clamp((double) dy / height, 0.0, 1.0);
            double botFlare = dy < 0 ? 1.0 : Math.max(0.0, 1.0 - (double) dy / Math.min(6.0, height * 0.65));
            double rad = baseR * (0.78 + 1.15 * Math.pow(botFlare, 1.6));
            int bound = Mth.ceil(rad * 1.5 + 2.0);
            for (int dx = -bound; dx <= bound; dx++) {
                for (int dz = -bound; dz <= bound; dz++) {
                    double angle = Math.atan2(dz, dx);
                    double fin = 1.0 + 0.34 * botFlare * Math.pow(Math.max(0.0, Math.cos(buttresses * angle + phase)), 1.6);
                    double flute = 1.0 + 0.14 * Math.cos(flutes * angle + phase + t * 0.5);

                    // Jagged, slanted, multi-spire fractured crown instead of flat square cut
                    double sectorTilt = (dx * tiltX + dz * tiltZ) * 0.55;
                    double jaggedWave = Math.cos(3.0 * angle + phase) * 1.3 + Math.sin(5.0 * angle) * 0.7;
                    double localMaxY = (height - 1.5) + sectorTilt + jaggedWave;
                    if (dy > localMaxY) {
                        continue;
                    }
                    double crownTaper = dy > localMaxY - 2.6 ? Math.max(0.45, (localMaxY - dy) / 2.6) : 1.0;

                    if (Math.hypot(dx, dz) > rad * fin * flute * crownTaper) {
                        continue;
                    }
                    BlockPos pos = floorPos.offset(dx, dy, dz);
                    if (dy < -1 && !FeatureHelper.isOpenSpace(pos, level)) {
                        continue;
                    }
                    double n = FeatureHelper.smoothNoise2D((pos.getX() + dy * 0.6) * 0.28, (pos.getZ() - dy * 0.4) * 0.28, seed);
                    Block block = dy <= 1 ? slate : (n > 0.34 ? marble : (dy <= 3 || n < -0.18 ? travertine : alabaster));
                    FeatureHelper.setBlockSafe(level, pos, block.defaultBlockState());
                    if (dy == 0) {
                        extendFoundationSkirt(level, pos.getX(), pos.getY() - 1, pos.getZ(), 16, alabaster, travertine, slate, seed);
                    }
                }
            }
        }
        return true;
    }

    private boolean placeCathedralColumn(
            WorldGenLevel level, RandomSource random, BlockPos floorPos,
            Block alabaster, Block travertine, Block marble, Block slate,
            Block seleniteCluster, GlowLichenBlock lichen, boolean checkSpacing
    ) {
        BlockPos ceilingPos = FeatureHelper.findCeilingAbove(level, floorPos.getX(), floorPos.getY() + 2, floorPos.getZ(), 125);
        if (ceilingPos == null) {
            return false;
        }
        int height = ceilingPos.getY() - floorPos.getY();
        if (height < 16 || height > 96) {
            return false;
        }
        if (checkSpacing && hasNearbyPillar(level, floorPos.above(6), 16, alabaster, marble, travertine)) {
            return false;
        }

        int airSteps = 0;
        for (int dy = 2; dy < height - 1; dy++) {
            if (FeatureHelper.isOpenSpace(floorPos.above(dy), level)) {
                airSteps++;
            }
        }
        if (airSteps < (height - 3) * 0.72) {
            return false;
        }

        // Minimum 2.3–3.2 block mid-shaft radius so full-height pillars never pinch into thin needles
        double waistR = 2.3 + random.nextDouble() * 0.9;
        if (!isBaseFootprintSupported(level, floorPos, waistR * 2.2, 12)) {
            return false;
        }
        int flutes = 6 + random.nextInt(4);
        double phase = random.nextDouble() * Math.PI * 2.0;
        buildMonumentalHourglassColumn(
                level, random, floorPos, ceilingPos, waistR, flutes, phase,
                random.nextLong(), alabaster, travertine, marble, slate, seleniteCluster, lichen
        );
        return true;
    }

    private void buildMonumentalHourglassColumn(
            WorldGenLevel level, RandomSource random, BlockPos floorPos, BlockPos ceilingPos,
            double waistR, int flutes, double phase, long seed,
            Block alabaster, Block travertine, Block marble, Block slate,
            Block seleniteCluster, GlowLichenBlock lichen
    ) {
        int height = ceilingPos.getY() - floorPos.getY();
        int buttresses = 3 + random.nextInt(3);
        double finPhase = phase + 0.6;
        double flareSpan = Math.min(10.0, Math.max(6.0, height * 0.30));
        double meanderAmp = Math.min(2.0, Math.max(1.0, height * 0.04));
        double meanderPhaseX = random.nextDouble() * Math.PI * 2.0;
        double meanderPhaseZ = random.nextDouble() * Math.PI * 2.0;
        double twistDir = random.nextBoolean() ? 1.0 : -1.0;

        List<BlockPos> lowerButtressSurface = new ArrayList<>();

        for (int dy = -3; dy <= height + 3; dy++) {
            double clampedY = Mth.clamp((double) dy, 0.0, (double) height);
            double t = clampedY / height;

            double centerPin = Math.sin(t * Math.PI);
            double driftX = meanderAmp * centerPin * Math.sin(t * Math.PI * 1.4 + meanderPhaseX);
            double driftZ = meanderAmp * centerPin * Math.cos(t * Math.PI * 1.2 + meanderPhaseZ);

            double botT = Math.max(0.0, 1.0 - clampedY / flareSpan);
            double topT = Math.max(0.0, 1.0 - (height - clampedY) / flareSpan);
            double flareFactor = 1.0 + 1.45 * (Math.pow(botT, 1.65) + Math.pow(topT, 1.65));
            double endT = Math.max(botT, topT);
            double rad = waistR * flareFactor;
            if (dy < 0 || dy > height) {
                rad *= 1.10;
            }

            int bound = Mth.ceil(rad * 1.45 + 3.0);
            for (int dx = -bound; dx <= bound; dx++) {
                for (int dz = -bound; dz <= bound; dz++) {
                    double lx = dx - driftX;
                    double lz = dz - driftZ;
                    double angle = Math.atan2(lz, lx);
                    double twist = phase + twistDir * t * 1.10;

                    double finWave = Math.max(0.0, Math.cos(buttresses * angle + finPhase + 0.18 * Math.sin(2.0 * angle)));
                    double finMod = 1.0 + 0.40 * Math.pow(endT, 1.2) * Math.pow(finWave, 1.7);
                    double flute = 1.0 + 0.11 * Math.cos(flutes * angle + twist);

                    double dist = Math.hypot(lx, lz);
                    double threshold = Math.max(2.05, rad * finMod * flute);
                    if (dist > threshold) {
                        continue;
                    }

                    BlockPos target = floorPos.offset(dx, dy, dz);
                    if ((dy < -1 || dy > height + 1) && !FeatureHelper.isOpenSpace(target, level)) {
                        continue;
                    }

                    double n = FeatureHelper.smoothNoise2D((target.getX() + dy * 0.45) * 0.24, (target.getZ() + dy * 0.35) * 0.24, seed);
                    Block chosen;
                    if (dy <= 1 || dy >= height - 1) {
                        chosen = n > 0.18 ? travertine : slate;
                    } else if (dy <= 4 || dy >= height - 4) {
                        chosen = n > 0.24 ? alabaster : travertine;
                    } else {
                        chosen = n > 0.28 ? marble : (n < -0.22 ? travertine : alabaster);
                    }
                    FeatureHelper.setBlockSafe(level, target, chosen.defaultBlockState());

                    if (dy == 0) {
                        extendFoundationSkirt(level, target.getX(), target.getY() - 1, target.getZ(), 16, alabaster, travertine, slate, seed);
                    }
                    if (dy >= 1 && dy <= 5 && dist > threshold - 1.2) {
                        lowerButtressSurface.add(target);
                    }
                }
            }
        }

        for (BlockPos skinPos : lowerButtressSurface) {
            float roll = random.nextFloat();
            if (roll > 0.12f) {
                continue;
            }
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos adj = skinPos.relative(dir);
                if (!FeatureHelper.isInsideWriteBounds(level, adj) || !level.isEmptyBlock(adj)) {
                    continue;
                }
                if (roll < 0.035f && level.getBlockState(skinPos).isFaceSturdy(level, skinPos, dir)) {
                    FeatureHelper.setBlockSafe(level, adj, seleniteCluster.defaultBlockState().setValue(AmethystClusterBlock.FACING, dir));
                } else {
                    FeatureHelper.setBlockSafe(level, adj, lichen.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(dir.getOpposite()), true));
                }
                break;
            }
        }
    }

    private boolean placeCathedralRotunda(
            WorldGenLevel level, RandomSource random, BlockPos centerFloor,
            Block alabaster, Block travertine, Block marble, Block slate,
            Block selenite, Block seleniteCluster, GlowLichenBlock lichen
    ) {
        BlockPos centerCeil = FeatureHelper.findCeilingAbove(level, centerFloor.getX(), centerFloor.getY() + 2, centerFloor.getZ(), 110);
        if (centerCeil == null || centerCeil.getY() - centerFloor.getY() < 18) {
            return false;
        }
        if (hasNearbyPillar(level, centerFloor.above(6), 18, alabaster, marble, travertine)) {
            return false;
        }

        // Strict integer-grid dry ground validation across entire rotunda footprint (variance <= 3)
        FeatureHelper.BasinBounds basin = FeatureHelper.validateDryBasinFootprint(
                level, centerFloor.getX(), centerFloor.getY(), centerFloor.getZ(), 8.0, 8.0, 4, 3
        );
        if (basin == null) {
            return false;
        }

        // Sink pool surface to lowest rim block so no perched bathtub ever sticks out of hills
        int poolY = Math.min(centerFloor.getY(), basin.minY());
        double poolR = 4.2;
        long seed = random.nextLong();
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double dist = Math.hypot(dx, dz) + FeatureHelper.smoothNoise2D((centerFloor.getX() + dx) * 0.35, (centerFloor.getZ() + dz) * 0.35, seed) * 0.75;
                if (dist <= poolR) {
                    int depth = dist <= 2.4 ? 3 : 2;
                    for (int airY = 1; airY <= 6; airY++) {
                        FeatureHelper.setBlockSafe(level, new BlockPos(centerFloor.getX() + dx, poolY + airY, centerFloor.getZ() + dz), Blocks.AIR.defaultBlockState());
                    }
                    FeatureHelper.setBlockSafe(level, new BlockPos(centerFloor.getX() + dx, poolY - depth - 1, centerFloor.getZ() + dz), slate.defaultBlockState());
                    Block floorMat = (Math.abs(dx) + Math.abs(dz)) % 4 == 0 ? selenite : ((dx + dz) % 2 == 0 ? marble : travertine);
                    FeatureHelper.setBlockSafe(level, new BlockPos(centerFloor.getX() + dx, poolY - depth, centerFloor.getZ() + dz), floorMat.defaultBlockState());
                    for (int wy = 0; wy < depth; wy++) {
                        FeatureHelper.setBlockSafe(level, new BlockPos(centerFloor.getX() + dx, poolY - wy, centerFloor.getZ() + dz), Blocks.WATER.defaultBlockState());
                    }
                } else if (dist <= poolR + 1.8) {
                    // Flush mineral bank matching ground height
                    FeatureHelper.setBlockSafe(level, new BlockPos(centerFloor.getX() + dx, poolY, centerFloor.getZ() + dz), (dist < poolR + 1.0 ? marble : travertine).defaultBlockState());
                    FeatureHelper.setBlockSafe(level, new BlockPos(centerFloor.getX() + dx, poolY - 1, centerFloor.getZ() + dz), travertine.defaultBlockState());
                    FeatureHelper.setBlockSafe(level, new BlockPos(centerFloor.getX() + dx, poolY - 2, centerFloor.getZ() + dz), alabaster.defaultBlockState());
                    if (dist > poolR + 0.5 && dist < poolR + 1.3 && random.nextFloat() < 0.16f) {
                        BlockPos cPos = new BlockPos(centerFloor.getX() + dx, poolY + 1, centerFloor.getZ() + dz);
                        if (FeatureHelper.isInsideWriteBounds(level, cPos) && level.isEmptyBlock(cPos)) {
                            FeatureHelper.setBlockSafe(level, cPos, seleniteCluster.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP));
                        }
                    }
                }
            }
        }

        int pillarCount = 4 + random.nextInt(3);
        double ringRadius = 6.8 + random.nextDouble() * 1.2;
        double startAngle = random.nextDouble() * Math.PI * 2.0;
        for (int i = 0; i < pillarCount; i++) {
            double ang = startAngle + (Math.PI * 2.0 * i) / pillarCount + (random.nextDouble() - 0.5) * 0.25;
            int px = centerFloor.getX() + Mth.floor(Math.cos(ang) * ringRadius);
            int pz = centerFloor.getZ() + Mth.floor(Math.sin(ang) * ringRadius);
            BlockPos pFloor = FeatureHelper.findSurfaceNear(level, px, poolY, pz, 4);
            BlockPos pCeil = pFloor != null ? FeatureHelper.findCeilingAbove(level, px, pFloor.getY() + 2, pz, 110) : null;
            if (pFloor != null && pCeil != null && pCeil.getY() - pFloor.getY() >= 16) {
                buildMonumentalHourglassColumn(
                        level, random, pFloor, pCeil, 2.0 + random.nextDouble() * 0.45,
                        6, ang, seed + i * 31L, alabaster, travertine, marble, slate, seleniteCluster, lichen
                );
            }
        }
        return true;
    }

    private boolean hasNearbyPillar(WorldGenLevel level, BlockPos midAirPos, int radius, Block alabaster, Block marble, Block travertine) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx += 3) {
            for (int dz = -radius; dz <= radius; dz += 3) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                cursor.set(midAirPos.getX() + dx, midAirPos.getY(), midAirPos.getZ() + dz);
                if (!FeatureHelper.isInsideWriteBounds(level, cursor)) {
                    continue;
                }
                BlockState state = level.getBlockState(cursor);
                if (state.is(alabaster) || state.is(marble) || state.is(travertine)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Checks 8 compass points around a pillar's flared base footprint so pillars skip extreme cliff chasms
     * where one side drops more than {@code maxDrop} blocks below {@code floorPos}.
     */
    private boolean isBaseFootprintSupported(WorldGenLevel level, BlockPos floorPos, double radius, int maxDrop) {
        int probeR = Math.max(2, Mth.floor(radius));
        for (int i = 0; i < 8; i++) {
            double ang = (Math.PI * 2.0 * i) / 8.0;
            int px = floorPos.getX() + Mth.floor(Math.cos(ang) * probeR);
            int pz = floorPos.getZ() + Mth.floor(Math.sin(ang) * probeR);
            if (!FeatureHelper.isInsideWriteBounds(level, new BlockPos(px, floorPos.getY(), pz))) {
                return false;
            }
            boolean foundSolid = false;
            for (int down = -2; down <= maxDrop; down++) {
                BlockPos p = new BlockPos(px, floorPos.getY() - down, pz);
                if (!FeatureHelper.isInsideWriteBounds(level, p)) {
                    return false;
                }
                if (!FeatureHelper.isOpenSpace(p, level)) {
                    foundSolid = true;
                    break;
                }
            }
            if (!foundSolid) {
                return false;
            }
        }
        return true;
    }

    /**
     * Extends a pillar base column downward up to {@code maxDepth} blocks until meeting solid terrain,
     * blending naturally with weathered alabaster, travertine, and karst slate so sloped bases never hover.
     */
    private void extendFoundationSkirt(
            WorldGenLevel level, int x, int startY, int z, int maxDepth,
            Block alabaster, Block travertine, Block slate, long seed
    ) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int d = 0; d < maxDepth; d++) {
            int y = startY - d;
            cursor.set(x, y, z);
            if (!FeatureHelper.isInsideWriteBounds(level, cursor)) {
                break;
            }
            if (!FeatureHelper.isOpenSpace(cursor, level)) {
                break;
            }
            double n = FeatureHelper.smoothNoise2D((x + d * 0.4) * 0.28, (z - d * 0.3) * 0.28, seed);
            Block mat = d <= 1 ? (n > 0.22 ? travertine : slate)
                    : (n > 0.25 ? alabaster : (n < -0.20 ? slate : travertine));
            FeatureHelper.setBlockSafe(level, cursor, mat.defaultBlockState());
        }
    }
}
