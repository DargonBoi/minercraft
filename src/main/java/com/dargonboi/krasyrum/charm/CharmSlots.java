package com.dargonboi.krasyrum.charm;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Persistent, client-synced container holding up to two active Krasyrum charm stacks.
 * Duplicate charm types are rejected at equip time by {@link CharmHelper}.
 */
public record CharmSlots(ItemStack slot1, ItemStack slot2) {

    public static final CharmSlots EMPTY = new CharmSlots(ItemStack.EMPTY, ItemStack.EMPTY);

    public static final MapCodec<CharmSlots> MAP_CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    ItemStack.OPTIONAL_CODEC.optionalFieldOf("slot1", ItemStack.EMPTY).forGetter(CharmSlots::slot1),
                    ItemStack.OPTIONAL_CODEC.optionalFieldOf("slot2", ItemStack.EMPTY).forGetter(CharmSlots::slot2)
            ).apply(instance, CharmSlots::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, CharmSlots> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC, CharmSlots::slot1,
            ItemStack.OPTIONAL_STREAM_CODEC, CharmSlots::slot2,
            CharmSlots::new
    );

    public CharmSlots {
        slot1 = (slot1 == null || slot1.isEmpty()) ? ItemStack.EMPTY : slot1.copyWithCount(1);
        slot2 = (slot2 == null || slot2.isEmpty()) ? ItemStack.EMPTY : slot2.copyWithCount(1);
    }

    public boolean isEmpty() {
        return slot1.isEmpty() && slot2.isEmpty();
    }

    public boolean hasCharm(Item item) {
        return (!slot1.isEmpty() && slot1.is(item)) || (!slot2.isEmpty() && slot2.is(item));
    }

    public ItemStack getSlot(int index) {
        return index == 0 ? slot1 : slot2;
    }

    public CharmSlots withSlot(int index, ItemStack stack) {
        return index == 0 ? new CharmSlots(stack, slot2) : new CharmSlots(slot1, stack);
    }
}
