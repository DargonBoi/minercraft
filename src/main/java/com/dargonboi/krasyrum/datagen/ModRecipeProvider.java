package com.dargonboi.krasyrum.datagen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBuildingBlocks;
import com.dargonboi.krasyrum.block.ModBuildingBlocks.StoneSet;
import com.dargonboi.krasyrum.block.ModBuildingBlocks.WoodSet;
import com.dargonboi.krasyrum.item.ModFoods;
import com.dargonboi.krasyrum.item.ModIngots;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.recipes.SingleItemRecipeBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

import java.util.concurrent.CompletableFuture;

public class ModRecipeProvider extends RecipeProvider {

    protected ModRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    public static class Runner extends RecipeProvider.Runner {
        public Runner(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> registries) {
            super(packOutput, registries);
        }

        @Override
        protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
            return new ModRecipeProvider(registries, output);
        }

        @Override
        public String getName() {
            return "Krasyrum Recipes";
        }
    }

    private static Block blk(String id) {
        return Krasyrum.BLOCKMAP.get(id).get();
    }

    private static Item itm(String id) {
        return Krasyrum.ITEMMAP.get(id).get();
    }

    private static Item tool(String id) {
        return Krasyrum.TOOLMAP.get(id).get();
    }

    private static Item armor(String id) {
        return Krasyrum.ARMORMAP.get(id).get();
    }

    @Override
    protected void buildRecipes() {
        // 1. Wood & Fungal Families
        for (WoodSet w : ModBuildingBlocks.WOOD_SETS) {
            TagKey<Item> logTag = switch (w.family()) {
                case "darkwood" -> ModItemTagsProvider.DARKWOOD_LOGS;
                case "calcified" -> ModItemTagsProvider.CALCIFIED_LOGS;
                default -> ModItemTagsProvider.FUNGAL_STEMS;
            };
            ItemLike planks = w.planks().get();

            shapeless(RecipeCategory.BUILDING_BLOCKS, planks, 4)
                    .requires(logTag)
                    .unlockedBy("has_logs", has(logTag))
                    .save(this.output);

            shaped(RecipeCategory.BUILDING_BLOCKS, w.wood().get(), 3)
                    .pattern("##")
                    .pattern("##")
                    .define('#', w.log().get())
                    .unlockedBy("has_log", has(w.log().get()))
                    .save(this.output);

            shaped(RecipeCategory.BUILDING_BLOCKS, w.strippedWood().get(), 3)
                    .pattern("##")
                    .pattern("##")
                    .define('#', w.strippedLog().get())
                    .unlockedBy("has_stripped_log", has(w.strippedLog().get()))
                    .save(this.output);

            stairsRecipe(w.stairs().get(), planks);
            slabRecipe(w.slab().get(), planks);

            shaped(RecipeCategory.DECORATIONS, w.fence().get(), 3)
                    .pattern("#S#")
                    .pattern("#S#")
                    .define('#', planks)
                    .define('S', Items.STICK)
                    .unlockedBy("has_planks", has(planks))
                    .save(this.output);

            shaped(RecipeCategory.REDSTONE, w.fenceGate().get(), 1)
                    .pattern("S#S")
                    .pattern("S#S")
                    .define('#', planks)
                    .define('S', Items.STICK)
                    .unlockedBy("has_planks", has(planks))
                    .save(this.output);

            shaped(RecipeCategory.REDSTONE, w.door().get(), 3)
                    .pattern("##")
                    .pattern("##")
                    .pattern("##")
                    .define('#', planks)
                    .unlockedBy("has_planks", has(planks))
                    .save(this.output);

            shaped(RecipeCategory.REDSTONE, w.trapdoor().get(), 2)
                    .pattern("###")
                    .pattern("###")
                    .define('#', planks)
                    .unlockedBy("has_planks", has(planks))
                    .save(this.output);

            shapeless(RecipeCategory.REDSTONE, w.button().get(), 1)
                    .requires(planks)
                    .unlockedBy("has_planks", has(planks))
                    .save(this.output);

            shaped(RecipeCategory.REDSTONE, w.pressurePlate().get(), 1)
                    .pattern("##")
                    .define('#', planks)
                    .unlockedBy("has_planks", has(planks))
                    .save(this.output);
        }

        // 2. Stone & Mineral Masonry Families (+ Stonecutting!)
        for (StoneSet s : ModBuildingBlocks.STONE_SETS) {
            Block base = s.base().get();
            Block polished = s.polished().get();
            Block bricks = s.bricks().get();

            // Base stairs/slab/wall
            stoneStairsSlabWall(base, s.baseStairs().get(), s.baseSlab().get(), s.baseWall().get());

            // Cobble (reibedite)
            if (s.cobble() != null && s.cobbleStairs() != null) {
                Block cobble = s.cobble().get();
                stoneStairsSlabWall(cobble, s.cobbleStairs().get(), s.cobbleSlab().get(), s.cobbleWall().get());
                smelt(cobble, base, 0.1F, 200, "krasyrum:krasyrum_stone_from_cobble_smelting", CookingBookCategory.BLOCKS);
                stonecut(base, cobble, 1);
            }

            // Polished (2x2 from base + stonecutting)
            twoByTwo(polished, base, 4);
            stonecut(polished, base, 1);
            stoneStairsSlabWall(polished, s.polishedStairs().get(), s.polishedSlab().get(), s.polishedWall().get());
            stonecutterStairsSlabWall(base, s.polishedStairs().get(), s.polishedSlab().get(), s.polishedWall().get());

            // Bricks (2x2 from polished + stonecutting from base & polished)
            twoByTwo(bricks, polished, 4);
            stonecut(bricks, polished, 1);
            stonecut(bricks, base, 1);
            stoneStairsSlabWall(bricks, s.brickStairs().get(), s.brickSlab().get(), s.brickWall().get());
            stonecutterStairsSlabWall(polished, s.brickStairs().get(), s.brickSlab().get(), s.brickWall().get());
            stonecutterStairsSlabWall(base, s.brickStairs().get(), s.brickSlab().get(), s.brickWall().get());

            // Chiseled (2 brick slabs stacked + stonecutting)
            shaped(RecipeCategory.BUILDING_BLOCKS, s.chiseled().get(), 1)
                    .pattern("#")
                    .pattern("#")
                    .define('#', s.brickSlab().get())
                    .unlockedBy("has_brick_slab", has(s.brickSlab().get()))
                    .save(this.output);
            stonecut(s.chiseled().get(), bricks, 1);
            stonecut(s.chiseled().get(), polished, 1);
            stonecut(s.chiseled().get(), base, 1);

            // Pillar (2 polished stacked -> 2 pillar + stonecutting)
            if (s.pillar() != null) {
                shaped(RecipeCategory.BUILDING_BLOCKS, s.pillar().get(), 2)
                        .pattern("#")
                        .pattern("#")
                        .define('#', polished)
                        .unlockedBy("has_polished", has(polished))
                        .save(this.output);
                stonecut(s.pillar().get(), polished, 1);
                stonecut(s.pillar().get(), base, 1);
            }

            // Cracked bricks (smelting)
            if (s.crackedBricks() != null) {
                smelt(bricks, s.crackedBricks().get(), 0.1F, 200, Krasyrum.MODID + ":cracked_" + s.family() + "_bricks_smelting", CookingBookCategory.BLOCKS);
            }
        }

        // 3. Thermal Ice High-Pressure Tiers & Masonry
        Block thermalIce = blk("thermal_ice");
        Block packedThermalIce = blk("packed_thermal_ice");
        Block pressurizedThermalIce = blk("pressurized_thermal_ice");
        shaped(RecipeCategory.BUILDING_BLOCKS, packedThermalIce, 1)
                .pattern("###")
                .pattern("###")
                .pattern("###")
                .define('#', thermalIce)
                .unlockedBy("has_thermal_ice", has(thermalIce))
                .save(this.output);
        shaped(RecipeCategory.BUILDING_BLOCKS, pressurizedThermalIce, 1)
                .pattern("###")
                .pattern("###")
                .pattern("###")
                .define('#', packedThermalIce)
                .unlockedBy("has_packed_thermal_ice", has(packedThermalIce))
                .save(this.output);
        Block iceBricks = ModBuildingBlocks.THERMAL_ICE_BRICKS.get();
        twoByTwo(iceBricks, thermalIce, 4);
        stonecut(iceBricks, thermalIce, 1);
        stoneStairsSlabWall(iceBricks,
                ModBuildingBlocks.THERMAL_ICE_BRICK_STAIRS.get(),
                ModBuildingBlocks.THERMAL_ICE_BRICK_SLAB.get(),
                ModBuildingBlocks.THERMAL_ICE_BRICK_WALL.get());
        stonecutterStairsSlabWall(thermalIce,
                ModBuildingBlocks.THERMAL_ICE_BRICK_STAIRS.get(),
                ModBuildingBlocks.THERMAL_ICE_BRICK_SLAB.get(),
                ModBuildingBlocks.THERMAL_ICE_BRICK_WALL.get());
        shaped(RecipeCategory.BUILDING_BLOCKS, ModBuildingBlocks.CHISELED_THERMAL_ICE.get(), 1)
                .pattern("#")
                .pattern("#")
                .define('#', ModBuildingBlocks.THERMAL_ICE_BRICK_SLAB.get())
                .unlockedBy("has_ice_brick_slab", has(ModBuildingBlocks.THERMAL_ICE_BRICK_SLAB.get()))
                .save(this.output);
        stonecut(ModBuildingBlocks.CHISELED_THERMAL_ICE.get(), iceBricks, 1);
        stonecut(ModBuildingBlocks.CHISELED_THERMAL_ICE.get(), thermalIce, 1);

        // 4. Ground Covers
        twoByTwo(ModBuildingBlocks.PACKED_MYCELIAL_PEAT.get(), blk("mycelial_peat"), 4);
        shaped(RecipeCategory.DECORATIONS, ModBuildingBlocks.STEAM_MOSS_CARPET.get(), 3)
                .pattern("##")
                .define('#', blk("steam_moss"))
                .unlockedBy("has_steam_moss", has(blk("steam_moss")))
                .save(this.output);

        // 5. One-Way Crystal Blocks (4 shards -> 1 block, matching vanilla Amethyst)
        twoByTwo(blk("selenite_block"), ModIngots.SELENITE_SHARD.get(), 1);
        twoByTwo(blk("prismatic_crystal_block"), ModIngots.PRISMATIC_SHARD.get(), 1);

        // 6. Craftable Survival Light Sources
        shaped(RecipeCategory.DECORATIONS, ModBuildingBlocks.EMBER_TORCH.get(), 4)
                .pattern("C")
                .pattern("S")
                .define('C', blk("crimson_lantern_vine"))
                .define('S', Items.STICK)
                .unlockedBy("has_crimson_lantern_vine", has(blk("crimson_lantern_vine")))
                .save(this.output);

        shaped(RecipeCategory.DECORATIONS, ModBuildingBlocks.EMBER_LANTERN.get(), 1)
                .pattern("NNN")
                .pattern("NTN")
                .pattern("NNN")
                .define('N', Items.IRON_NUGGET)
                .define('T', ModBuildingBlocks.EMBER_TORCH.get())
                .unlockedBy("has_ember_torch", has(ModBuildingBlocks.EMBER_TORCH.get()))
                .save(this.output);

        shaped(RecipeCategory.DECORATIONS, ModBuildingBlocks.SPORE_LANTERN.get(), 1)
                .pattern("NNN")
                .pattern("NSN")
                .pattern("NNN")
                .define('N', Items.IRON_NUGGET)
                .define('S', blk("luminous_spore_pod"))
                .unlockedBy("has_luminous_spore_pod", has(blk("luminous_spore_pod")))
                .save(this.output);

        shaped(RecipeCategory.BUILDING_BLOCKS, ModBuildingBlocks.PRISMATIC_CRYSTAL_LAMP.get(), 1)
                .pattern(" S ")
                .pattern("SGS")
                .pattern(" S ")
                .define('S', ModIngots.PRISMATIC_SHARD.get())
                .define('G', blk("luminous_gills"))
                .unlockedBy("has_prismatic_shard", has(ModIngots.PRISMATIC_SHARD.get()))
                .save(this.output);

        shaped(RecipeCategory.BUILDING_BLOCKS, ModBuildingBlocks.SELENITE_LAMP.get(), 1)
                .pattern(" S ")
                .pattern("SGS")
                .pattern(" S ")
                .define('S', ModIngots.SELENITE_SHARD.get())
                .define('G', blk("luminous_gills"))
                .unlockedBy("has_selenite_shard", has(ModIngots.SELENITE_SHARD.get()))
                .save(this.output);

        // 7. Survival Foods (mushroom_skewer smelting also enables Boiling Water cooking!)
        shapeless(RecipeCategory.FOOD, ModFoods.MUSHROOM_SKEWER.get(), 1)
                .requires(Items.STICK)
                .requires(blk("red_krasyrum_mushroom"))
                .requires(blk("orange_krasyrum_mushroom"))
                .requires(blk("teal_mushroom"))
                .unlockedBy("has_red_krasyrum_mushroom", has(blk("red_krasyrum_mushroom")))
                .save(this.output);

        smelt(ModFoods.MUSHROOM_SKEWER.get(), ModFoods.CHARRED_MUSHROOM_SKEWER.get(), 0.35F, 200, Krasyrum.MODID + ":charred_mushroom_skewer_smelting", CookingBookCategory.FOOD);
        SimpleCookingRecipeBuilder.smoking(Ingredient.of(ModFoods.MUSHROOM_SKEWER.get()), RecipeCategory.FOOD, ModFoods.CHARRED_MUSHROOM_SKEWER.get(), 0.35F, 100)
                .unlockedBy("has_mushroom_skewer", has(ModFoods.MUSHROOM_SKEWER.get()))
                .save(this.output, Krasyrum.MODID + ":charred_mushroom_skewer_smoking");
        SimpleCookingRecipeBuilder.campfireCooking(Ingredient.of(ModFoods.MUSHROOM_SKEWER.get()), RecipeCategory.FOOD, ModFoods.CHARRED_MUSHROOM_SKEWER.get(), 0.35F, 600)
                .unlockedBy("has_mushroom_skewer", has(ModFoods.MUSHROOM_SKEWER.get()))
                .save(this.output, Krasyrum.MODID + ":charred_mushroom_skewer_campfire");

        shapeless(RecipeCategory.FOOD, ModFoods.SPOREFEN_MEDLEY_STEW.get(), 1)
                .requires(Items.BOWL)
                .requires(blk("red_krasyrum_mushroom"))
                .requires(blk("orange_krasyrum_mushroom"))
                .requires(blk("teal_mushroom"))
                .unlockedBy("has_teal_mushroom", has(blk("teal_mushroom")))
                .save(this.output);

        shapeless(RecipeCategory.FOOD, ModFoods.GLOWING_FUNGAL_BROTH.get(), 1)
                .requires(Items.BOWL)
                .requires(blk("dusk_cap"))
                .requires(blk("teal_mushroom"))
                .requires(blk("luminous_spore_pod"))
                .unlockedBy("has_luminous_spore_pod", has(blk("luminous_spore_pod")))
                .save(this.output);

        // 8. Darkwood Handle + Kyranium Chestplate + Replaced Rare Tool Recipes
        Item darkwoodPlanks = Krasyrum.BLOCKMAP.get("darkwood_planks").get().asItem();
        Item darkwoodHandle = ModIngots.DARKWOOD_HANDLE.get();
        shaped(RecipeCategory.MISC, darkwoodHandle, 4)
                .pattern("#")
                .pattern("#")
                .define('#', darkwoodPlanks)
                .unlockedBy("has_darkwood_planks", has(darkwoodPlanks))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, armor("kyranium_chestplate"), 1)
                .pattern("# #")
                .pattern("###")
                .pattern("###")
                .define('#', itm("kyranium_ingot"))
                .unlockedBy("has_kyranium_ingot", has(itm("kyranium_ingot")))
                .save(this.output);

        // Blue Nanitarium tools (using darkwood_handle; pickaxe keeps block center)
        rareToolSet("blue_nanitarium", itm("blue_nanitarium_ingot"), blk("blue_nanitarium_block"), darkwoodHandle);
        // Red Nanitarium tools (using darkwood_handle; pickaxe keeps block center)
        rareToolSet("red_nanitarium", itm("red_nanitarium_ingot"), blk("red_nanitarium_block"), darkwoodHandle);
        // Veranium tools (using darkwood_handle; standard pickaxe head)
        rareToolSet("veranium", itm("veranium_ingot"), null, darkwoodHandle);

        // 9. Checkpoint A2: Titanium base ore smelting/blasting + crushed_titanium blasting
        for (String tiOre : new String[]{"titanium_ore", "deepslate_titanium_ore"}) {
            smelt(blk(tiOre), itm("titanium_ingot"), 0.7F, 200, Krasyrum.MODID + ":" + tiOre + "_smelting", CookingBookCategory.MISC);
            blast(blk(tiOre), itm("titanium_ingot"), 0.7F, 100, Krasyrum.MODID + ":" + tiOre + "_blasting", CookingBookCategory.MISC);
        }
        blast(itm("crushed_titanium"), itm("titanium_ingot"), 0.7F, 100, Krasyrum.MODID + ":crushed_titanium_blasting", CookingBookCategory.MISC);

        // 10. Tungsten & Therium 9<->1 storage blocks (NO direct raw/ore smelting or blasting!)
        storageBlockPair("tungsten_ingot", "tungsten_block");
        storageBlockPair("raw_tungsten", "raw_tungsten_block");
        storageBlockPair("therium_ingot", "therium_block");
        storageBlockPair("raw_therium", "raw_therium_block");

        // 11. Kyranium Handle (darkwood_handle + refined_obsidian_ingot + tungsten_ingot)
        shaped(RecipeCategory.MISC, itm("kyranium_handle"), 1)
                .pattern("T")
                .pattern("O")
                .pattern("H")
                .define('T', itm("tungsten_ingot"))
                .define('O', itm("refined_obsidian_ingot"))
                .define('H', darkwoodHandle)
                .unlockedBy("has_tungsten_ingot", has(itm("tungsten_ingot")))
                .save(this.output);

        // 12. Checkpoint A3: Armor Trim Smithing Templates (duplication + temporary Survival discovery recipes)
        trimTemplateRecipes(
                ModIngots.CALDERA_ARMOR_TRIM_SMITHING_TEMPLATE.get(),
                blk("volcanic_slate"),
                ModIngots.SELENITE_SHARD.get(),
                "caldera_armor_trim"
        );
        trimTemplateRecipes(
                ModIngots.RIFT_ARMOR_TRIM_SMITHING_TEMPLATE.get(),
                blk("mirror_slate"),
                ModIngots.PRISMATIC_SHARD.get(),
                "rift_armor_trim"
        );

        trimSmithing(
                ModIngots.CALDERA_ARMOR_TRIM_SMITHING_TEMPLATE.get(),
                ModTrimDataProvider.CALDERA,
                ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(Krasyrum.MODID, "caldera_armor_trim_smithing"))
        );
        trimSmithing(
                ModIngots.RIFT_ARMOR_TRIM_SMITHING_TEMPLATE.get(),
                ModTrimDataProvider.RIFT,
                ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(Krasyrum.MODID, "rift_armor_trim_smithing"))
        );

        // 13. Checkpoint B2: Tungsten Bootstrap (Blast Furnace ONLY, 240 ticks) + Tungsten Crucible recipe
        blast(itm("purified_tungsten"), itm("tungsten_ingot"), 2.0F, 240,
                Krasyrum.MODID + ":tungsten_ingot_from_purified_blasting", CookingBookCategory.MISC);

        shaped(RecipeCategory.DECORATIONS, blk("tungsten_crucible"), 1)
                .pattern("T T")
                .pattern("TOT")
                .pattern("VVV")
                .define('T', itm("tungsten_ingot"))
                .define('O', itm("refined_obsidian_ingot"))
                .define('V', blk("volcanic_slate"))
                .unlockedBy("has_tungsten_ingot", has(itm("tungsten_ingot")))
                .save(this.output);

        // 14. Checkpoint B3: Native Krasyrum Charms
        shaped(RecipeCategory.MISC, ModIngots.BLUE_NANITARIUM_BAND.get(), 1)
                .pattern("ISI")
                .pattern("L L")
                .pattern(" I ")
                .define('I', Items.IRON_INGOT)
                .define('S', ModIngots.BLUE_NANITARIUM_SHARD.get())
                .define('L', Items.LEATHER)
                .unlockedBy("has_blue_nanitarium_shard", has(ModIngots.BLUE_NANITARIUM_SHARD.get()))
                .save(this.output);

        shaped(RecipeCategory.MISC, ModIngots.RED_NANITARIUM_SIGIL.get(), 1)
                .pattern("GTG")
                .pattern("GSG")
                .pattern(" G ")
                .define('G', Items.GOLD_INGOT)
                .define('T', Items.STRING)
                .define('S', ModIngots.RED_NANITARIUM_SHARD.get())
                .unlockedBy("has_red_nanitarium_shard", has(ModIngots.RED_NANITARIUM_SHARD.get()))
                .save(this.output);

        shaped(RecipeCategory.MISC, ModIngots.VERANIUM_SPARK_CHARM.get(), 1)
                .pattern(" C ")
                .pattern("QSQ")
                .pattern("CQC")
                .define('C', Items.COPPER_INGOT)
                .define('Q', Items.QUARTZ)
                .define('S', ModIngots.VERANIUM_SHARD.get())
                .unlockedBy("has_veranium_shard", has(ModIngots.VERANIUM_SHARD.get()))
                .save(this.output);

        shaped(RecipeCategory.MISC, ModIngots.THERIUM_CONDUIT.get(), 1)
                .pattern(" A ")
                .pattern("LSL")
                .pattern("ALA")
                .define('A', Items.AMETHYST_SHARD)
                .define('L', Items.LAPIS_LAZULI)
                .define('S', ModIngots.THERIUM_SHARD.get())
                .unlockedBy("has_therium_shard", has(ModIngots.THERIUM_SHARD.get()))
                .save(this.output);

        shaped(RecipeCategory.MISC, ModIngots.TUNGSTEN_BALLAST.get(), 1)
                .pattern(" H ")
                .pattern("TVT")
                .pattern("TTT")
                .define('H', Items.IRON_CHAIN)
                .define('T', itm("tungsten_ingot"))
                .define('V', blk("volcanic_slate"))
                .unlockedBy("has_tungsten_ingot", has(itm("tungsten_ingot")))
                .save(this.output);

        // 15. Checkpoint B4: Krasyrum Portal Frame & Reusable Portal Core
        shaped(RecipeCategory.BUILDING_BLOCKS, blk("krasyrum_portal_frame"), 4)
                .pattern("ROR")
                .pattern("OEO")
                .pattern("ROR")
                .define('R', itm("refined_obsidian_ingot"))
                .define('O', Items.CRYING_OBSIDIAN)
                .define('E', Items.ENDER_PEARL)
                .unlockedBy("has_refined_obsidian_ingot", has(itm("refined_obsidian_ingot")))
                .save(this.output);

        shaped(RecipeCategory.TOOLS, ModIngots.KRASYRUM_PORTAL_CORE.get(), 1)
                .pattern("BOR")
                .pattern("ONO")
                .pattern("VOT")
                .define('B', ModIngots.BLUE_NANITARIUM_SHARD.get())
                .define('R', ModIngots.RED_NANITARIUM_SHARD.get())
                .define('V', ModIngots.VERANIUM_SHARD.get())
                .define('T', ModIngots.THERIUM_SHARD.get())
                .define('O', itm("refined_obsidian_ingot"))
                .define('N', Items.NETHER_STAR)
                .unlockedBy("has_nether_star", has(Items.NETHER_STAR))
                .save(this.output);
    }

    private void trimTemplateRecipes(Item template, Block slate, Item shard, String name) {
        shaped(RecipeCategory.MISC, template, 2)
                .pattern("DTD")
                .pattern("DSD")
                .pattern("DDD")
                .define('D', Items.DIAMOND)
                .define('T', template)
                .define('S', slate)
                .unlockedBy("has_" + name + "_template", has(template))
                .save(this.output, Krasyrum.MODID + ":" + name + "_duplication");

        shaped(RecipeCategory.MISC, template, 1)
                .pattern("SXS")
                .pattern("XDX")
                .pattern("SXS")
                .define('S', slate)
                .define('X', shard)
                .define('D', Items.DIAMOND)
                .unlockedBy("has_" + shard.builtInRegistryHolder().key().identifier().getPath(), has(shard))
                .save(this.output, Krasyrum.MODID + ":" + name + "_discovery");
    }

    private void storageBlockPair(String itemId, String blockId) {
        Item item = itm(itemId);
        Block block = blk(blockId);
        shaped(RecipeCategory.BUILDING_BLOCKS, block, 1)
                .pattern("###")
                .pattern("###")
                .pattern("###")
                .define('#', item)
                .unlockedBy("has_" + itemId, has(item))
                .save(this.output);
        shapeless(RecipeCategory.MISC, item, 9)
                .requires(block)
                .unlockedBy("has_" + blockId, has(block))
                .save(this.output, Krasyrum.MODID + ":" + itemId + "_from_" + blockId);
    }

    private void rareToolSet(String mat, Item ingot, Block pickCenterBlock, Item handle) {
        shaped(RecipeCategory.COMBAT, tool(mat + "_sword"), 1)
                .pattern("I")
                .pattern("I")
                .pattern("H")
                .define('I', ingot)
                .define('H', handle)
                .unlockedBy("has_" + mat + "_ingot", has(ingot))
                .save(this.output);

        if (pickCenterBlock != null) {
            shaped(RecipeCategory.TOOLS, tool(mat + "_pickaxe"), 1)
                    .pattern("IBI")
                    .pattern(" H ")
                    .pattern(" H ")
                    .define('I', ingot)
                    .define('B', pickCenterBlock)
                    .define('H', handle)
                    .unlockedBy("has_" + mat + "_ingot", has(ingot))
                    .save(this.output);
        } else {
            shaped(RecipeCategory.TOOLS, tool(mat + "_pickaxe"), 1)
                    .pattern("III")
                    .pattern(" H ")
                    .pattern(" H ")
                    .define('I', ingot)
                    .define('H', handle)
                    .unlockedBy("has_" + mat + "_ingot", has(ingot))
                    .save(this.output);
        }

        shaped(RecipeCategory.TOOLS, tool(mat + "_axe"), 1)
                .pattern("II")
                .pattern("IH")
                .pattern(" H")
                .define('I', ingot)
                .define('H', handle)
                .unlockedBy("has_" + mat + "_ingot", has(ingot))
                .save(this.output);

        shaped(RecipeCategory.TOOLS, tool(mat + "_shovel"), 1)
                .pattern("I")
                .pattern("H")
                .pattern("H")
                .define('I', ingot)
                .define('H', handle)
                .unlockedBy("has_" + mat + "_ingot", has(ingot))
                .save(this.output);

        shaped(RecipeCategory.TOOLS, tool(mat + "_hoe"), 1)
                .pattern("II")
                .pattern(" H")
                .pattern(" H")
                .define('I', ingot)
                .define('H', handle)
                .unlockedBy("has_" + mat + "_ingot", has(ingot))
                .save(this.output);
    }

    private void twoByTwo(ItemLike result, ItemLike input, int count) {
        shaped(RecipeCategory.BUILDING_BLOCKS, result, count)
                .pattern("##")
                .pattern("##")
                .define('#', input)
                .unlockedBy("has_" + input.asItem().builtInRegistryHolder().key().identifier().getPath(), has(input))
                .save(this.output);
    }

    private void stairsRecipe(ItemLike stairs, ItemLike base) {
        shaped(RecipeCategory.BUILDING_BLOCKS, stairs, 4)
                .pattern("#  ")
                .pattern("## ")
                .pattern("###")
                .define('#', base)
                .unlockedBy("has_base", has(base))
                .save(this.output);
    }

    private void slabRecipe(ItemLike slab, ItemLike base) {
        shaped(RecipeCategory.BUILDING_BLOCKS, slab, 6)
                .pattern("###")
                .define('#', base)
                .unlockedBy("has_base", has(base))
                .save(this.output);
    }

    private void wallRecipe(ItemLike wall, ItemLike base) {
        shaped(RecipeCategory.BUILDING_BLOCKS, wall, 6)
                .pattern("###")
                .pattern("###")
                .define('#', base)
                .unlockedBy("has_base", has(base))
                .save(this.output);
    }

    private void stoneStairsSlabWall(Block base, Block stairs, Block slab, Block wall) {
        stairsRecipe(stairs, base);
        slabRecipe(slab, base);
        wallRecipe(wall, base);
        stonecutterStairsSlabWall(base, stairs, slab, wall);
    }

    private void stonecutterStairsSlabWall(Block base, Block stairs, Block slab, Block wall) {
        stonecut(stairs, base, 1);
        stonecut(slab, base, 2);
        stonecut(wall, base, 1);
    }

    private void stonecut(ItemLike result, ItemLike base, int count) {
        SingleItemRecipeBuilder.stonecutting(Ingredient.of(base), RecipeCategory.BUILDING_BLOCKS, result, count)
                .unlockedBy(getHasName(base), has(base))
                .save(this.output, Krasyrum.MODID + ":" + getConversionRecipeName(result, base) + "_stonecutting");
    }

    private void smelt(ItemLike input, ItemLike output, float xp, int time, String id, CookingBookCategory bookCategory) {
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(input), bookCategory == CookingBookCategory.FOOD ? RecipeCategory.FOOD : RecipeCategory.BUILDING_BLOCKS, bookCategory, output, xp, time)
                .unlockedBy("has_input", has(input))
                .save(this.output, id);
    }

    private void blast(ItemLike input, ItemLike output, float xp, int time, String id, CookingBookCategory bookCategory) {
        SimpleCookingRecipeBuilder.blasting(Ingredient.of(input), RecipeCategory.MISC, bookCategory, output, xp, time)
                .unlockedBy("has_input", has(input))
                .save(this.output, id);
    }
}
