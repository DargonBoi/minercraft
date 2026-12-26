package com.dargonboi.krasyrum.datagen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.block.ModBuildingBlocks;
import com.dargonboi.krasyrum.block.ModBuildingBlocks.StoneSet;
import com.dargonboi.krasyrum.block.ModBuildingBlocks.WoodSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.advancements.criterion.StatePropertiesPredicate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class ModBlockLootProvider extends BlockLootSubProvider {

    private final List<Block> knownBlocks = new ArrayList<>();

    public ModBlockLootProvider(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    private void track(Block block) {
        knownBlocks.add(block);
    }

    private void self(Block block) {
        track(block);
        dropSelf(block);
    }

    private void slab(Block block) {
        track(block);
        add(block, createSlabItemTable(block));
    }

    private void door(Block block) {
        track(block);
        add(block, createDoorTable(block));
    }

    private void silkOnly(Block block) {
        track(block);
        add(block, createSilkTouchOnlyTable(block));
    }

    private void silkOnlySlab(Block slabBlock) {
        track(slabBlock);
        add(slabBlock, LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .when(hasSilkTouch())
                        .add(LootItem.lootTableItem(slabBlock)
                                .apply(SetItemCountFunction.setCount(ConstantValue.exactly(2.0F))
                                        .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(slabBlock)
                                                .setProperties(StatePropertiesPredicate.Builder.properties()
                                                        .hasProperty(SlabBlock.TYPE, SlabType.DOUBLE)))))));
    }

    @Override
    protected void generate() {
        // 1. All Wood & Fungal Building Blocks
        for (WoodSet w : ModBuildingBlocks.WOOD_SETS) {
            self(w.strippedLog().get());
            self(w.wood().get());
            self(w.strippedWood().get());
            self(w.planks().get());
            self(w.stairs().get());
            slab(w.slab().get());
            self(w.fence().get());
            self(w.fenceGate().get());
            door(w.door().get());
            self(w.trapdoor().get());
            self(w.button().get());
            self(w.pressurePlate().get());
        }

        // 2. All Stone & Mineral Masonry Building Blocks
        for (StoneSet s : ModBuildingBlocks.STONE_SETS) {
            self(s.baseStairs().get());
            slab(s.baseSlab().get());
            self(s.baseWall().get());
            if (s.cobbleStairs() != null) {
                self(s.cobbleStairs().get());
                slab(s.cobbleSlab().get());
                self(s.cobbleWall().get());
            }
            self(s.polished().get());
            self(s.polishedStairs().get());
            slab(s.polishedSlab().get());
            self(s.polishedWall().get());
            self(s.bricks().get());
            self(s.brickStairs().get());
            slab(s.brickSlab().get());
            self(s.brickWall().get());
            if (s.crackedBricks() != null) {
                self(s.crackedBricks().get());
            }
            if (s.pillar() != null) {
                self(s.pillar().get());
            }
            self(s.chiseled().get());
        }

        // 3. Thermal Ice Masonry (Silk Touch required)
        silkOnly(ModBuildingBlocks.THERMAL_ICE_BRICKS.get());
        silkOnly(ModBuildingBlocks.THERMAL_ICE_BRICK_STAIRS.get());
        silkOnlySlab(ModBuildingBlocks.THERMAL_ICE_BRICK_SLAB.get());
        silkOnly(ModBuildingBlocks.THERMAL_ICE_BRICK_WALL.get());
        silkOnly(ModBuildingBlocks.CHISELED_THERMAL_ICE.get());

        // 4. Ground Covers & Lighting
        self(ModBuildingBlocks.PACKED_MYCELIAL_PEAT.get());
        self(ModBuildingBlocks.STEAM_MOSS_CARPET.get());
        self(ModBuildingBlocks.PRISMATIC_CRYSTAL_LAMP.get());
        self(ModBuildingBlocks.SELENITE_LAMP.get());
        self(ModBuildingBlocks.SPORE_LANTERN.get());
        self(ModBuildingBlocks.EMBER_LANTERN.get());
        self(ModBuildingBlocks.EMBER_TORCH.get());
        track(ModBuildingBlocks.EMBER_WALL_TORCH.get());
        dropOther(ModBuildingBlocks.EMBER_WALL_TORCH.get(), ModBuildingBlocks.EMBER_TORCH.get());

        // 5. Saplings
        self(ModBlocks.DARKWOOD_SAPLING.get());
        self(ModBlocks.KARST_SAPLING.get());

        // 6. Fix 5 missing legacy loot tables + updated karst_leaves & thermal_ice_spike
        self(Krasyrum.BLOCKMAP.get("darkwood_log").get());
        self(Krasyrum.BLOCKMAP.get("dark_fungus").get());
        self(Krasyrum.BLOCKMAP.get("dark_fungus_clump").get());

        Block overgrown = Krasyrum.BLOCKMAP.get("overgrown_krasyrum_stone").get();
        track(overgrown);
        add(overgrown, createSingleItemTableWithSilkTouch(overgrown, Krasyrum.BLOCKMAP.get("krasyrum_cobblestone").get()));

        Block darkwoodLeaves = Krasyrum.BLOCKMAP.get("darkwood_leaves").get();
        track(darkwoodLeaves);
        add(darkwoodLeaves, createLeavesDrops(darkwoodLeaves, ModBlocks.DARKWOOD_SAPLING.get(), NORMAL_LEAVES_SAPLING_CHANCES));

        Block karstLeaves = Krasyrum.BLOCKMAP.get("karst_leaves").get();
        track(karstLeaves);
        add(karstLeaves, createLeavesDrops(karstLeaves, ModBlocks.KARST_SAPLING.get(), NORMAL_LEAVES_SAPLING_CHANCES));

        silkOnly(Krasyrum.BLOCKMAP.get("thermal_ice_spike").get());
        silkOnly(Krasyrum.BLOCKMAP.get("packed_thermal_ice").get());
        silkOnly(Krasyrum.BLOCKMAP.get("pressurized_thermal_ice").get());
        silkOnly(Krasyrum.BLOCKMAP.get("small_thermal_ice_crystal").get());

        Block thermalIceCrystal = Krasyrum.BLOCKMAP.get("thermal_ice_crystal").get();
        track(thermalIceCrystal);
        add(thermalIceCrystal, createSingleItemTableWithSilkTouch(
                thermalIceCrystal,
                Krasyrum.BLOCKMAP.get("thermal_ice").get()
        ));

        // Drowned Abyssal Aquifers signature blocks
        self(Krasyrum.BLOCKMAP.get("mineral_tufa").get());
        self(Krasyrum.BLOCKMAP.get("bioluminescent_fan").get());
        self(ModBlocks.ABYSSAL_GLOW_VINE.get());
        track(ModBlocks.ABYSSAL_GLOW_VINE_PLANT.get());
        dropOther(ModBlocks.ABYSSAL_GLOW_VINE_PLANT.get(), ModBlocks.ABYSSAL_GLOW_VINE.get());
        self(ModBlocks.ABYSSAL_KELP.get());
        track(ModBlocks.ABYSSAL_KELP_PLANT.get());
        dropOther(ModBlocks.ABYSSAL_KELP_PLANT.get(), ModBlocks.ABYSSAL_KELP.get());

        // Root-Bound Hollows signature blocks
        self(Krasyrum.BLOCKMAP.get("amber_sap_root").get());
        self(Krasyrum.BLOCKMAP.get("mycelial_root_soil").get());
        self(Krasyrum.BLOCKMAP.get("hollow_root_bush").get());
        self(Krasyrum.BLOCKMAP.get("amber_polypore_cap").get());
        self(Krasyrum.BLOCKMAP.get("amber_polypore_gills").get());
        self(ModBlocks.AMBER_SAP_TENDRIL.get());
        track(ModBlocks.AMBER_SAP_TENDRIL_PLANT.get());
        dropOther(ModBlocks.AMBER_SAP_TENDRIL_PLANT.get(), ModBlocks.AMBER_SAP_TENDRIL.get());

        // 7. Checkpoint A2 Storage Blocks & Deep Ores (Fortune + Silk Touch)
        self(Krasyrum.BLOCKMAP.get("acid_sinter").get());
        self(Krasyrum.BLOCKMAP.get("tungsten_crucible").get());
        self(Krasyrum.BLOCKMAP.get("krasyrum_portal_frame").get());
        self(Krasyrum.BLOCKMAP.get("tungsten_block").get());
        self(Krasyrum.BLOCKMAP.get("raw_tungsten_block").get());
        self(Krasyrum.BLOCKMAP.get("therium_block").get());
        self(Krasyrum.BLOCKMAP.get("raw_therium_block").get());

        ore("tungsten_ore", "raw_tungsten");
        ore("volcanic_slate_tungsten_ore", "raw_tungsten");
        ore("frost_slate_tungsten_ore", "raw_tungsten");

        ore("mirror_slate_veranium_ore", "raw_veranium");
        ore("alabaster_veranium_ore", "raw_veranium");
        ore("volcanic_slate_veranium_ore", "raw_veranium");

        ore("spore_slate_therium_ore", "raw_therium");
        ore("volcanic_slate_therium_ore", "raw_therium");
        ore("mirror_slate_therium_ore", "raw_therium");
    }

    private void ore(String blockId, String rawItemId) {
        Block oreBlock = Krasyrum.BLOCKMAP.get(blockId).get();
        track(oreBlock);
        add(oreBlock, createOreDrop(oreBlock, Krasyrum.ITEMMAP.get(rawItemId).get()));
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return knownBlocks;
    }
}
