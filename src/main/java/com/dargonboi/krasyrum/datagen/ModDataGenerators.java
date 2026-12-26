package com.dargonboi.krasyrum.datagen;

import com.dargonboi.krasyrum.Krasyrum;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = Krasyrum.MODID)
public class ModDataGenerators {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        var trimEntries = event.createProvider(ModTrimDataProvider::create);
        event.createProvider(ModModelProvider::new);
        event.createBlockAndItemTags(ModBlockTagsProvider::new, ModItemTagsProvider::new);
        event.createProvider((PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) ->
                new ModRecipeProvider.Runner(output, trimEntries.getRegistryProvider()));
        event.createProvider(ModDataMapProvider::new);
        event.createProvider((PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) ->
                new LootTableProvider(
                        output,
                        Set.of(),
                        List.of(new LootTableProvider.SubProviderEntry(ModBlockLootProvider::new, LootContextParamSets.BLOCK)),
                        lookup
                ));
        event.createProvider((PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) ->
                ModAdvancementProvider.create(output, lookup));
        event.createProvider(ModAdvancementProvider::createBiomeAdvancements);
    }
}
