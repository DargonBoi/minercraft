package com.dargonboi.krasyrum.world.dimension;

import com.dargonboi.krasyrum.Krasyrum;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;

public class ModDimensions {
    public static final ResourceKey<Level> KRASYRUM_KEY = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath(Krasyrum.MODID, "krasyrum"));
    public static final ResourceKey<DimensionType> KRASYRUM_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE,
                    Identifier.fromNamespaceAndPath(Krasyrum.MODID, "krasyrum"));

    public static void register() {
    }
}
