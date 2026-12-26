package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.Krasyrum;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Krasyrum.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TungstenCrucibleBlockEntity>> TUNGSTEN_CRUCIBLE =
            BLOCK_ENTITIES.register("tungsten_crucible", () ->
                    new BlockEntityType<>(TungstenCrucibleBlockEntity::new, ModBlocks.TUNGSTEN_CRUCIBLE.get()));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
