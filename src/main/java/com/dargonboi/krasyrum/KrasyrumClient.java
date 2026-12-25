package com.dargonboi.krasyrum;

import com.dargonboi.krasyrum.client.model.HotspotOverlayBlockStateModel;
import com.dargonboi.krasyrum.client.particle.SteamMistParticle;
import com.dargonboi.krasyrum.fluid.ModFluidTypes;
import com.dargonboi.krasyrum.fluid.ModFluids;
import com.dargonboi.krasyrum.util.ModParticles;
import com.dargonboi.krasyrum.util.fluid.BaseFluidType;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterBlockStateModels;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSources;
import org.joml.Vector3f;

@Mod(value = Krasyrum.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = Krasyrum.MODID, value = Dist.CLIENT)
public class KrasyrumClient {

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(
                BaseFluidType.createClientExtensions(
                        Identifier.fromNamespaceAndPath(Krasyrum.MODID, "textures/misc/in_boiling_water.png"),
                        new Vector3f(0x0D / 255f, 0x35 / 255f, 0x3A / 255f)
                ),
                ModFluidTypes.BOILING_WATER_FLUID_TYPE.get()
        );
    }

    @SubscribeEvent
    public static void onRegisterFluidModels(RegisterFluidModelsEvent event) {
        event.register(
                new FluidModel.Unbaked(
                        new Material(Identifier.withDefaultNamespace("block/water_still")),
                        new Material(Identifier.withDefaultNamespace("block/water_flow")),
                        new Material(Identifier.fromNamespaceAndPath(Krasyrum.MODID, "misc/in_boiling_water")),
                        FluidTintSources.constant(0x9A2E888A)
                ),
                ModFluids.SOURCE_BOILING_WATER,
                ModFluids.FLOWING_BOILING_WATER
        );
    }

    @SubscribeEvent
    public static void onRegisterBlockStateModels(RegisterBlockStateModels event) {
        event.registerModel(
                Identifier.fromNamespaceAndPath(Krasyrum.MODID, "hotspot_overlay"),
                HotspotOverlayBlockStateModel.Unbaked.MAP_CODEC
        );
    }

    @SubscribeEvent
    public static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.STEAM_MIST.get(),
                sprites -> new SteamMistParticle.Provider(sprites, SteamMistParticle.Preset.STEAM_MIST));
        event.registerSpriteSet(ModParticles.GEYSER_POOF.get(),
                sprites -> new SteamMistParticle.Provider(sprites, SteamMistParticle.Preset.GEYSER_POOF));
        event.registerSpriteSet(ModParticles.GEYSER_PLUME.get(),
                sprites -> new SteamMistParticle.Provider(sprites, SteamMistParticle.Preset.GEYSER_PLUME));
        event.registerSpriteSet(ModParticles.FUMAROLE_STEAM.get(),
                sprites -> new SteamMistParticle.Provider(sprites, SteamMistParticle.Preset.FUMAROLE_STEAM));
        event.registerSpriteSet(ModParticles.VENT_SMOKE.get(),
                sprites -> new SteamMistParticle.Provider(sprites, SteamMistParticle.Preset.VENT_SMOKE));
        event.registerSpriteSet(ModParticles.KARST_MOTE.get(),
                sprites -> new SteamMistParticle.Provider(sprites, SteamMistParticle.Preset.KARST_MOTE));
    }
}
