package com.dargonboi.krasyrum.fluid;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.item.ModIngots;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModFluids {
    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, Krasyrum.MODID);

    public static final DeferredHolder<Fluid, FlowingFluid> SOURCE_BOILING_WATER = FLUIDS.register("boiling_water_fluid",
            () -> new BoilingWaterFluid.Source(ModFluids.BOILING_WATER_FLUID_PROPERTIES));
    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_BOILING_WATER = FLUIDS.register("flowing_boiling_water",
            () -> new BoilingWaterFluid.Flowing(ModFluids.BOILING_WATER_FLUID_PROPERTIES));

    public static final BaseFlowingFluid.Properties BOILING_WATER_FLUID_PROPERTIES = new BaseFlowingFluid.Properties(
            ModFluidTypes.BOILING_WATER_FLUID_TYPE, SOURCE_BOILING_WATER, FLOWING_BOILING_WATER)
            .slopeFindDistance(4)
            .levelDecreasePerBlock(1)
            .block(ModBlocks.BOILING_WATER_BLOCK)
            .bucket(ModIngots.BOILING_WATER_BUCKET)
            .explosionResistance(200f);

    public static final DeferredHolder<Fluid, FlowingFluid> SOURCE_SULFURIC_ACID = FLUIDS.register("sulfuric_acid_fluid",
            () -> new SulfuricAcidFluid.Source(ModFluids.SULFURIC_ACID_FLUID_PROPERTIES));
    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_SULFURIC_ACID = FLUIDS.register("flowing_sulfuric_acid",
            () -> new SulfuricAcidFluid.Flowing(ModFluids.SULFURIC_ACID_FLUID_PROPERTIES));

    public static final BaseFlowingFluid.Properties SULFURIC_ACID_FLUID_PROPERTIES = new BaseFlowingFluid.Properties(
            ModFluidTypes.SULFURIC_ACID_FLUID_TYPE, SOURCE_SULFURIC_ACID, FLOWING_SULFURIC_ACID)
            .slopeFindDistance(3)
            .levelDecreasePerBlock(1)
            .block(ModBlocks.SULFURIC_ACID_BLOCK)
            .bucket(ModIngots.ACID_BUCKET)
            .explosionResistance(200f);

    public static void register(IEventBus eventBus) {
        FLUIDS.register(eventBus);
    }
}
