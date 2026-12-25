package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.fluid.ModFluidTypes;
import com.dargonboi.krasyrum.fluid.ModFluids;
import com.dargonboi.krasyrum.item.ModIngots;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Shared fluid-logging helper supporting both vanilla {@code water} and Krasyrum's
 * {@code boiling_water_fluid} ocean fluid without fluid-surface seams.
 */
public final class FluidLoggedSupport {

    public enum SubmergedFluid implements StringRepresentable {
        NONE("none"),
        WATER("water"),
        BOILING_WATER("boiling_water");

        private final String name;

        SubmergedFluid(String name) {
            this.name = name;
        }

        public boolean isSubmerged() {
            return this != NONE;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    public static final EnumProperty<SubmergedFluid> FLUID = EnumProperty.create("fluid", SubmergedFluid.class);

    private FluidLoggedSupport() {
    }

    public static SubmergedFluid fromContext(BlockPlaceContext context) {
        return fromFluidState(context.getLevel().getFluidState(context.getClickedPos()));
    }

    public static SubmergedFluid fromFluidState(FluidState fluidState) {
        if (fluidState.getFluidType() == ModFluidTypes.BOILING_WATER_FLUID_TYPE.get()) {
            return SubmergedFluid.BOILING_WATER;
        }
        if (fluidState.is(FluidTags.WATER)) {
            return SubmergedFluid.WATER;
        }
        return SubmergedFluid.NONE;
    }

    public static FluidState fluidStateFor(BlockState state) {
        return switch (state.getValue(FLUID)) {
            case WATER -> Fluids.WATER.getSource(false);
            case BOILING_WATER -> ModFluids.SOURCE_BOILING_WATER.get().getSource(false);
            case NONE -> Fluids.EMPTY.defaultFluidState();
        };
    }

    public static boolean canPlaceLiquid(@Nullable LivingEntity entity, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        if (state.getValue(FLUID).isSubmerged()) {
            return false;
        }
        return fluid == Fluids.WATER || fluid == ModFluids.SOURCE_BOILING_WATER.get();
    }

    public static boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
        if (state.getValue(FLUID).isSubmerged()) {
            return false;
        }
        SubmergedFluid target = fromFluidState(fluidState);
        if (!target.isSubmerged()) {
            return false;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, state.setValue(FLUID, target), 3);
            Fluid tickFluid = target == SubmergedFluid.BOILING_WATER
                    ? ModFluids.SOURCE_BOILING_WATER.get()
                    : Fluids.WATER;
            level.scheduleTick(pos, tickFluid, tickFluid.getTickDelay(level));
        }
        return true;
    }

    public static ItemStack pickupBlock(@Nullable LivingEntity entity, LevelAccessor level, BlockPos pos, BlockState state) {
        SubmergedFluid current = state.getValue(FLUID);
        if (!current.isSubmerged()) {
            return ItemStack.EMPTY;
        }
        level.setBlock(pos, state.setValue(FLUID, SubmergedFluid.NONE), 3);
        return current == SubmergedFluid.BOILING_WATER
                ? new ItemStack(ModIngots.BOILING_WATER_BUCKET.get())
                : new ItemStack(Items.WATER_BUCKET);
    }

    public static Optional<SoundEvent> getPickupSound() {
        return Optional.of(SoundEvents.BUCKET_FILL);
    }

    public static void tickFluidIfLogged(BlockState state, LevelAccessor level, ScheduledTickAccess ticks, BlockPos pos) {
        switch (state.getValue(FLUID)) {
            case WATER -> ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            case BOILING_WATER -> {
                Fluid fluid = ModFluids.SOURCE_BOILING_WATER.get();
                ticks.scheduleTick(pos, fluid, fluid.getTickDelay(level));
            }
            case NONE -> {
            }
        }
    }

    public static boolean isFluidBlock(FluidState state) {
        return !state.isEmpty() && (state.is(FluidTags.WATER)
                || state.getFluidType() == ModFluidTypes.BOILING_WATER_FLUID_TYPE.get());
    }
}
