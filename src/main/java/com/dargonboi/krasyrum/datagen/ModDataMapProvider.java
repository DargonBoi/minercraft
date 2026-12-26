package com.dargonboi.krasyrum.datagen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.block.ModBuildingBlocks;
import com.dargonboi.krasyrum.block.ModBuildingBlocks.WoodSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;
import net.neoforged.neoforge.registries.datamaps.builtin.FurnaceFuel;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

import java.util.concurrent.CompletableFuture;

public class ModDataMapProvider extends DataMapProvider {

    public ModDataMapProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider);
    }

    private static Item blockItem(String id) {
        return Krasyrum.BLOCKMAP.get(id).get().asItem();
    }

    @Override
    protected void gather(HolderLookup.Provider provider) {
        // Furnace Fuels (burnable darkwood & calcified timber — fungal stems stay non-flammable like crimson/warped!)
        Builder<FurnaceFuel, Item> fuels = builder(NeoForgeDataMaps.FURNACE_FUELS);
        for (WoodSet w : ModBuildingBlocks.WOOD_SETS) {
            if (w.isFungal()) {
                continue;
            }
            fuels.add(w.log().get().asItem().builtInRegistryHolder(), new FurnaceFuel(300), false);
            fuels.add(w.strippedLog().get().asItem().builtInRegistryHolder(), new FurnaceFuel(300), false);
            fuels.add(w.wood().get().asItem().builtInRegistryHolder(), new FurnaceFuel(300), false);
            fuels.add(w.strippedWood().get().asItem().builtInRegistryHolder(), new FurnaceFuel(300), false);
            fuels.add(w.planks().get().asItem().builtInRegistryHolder(), new FurnaceFuel(300), false);
            fuels.add(w.stairs().get().asItem().builtInRegistryHolder(), new FurnaceFuel(300), false);
            fuels.add(w.slab().get().asItem().builtInRegistryHolder(), new FurnaceFuel(150), false);
            fuels.add(w.fence().get().asItem().builtInRegistryHolder(), new FurnaceFuel(300), false);
            fuels.add(w.fenceGate().get().asItem().builtInRegistryHolder(), new FurnaceFuel(300), false);
            fuels.add(w.door().get().asItem().builtInRegistryHolder(), new FurnaceFuel(200), false);
            fuels.add(w.trapdoor().get().asItem().builtInRegistryHolder(), new FurnaceFuel(300), false);
            fuels.add(w.button().get().asItem().builtInRegistryHolder(), new FurnaceFuel(100), false);
            fuels.add(w.pressurePlate().get().asItem().builtInRegistryHolder(), new FurnaceFuel(300), false);
        }
        fuels.add(ModBlocks.DARKWOOD_SAPLING.get().asItem().builtInRegistryHolder(), new FurnaceFuel(100), false);
        fuels.add(ModBlocks.KARST_SAPLING.get().asItem().builtInRegistryHolder(), new FurnaceFuel(100), false);

        // Compostables
        Builder<Compostable, Item> compost = builder(NeoForgeDataMaps.COMPOSTABLES);
        for (String id : new String[]{
                "darkwood_leaves", "karst_leaves", "darkwood_sapling", "karst_sapling",
                "steam_moss_carpet", "karst_moss_carpet", "ash_kelp", "dusk_kelp",
                "thermal_seagrass", "cinder_reeds", "pale_cavern_lichen"
        }) {
            compost.add(blockItem(id).builtInRegistryHolder(), new Compostable(0.30F), false);
        }
        for (String id : new String[]{
                "karst_fern", "fen_fern", "crimson_bracken", "karst_blossom",
                "drip_root_vine", "mycelial_curtain", "crimson_lantern_vine",
                "dusk_lily_pad", "ember_lily_pad", "submerged_spore_bulb", "sunken_lantern_bulb",
                "steam_moss", "karst_moss"
        }) {
            compost.add(blockItem(id).builtInRegistryHolder(), new Compostable(0.65F), false);
        }
        for (String id : new String[]{
                "red_krasyrum_mushroom", "red_krasyrum_mushroom_clump",
                "orange_krasyrum_mushroom", "orange_krasyrum_mushroom_clump",
                "teal_mushroom", "dusk_cap", "bark_shelf_fungus",
                "dark_fungus", "dark_fungus_clump",
                "red_fungal_cap", "orange_fungal_cap", "teal_fungal_cap",
                "luminous_gills", "luminous_spore_pod"
        }) {
            compost.add(blockItem(id).builtInRegistryHolder(), new Compostable(0.85F), false);
        }
    }
}
