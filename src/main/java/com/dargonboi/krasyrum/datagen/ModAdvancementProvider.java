package com.dargonboi.krasyrum.datagen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBuildingBlocks;
import com.dargonboi.krasyrum.item.ModFoods;
import com.dargonboi.krasyrum.item.ModIngots;
import com.dargonboi.krasyrum.world.dimension.ModDimensions;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.criterion.BrewedPotionTrigger;
import net.minecraft.advancements.criterion.ChangeDimensionTrigger;
import net.minecraft.advancements.criterion.InventoryChangeTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.advancements.AdvancementProvider;
import net.minecraft.data.advancements.AdvancementSubProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ItemLike;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class ModAdvancementProvider implements AdvancementSubProvider {

    public static AdvancementProvider create(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        return new AdvancementProvider(output, registries, List.of(new ModAdvancementProvider()));
    }

    /**
     * Emits biome-discovery advancements directly as JSON so hand-authored Krasyrum biome JSONs
     * under src/main/resources/data/krasyrum/worldgen/biome/ do not require duplicate RegistrySetBuilder stubs.
     */
    public static DataProvider createBiomeAdvancements(PackOutput output) {
        PackOutput.PathProvider paths = output.createRegistryElementsPathProvider(Registries.ADVANCEMENT);
        return new DataProvider() {
            @Override
            public CompletableFuture<?> run(CachedOutput cache) {
                List<CompletableFuture<?>> futures = new ArrayList<>();

                // Surface Explorer (all 7 surface biomes)
                futures.add(saveBiomeAdv(cache, paths, "surface_explorer", "krasyrum:krasyrum/root",
                        Krasyrum.BLOCKMAP.get("krasyrum_stone").get(), "goal", false,
                        List.of("krasyrum", "krasyrum_hot_spot", "krasyrum_dark_forest",
                                "alabaster_karst", "verdant_karst_spires", "sunken_sporefen", "sporewood_thicket")));

                // Cathedral Caves (any 1 of 4 primary cave biomes)
                futures.add(saveBiomeAdv(cache, paths, "into_the_cathedrals", "krasyrum:krasyrum/surface_explorer",
                        Krasyrum.BLOCKMAP.get("volcanic_slate").get(), "task", true,
                        List.of("abyssal_mycelium_grottoes", "alabaster_crystal_vaults",
                                "magma_vein_caldera", "root_bound_hollows")));

                // 4 Rare Exotic Caverns
                futures.add(saveBiomeAdv(cache, paths, "cryo_thermal_caverns", "krasyrum:krasyrum/into_the_cathedrals",
                        Krasyrum.BLOCKMAP.get("thermal_ice").get(), "goal", false,
                        List.of("cryo_thermal_caverns")));
                futures.add(saveBiomeAdv(cache, paths, "prismatic_geode_rifts", "krasyrum:krasyrum/into_the_cathedrals",
                        Krasyrum.BLOCKMAP.get("prismatic_crystal_cluster").get(), "goal", false,
                        List.of("prismatic_geode_rifts")));
                futures.add(saveBiomeAdv(cache, paths, "petrified_rib_vaults", "krasyrum:krasyrum/into_the_cathedrals",
                        Krasyrum.BLOCKMAP.get("amber_veined_slate").get(), "goal", false,
                        List.of("petrified_rib_vaults")));
                futures.add(saveBiomeAdv(cache, paths, "drowned_abyssal_aquifers", "krasyrum:krasyrum/into_the_cathedrals",
                        Krasyrum.BLOCKMAP.get("mirror_slate").get(), "goal", false,
                        List.of("drowned_abyssal_aquifers")));

                // All 8 Deep Cave Biomes Challenge
                futures.add(saveBiomeAdv(cache, paths, "deep_spelunker", "krasyrum:krasyrum/cryo_thermal_caverns",
                        ModBuildingBlocks.PRISMATIC_CRYSTAL_LAMP.get(), "challenge", false,
                        List.of("abyssal_mycelium_grottoes", "magma_vein_caldera", "root_bound_hollows",
                                "alabaster_crystal_vaults", "cryo_thermal_caverns", "prismatic_geode_rifts",
                                "drowned_abyssal_aquifers", "petrified_rib_vaults")));

                return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
            }

            @Override
            public String getName() {
                return "Krasyrum Biome Advancements";
            }
        };
    }

    private static CompletableFuture<?> saveBiomeAdv(
            CachedOutput cache,
            PackOutput.PathProvider paths,
            String name,
            String parent,
            ItemLike icon,
            String frame,
            boolean anyOf,
            List<String> biomeIds
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("parent", parent);

        JsonObject display = new JsonObject();
        JsonObject iconObj = new JsonObject();
        iconObj.addProperty("id", BuiltInRegistries.ITEM.getKey(icon.asItem()).toString());
        display.add("icon", iconObj);
        JsonObject titleObj = new JsonObject();
        titleObj.addProperty("translate", "advancement.krasyrum." + name + ".title");
        display.add("title", titleObj);
        JsonObject descObj = new JsonObject();
        descObj.addProperty("translate", "advancement.krasyrum." + name + ".description");
        display.add("description", descObj);
        display.addProperty("frame", frame);
        display.addProperty("show_toast", true);
        display.addProperty("announce_to_chat", true);
        display.addProperty("hidden", false);
        root.add("display", display);

        JsonObject criteria = new JsonObject();
        JsonArray requirements = new JsonArray();
        JsonArray orGroup = new JsonArray();
        for (String b : biomeIds) {
            JsonObject crit = new JsonObject();
            crit.addProperty("trigger", "minecraft:location");

            JsonObject location = new JsonObject();
            location.addProperty("biomes", Krasyrum.MODID + ":" + b);
            location.addProperty("dimension", ModDimensions.KRASYRUM_KEY.identifier().toString());

            JsonObject predicate = new JsonObject();
            predicate.add("location", location);

            JsonObject entityCheck = new JsonObject();
            entityCheck.addProperty("condition", "minecraft:entity_properties");
            entityCheck.addProperty("entity", "this");
            entityCheck.add("predicate", predicate);

            JsonArray playerArr = new JsonArray();
            playerArr.add(entityCheck);

            JsonObject cond = new JsonObject();
            cond.add("player", playerArr);
            crit.add("conditions", cond);
            criteria.add(b, crit);

            if (anyOf) {
                orGroup.add(b);
            } else {
                JsonArray single = new JsonArray();
                single.add(b);
                requirements.add(single);
            }
        }
        if (anyOf) {
            requirements.add(orGroup);
        }
        root.add("criteria", criteria);
        root.add("requirements", requirements);

        Path target = paths.json(Identifier.fromNamespaceAndPath(Krasyrum.MODID, "krasyrum/" + name));
        return DataProvider.saveStable(cache, root, target);
    }

    private static Component title(String key) {
        return Component.translatable("advancement.krasyrum." + key + ".title");
    }

    private static Component desc(String key) {
        return Component.translatable("advancement.krasyrum." + key + ".description");
    }

    @Override
    public void generate(HolderLookup.Provider registries, Consumer<AdvancementHolder> saver) {
        // Root: enter Krasyrum
        AdvancementHolder root = Advancement.Builder.advancement()
                .display(
                        Krasyrum.BLOCKMAP.get("travertine").get(),
                        title("root"),
                        desc("root"),
                        Identifier.fromNamespaceAndPath(Krasyrum.MODID, "blocks/polished_reibedite"),
                        AdvancementType.TASK,
                        true, true, false
                )
                .addCriterion("entered_krasyrum", ChangeDimensionTrigger.TriggerInstance.changedDimensionTo(ModDimensions.KRASYRUM_KEY))
                .save(saver, Krasyrum.MODID + ":krasyrum/root");

        // Ore Progression Branch
        AdvancementHolder titanium = Advancement.Builder.advancement()
                .parent(root)
                .display(Krasyrum.ITEMMAP.get("raw_titanium").get(), title("mine_titanium"), desc("mine_titanium"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_raw_titanium", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("raw_titanium").get()))
                .save(saver, Krasyrum.MODID + ":krasyrum/mine_titanium");

        AdvancementHolder ruby = Advancement.Builder.advancement()
                .parent(titanium)
                .display(Krasyrum.ITEMMAP.get("ruby").get(), title("mine_ruby"), desc("mine_ruby"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_ruby", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("ruby").get()))
                .save(saver, Krasyrum.MODID + ":krasyrum/mine_ruby");

        AdvancementHolder nanitarium = Advancement.Builder.advancement()
                .parent(ruby)
                .display(Krasyrum.ITEMMAP.get("raw_blue_nanitarium").get(), title("mine_nanitarium"), desc("mine_nanitarium"),
                        null, AdvancementType.GOAL, true, true, false)
                .addCriterion("has_raw_blue", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("raw_blue_nanitarium").get()))
                .addCriterion("has_raw_red", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("raw_red_nanitarium").get()))
                .requirements(AdvancementRequirements.Strategy.OR)
                .save(saver, Krasyrum.MODID + ":krasyrum/mine_nanitarium");

        Advancement.Builder.advancement()
                .parent(nanitarium)
                .display(Krasyrum.ITEMMAP.get("raw_tungsten").get(), title("mine_tungsten"), desc("mine_tungsten"),
                        null, AdvancementType.GOAL, true, true, false)
                .addCriterion("has_raw_tungsten", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("raw_tungsten").get()))
                .save(saver, Krasyrum.MODID + ":krasyrum/mine_tungsten");

        Advancement.Builder.advancement()
                .parent(nanitarium)
                .display(Krasyrum.ITEMMAP.get("kyranium_ingot").get(), title("craft_kyranium"), desc("craft_kyranium"),
                        null, AdvancementType.CHALLENGE, true, true, false)
                .addCriterion("has_kyranium", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("kyranium_ingot").get()))
                .save(saver, Krasyrum.MODID + ":krasyrum/craft_kyranium");

        // Crystal Harvesting
        Advancement.Builder.advancement()
                .parent(root)
                .display(ModIngots.PRISMATIC_SHARD.get(), title("harvest_crystals"), desc("harvest_crystals"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_selenite", InventoryChangeTrigger.TriggerInstance.hasItems(ModIngots.SELENITE_SHARD.get()))
                .addCriterion("has_prismatic", InventoryChangeTrigger.TriggerInstance.hasItems(ModIngots.PRISMATIC_SHARD.get()))
                .save(saver, Krasyrum.MODID + ":krasyrum/harvest_crystals");

        // Foraging & Cooking Branch
        AdvancementHolder mushrooms = Advancement.Builder.advancement()
                .parent(root)
                .display(Krasyrum.BLOCKMAP.get("red_krasyrum_mushroom").get(), title("forage_mushrooms"), desc("forage_mushrooms"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_red", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.BLOCKMAP.get("red_krasyrum_mushroom").get()))
                .addCriterion("has_orange", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.BLOCKMAP.get("orange_krasyrum_mushroom").get()))
                .addCriterion("has_teal", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.BLOCKMAP.get("teal_mushroom").get()))
                .save(saver, Krasyrum.MODID + ":krasyrum/forage_mushrooms");

        Advancement.Builder.advancement()
                .parent(mushrooms)
                .display(ModFoods.SPOREFEN_MEDLEY_STEW.get(), title("cook_stews"), desc("cook_stews"),
                        null, AdvancementType.GOAL, true, true, false)
                .addCriterion("has_stew", InventoryChangeTrigger.TriggerInstance.hasItems(ModFoods.SPOREFEN_MEDLEY_STEW.get()))
                .addCriterion("has_broth", InventoryChangeTrigger.TriggerInstance.hasItems(ModFoods.GLOWING_FUNGAL_BROTH.get()))
                .save(saver, Krasyrum.MODID + ":krasyrum/cook_stews");

        // Lights & Brewing
        Advancement.Builder.advancement()
                .parent(root)
                .display(ModBuildingBlocks.SPORE_LANTERN.get(), title("craft_lights"), desc("craft_lights"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_spore_lantern", InventoryChangeTrigger.TriggerInstance.hasItems(ModBuildingBlocks.SPORE_LANTERN.get()))
                .addCriterion("has_prismatic_lamp", InventoryChangeTrigger.TriggerInstance.hasItems(ModBuildingBlocks.PRISMATIC_CRYSTAL_LAMP.get()))
                .requirements(AdvancementRequirements.Strategy.OR)
                .save(saver, Krasyrum.MODID + ":krasyrum/craft_lights");

        Advancement.Builder.advancement()
                .parent(mushrooms)
                .display(Krasyrum.BLOCKMAP.get("dark_fungus").get(), title("brew_insulation"), desc("brew_insulation"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("brewed_potion", BrewedPotionTrigger.TriggerInstance.brewedPotion())
                .save(saver, Krasyrum.MODID + ":krasyrum/brew_insulation");

        Advancement.Builder.advancement()
                .parent(titanium)
                .display(ModIngots.CALDERA_ARMOR_TRIM_SMITHING_TEMPLATE.get(), title("craft_trim"), desc("craft_trim"),
                        null, AdvancementType.GOAL, true, true, false)
                .addCriterion("has_caldera", InventoryChangeTrigger.TriggerInstance.hasItems(ModIngots.CALDERA_ARMOR_TRIM_SMITHING_TEMPLATE.get()))
                .addCriterion("has_rift", InventoryChangeTrigger.TriggerInstance.hasItems(ModIngots.RIFT_ARMOR_TRIM_SMITHING_TEMPLATE.get()))
                .requirements(AdvancementRequirements.Strategy.OR)
                .save(saver, Krasyrum.MODID + ":krasyrum/craft_trim");

        // Checkpoint B2: 3-Stage Refining Advancements
        AdvancementHolder thermalShock = Advancement.Builder.advancement()
                .parent(nanitarium)
                .display(Krasyrum.ITEMMAP.get("crushed_blue_nanitarium").get(), title("thermal_shock"), desc("thermal_shock"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("crushed_blue", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("crushed_blue_nanitarium").get()))
                .addCriterion("crushed_red", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("crushed_red_nanitarium").get()))
                .addCriterion("crushed_veranium", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("crushed_veranium").get()))
                .addCriterion("crushed_therium", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("crushed_therium").get()))
                .addCriterion("crushed_tungsten", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("crushed_tungsten").get()))
                .requirements(AdvancementRequirements.Strategy.OR)
                .save(saver, Krasyrum.MODID + ":krasyrum/thermal_shock");

        AdvancementHolder acidWash = Advancement.Builder.advancement()
                .parent(thermalShock)
                .display(Krasyrum.ITEMMAP.get("purified_blue_nanitarium").get(), title("acid_wash"), desc("acid_wash"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("purified_blue", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("purified_blue_nanitarium").get()))
                .addCriterion("purified_red", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("purified_red_nanitarium").get()))
                .addCriterion("purified_veranium", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("purified_veranium").get()))
                .addCriterion("purified_therium", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("purified_therium").get()))
                .addCriterion("purified_tungsten", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.ITEMMAP.get("purified_tungsten").get()))
                .requirements(AdvancementRequirements.Strategy.OR)
                .save(saver, Krasyrum.MODID + ":krasyrum/acid_wash");

        Advancement.Builder.advancement()
                .parent(acidWash)
                .display(Krasyrum.BLOCKMAP.get("tungsten_crucible").get(), title("crucible_forging"), desc("crucible_forging"),
                        null, AdvancementType.GOAL, true, true, false)
                .addCriterion("has_crucible", InventoryChangeTrigger.TriggerInstance.hasItems(Krasyrum.BLOCKMAP.get("tungsten_crucible").get()))
                .save(saver, Krasyrum.MODID + ":krasyrum/crucible_forging");

        // Checkpoint B3: Craft a Krasyrum Charm
        Advancement.Builder.advancement()
                .parent(thermalShock)
                .display(ModIngots.BLUE_NANITARIUM_BAND.get(), title("craft_charm"), desc("craft_charm"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_blue_band", InventoryChangeTrigger.TriggerInstance.hasItems(ModIngots.BLUE_NANITARIUM_BAND.get()))
                .addCriterion("has_red_sigil", InventoryChangeTrigger.TriggerInstance.hasItems(ModIngots.RED_NANITARIUM_SIGIL.get()))
                .addCriterion("has_veranium_spark", InventoryChangeTrigger.TriggerInstance.hasItems(ModIngots.VERANIUM_SPARK_CHARM.get()))
                .addCriterion("has_therium_conduit", InventoryChangeTrigger.TriggerInstance.hasItems(ModIngots.THERIUM_CONDUIT.get()))
                .addCriterion("has_tungsten_ballast", InventoryChangeTrigger.TriggerInstance.hasItems(ModIngots.TUNGSTEN_BALLAST.get()))
                .requirements(AdvancementRequirements.Strategy.OR)
                .save(saver, Krasyrum.MODID + ":krasyrum/craft_charm");

        // Checkpoint B4: Craft the Krasyrum Portal Core
        Advancement.Builder.advancement()
                .parent(root)
                .display(ModIngots.KRASYRUM_PORTAL_CORE.get(), title("craft_portal_core"), desc("craft_portal_core"),
                        null, AdvancementType.GOAL, true, true, false)
                .addCriterion("has_portal_core", InventoryChangeTrigger.TriggerInstance.hasItems(ModIngots.KRASYRUM_PORTAL_CORE.get()))
                .save(saver, Krasyrum.MODID + ":krasyrum/craft_portal_core");
    }
}
