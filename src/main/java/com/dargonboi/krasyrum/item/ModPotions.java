package com.dargonboi.krasyrum.item;

import com.dargonboi.krasyrum.Krasyrum;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.Potion;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModPotions {

    public static final DeferredRegister<Potion> POTIONS =
            DeferredRegister.create(Registries.POTION, Krasyrum.MODID);

    public static final DeferredHolder<Potion, Potion> THERMAL_INSULATION = POTIONS.register(
            "thermal_insulation",
            () -> new Potion("thermal_insulation", new MobEffectInstance(ModEffects.THERMAL_INSULATION, 3600))
    );

    public static final DeferredHolder<Potion, Potion> LONG_THERMAL_INSULATION = POTIONS.register(
            "long_thermal_insulation",
            () -> new Potion("thermal_insulation", new MobEffectInstance(ModEffects.THERMAL_INSULATION, 9600))
    );

    public static final DeferredHolder<Potion, Potion> RESISTANCE = POTIONS.register(
            "resistance",
            () -> new Potion("resistance", new MobEffectInstance(MobEffects.RESISTANCE, 3600, 0))
    );

    public static final DeferredHolder<Potion, Potion> LONG_RESISTANCE = POTIONS.register(
            "long_resistance",
            () -> new Potion("resistance", new MobEffectInstance(MobEffects.RESISTANCE, 9600, 0))
    );

    public static final DeferredHolder<Potion, Potion> STRONG_RESISTANCE = POTIONS.register(
            "strong_resistance",
            () -> new Potion("resistance", new MobEffectInstance(MobEffects.RESISTANCE, 1800, 1))
    );

    public static void register(IEventBus eventBus) {
        POTIONS.register(eventBus);
    }
}
