package com.dargonboi.krasyrum.fluid;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.fluid.BaseFluidType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class ModFluidTypes {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Krasyrum.MODID);

    public static final DeferredHolder<FluidType, FluidType> BOILING_WATER_FLUID_TYPE = register("boiling_water_fluid",
            FluidType.Properties.create()
                    .lightLevel(2)
                    .density(1000)
                    .viscosity(1000)
                    .temperature(373)
                    .motionScale(0.014D)
                    .isWaterLike(true)
                    .canSwim(true)
                    .supportsBoating(true)
                    .canHydrate(true)
                    .canExtinguish(false));

    private static DeferredHolder<FluidType, FluidType> register(String name, FluidType.Properties properties) {
        return FLUID_TYPES.register(name, () -> new BaseFluidType(properties));
    }

    public static void register(IEventBus eventBus) {
        FLUID_TYPES.register(eventBus);
    }
}
