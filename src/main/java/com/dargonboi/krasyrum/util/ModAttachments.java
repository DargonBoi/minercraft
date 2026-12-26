package com.dargonboi.krasyrum.util;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.charm.CharmSlots;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Krasyrum.MODID);

    public static final Supplier<AttachmentType<Integer>> BOILING_WATER_TICKS = ATTACHMENT_TYPES.register(
            "boiling_water_ticks",
            () -> AttachmentType.builder(() -> 0).build()
    );

    public static final Supplier<AttachmentType<Integer>> SULFURIC_ACID_TICKS = ATTACHMENT_TYPES.register(
            "sulfuric_acid_ticks",
            () -> AttachmentType.builder(() -> 0).build()
    );

    public static final Supplier<AttachmentType<Integer>> SUPERHEAT_TICKS = ATTACHMENT_TYPES.register(
            "superheat_ticks",
            () -> AttachmentType.builder(() -> 0).build()
    );

    public static final Supplier<AttachmentType<Integer>> SUPERHEATED_REMAINING = ATTACHMENT_TYPES.register(
            "superheated_remaining",
            () -> AttachmentType.builder(() -> 0).build()
    );

    public static final Supplier<AttachmentType<Integer>> QUENCH_TICKS = ATTACHMENT_TYPES.register(
            "quench_ticks",
            () -> AttachmentType.builder(() -> 0).build()
    );

    public static final Supplier<AttachmentType<Integer>> ACID_WASH_TICKS = ATTACHMENT_TYPES.register(
            "acid_wash_ticks",
            () -> AttachmentType.builder(() -> 0).build()
    );

    public static final Supplier<AttachmentType<CharmSlots>> CHARM_SLOTS = ATTACHMENT_TYPES.register(
            "charm_slots",
            () -> AttachmentType.builder(() -> CharmSlots.EMPTY)
                    .serialize(CharmSlots.MAP_CODEC)
                    .sync(CharmSlots.STREAM_CODEC)
                    .copyOnDeath()
                    .build()
    );

    public static void register(IEventBus eventBus) {
        ATTACHMENT_TYPES.register(eventBus);
    }
}
