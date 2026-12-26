package com.dargonboi.krasyrum.mixin;

import com.dargonboi.krasyrum.block.ModBlocks;
import net.minecraft.SharedConstants;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Overrides vanilla's hardcoded {@code -54} deep lava threshold inside
 * {@link NoiseBasedChunkGenerator#createFluidPicker} strictly for Krasyrum
 * ({@code default_fluid == krasyrum:boiling_water_block}), lowering the global
 * deep lava plane to {@code min_y + 12} ({@code Y = -116} when {@code min_y = -128}).
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseBasedChunkGeneratorMixin {

    @Inject(method = "createFluidPicker", at = @At("HEAD"), cancellable = true)
    private static void krasyrum$lowerDeepLava(
            NoiseGeneratorSettings settings,
            CallbackInfoReturnable<Aquifer.FluidPicker> cir
    ) {
        if (!settings.defaultFluid().is(ModBlocks.BOILING_WATER_BLOCK.get())) {
            return;
        }
        int deepLavaLevel = settings.noiseSettings().minY() + 12; // -128 + 12 = -116
        Aquifer.FluidStatus lava = new Aquifer.FluidStatus(deepLavaLevel, Blocks.LAVA.defaultBlockState());
        int seaLevel = settings.seaLevel();
        Aquifer.FluidStatus water = new Aquifer.FluidStatus(seaLevel, settings.defaultFluid());
        Aquifer.FluidStatus air = new Aquifer.FluidStatus(DimensionType.MIN_Y * 2, Blocks.AIR.defaultBlockState());
        cir.setReturnValue((x, y, z) -> {
            if (SharedConstants.DEBUG_DISABLE_FLUID_GENERATION) {
                return air;
            }
            return y < Math.min(deepLavaLevel, seaLevel) ? lava : water;
        });
    }
}
