package com.dargonboi.krasyrum.datagen;

import com.dargonboi.krasyrum.Krasyrum;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Util;
import net.minecraft.world.item.equipment.trim.MaterialAssetGroup;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class ModTrimDataProvider {

    // 10 Trim Materials
    public static final ResourceKey<TrimMaterial> BLUE_NANITARIUM = matKey("blue_nanitarium");
    public static final ResourceKey<TrimMaterial> RED_NANITARIUM = matKey("red_nanitarium");
    public static final ResourceKey<TrimMaterial> TITANIUM = matKey("titanium");
    public static final ResourceKey<TrimMaterial> RUBY = matKey("ruby");
    public static final ResourceKey<TrimMaterial> VERANIUM = matKey("veranium");
    public static final ResourceKey<TrimMaterial> THERIUM = matKey("therium");
    public static final ResourceKey<TrimMaterial> TUNGSTEN = matKey("tungsten");
    public static final ResourceKey<TrimMaterial> KYRANIUM = matKey("kyranium");
    public static final ResourceKey<TrimMaterial> SELENITE = matKey("selenite");
    public static final ResourceKey<TrimMaterial> PRISMATIC = matKey("prismatic");

    // 2 Trim Patterns
    public static final ResourceKey<TrimPattern> CALDERA = patKey("caldera");
    public static final ResourceKey<TrimPattern> RIFT = patKey("rift");

    public static final RegistrySetBuilder BUILDER = new RegistrySetBuilder()
            .add(Registries.TRIM_MATERIAL, ModTrimDataProvider::bootstrapMaterials)
            .add(Registries.TRIM_PATTERN, ModTrimDataProvider::bootstrapPatterns);

    public static DatapackBuiltinEntriesProvider create(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> registries
    ) {
        return new DatapackBuiltinEntriesProvider(output, registries, BUILDER, Set.of(Krasyrum.MODID));
    }

    private static ResourceKey<TrimMaterial> matKey(String name) {
        return ResourceKey.create(Registries.TRIM_MATERIAL, Identifier.fromNamespaceAndPath(Krasyrum.MODID, name));
    }

    private static ResourceKey<TrimPattern> patKey(String name) {
        return ResourceKey.create(Registries.TRIM_PATTERN, Identifier.fromNamespaceAndPath(Krasyrum.MODID, name));
    }

    private static void bootstrapMaterials(BootstrapContext<TrimMaterial> ctx) {
        regMat(ctx, BLUE_NANITARIUM, 0x4598D4, "krasyrum_blue_nanitarium");
        regMat(ctx, RED_NANITARIUM, 0xD14B38, "krasyrum_red_nanitarium");
        regMat(ctx, TITANIUM, 0xA8B3BD, "krasyrum_titanium");
        regMat(ctx, RUBY, 0xCC3356, "krasyrum_ruby");
        regMat(ctx, VERANIUM, 0x3BC4B5, "krasyrum_veranium");
        regMat(ctx, THERIUM, 0x3BBCE6, "krasyrum_therium");
        regMat(ctx, TUNGSTEN, 0x7D8899, "krasyrum_tungsten");
        regMat(ctx, KYRANIUM, 0xAB46CF, "krasyrum_kyranium");
        regMat(ctx, SELENITE, 0xB0CFD4, "krasyrum_selenite");
        regMat(ctx, PRISMATIC, 0xC282EB, "krasyrum_prismatic");
    }

    private static void regMat(BootstrapContext<TrimMaterial> ctx, ResourceKey<TrimMaterial> key, int color, String assetSuffix) {
        Component desc = Component.translatable(Util.makeDescriptionId("trim_material", key.identifier()))
                .withStyle(Style.EMPTY.withColor(color));
        ctx.register(key, new TrimMaterial(MaterialAssetGroup.create(assetSuffix), desc));
    }

    private static void bootstrapPatterns(BootstrapContext<TrimPattern> ctx) {
        regPat(ctx, CALDERA);
        regPat(ctx, RIFT);
    }

    private static void regPat(BootstrapContext<TrimPattern> ctx, ResourceKey<TrimPattern> key) {
        Component desc = Component.translatable(Util.makeDescriptionId("trim_pattern", key.identifier()));
        ctx.register(key, new TrimPattern(key.identifier(), desc, false));
    }
}
