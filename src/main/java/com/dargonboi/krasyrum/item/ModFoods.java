package com.dargonboi.krasyrum.item;

import com.dargonboi.krasyrum.Krasyrum;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public class ModFoods {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Krasyrum.MODID);

    private static final FoodProperties APPLE_FOOD = new FoodProperties.Builder()
            .alwaysEdible()
            .nutrition(5)
            .saturationModifier(1.5F)
            .build();

    private static final Consumable NANITARIUM_APPLE_CONSUMABLE = Consumables.defaultFood()
            .consumeSeconds(0.8F)
            .onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                    new MobEffectInstance(MobEffects.ABSORPTION, 12000, 4),
                    new MobEffectInstance(MobEffects.RESISTANCE, 6000, 6),
                    new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 12000, 1),
                    new MobEffectInstance(MobEffects.REGENERATION, 3000, 4),
                    new MobEffectInstance(MobEffects.JUMP_BOOST, 6000, 2),
                    new MobEffectInstance(MobEffects.SPEED, 6000, 2)
            )))
            .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 1), 0.1F))
            .build();

    private static final Consumable HASTEY_APPLE_CONSUMABLE = Consumables.defaultFood()
            .consumeSeconds(0.8F)
            .onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                    new MobEffectInstance(MobEffects.SPEED, 24000, 2),
                    new MobEffectInstance(MobEffects.HASTE, 24000, 4)
            )))
            .build();

    public static final DeferredItem<Item> BLUE_NANITARIUM_APPLE = ITEMS.registerItem("blue_nanitarium_apple",
            props -> new Item(props.fireResistant().rarity(Rarity.EPIC).food(APPLE_FOOD, NANITARIUM_APPLE_CONSUMABLE)));

    public static final DeferredItem<Item> RED_NANITARIUM_APPLE = ITEMS.registerItem("red_nanitarium_apple",
            props -> new Item(props.fireResistant().rarity(Rarity.EPIC).food(APPLE_FOOD, NANITARIUM_APPLE_CONSUMABLE)));

    public static final DeferredItem<Item> HASTEY_APPLE = ITEMS.registerItem("hastey_apple",
            props -> new Item(props.fireResistant().rarity(Rarity.EPIC).food(APPLE_FOOD, HASTEY_APPLE_CONSUMABLE)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
