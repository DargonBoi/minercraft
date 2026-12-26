package com.dargonboi.krasyrum.datagen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.block.ModBuildingBlocks;
import com.dargonboi.krasyrum.block.ModBuildingBlocks.StoneSet;
import com.dargonboi.krasyrum.block.ModBuildingBlocks.WoodSet;
import com.dargonboi.krasyrum.item.ModIngots;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ItemTagsProvider;

import java.util.concurrent.CompletableFuture;

public class ModItemTagsProvider extends ItemTagsProvider {

    public static final TagKey<Item> DARKWOOD_LOGS = krasyrumItemTag("darkwood_logs");
    public static final TagKey<Item> CALCIFIED_LOGS = krasyrumItemTag("calcified_logs");
    public static final TagKey<Item> FUNGAL_STEMS = krasyrumItemTag("fungal_stems");

    private static final TagKey<Item> C_COBBLESTONES = commonItemTag("cobblestones");
    private static final TagKey<Item> C_STONES = commonItemTag("stones");

    public ModItemTagsProvider(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookupProvider,
            CompletableFuture<TagLookup<Block>> blockTags
    ) {
        super(output, lookupProvider, Krasyrum.MODID);
    }

    private static TagKey<Item> krasyrumItemTag(String name) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Krasyrum.MODID, name));
    }

    private static TagKey<Item> commonItemTag(String name) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", name));
    }

    private static Item blockItem(String id) {
        return Krasyrum.BLOCKMAP.get(id).get().asItem();
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        for (WoodSet w : ModBuildingBlocks.WOOD_SETS) {
            TagKey<Item> logTag = switch (w.family()) {
                case "darkwood" -> DARKWOOD_LOGS;
                case "calcified" -> CALCIFIED_LOGS;
                default -> FUNGAL_STEMS;
            };
            tag(logTag).add(
                    w.log().get().asItem(),
                    w.strippedLog().get().asItem(),
                    w.wood().get().asItem(),
                    w.strippedWood().get().asItem()
            );
            tag(ItemTags.LOGS).addTag(logTag);
            if (!w.isFungal()) {
                tag(ItemTags.LOGS_THAT_BURN).addTag(logTag);
            }

            tag(ItemTags.PLANKS).add(w.planks().get().asItem());
            tag(ItemTags.WOODEN_STAIRS).add(w.stairs().get().asItem());
            tag(ItemTags.STAIRS).add(w.stairs().get().asItem());
            tag(ItemTags.WOODEN_SLABS).add(w.slab().get().asItem());
            tag(ItemTags.SLABS).add(w.slab().get().asItem());
            tag(ItemTags.WOODEN_FENCES).add(w.fence().get().asItem());
            tag(ItemTags.FENCES).add(w.fence().get().asItem());
            tag(ItemTags.FENCE_GATES).add(w.fenceGate().get().asItem());
            tag(ItemTags.WOODEN_DOORS).add(w.door().get().asItem());
            tag(ItemTags.DOORS).add(w.door().get().asItem());
            tag(ItemTags.WOODEN_TRAPDOORS).add(w.trapdoor().get().asItem());
            tag(ItemTags.TRAPDOORS).add(w.trapdoor().get().asItem());
            tag(ItemTags.WOODEN_BUTTONS).add(w.button().get().asItem());
            tag(ItemTags.BUTTONS).add(w.button().get().asItem());
            tag(ItemTags.WOODEN_PRESSURE_PLATES).add(w.pressurePlate().get().asItem());
        }

        for (StoneSet s : ModBuildingBlocks.STONE_SETS) {
            tag(ItemTags.STAIRS).add(s.baseStairs().get().asItem(), s.polishedStairs().get().asItem(), s.brickStairs().get().asItem());
            tag(ItemTags.SLABS).add(s.baseSlab().get().asItem(), s.polishedSlab().get().asItem(), s.brickSlab().get().asItem());
            tag(ItemTags.WALLS).add(s.baseWall().get().asItem(), s.polishedWall().get().asItem(), s.brickWall().get().asItem());
            if (s.cobbleStairs() != null) {
                tag(ItemTags.STAIRS).add(s.cobbleStairs().get().asItem());
                tag(ItemTags.SLABS).add(s.cobbleSlab().get().asItem());
                tag(ItemTags.WALLS).add(s.cobbleWall().get().asItem());
            }
        }

        tag(ItemTags.STAIRS).add(ModBuildingBlocks.THERMAL_ICE_BRICK_STAIRS.get().asItem());
        tag(ItemTags.SLABS).add(ModBuildingBlocks.THERMAL_ICE_BRICK_SLAB.get().asItem());
        tag(ItemTags.WALLS).add(ModBuildingBlocks.THERMAL_ICE_BRICK_WALL.get().asItem());

        // Survival stone crafting & tool progression (players stranded in Krasyrum can craft stone tools & furnaces)
        tag(ItemTags.STONE_CRAFTING_MATERIALS).add(
                blockItem("krasyrum_cobblestone"),
                blockItem("volcanic_slate")
        );
        tag(ItemTags.STONE_TOOL_MATERIALS).add(
                blockItem("krasyrum_cobblestone"),
                blockItem("volcanic_slate")
        );
        tag(C_COBBLESTONES).add(blockItem("krasyrum_cobblestone"));
        tag(C_STONES).add(
                blockItem("krasyrum_stone"),
                blockItem("volcanic_slate"),
                blockItem("weathered_alabaster"),
                blockItem("travertine"),
                blockItem("marble"),
                blockItem("mirror_slate")
        );

        tag(ItemTags.SAPLINGS).add(
                ModBlocks.DARKWOOD_SAPLING.get().asItem(),
                ModBlocks.KARST_SAPLING.get().asItem()
        );

        // Armor Trim Materials (both shards & ingots for the 5 rare metals + titanium, ruby, kyranium, selenite, prismatic)
        tag(ItemTags.TRIM_MATERIALS).add(
                Krasyrum.ITEMMAP.get("blue_nanitarium_ingot").get(),
                ModIngots.BLUE_NANITARIUM_SHARD.get(),
                Krasyrum.ITEMMAP.get("red_nanitarium_ingot").get(),
                ModIngots.RED_NANITARIUM_SHARD.get(),
                Krasyrum.ITEMMAP.get("titanium_ingot").get(),
                Krasyrum.ITEMMAP.get("ruby").get(),
                Krasyrum.ITEMMAP.get("veranium_ingot").get(),
                ModIngots.VERANIUM_SHARD.get(),
                Krasyrum.ITEMMAP.get("therium_ingot").get(),
                ModIngots.THERIUM_SHARD.get(),
                Krasyrum.ITEMMAP.get("tungsten_ingot").get(),
                ModIngots.TUNGSTEN_SHARD.get(),
                Krasyrum.ITEMMAP.get("kyranium_ingot").get(),
                ModIngots.SELENITE_SHARD.get(),
                ModIngots.PRISMATIC_SHARD.get()
        );

        TagKey<Item> trimTemplatesTag = TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("trim_templates"));
        tag(trimTemplatesTag).add(
                ModIngots.CALDERA_ARMOR_TRIM_SMITHING_TEMPLATE.get(),
                ModIngots.RIFT_ARMOR_TRIM_SMITHING_TEMPLATE.get()
        );

        // Allow Krasyrum armor sets to accept trims in a Smithing Table
        for (var holder : Krasyrum.ARMORMAP.values()) {
            tag(ItemTags.TRIMMABLE_ARMOR).add(holder.get());
        }
    }
}
