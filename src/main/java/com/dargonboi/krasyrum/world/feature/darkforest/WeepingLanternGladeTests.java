package com.dargonboi.krasyrum.world.feature.darkforest;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.DuskLilyPadBlock;
import com.dargonboi.krasyrum.block.EmberLilyPadBlock;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.block.SteamMossBlock;
import com.dargonboi.krasyrum.util.item.ModCreativeTab;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.List;
import java.util.Optional;

/**
 * In-engine GameTest suite verifying Dusk Lily Pad / Ember-Bud Lily registration,
 * survival, light level, Creative Tab presence, biome feature ordering, tier weights,
 * containment/abort edge cases, and Extra Large Elder Mirror Sanctuary generation.
 */
public final class WeepingLanternGladeTests {

    private WeepingLanternGladeTests() {
    }

    public static void runAll(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        testLilyPadBlocksAndTab(helper, level);
        testTierWeightsAndBiomeOrdering(helper, level);
        testSmallMediumLargeAndAborts(helper, level);
        testDarkForestExpansionFeatures(helper, level);
        testValidationAbortsAndExtraLargeSanctuary(helper, level);
    }

    private static void testLilyPadBlocksAndTab(GameTestHelper helper, ServerLevel level) {
        Block dusk = Krasyrum.BLOCKMAP.get("dusk_lily_pad").get();
        Block ember = Krasyrum.BLOCKMAP.get("ember_lily_pad").get();
        helper.assertTrue(dusk instanceof DuskLilyPadBlock, "dusk_lily_pad must be DuskLilyPadBlock");
        helper.assertTrue(ember instanceof EmberLilyPadBlock, "ember_lily_pad must be EmberLilyPadBlock");
        helper.assertTrue(dusk.asItem() instanceof PlaceOnWaterBlockItem, "dusk_lily_pad item must be PlaceOnWaterBlockItem");
        helper.assertTrue(ember.asItem() instanceof PlaceOnWaterBlockItem, "ember_lily_pad item must be PlaceOnWaterBlockItem");
        helper.assertTrue(ember.defaultBlockState().getLightEmission() == 7, "ember_lily_pad lightLevel must be 7");
        helper.assertTrue(dusk.defaultBlockState().getLightEmission() == 0, "dusk_lily_pad lightLevel must be 0");

        // Creative tab check
        ModCreativeTab.KRASYRUM_BLOCKS.get().buildContents(
                new CreativeModeTab.ItemDisplayParameters(FeatureFlags.DEFAULT_FLAGS, false, level.registryAccess())
        );
        boolean hasDuskInTab = false;
        boolean hasEmberInTab = false;
        for (ItemStack stack : ModCreativeTab.KRASYRUM_BLOCKS.get().getDisplayItems()) {
            if (stack.is(dusk.asItem())) hasDuskInTab = true;
            if (stack.is(ember.asItem())) hasEmberInTab = true;
        }
        helper.assertTrue(hasDuskInTab && hasEmberInTab, "Both lily pads must be in Krasyrum Blocks Creative Tab");

        // Survival checks: water & natural lake boiling_water OK; lava/air/submerged fail
        BlockPos base = helper.absolutePos(new BlockPos(2, 5, 2));
        level.setBlock(base, Blocks.WATER.defaultBlockState(), 3);
        level.setBlock(base.above(), Blocks.AIR.defaultBlockState(), 3);
        helper.assertTrue(dusk.defaultBlockState().canSurvive(level, base.above()), "dusk_lily_pad must survive above water");
        helper.assertTrue(ember.defaultBlockState().canSurvive(level, base.above()), "ember_lily_pad must survive above water");

        level.setBlock(base, ModBlocks.BOILING_WATER_BLOCK.get().defaultBlockState(), 3);
        helper.assertTrue(dusk.defaultBlockState().canSurvive(level, base.above()), "dusk_lily_pad must survive on natural sea_level boiling water lakes");
        helper.assertTrue(ember.defaultBlockState().canSurvive(level, base.above()), "ember_lily_pad must survive on natural sea_level boiling water lakes");

        level.setBlock(base, Blocks.LAVA.defaultBlockState(), 3);
        helper.assertTrue(!dusk.defaultBlockState().canSurvive(level, base.above()), "lily pad must not survive on lava");

        level.setBlock(base, Blocks.AIR.defaultBlockState(), 3);
        helper.assertTrue(!ember.defaultBlockState().canSurvive(level, base.above()), "lily pad must not survive above air");

        // SteamMoss substrate checks for Dark Forest glades & elder-log bridge
        helper.assertTrue(SteamMossBlock.isValidSubstrate(Krasyrum.BLOCKMAP.get("volcanic_slate").get().defaultBlockState()), "SteamMoss must accept volcanic_slate");
        helper.assertTrue(SteamMossBlock.isValidSubstrate(Krasyrum.BLOCKMAP.get("crimson_forest_loam").get().defaultBlockState()), "SteamMoss must accept crimson_forest_loam");
        helper.assertTrue(SteamMossBlock.isValidSubstrate(Krasyrum.BLOCKMAP.get("darkwood_log").get().defaultBlockState()), "SteamMoss must accept darkwood_log");

        // Boat collision breaks dusk_lily_pad & ember_lily_pad
        level.setBlock(base, Blocks.WATER.defaultBlockState(), 3);
        level.setBlock(base.above(), dusk.defaultBlockState(), 3);
        Boat boat = EntityType.OAK_BOAT.create(level, EntitySpawnReason.COMMAND);
        helper.assertTrue(boat != null, "Boat must instantiate for collision test");
        boat.setPos(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
        dusk.defaultBlockState().entityInside(level, base.above(), boat, net.minecraft.world.entity.InsideBlockEffectApplier.NOOP, true);
        helper.assertTrue(level.getBlockState(base.above()).isAir(), "Boat collision must break dusk_lily_pad");
        boat.discard();
    }

    private static void testTierWeightsAndBiomeOrdering(GameTestHelper helper, ServerLevel level) {
        RandomSource rng = RandomSource.create(424242L);
        int xlCount = 0;
        int total = 10000;
        for (int i = 0; i < total; i++) {
            if (WeepingLanternGladeFeature.GladeTier.roll(rng) == WeepingLanternGladeFeature.GladeTier.EXTRA_LARGE) {
                xlCount++;
            }
        }
        double xlPct = (100.0 * xlCount) / total;
        helper.assertTrue(xlPct >= 1.5 && xlPct <= 4.5, "EXTRA_LARGE roll rate should stay ~3%, got " + xlPct + "%");

        var biomeLookup = level.registryAccess().lookupOrThrow(Registries.BIOME);
        Holder<Biome> darkForest = biomeLookup.getOrThrow(ResourceKey.create(
                Registries.BIOME, Identifier.fromNamespaceAndPath(Krasyrum.MODID, "krasyrum_dark_forest")
        ));
        List<HolderSet<PlacedFeature>> features = darkForest.value().getGenerationSettings().features();
        int lakesIdx = GenerationStep.Decoration.LAKES.ordinal();
        int localModIdx = GenerationStep.Decoration.LOCAL_MODIFICATIONS.ordinal();
        int surfIdx = GenerationStep.Decoration.SURFACE_STRUCTURES.ordinal();
        int vegIdx = GenerationStep.Decoration.VEGETAL_DECORATION.ordinal();

        helper.assertTrue(lakesIdx < localModIdx && localModIdx < surfIdx && surfIdx < vegIdx,
                "GenerationStep order must satisfy LAKES < LOCAL_MODIFICATIONS < SURFACE_STRUCTURES < VEGETAL_DECORATION");

        boolean hasGladeInLakes = containsFeature(features.get(lakesIdx), "weeping_lantern_glade");
        boolean hasGladeInSurface = containsFeature(features.get(surfIdx), "weeping_lantern_glade");
        boolean hasLegacyInSurface = containsFeature(features.get(surfIdx), "dark_forest_mirror_glade");
        boolean hasFloorPatchInLocalMod = containsFeature(features.get(localModIdx), "dark_forest_floor_patch");
        boolean hasBoulderInSurface = containsFeature(features.get(surfIdx), "dark_forest_boulder");
        boolean hasCeilingRootInSurface = containsFeature(features.get(surfIdx), "dark_forest_ceiling_root");
        boolean hasTreeInVeg = containsFeature(features.get(vegIdx), "darkwood_tree");
        boolean hasLakeDecoratorInVeg = containsFeature(features.get(vegIdx), "dark_forest_lake_decorator");
        boolean hasAncientTreeInVeg = containsFeature(features.get(vegIdx), "ancient_dark_forest_tree");
        boolean hasCalcifiedInVeg = containsFeature(features.get(vegIdx), "calcified_dark_tree");
        boolean hasFallenShroomLogInVeg = containsFeature(features.get(vegIdx), "fallen_mushroom_log");

        helper.assertTrue(hasGladeInLakes, "weeping_lantern_glade must be in LAKES for dark_forest");
        helper.assertTrue(!hasGladeInSurface, "weeping_lantern_glade must not remain in SURFACE_STRUCTURES");
        helper.assertTrue(!hasLegacyInSurface, "legacy dark_forest_mirror_glade should not remain in dark_forest");
        helper.assertTrue(hasFloorPatchInLocalMod, "dark_forest_floor_patch must be in LOCAL_MODIFICATIONS");
        helper.assertTrue(hasBoulderInSurface && hasCeilingRootInSurface,
                "dark_forest_boulder and dark_forest_ceiling_root must run in SURFACE_STRUCTURES after LAKES");
        helper.assertTrue(hasTreeInVeg, "darkwood_tree must be in VEGETAL_DECORATION (after LAKES and SURFACE_STRUCTURES)");
        helper.assertTrue(hasLakeDecoratorInVeg && hasAncientTreeInVeg && hasCalcifiedInVeg && hasFallenShroomLogInVeg,
                "All 4 new Dark Forest polish features must be registered in VEGETAL_DECORATION");
        helper.assertTrue(containsFeature(features.get(vegIdx), "drowned_lantern_tree")
                        && containsFeature(features.get(vegIdx), "dark_forest_lake_islet"),
                "drowned_lantern_tree and dark_forest_lake_islet must be registered in VEGETAL_DECORATION");
    }

    private static boolean containsFeature(HolderSet<PlacedFeature> set, String path) {
        Identifier target = Identifier.fromNamespaceAndPath(Krasyrum.MODID, path);
        for (Holder<PlacedFeature> holder : set) {
            if (holder.unwrapKey().map(k -> k.identifier().equals(target)).orElse(false)) {
                return true;
            }
        }
        return false;
    }

    private static long findSeedForTier(WeepingLanternGladeFeature.GladeTier target) {
        for (long s = 1; s < 5000; s++) {
            if (WeepingLanternGladeFeature.GladeTier.roll(RandomSource.create(s)) == target) {
                return s;
            }
        }
        return 0L;
    }

    private static void setupDarkForestArena(ServerLevel level, int chunkX, int chunkZ, int uphillDzThreshold, int uphillTopY) {
        int chunkCenterX = chunkX * 16 + 8;
        int chunkCenterZ = chunkZ * 16 + 8;
        for (int cx = chunkX - 2; cx <= chunkX + 2; cx++) {
            for (int cz = chunkZ - 2; cz <= chunkZ + 2; cz++) {
                level.getChunk(cx, cz);
            }
        }
        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        Block loam = Krasyrum.BLOCKMAP.get("crimson_forest_loam").get();

        for (int dx = -32; dx <= 32; dx++) {
            for (int dz = -32; dz <= 32; dz++) {
                int topY = (dz <= uphillDzThreshold) ? uphillTopY : 106;
                for (int y = 92; y < topY; y++) {
                    level.setBlock(new BlockPos(chunkCenterX + dx, y, chunkCenterZ + dz), slate.defaultBlockState(), 2);
                }
                level.setBlock(new BlockPos(chunkCenterX + dx, topY, chunkCenterZ + dz),
                        ((dx + dz) & 2) == 0 ? overgrown.defaultBlockState() : loam.defaultBlockState(), 2);
                for (int y = topY + 1; y <= 136; y++) {
                    level.setBlock(new BlockPos(chunkCenterX + dx, y, chunkCenterZ + dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }

        Holder<Biome> darkForest = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(ResourceKey.create(
                Registries.BIOME, Identifier.fromNamespaceAndPath(Krasyrum.MODID, "krasyrum_dark_forest")
        ));
        for (int qx = -32; qx < 32; qx += 32) {
            for (int qz = -32; qz < 32; qz += 32) {
                FillBiomeCommand.fill(
                        level,
                        new BlockPos(chunkCenterX + qx, 102, chunkCenterZ + qz),
                        new BlockPos(chunkCenterX + qx + 31, 126, chunkCenterZ + qz + 31),
                        darkForest
                );
            }
        }
    }

    private static void testSmallMediumLargeAndAborts(GameTestHelper helper, ServerLevel level) {
        WeepingLanternGladeFeature feature = new WeepingLanternGladeFeature(NoneFeatureConfiguration.CODEC);
        long smallSeed = findSeedForTier(WeepingLanternGladeFeature.GladeTier.SMALL);
        long medSeed = findSeedForTier(WeepingLanternGladeFeature.GladeTier.MEDIUM);
        long largeSeed = findSeedForTier(WeepingLanternGladeFeature.GladeTier.LARGE);
        helper.assertTrue(smallSeed != 0L && medSeed != 0L && largeSeed != 0L, "Must find seeds for SMALL, MEDIUM, and LARGE");

        // Slope abort test: 5-block slope across chunk (40, 32) exceeds Small/Medium maxSlope=4
        setupDarkForestArena(level, 40, 32, 0, 111);
        int c40X = 40 * 16 + 8;
        int c40Z = 32 * 16 + 8;
        FeaturePlaceContext<NoneFeatureConfiguration> steepSmallCtx = new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(smallSeed), new BlockPos(c40X, 106, c40Z),
                NoneFeatureConfiguration.INSTANCE
        );
        helper.assertTrue(!feature.place(steepSmallCtx), "SMALL glade must abort when slope (5) > maxSlope (4)");

        // Nearby fluid abort test on flat chunk (40, 32)
        setupDarkForestArena(level, 40, 32, -99, 106);
        level.setBlock(new BlockPos(c40X + 10, 106, c40Z), Blocks.WATER.defaultBlockState(), 2);
        helper.assertTrue(!feature.place(new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(smallSeed), new BlockPos(c40X, 106, c40Z),
                NoneFeatureConfiguration.INSTANCE
        )), "Glade must abort when nearby existing fluid is present");

        // SMALL tier generation
        setupDarkForestArena(level, 40, 32, -99, 106);
        helper.assertTrue(feature.place(new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(smallSeed), new BlockPos(c40X, 106, c40Z),
                NoneFeatureConfiguration.INSTANCE
        )), "SMALL glade must place cleanly");

        // MEDIUM tier generation on chunk (46, 32)
        setupDarkForestArena(level, 46, 32, -99, 106);
        int c46X = 46 * 16 + 8;
        int c46Z = 32 * 16 + 8;
        helper.assertTrue(feature.place(new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(medSeed), new BlockPos(c46X, 106, c46Z),
                NoneFeatureConfiguration.INSTANCE
        )), "MEDIUM glade must place cleanly");

        // LARGE tier generation with uphill rise at dz <= -11 (topY = 110, slope = 4 <= 6) on chunk (52, 32)
        setupDarkForestArena(level, 52, 32, -11, 110);
        int c52X = 52 * 16 + 8;
        int c52Z = 32 * 16 + 8;
        helper.assertTrue(feature.place(new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(largeSeed), new BlockPos(c52X, 106, c52Z),
                NoneFeatureConfiguration.INSTANCE
        )), "LARGE glade with uphill waterfall must place cleanly");

        int largeWaterfallWater = 0;
        int largePondWater = 0;
        for (int dx = -22; dx <= 22; dx++) {
            for (int dz = -22; dz <= 22; dz++) {
                for (int y = 99; y <= 112; y++) {
                    if (level.getBlockState(new BlockPos(c52X + dx, y, c52Z + dz)).is(Blocks.WATER)) {
                        if (y >= 106) largeWaterfallWater++;
                        else largePondWater++;
                    }
                }
            }
        }
        helper.assertTrue(largePondWater >= 140, "LARGE glade should have substantial pond water, got " + largePondWater);
        helper.assertTrue(largeWaterfallWater > 0, "LARGE glade with uphill bank must generate uphill feeder waterfall");
    }

    private static void testDarkForestExpansionFeatures(GameTestHelper helper, ServerLevel level) {
        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block silt = Krasyrum.BLOCKMAP.get("thermal_silt").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        Block boilingWater = ModBlocks.BOILING_WATER_BLOCK.get();
        Block duskPad = Krasyrum.BLOCKMAP.get("dusk_lily_pad").get();
        Block emberPad = Krasyrum.BLOCKMAP.get("ember_lily_pad").get();
        Block darkLog = Krasyrum.BLOCKMAP.get("darkwood_log").get();
        Block calcifiedLog = Krasyrum.BLOCKMAP.get("calcified_log").get();
        Block leaves = Krasyrum.BLOCKMAP.get("darkwood_leaves").get();
        Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();

        // 1) REAL sea_level=102 natural lake (top water block at Y=101, Y=102 is AIR!) (chunk 60, 32)
        setupDarkForestArena(level, 60, 32, -99, 106);
        int lX = 60 * 16 + 8;
        int lZ = 32 * 16 + 8;
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 6.5) {
                    for (int y = 99; y <= 101; y++) {
                        level.setBlock(new BlockPos(lX + dx, y, lZ + dz), boilingWater.defaultBlockState(), 2);
                    }
                    level.setBlock(new BlockPos(lX + dx, 98, lZ + dz), (d < 4.0 ? silt : slate).defaultBlockState(), 2);
                    for (int y = 102; y <= 110; y++) {
                        level.setBlock(new BlockPos(lX + dx, y, lZ + dz), Blocks.AIR.defaultBlockState(), 2);
                    }
                } else if (d <= 10.5) {
                    for (int y = 98; y <= 101; y++) {
                        level.setBlock(new BlockPos(lX + dx, y, lZ + dz), slate.defaultBlockState(), 2);
                    }
                    level.setBlock(new BlockPos(lX + dx, 102, lZ + dz), overgrown.defaultBlockState(), 2);
                    for (int y = 103; y <= 110; y++) {
                        level.setBlock(new BlockPos(lX + dx, y, lZ + dz), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
        DarkForestLakeDecoratorFeature lakeDeco = new DarkForestLakeDecoratorFeature(NoneFeatureConfiguration.CODEC);
        boolean lakePlaced = false;
        for (long s = 1; s <= 12 && !lakePlaced; s++) {
            lakePlaced = lakeDeco.place(new FeaturePlaceContext<>(
                    Optional.empty(), level, level.getChunkSource().getGenerator(),
                    RandomSource.create(s), new BlockPos(lX + 5, 101, lZ), NoneFeatureConfiguration.INSTANCE
            ));
        }
        helper.assertTrue(lakePlaced, "DarkForestLakeDecoratorFeature must decorate real y=101 sea_level=102 lake");
        int lakePads = 0;
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                BlockState st = level.getBlockState(new BlockPos(lX + dx, 102, lZ + dz));
                if (st.is(duskPad) || st.is(emberPad)) {
                    lakePads++;
                }
            }
        }
        for (long s = 13; s <= 24 && lakePads == 0; s++) {
            lakeDeco.place(new FeaturePlaceContext<>(
                    Optional.empty(), level, level.getChunkSource().getGenerator(),
                    RandomSource.create(s), new BlockPos(lX - 5, 101, lZ), NoneFeatureConfiguration.INSTANCE
            ));
            for (int dx = -9; dx <= 9; dx++) {
                for (int dz = -9; dz <= 9; dz++) {
                    BlockState st = level.getBlockState(new BlockPos(lX + dx, 102, lZ + dz));
                    if (st.is(duskPad) || st.is(emberPad)) {
                        lakePads++;
                    }
                }
            }
        }
        helper.assertTrue(lakePads > 0, "Natural Dark Forest lake (top water Y=101) must spawn dusk/ember lily pads at Y=102");

        // 2) Ancient Old-Growth Tree (chunk 66, 32)
        setupDarkForestArena(level, 66, 32, -99, 106);
        int aX = 66 * 16 + 8;
        int aZ = 32 * 16 + 8;
        AncientDarkForestTreeFeature ancient = new AncientDarkForestTreeFeature(NoneFeatureConfiguration.CODEC);
        helper.assertTrue(ancient.place(new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(777L), new BlockPos(aX, 106, aZ), NoneFeatureConfiguration.INSTANCE
        )), "AncientDarkForestTreeFeature must place cleanly");
        int ancLogs = 0;
        int ancLeaves = 0;
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                for (int y = 106; y <= 138; y++) {
                    BlockState st = level.getBlockState(new BlockPos(aX + dx, y, aZ + dz));
                    if (st.is(darkLog)) ancLogs++;
                    if (st.is(leaves)) ancLeaves++;
                }
            }
        }
        helper.assertTrue(ancLogs >= 120 && ancLeaves >= 100,
                "Ancient tree should be massive (logs=" + ancLogs + ", leaves=" + ancLeaves + ")");

        // 3) Calcified Dead Tree (chunk 72, 32)
        setupDarkForestArena(level, 72, 32, -99, 106);
        int cX = 72 * 16 + 8;
        int cZ = 32 * 16 + 8;
        CalcifiedDarkTreeFeature calcifiedTree = new CalcifiedDarkTreeFeature(NoneFeatureConfiguration.CODEC);
        helper.assertTrue(calcifiedTree.place(new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(321L), new BlockPos(cX, 106, cZ), NoneFeatureConfiguration.INSTANCE
        )), "CalcifiedDarkTreeFeature must place cleanly");
        int calcLogs = 0;
        int calcLeaves = 0;
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                for (int y = 106; y <= 128; y++) {
                    BlockState st = level.getBlockState(new BlockPos(cX + dx, y, cZ + dz));
                    if (st.is(calcifiedLog)) calcLogs++;
                    if (st.is(leaves)) calcLeaves++;
                }
            }
        }
        helper.assertTrue(calcLogs >= 10 && calcLeaves == 0,
                "Calcified dead tree must be bare pale logs (logs=" + calcLogs + ", leaves=" + calcLeaves + ")");

        // 4) Fallen Mushroom Log (chunk 78, 32)
        setupDarkForestArena(level, 78, 32, -99, 106);
        int fX = 78 * 16 + 8;
        int fZ = 32 * 16 + 8;
        FallenMushroomLogFeature fallenLog = new FallenMushroomLogFeature(NoneFeatureConfiguration.CODEC);
        helper.assertTrue(fallenLog.place(new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(555L), new BlockPos(fX, 106, fZ), NoneFeatureConfiguration.INSTANCE
        )), "FallenMushroomLogFeature must place cleanly");
        int fallenShelves = 0;
        int fallenLogs = 0;
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                for (int y = 106; y <= 112; y++) {
                    BlockState st = level.getBlockState(new BlockPos(fX + dx, y, fZ + dz));
                    if (st.is(darkLog) || st.is(calcifiedLog)) fallenLogs++;
                    if (st.is(shelf)) fallenShelves++;
                }
            }
        }
        helper.assertTrue(fallenLogs >= 5 && fallenShelves >= 1,
                "Fallen mushroom log must have >=5 logs and >=1 shelf bracket (logs=" + fallenLogs + ", shelves=" + fallenShelves + ")");

        // 5) New aquatic flora registration + tab check
        Block duskKelp = Krasyrum.BLOCKMAP.get("dusk_kelp").get();
        Block lanternBulb = Krasyrum.BLOCKMAP.get("sunken_lantern_bulb").get();
        helper.assertTrue(lanternBulb.defaultBlockState().getLightEmission() == 8, "sunken_lantern_bulb lightLevel must be 8");
        boolean hasKelpInTab = false;
        boolean hasBulbInTab = false;
        for (ItemStack stack : ModCreativeTab.KRASYRUM_BLOCKS.get().getDisplayItems()) {
            if (stack.is(duskKelp.asItem())) hasKelpInTab = true;
            if (stack.is(lanternBulb.asItem())) hasBulbInTab = true;
        }
        helper.assertTrue(hasKelpInTab && hasBulbInTab, "dusk_kelp and sunken_lantern_bulb must be in Krasyrum Blocks tab");

        // 6) Drowned Lantern Tree (chunk 84, 32) on 5-deep bay (top water Y=101, Y=102 AIR, headroom=9, off-center dry origin)
        setupDarkForestArena(level, 84, 32, -99, 106);
        int dX = 84 * 16 + 8;
        int dZ = 32 * 16 + 8;
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                for (int y = 97; y <= 101; y++) {
                    level.setBlock(new BlockPos(dX + dx, y, dZ + dz), boilingWater.defaultBlockState(), 2);
                }
                level.setBlock(new BlockPos(dX + dx, 96, dZ + dz), slate.defaultBlockState(), 2);
                for (int y = 102; y <= 110; y++) {
                    level.setBlock(new BlockPos(dX + dx, y, dZ + dz), Blocks.AIR.defaultBlockState(), 2);
                }
                level.setBlock(new BlockPos(dX + dx, 111, dZ + dz), slate.defaultBlockState(), 2);
            }
        }
        DrownedLanternTreeFeature drowned = new DrownedLanternTreeFeature(NoneFeatureConfiguration.CODEC);
        helper.assertTrue(drowned.place(new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(888L), new BlockPos(dX + 7, 101, dZ + 7), NoneFeatureConfiguration.INSTANCE
        )), "DrownedLanternTreeFeature must scan chunk offsets and place cleanly on 5-deep Y=101 bay with 9 headroom");
        int dLogs = 0, dLeaves = 0, dPads = 0;
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                for (int y = 95; y <= 114; y++) {
                    BlockState st = level.getBlockState(new BlockPos(dX + dx, y, dZ + dz));
                    if (st.is(darkLog)) dLogs++;
                    if (st.is(leaves)) dLeaves++;
                    if (st.is(duskPad) || st.is(emberPad)) dPads++;
                }
            }
        }
        helper.assertTrue(dLogs >= 18 && dLeaves >= 10 && dPads >= 3,
                "Drowned tree must anchor stilt roots, crown, and lily ring (logs=" + dLogs + ", leaves=" + dLeaves + ", pads=" + dPads + ")");

        // 7) Medium-bay Lake Islet (chunk 90, 32) on 6-deep bay (top water Y=101, shore clearance = 4 blocks)
        setupDarkForestArena(level, 90, 32, -99, 106);
        int iX = 90 * 16 + 8;
        int iZ = 32 * 16 + 8;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                for (int y = 96; y <= 101; y++) {
                    level.setBlock(new BlockPos(iX + dx, y, iZ + dz), boilingWater.defaultBlockState(), 2);
                }
                level.setBlock(new BlockPos(iX + dx, 95, iZ + dz), slate.defaultBlockState(), 2);
                for (int y = 102; y <= 122; y++) {
                    level.setBlock(new BlockPos(iX + dx, y, iZ + dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        DarkForestLakeIsletFeature islet = new DarkForestLakeIsletFeature(NoneFeatureConfiguration.CODEC);
        helper.assertTrue(islet.place(new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(999L), new BlockPos(iX, 101, iZ), NoneFeatureConfiguration.INSTANCE
        )), "DarkForestLakeIsletFeature must place cleanly in 6-deep Y=101 bay with 4-block shore clearance");
        int isletBlocks = 0;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (!level.getBlockState(new BlockPos(iX + dx, 102, iZ + dz)).isAir()
                        && !level.getBlockState(new BlockPos(iX + dx, 102, iZ + dz)).is(duskPad)
                        && !level.getBlockState(new BlockPos(iX + dx, 102, iZ + dz)).is(emberPad)) {
                    isletBlocks++;
                }
            }
        }
        helper.assertTrue(isletBlocks >= 12, "Lake islet must build solid island mound above Y=101 waterline, got " + isletBlocks);
    }

    private static void testValidationAbortsAndExtraLargeSanctuary(GameTestHelper helper, ServerLevel level) {
        // Load a 5x5 chunk region around chunk (32, 32) -> center (520, 106, 520)
        int chunkCenterX = 32 * 16 + 8;
        int chunkCenterZ = 32 * 16 + 8;
        for (int cx = 30; cx <= 34; cx++) {
            for (int cz = 30; cz <= 34; cz++) {
                level.getChunk(cx, cz);
            }
        }

        Block slate = Krasyrum.BLOCKMAP.get("volcanic_slate").get();
        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        Block loam = Krasyrum.BLOCKMAP.get("crimson_forest_loam").get();

        // Build solid Dark Forest plateau at Y=92..106 with a 4-block uphill rise on the north side (dz <= -17)
        for (int dx = -32; dx <= 32; dx++) {
            for (int dz = -32; dz <= 32; dz++) {
                int topY = (dz <= -17) ? 110 : 106;
                for (int y = 92; y < topY; y++) {
                    level.setBlock(new BlockPos(chunkCenterX + dx, y, chunkCenterZ + dz), slate.defaultBlockState(), 2);
                }
                level.setBlock(new BlockPos(chunkCenterX + dx, topY, chunkCenterZ + dz),
                        ((dx + dz) & 2) == 0 ? overgrown.defaultBlockState() : loam.defaultBlockState(), 2);
                for (int y = topY + 1; y <= 136; y++) {
                    level.setBlock(new BlockPos(chunkCenterX + dx, y, chunkCenterZ + dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }

        WeepingLanternGladeFeature feature = new WeepingLanternGladeFeature(NoneFeatureConfiguration.CODEC);

        // Edge case 1: Wrong biome (minecraft:plains) must abort cleanly
        FeaturePlaceContext<NoneFeatureConfiguration> wrongBiomeCtx = new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(12345L), new BlockPos(chunkCenterX - 3, 106, chunkCenterZ + 4),
                NoneFeatureConfiguration.INSTANCE
        );
        helper.assertTrue(!feature.place(wrongBiomeCtx), "Glade must abort outside krasyrum_dark_forest");

        // Set biome to krasyrum:krasyrum_dark_forest across the test arena in <32768-block quadrants
        Holder<Biome> darkForest = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(ResourceKey.create(
                Registries.BIOME, Identifier.fromNamespaceAndPath(Krasyrum.MODID, "krasyrum_dark_forest")
        ));
        for (int qx = -32; qx < 32; qx += 32) {
            for (int qz = -32; qz < 32; qz += 32) {
                var res = FillBiomeCommand.fill(
                        level,
                        new BlockPos(chunkCenterX + qx, 102, chunkCenterZ + qz),
                        new BlockPos(chunkCenterX + qx + 31, 126, chunkCenterZ + qz + 31),
                        darkForest
                );
                helper.assertTrue(res.left().isPresent(), "FillBiomeCommand must succeed for test quadrant");
            }
        }

        // Find a deterministic seed that rolls EXTRA_LARGE so we test both abort paths and full sanctuary generation
        long xlSeed = 0L;
        for (long s = 1; s < 1000; s++) {
            if (WeepingLanternGladeFeature.GladeTier.roll(RandomSource.create(s)) == WeepingLanternGladeFeature.GladeTier.EXTRA_LARGE) {
                xlSeed = s;
                break;
            }
        }
        helper.assertTrue(xlSeed != 0L, "Must find an EXTRA_LARGE seed");

        // Edge case 2: Low cavern ceiling blocking headroom (stone ceiling at Y=113..118) must abort
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int y = 113; y <= 118; y++) {
                    level.setBlock(new BlockPos(chunkCenterX + dx, y, chunkCenterZ + dz), slate.defaultBlockState(), 2);
                }
            }
        }
        FeaturePlaceContext<NoneFeatureConfiguration> ceilingAbortCtx = new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(xlSeed), new BlockPos(chunkCenterX - 5, 106, chunkCenterZ + 6),
                NoneFeatureConfiguration.INSTANCE
        );
        helper.assertTrue(!feature.place(ceilingAbortCtx), "Glade must abort when cavern ceiling blocks headroom");
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int y = 113; y <= 118; y++) {
                    level.setBlock(new BlockPos(chunkCenterX + dx, y, chunkCenterZ + dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }

        // Edge case 3: Cavern drop-off (hollow air below basin floor at Y=102) must abort
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                level.setBlock(new BlockPos(chunkCenterX + dx, 102, chunkCenterZ + dz), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        FeaturePlaceContext<NoneFeatureConfiguration> dropoffAbortCtx = new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(xlSeed), new BlockPos(chunkCenterX - 5, 106, chunkCenterZ + 6),
                NoneFeatureConfiguration.INSTANCE
        );
        helper.assertTrue(!feature.place(dropoffAbortCtx), "Glade must abort when cavern drop-off exists below basin");
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                level.setBlock(new BlockPos(chunkCenterX + dx, 102, chunkCenterZ + dz), slate.defaultBlockState(), 2);
            }
        }

        // Pass an off-center origin inside chunk (32, 32) to verify chunk-center snapping
        FeaturePlaceContext<NoneFeatureConfiguration> xlCtx = new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(xlSeed), new BlockPos(chunkCenterX - 5, 106, chunkCenterZ + 6),
                NoneFeatureConfiguration.INSTANCE
        );
        helper.assertTrue(feature.place(xlCtx), "Extra Large Elder Mirror Sanctuary must place cleanly on valid terrain");

        // Inspect generated sanctuary across [-28..+28, Y=96..132]
        Block duskPad = Krasyrum.BLOCKMAP.get("dusk_lily_pad").get();
        Block emberPad = Krasyrum.BLOCKMAP.get("ember_lily_pad").get();
        Block vineHead = Krasyrum.BLOCKMAP.get("crimson_lantern_vine").get();
        Block vineBody = Krasyrum.BLOCKMAP.get("crimson_lantern_vine_plant").get();
        Block shelf = Krasyrum.BLOCKMAP.get("bark_shelf_fungus").get();
        Block leaves = Krasyrum.BLOCKMAP.get("darkwood_leaves").get();

        int waterCount = 0;
        int duskPadCount = 0;
        int emberPadCount = 0;
        int vineCount = 0;
        int shelfCount = 0;
        int leafCount = 0;
        int islandSolidCount = 0;

        for (int dx = -26; dx <= 26; dx++) {
            for (int dz = -26; dz <= 26; dz++) {
                for (int y = 98; y <= 132; y++) {
                    BlockPos p = new BlockPos(chunkCenterX + dx, y, chunkCenterZ + dz);
                    BlockState st = level.getBlockState(p);
                    if (st.is(Blocks.WATER)) {
                        waterCount++;
                        // Verify basin containment at waterY=105 (below uphill waterfall) and 3x3 chunk bounds
                        if (y <= 105) {
                            helper.assertTrue(dx >= -22 && dx <= 22 && dz >= -22 && dz <= 22,
                                    "Pond water at offset (" + dx + "," + dz + ") must stay inside 3x3 chunk bounds");
                            for (Direction d : Direction.Plane.HORIZONTAL) {
                                BlockState adj = level.getBlockState(p.relative(d));
                                helper.assertTrue(!adj.isAir(), "Pond water at " + p + " must not touch open air horizontally");
                            }
                            helper.assertTrue(!level.getBlockState(p.below()).isAir(), "Pond water at " + p + " must not leak downward");
                        }
                    } else if (st.is(duskPad)) {
                        duskPadCount++;
                        helper.assertTrue(level.getBlockState(p.below()).is(Blocks.WATER), "dusk_lily_pad must sit on water");
                    } else if (st.is(emberPad)) {
                        emberPadCount++;
                        helper.assertTrue(level.getBlockState(p.below()).is(Blocks.WATER), "ember_lily_pad must sit on water");
                    } else if (st.is(vineHead) || st.is(vineBody)) {
                        vineCount++;
                        BlockState above = level.getBlockState(p.above());
                        helper.assertTrue(above.is(vineBody) || above.is(BlockTags.LEAVES) || above.is(BlockTags.LOGS),
                                "Lantern vine at " + p + " must have valid support above");
                    } else if (st.is(shelf)) {
                        shelfCount++;
                    } else if (st.is(leaves)) {
                        leafCount++;
                        helper.assertTrue(st.getValue(LeavesBlock.DISTANCE) <= 6, "Leaves must have DISTANCE <= 6");
                    }
                }
                if (dx * dx + dz * dz <= 16) {
                    if (!level.getBlockState(new BlockPos(chunkCenterX + dx, 106, chunkCenterZ + dz)).is(Blocks.WATER)) {
                        islandSolidCount++;
                    }
                }
            }
        }

        helper.assertTrue(waterCount >= 300, "Extra Large lake should have wide mirror water, got " + waterCount);
        helper.assertTrue(islandSolidCount >= 16, "Extra Large must generate central sanctuary island, got " + islandSolidCount);
        helper.assertTrue(duskPadCount > 0 && emberPadCount > 0, "Lily clusters must place both dusk_lily_pad and ember_lily_pad");
        helper.assertTrue(vineCount > 0, "Glade must hang crimson_lantern_vine strands");
        helper.assertTrue(shelfCount > 0, "Glade must attach bark_shelf_fungus");
        helper.assertTrue(leafCount > 0, "Glade must generate darkwood_leaves canopies");

        // Verify walk-through hollow inside the 3x3 Elder Tree at center (dx=0, dz=0, y=108..110)
        helper.assertTrue(level.isEmptyBlock(new BlockPos(chunkCenterX, 109, chunkCenterZ)),
                "Hollow Elder Tree interior must stay open walk-through air");

        // Verify regular DarkwoodTreeFeature / DarkForestUndergrowthFeature / DarkFungusFeature stay out of the glade
        DarkwoodTreeFeature normalTree = new DarkwoodTreeFeature(NoneFeatureConfiguration.CODEC);
        FeaturePlaceContext<NoneFeatureConfiguration> innerTreeCtx = new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(99L), new BlockPos(chunkCenterX + 1, 108, chunkCenterZ + 1),
                NoneFeatureConfiguration.INSTANCE
        );
        helper.assertTrue(!normalTree.place(innerTreeCtx), "Normal DarkwoodTreeFeature must not spawn inside glade/island");

        DarkForestUndergrowthFeature undergrowth = new DarkForestUndergrowthFeature(NoneFeatureConfiguration.CODEC);
        helper.assertTrue(!undergrowth.place(innerTreeCtx), "DarkForestUndergrowthFeature must not clutter sanctuary island");

        DarkFungusFeature darkFungus = new DarkFungusFeature(NoneFeatureConfiguration.CODEC);
        helper.assertTrue(!darkFungus.place(innerTreeCtx), "DarkFungusFeature must not spawn inside sanctuary island");

        DarkForestFloorPatchFeature floorPatch = new DarkForestFloorPatchFeature(NoneFeatureConfiguration.CODEC);
        helper.assertTrue(!floorPatch.place(innerTreeCtx), "DarkForestFloorPatchFeature must not stomp on sanctuary island");
        BlockPos apronPos = null;
        for (int dx = -24; dx <= 24 && apronPos == null; dx++) {
            for (int dz = -24; dz <= 24 && apronPos == null; dz++) {
                BlockPos g = DarkForestHelper.findForestGround(level, chunkCenterX + dx, 106, chunkCenterZ + dz, 3);
                if (g != null && g.getY() <= 107 && DarkForestHelper.hasNearbyWater(level, g, 5)
                        && DarkForestHelper.canReplaceFloorWithLoam(level.getBlockState(g))) {
                    apronPos = g;
                }
            }
        }
        helper.assertTrue(apronPos != null, "Must locate dry glade apron ground near water for floor-patch guard test");
        helper.assertTrue(!floorPatch.place(new FeaturePlaceContext<>(
                Optional.empty(), level, level.getChunkSource().getGenerator(),
                RandomSource.create(99L), apronPos, NoneFeatureConfiguration.INSTANCE
        )), "DarkForestFloorPatchFeature must not stomp on glade apron near water");

        // Let scheduled water ticks cascade down the uphill feeder waterfall for 25 ticks and verify strict containment
        helper.runAfterDelay(25, () -> {
            int waterfallBlocks = 0;
            for (int dx = -26; dx <= 26; dx++) {
                for (int dz = -26; dz <= 26; dz++) {
                    for (int y = 106; y <= 112; y++) {
                        BlockPos wp = new BlockPos(chunkCenterX + dx, y, chunkCenterZ + dz);
                        if (level.getBlockState(wp).is(Blocks.WATER)) {
                            waterfallBlocks++;
                            helper.assertTrue(!level.getBlockState(wp.below()).isAir(),
                                    "Waterfall water at " + wp + " must stay supported above slate/water (no mid-air leak)");
                            if (y > 106) {
                                for (Direction d : Direction.Plane.HORIZONTAL) {
                                    BlockPos side = wp.relative(d);
                                    BlockState adj = level.getBlockState(side);
                                    // Adjacent air is only legal when stepping down inside the curbed spillway above solid slate/water
                                    if (adj.isAir()) {
                                        helper.assertTrue(!level.getBlockState(side.below()).isAir(),
                                                "Waterfall at " + wp + " leaked into open air at " + side);
                                    }
                                }
                            }
                        }
                    }
                }
            }
            helper.assertTrue(waterfallBlocks >= 4,
                    "Extra Large uphill waterfall must actively flow down spillway after 25 ticks, got " + waterfallBlocks);
            helper.succeed();
        });
    }
}
