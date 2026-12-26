package com.dargonboi.krasyrum.world.portal;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.google.common.collect.ImmutableSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModPoiTypes {

    public static final DeferredRegister<PoiType> POI_TYPES =
            DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, Krasyrum.MODID);

    public static final DeferredHolder<PoiType, PoiType> KRASYRUM_PORTAL = POI_TYPES.register(
            "krasyrum_portal",
            () -> new PoiType(
                    ImmutableSet.copyOf(ModBlocks.KRASYRUM_PORTAL.get().getStateDefinition().getPossibleStates()),
                    0,
                    1
            )
    );

    private ModPoiTypes() {}

    public static void register(IEventBus eventBus) {
        POI_TYPES.register(eventBus);
    }
}
