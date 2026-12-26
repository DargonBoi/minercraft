package com.dargonboi.krasyrum.world.feature.caves;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.BarkShelfFungusBlock;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Populates {@code root_bound_hollows} with dark {@code volcanic_slate}/{@code krasyrum_stone}
 * tapered stalactites and stalagmites braided with gnarled floor-to-ceiling {@code darkwood_log}
 * roots, {@code bark_shelf_fungus}, and sparse {@code crimson_lantern_vine}s.
 */
public class CaveGiantRootFeature extends Feature<NoneFeatureConfiguration> {

    public CaveGiantRootFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (origin.getY() > CaveFeatureHelper.CAVE_MAX_Y || origin.getY() < CaveFeatureHelper.CAVE_MIN_Y) {
            return false;
        }
        if (!level.ensureCanWrite(origin) || !level.getBlockState(origin).isAir()) {
            return false;
        }

        Block log = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block reibedite = Krasyrum.BLOCKMAP.get("krasyrum_stone").get();
        Block slateSpike = Krasyrum.BLOCKMAP.get("slate_spike").get();
        Block vineHead = Krasyrum.BLOCKMAP.get("crimson_lantern_vine").get();
        Block vineBody = Krasyrum.BLOCKMAP.get("crimson_lantern_vine_plant").get();
        Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();
        Block loam = Krasyrum.BLOCKMAP.get("crimson_forest_loam").get();

        BlockPos floor = CaveFeatureHelper.findCaveFloor(level, origin.getX(), origin.getY(), origin.getZ(), 30);
        BlockPos ceiling = CaveFeatureHelper.findCaveCeiling(level, origin.getX(), origin.getY(), origin.getZ(), 30);
        if (floor == null && ceiling == null) {
            return false;
        }

        boolean placedAny = false;

        if (floor != null && ceiling != null && ceiling.getY() - floor.getY() >= 6 && ceiling.getY() - floor.getY() <= 46
                && random.nextFloat() < 0.55F) {
            int span = ceiling.getY() - floor.getY();
            double cx = floor.getX();
            double cz = floor.getZ();
            for (int y = floor.getY() - 1; y <= ceiling.getY() + 1; y++) {
                int rel = y - floor.getY();
                int rx = (int) Math.round(cx + Math.sin(rel * 0.22) * 0.8);
                int rz = (int) Math.round(cz + Math.cos(rel * 0.20) * 0.8);
                int rad = (rel <= 3 || span - rel <= 3) ? 1 : 0;
                for (int dx = -rad; dx <= rad; dx++) {
                    for (int dz = -rad; dz <= rad; dz++) {
                        if (Math.abs(dx) + Math.abs(dz) > 1 && rad > 0 && random.nextFloat() < 0.4F) continue;
                        BlockPos lp = new BlockPos(rx + dx, y, rz + dz);
                        if (level.ensureCanWrite(lp) && (level.getBlockState(lp).isAir() || rel <= 0 || rel >= span)) {
                            CaveFeatureHelper.setSafe(level, lp, log.defaultBlockState());
                            placedAny = true;
                        }
                    }
                }
                if (rel >= 2 && rel <= span - 3 && random.nextFloat() < 0.14F) {
                    Direction face = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                    BlockPos sp = new BlockPos(rx, y, rz).relative(face);
                    if (level.ensureCanWrite(sp) && level.getBlockState(sp).isAir()) {
                        BlockState ss = shelf.defaultBlockState().setValue(BarkShelfFungusBlock.FACING, face);
                        if (ss.canSurvive(level, sp)) {
                            CaveFeatureHelper.setSafe(level, sp, ss);
                        }
                    }
                }
            }
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx * dx + dz * dz > 5 || random.nextFloat() < 0.45F) continue;
                    BlockPos bp = floor.offset(dx, 0, dz);
                    if (level.ensureCanWrite(bp) && !level.getBlockState(bp).isAir()) {
                        CaveFeatureHelper.setSafe(level, bp, loam.defaultBlockState());
                    }
                }
            }
        } else {
            // Tapered dark stone speleothems flanking the root hollow
            if (ceiling != null) {
                CaveFeatureHelper.placeTaperedStalactite(level, ceiling, 3 + random.nextInt(8), 1.3,
                        step -> (random.nextFloat() < 0.55F ? slate : reibedite).defaultBlockState(),
                        slateSpike, false, random);
                placedAny = true;
            }
            if (floor != null) {
                CaveFeatureHelper.placeTaperedStalagmite(level, floor, 3 + random.nextInt(6), 1.1,
                        step -> (random.nextFloat() < 0.55F ? slate : reibedite).defaultBlockState(),
                        slateSpike, false, random);
                placedAny = true;
            }
        }

        if (ceiling != null && random.nextFloat() < 0.65F) {
            BlockPos root = ceiling.offset(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
            if (level.ensureCanWrite(root) && level.getBlockState(root).isFaceSturdy(level, root, Direction.DOWN)) {
                int len = 3 + random.nextInt(10);
                for (int dy = 1; dy <= len; dy++) {
                    BlockPos vp = root.below(dy);
                    if (!level.ensureCanWrite(vp) || !level.getBlockState(vp).isAir()) break;
                    boolean isTip = (dy == len) || !level.ensureCanWrite(vp.below()) || !level.getBlockState(vp.below()).isAir();
                    CaveFeatureHelper.setSafe(level, vp, (isTip ? vineHead : vineBody).defaultBlockState());
                    placedAny = true;
                    if (isTip) break;
                }
            }
        }

        return placedAny;
    }
}
