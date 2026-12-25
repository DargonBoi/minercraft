package com.dargonboi.krasyrum.world.feature.sporefen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.SteamMossBlock;
import com.dargonboi.krasyrum.util.world.feature.FeatureHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Shared substrate guards, fungal palettes, ground scanning (skipping stems/caps/logs),
 * and hanging curtain helpers for Sunken Sporefen features.
 */
public final class SporefenFeatureHelper {

    public enum MushroomPalette {
        RED("red_fungal_cap"),
        ORANGE("orange_fungal_cap"),
        TEAL("teal_fungal_cap");

        private final String capId;

        MushroomPalette(String capId) {
            this.capId = capId;
        }

        public Block capBlock() {
            return Krasyrum.BLOCKMAP.get(this.capId).get();
        }

        public static MushroomPalette roll(RandomSource random) {
            float r = random.nextFloat();
            if (r < 0.36F) {
                return RED;
            }
            if (r < 0.68F) {
                return ORANGE;
            }
            return TEAL;
        }
    }

    private SporefenFeatureHelper() {
    }

    public static boolean isProtectedFungalOrWood(BlockState state) {
        if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) {
            return true;
        }
        return state.is(Krasyrum.BLOCKMAP.get("fungal_stem").get())
                || state.is(Krasyrum.BLOCKMAP.get("red_fungal_cap").get())
                || state.is(Krasyrum.BLOCKMAP.get("orange_fungal_cap").get())
                || state.is(Krasyrum.BLOCKMAP.get("teal_fungal_cap").get())
                || state.is(Krasyrum.BLOCKMAP.get("luminous_gills").get())
                || state.is(Krasyrum.BLOCKMAP.get("luminous_spore_pod").get())
                || state.is(Krasyrum.BLOCKMAP.get("mycelial_curtain").get())
                || state.is(Krasyrum.BLOCKMAP.get("mycelial_curtain_plant").get());
    }

    /**
     * Strict terrain-only whitelist for ground peat/moss patches.
     * Never overwrites logs, fungal stems, caps, gills, fluids, or air.
     */
    public static boolean canReplaceTerrainWithMossOrPeat(BlockState state) {
        if (state.isAir() || isProtectedFungalOrWood(state)) {
            return false;
        }
        return state.is(Krasyrum.BLOCKMAP.get("mycelial_peat").get())
                || state.is(Krasyrum.BLOCKMAP.get("spore_crusted_slate").get())
                || state.is(Krasyrum.BLOCKMAP.get("volcanic_slate").get())
                || state.is(Krasyrum.BLOCKMAP.get("thermal_silt").get())
                || state.is(Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get())
                || state.is(Krasyrum.BLOCKMAP.get("krasyrum_stone").get())
                || state.is(Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get());
    }

    public static boolean canPlaceFungalBlock(WorldGenLevel level, BlockPos pos) {
        if (!level.ensureCanWrite(pos)) {
            return false;
        }
        BlockState existing = level.getBlockState(pos);
        if (!level.getFluidState(pos).isEmpty() || isProtectedFungalOrWood(existing)) {
            return false;
        }
        return existing.isAir()
                || existing.is(Krasyrum.BLOCKMAP.get("steam_moss").get())
                || existing.is(Krasyrum.BLOCKMAP.get("karst_moss_carpet").get())
                || existing.is(Krasyrum.BLOCKMAP.get("fen_fern").get())
                || existing.is(Krasyrum.BLOCKMAP.get("teal_mushroom").get())
                || existing.is(Krasyrum.BLOCKMAP.get("cinder_reeds").get());
    }

    /**
     * Finds sturdy dry terrain skipping past logs, fungal stems, fungal caps, gills,
     * and ground carpets so features never anchor onto another mushroom or tree trunk.
     */
    public static @Nullable BlockPos findSporefenGround(WorldGenLevel level, int x, int refY, int z, int searchRange) {
        Block steamMoss = Krasyrum.BLOCKMAP.get("steam_moss").get();
        Block karstCarpet = Krasyrum.BLOCKMAP.get("karst_moss_carpet").get();
        Block fenFern = Krasyrum.BLOCKMAP.get("fen_fern").get();
        Block tealShroom = Krasyrum.BLOCKMAP.get("teal_mushroom").get();

        for (int dy = searchRange; dy >= -searchRange; dy--) {
            BlockPos pos = new BlockPos(x, refY + dy, z);
            if (!level.ensureCanWrite(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (FeatureHelper.isOpenSpace(pos, level)
                    || isProtectedFungalOrWood(state)
                    || state.is(steamMoss)
                    || state.is(karstCarpet)
                    || state.is(fenFern)
                    || state.is(tealShroom)) {
                continue;
            }
            if (!level.getFluidState(pos).isEmpty() || !state.isFaceSturdy(level, pos, Direction.UP)) {
                continue;
            }
            BlockPos above = pos.above();
            if (!level.ensureCanWrite(above) || !level.getFluidState(above).isEmpty()) {
                continue;
            }
            BlockState aboveState = level.getBlockState(above);
            if (aboveState.isAir()
                    || aboveState.is(steamMoss)
                    || aboveState.is(karstCarpet)
                    || aboveState.is(fenFern)) {
                return pos;
            }
        }
        return null;
    }

    public static void anchorColumnDownward(WorldGenLevel level, BlockPos start, Block block, int maxDepth) {
        BlockPos.MutableBlockPos cursor = start.mutable();
        for (int d = 0; d < maxDepth; d++) {
            cursor.move(Direction.DOWN);
            if (!level.ensureCanWrite(cursor)) {
                break;
            }
            BlockState existing = level.getBlockState(cursor);
            if (!FeatureHelper.isOpenSpace(cursor, level)
                    && existing.isFaceSturdy(level, cursor, Direction.UP)
                    && level.getFluidState(cursor).isEmpty()) {
                break;
            }
            if (canPlaceFungalBlock(level, cursor) || FeatureHelper.isOpenSpace(cursor, level)) {
                FeatureHelper.setBlockSafe(level, cursor, block.defaultBlockState());
            } else {
                break;
            }
        }
    }

    public static boolean tryPlaceSteamMossAbove(WorldGenLevel level, BlockPos groundPos) {
        BlockPos above = groundPos.above();
        if (!level.ensureCanWrite(above) || !level.isEmptyBlock(above) || !level.getFluidState(above).isEmpty()) {
            return false;
        }
        BlockState groundState = level.getBlockState(groundPos);
        if (isProtectedFungalOrWood(groundState)
                || !groundState.isFaceSturdy(level, groundPos, Direction.UP)
                || !SteamMossBlock.isValidSubstrate(groundState)) {
            return false;
        }
        FeatureHelper.setBlockSafe(level, above, Krasyrum.BLOCKMAP.get("steam_moss").get().defaultBlockState());
        return true;
    }

    public static void placeHangingCurtainStrand(WorldGenLevel level, BlockPos startAir, int targetLen, RandomSource random) {
        Block head = Krasyrum.BLOCKMAP.get("mycelial_curtain").get();
        Block body = Krasyrum.BLOCKMAP.get("mycelial_curtain_plant").get();
        int actualLen = 0;
        for (int i = 0; i < targetLen; i++) {
            BlockPos pos = startAir.below(i);
            if (!level.ensureCanWrite(pos) || !level.isEmptyBlock(pos) || !level.getFluidState(pos).isEmpty()) {
                break;
            }
            actualLen++;
        }
        if (actualLen == 0) {
            return;
        }
        for (int i = 0; i < actualLen; i++) {
            BlockPos pos = startAir.below(i);
            if (i == actualLen - 1) {
                FeatureHelper.setBlockSafe(
                        level,
                        pos,
                        head.defaultBlockState().setValue(GrowingPlantHeadBlock.AGE, random.nextInt(18))
                );
            } else {
                FeatureHelper.setBlockSafe(level, pos, body.defaultBlockState());
            }
        }
    }

    public static boolean hasNearbyBlock(WorldGenLevel level, BlockPos center, int radius, Block target) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                for (int dy = -6; dy <= 10; dy += 2) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.ensureCanWrite(cursor) && level.getBlockState(cursor).is(target)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
