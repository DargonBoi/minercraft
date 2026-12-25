package com.dargonboi.krasyrum.world.feature.hotspot;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Places tiny, sparse, cohesive 2-6 block pockets of withered overgrown reibedite
 * across dry outer slopes and sheltered hillside pockets in the Krasyrum hotspot biome.
 */
public class WitheredOvergrownPatchFeature extends Feature<NoneFeatureConfiguration> {

    public WitheredOvergrownPatchFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = FeatureHelper.findSurfaceNear(level, context.origin().getX(), context.origin().getY(), context.origin().getZ(), 3);
        if (origin == null || origin.getY() < 104 || origin.getY() > 166) {
            return false;
        }
        if (!isDryReplaceableSurface(level, origin)) {
            return false;
        }

        Block witheredBlock = Krasyrum.BLOCKMAP.get("withered_overgrown_reibedite").get();
        int targetSize = 2 + random.nextInt(5); // 2 - 6 contiguous surface blocks

        List<BlockPos> placedList = new ArrayList<>();
        Set<Long> visited = new HashSet<>();

        FeatureHelper.setBlockSafe(level, origin, witheredBlock.defaultBlockState());
        placedList.add(origin);
        visited.add(origin.asLong());

        // Grow contiguously from existing placed blocks so every patch forms a cohesive cluster
        for (int attempt = 0; attempt < 24 && placedList.size() < targetSize; attempt++) {
            BlockPos anchor = placedList.get(random.nextInt(placedList.size()));
            Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockPos step = anchor.relative(dir);
            BlockPos candidate = FeatureHelper.findSurfaceNear(level, step.getX(), anchor.getY(), step.getZ(), 1);
            if (candidate == null || candidate.getY() < 104 || !visited.add(candidate.asLong())) {
                continue;
            }
            if (Math.abs(candidate.getX() - origin.getX()) > 3 || Math.abs(candidate.getZ() - origin.getZ()) > 3) {
                continue;
            }
            if (isDryReplaceableSurface(level, candidate)) {
                FeatureHelper.setBlockSafe(level, candidate, witheredBlock.defaultBlockState());
                placedList.add(candidate);
            }
        }

        return placedList.size() >= 2;
    }

    public static boolean isDryReplaceableSurface(WorldGenLevel level, BlockPos ground) {
        if (!level.ensureCanWrite(ground) || !level.ensureCanWrite(ground.above())) {
            return false;
        }
        BlockPos above = ground.above();
        if (!level.getBlockState(above).isAir() || !level.getFluidState(above).isEmpty()) {
            return false;
        }
        BlockState state = level.getBlockState(ground);
        if (!state.isFaceSturdy(level, ground, Direction.UP) || !level.getFluidState(ground).isEmpty()) {
            return false;
        }
        boolean validRock = state.is(Krasyrum.BLOCKMAP.get("krasyrum_stone").get())
                || state.is(Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get())
                || state.is(Krasyrum.BLOCKMAP.get("weathered_ashstone").get())
                || state.is(Krasyrum.BLOCKMAP.get("volcanic_slate").get());
        if (!validRock) {
            return false;
        }
        // Keep well clear of standing water, boiling water, and active lava
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    BlockPos check = ground.offset(dx, dy, dz);
                    if (level.ensureCanWrite(check) && !level.getFluidState(check).isEmpty()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
