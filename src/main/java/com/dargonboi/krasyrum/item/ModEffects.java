package com.dargonboi.krasyrum.item;

import com.dargonboi.krasyrum.Krasyrum;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, Krasyrum.MODID);

    public static final DeferredHolder<MobEffect, MobEffect> THERMAL_INSULATION = MOB_EFFECTS.register(
            "thermal_insulation",
            () -> new ThermalInsulationEffect(MobEffectCategory.BENEFICIAL, 0x39A7D8)
    );

    public static void register(IEventBus eventBus) {
        MOB_EFFECTS.register(eventBus);
    }

    private static class ThermalInsulationEffect extends MobEffect {
        protected ThermalInsulationEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }
}
