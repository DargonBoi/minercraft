package com.dargonboi.krasyrum.charm;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.item.ModIngots;
import com.dargonboi.krasyrum.util.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Central logic for Krasyrum's zero-dependency 2-slot charm system:
 * equip/swap/unequip, deterministic attribute modifier syncing, health clamping,
 * actionbar formatting, and Therium Conduit's fractional +10% XP bonus.
 */
public final class CharmHelper {

    public record ModifierSpec(
            Holder<Attribute> attribute,
            Identifier modifierId,
            double amount,
            AttributeModifier.Operation operation
    ) {}

    public record CharmSpec(
            String id,
            Supplier<Item> item,
            List<ModifierSpec> modifiers,
            boolean xpBonus
    ) {}

    private static final List<CharmSpec> SPECS = List.of(
            new CharmSpec(
                    "blue_nanitarium_band",
                    () -> ModIngots.BLUE_NANITARIUM_BAND.get(),
                    List.of(
                            mod("blue_nanitarium_band", "block_break_speed", Attributes.BLOCK_BREAK_SPEED, 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                            mod("blue_nanitarium_band", "block_interaction_range", Attributes.BLOCK_INTERACTION_RANGE, 0.5, AttributeModifier.Operation.ADD_VALUE)
                    ),
                    false
            ),
            new CharmSpec(
                    "red_nanitarium_sigil",
                    () -> ModIngots.RED_NANITARIUM_SIGIL.get(),
                    List.of(
                            mod("red_nanitarium_sigil", "max_health", Attributes.MAX_HEALTH, 2.0, AttributeModifier.Operation.ADD_VALUE),
                            mod("red_nanitarium_sigil", "movement_speed", Attributes.MOVEMENT_SPEED, 0.04, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                    ),
                    false
            ),
            new CharmSpec(
                    "veranium_spark_charm",
                    () -> ModIngots.VERANIUM_SPARK_CHARM.get(),
                    List.of(
                            mod("veranium_spark_charm", "block_break_speed", Attributes.BLOCK_BREAK_SPEED, 0.08, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                            mod("veranium_spark_charm", "attack_speed", Attributes.ATTACK_SPEED, 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                            mod("veranium_spark_charm", "max_health", Attributes.MAX_HEALTH, -2.0, AttributeModifier.Operation.ADD_VALUE)
                    ),
                    false
            ),
            new CharmSpec(
                    "therium_conduit",
                    () -> ModIngots.THERIUM_CONDUIT.get(),
                    List.of(
                            mod("therium_conduit", "armor_toughness", Attributes.ARMOR_TOUGHNESS, 1.0, AttributeModifier.Operation.ADD_VALUE)
                    ),
                    true
            ),
            new CharmSpec(
                    "tungsten_ballast",
                    () -> ModIngots.TUNGSTEN_BALLAST.get(),
                    List.of(
                            mod("tungsten_ballast", "knockback_resistance", Attributes.KNOCKBACK_RESISTANCE, 0.15, AttributeModifier.Operation.ADD_VALUE),
                            mod("tungsten_ballast", "safe_fall_distance", Attributes.SAFE_FALL_DISTANCE, 0.20, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                    ),
                    false
            )
    );

    private static Map<Item, CharmSpec> byItem;

    private CharmHelper() {}

    private static ModifierSpec mod(String charmId, String attrKey, Holder<Attribute> attr, double amount, AttributeModifier.Operation op) {
        return new ModifierSpec(attr, Identifier.fromNamespaceAndPath(Krasyrum.MODID, "charm_" + charmId + "_" + attrKey), amount, op);
    }

    private static Map<Item, CharmSpec> lookupMap() {
        if (byItem == null) {
            Map<Item, CharmSpec> map = new LinkedHashMap<>();
            for (CharmSpec spec : SPECS) {
                map.put(spec.item().get(), spec);
            }
            byItem = map;
        }
        return byItem;
    }

    public static CharmSlots getSlots(Player player) {
        return player.getData(ModAttachments.CHARM_SLOTS.get());
    }

    public static boolean hasTheriumConduit(Player player) {
        return getSlots(player).hasCharm(ModIngots.THERIUM_CONDUIT.get());
    }

    /**
     * Exact unbiased +10% XP boost so small 1-5 XP orbs benefit via fractional probability.
     */
    public static int computeBoostedXp(int baseXp, RandomSource random) {
        if (baseXp <= 0) {
            return baseXp;
        }
        int guaranteed = baseXp / 10;
        int remainder = baseXp % 10;
        int bonus = guaranteed + (random.nextInt(10) < remainder ? 1 : 0);
        return baseXp + bonus;
    }

    /**
     * Removes all Krasyrum charm modifiers, then reapplies modifiers from currently active slots.
     * Clamps current health to getMaxHealth() so dropping max health never leaves stale heart values.
     */
    public static void applyModifiers(Player player) {
        if (player.level().isClientSide()) {
            return;
        }
        // Clear all deterministic charm modifiers first
        for (CharmSpec spec : SPECS) {
            for (ModifierSpec m : spec.modifiers()) {
                AttributeInstance inst = player.getAttribute(m.attribute());
                if (inst != null) {
                    inst.removeModifier(m.modifierId());
                }
            }
        }

        CharmSlots slots = getSlots(player);
        Map<Item, CharmSpec> map = lookupMap();
        Set<Item> applied = new HashSet<>();

        for (int i = 0; i < 2; i++) {
            ItemStack stack = slots.getSlot(i);
            if (stack.isEmpty() || !applied.add(stack.getItem())) {
                continue;
            }
            CharmSpec spec = map.get(stack.getItem());
            if (spec == null) {
                continue;
            }
            for (ModifierSpec m : spec.modifiers()) {
                AttributeInstance inst = player.getAttribute(m.attribute());
                if (inst != null) {
                    inst.addOrUpdateTransientModifier(new AttributeModifier(m.modifierId(), m.amount(), m.operation()));
                }
            }
        }

        float maxHp = player.getMaxHealth();
        if (player.getHealth() > maxHp) {
            player.setHealth(maxHp);
        }
    }

    /**
     * Equips the charm held in the given hand into an open slot, or swaps out slot 2.
     */
    public static boolean equipFromHand(ServerPlayer player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() || !lookupMap().containsKey(held.getItem())) {
            return false;
        }

        CharmSlots current = getSlots(player);
        if (current.hasCharm(held.getItem())) {
            player.sendOverlayMessage(Component.translatable("message.krasyrum.charm.duplicate")
                    .withStyle(ChatFormatting.RED));
            return false;
        }

        ItemStack toEquip = held.copyWithCount(1);
        ItemStack displaced = ItemStack.EMPTY;
        CharmSlots next;

        if (current.slot1().isEmpty()) {
            next = new CharmSlots(toEquip, current.slot2());
        } else if (current.slot2().isEmpty()) {
            next = new CharmSlots(current.slot1(), toEquip);
        } else {
            displaced = current.slot2();
            next = new CharmSlots(current.slot1(), toEquip);
        }

        held.shrink(1);
        if (!displaced.isEmpty()) {
            giveOrDrop(player, displaced);
        }

        player.setData(ModAttachments.CHARM_SLOTS.get(), next);
        applyModifiers(player);

        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.65F, displaced.isEmpty() ? 1.15F : 1.0F);
        player.sendOverlayMessage(formatSlotsActionbar(next));
        return true;
    }

    /**
     * Unequips charm(s).
     * @param mode 0 = most recent (slot 2 if occupied, else slot 1); 1 = slot 1; 2 = slot 2; 3 = all
     */
    public static int unequip(ServerPlayer player, int mode) {
        CharmSlots current = getSlots(player);
        if (current.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("message.krasyrum.charm.none")
                    .withStyle(ChatFormatting.GRAY));
            return 0;
        }

        List<ItemStack> removed = new ArrayList<>();
        ItemStack s1 = current.slot1();
        ItemStack s2 = current.slot2();

        switch (mode) {
            case 0 -> {
                if (!s2.isEmpty()) {
                    removed.add(s2);
                    s2 = ItemStack.EMPTY;
                } else if (!s1.isEmpty()) {
                    removed.add(s1);
                    s1 = ItemStack.EMPTY;
                }
            }
            case 1 -> {
                if (!s1.isEmpty()) {
                    removed.add(s1);
                    s1 = ItemStack.EMPTY;
                }
            }
            case 2 -> {
                if (!s2.isEmpty()) {
                    removed.add(s2);
                    s2 = ItemStack.EMPTY;
                }
            }
            case 3 -> {
                if (!s1.isEmpty()) {
                    removed.add(s1);
                    s1 = ItemStack.EMPTY;
                }
                if (!s2.isEmpty()) {
                    removed.add(s2);
                    s2 = ItemStack.EMPTY;
                }
            }
            default -> {
                return 0;
            }
        }

        if (removed.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("message.krasyrum.charm.slot_empty", mode)
                    .withStyle(ChatFormatting.GRAY));
            return 0;
        }

        for (ItemStack stack : removed) {
            giveOrDrop(player, stack);
        }

        CharmSlots next = new CharmSlots(s1, s2);
        player.setData(ModAttachments.CHARM_SLOTS.get(), next);
        applyModifiers(player);

        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.50F, 0.85F);
        player.sendOverlayMessage(formatSlotsActionbar(next));
        return removed.size();
    }

    public static Component formatSlotsActionbar(CharmSlots slots) {
        Component c1 = slotLabel(slots.slot1());
        Component c2 = slotLabel(slots.slot2());
        return Component.translatable("message.krasyrum.charm.status", c1, c2);
    }

    private static MutableComponent slotLabel(ItemStack stack) {
        if (stack.isEmpty()) {
            return Component.translatable("message.krasyrum.charm.empty").withStyle(ChatFormatting.DARK_GRAY);
        }
        return stack.getHoverName().copy().withStyle(ChatFormatting.AQUA);
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    public static String charmIdOf(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getPath();
    }
}
