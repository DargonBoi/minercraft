package com.dargonboi.krasyrum;

import com.dargonboi.krasyrum.block.EmberLilyPadBlock;
import com.dargonboi.krasyrum.client.model.HotspotOverlayBlockStateModel;
import com.dargonboi.krasyrum.client.particle.SteamMistParticle;
import com.dargonboi.krasyrum.fluid.ModFluidTypes;
import com.dargonboi.krasyrum.fluid.ModFluids;
import com.dargonboi.krasyrum.util.ModParticles;
import com.dargonboi.krasyrum.util.fluid.BaseFluidType;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterBlockStateModels;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSources;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;
import org.slf4j.Logger;

@Mod(value = Krasyrum.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = Krasyrum.MODID, value = Dist.CLIENT)
public class KrasyrumClient {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceKey<Biome> HOTSPOT_BIOME = ResourceKey.create(
            Registries.BIOME, Identifier.fromNamespaceAndPath(Krasyrum.MODID, "krasyrum_hot_spot"));
    private static final ResourceKey<Biome> DARK_FOREST_BIOME = ResourceKey.create(
            Registries.BIOME, Identifier.fromNamespaceAndPath(Krasyrum.MODID, "krasyrum_dark_forest"));

    public KrasyrumClient() {
        NeoForge.EVENT_BUS.addListener(KrasyrumClient::onClientTick);
    }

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
        event.registerSpriteSet(ModParticles.FOREST_FIREFLY.get(),
                sprites -> new SteamMistParticle.Provider(sprites, SteamMistParticle.Preset.FOREST_FIREFLY));
        event.registerSpriteSet(ModParticles.POND_MIST.get(),
                sprites -> new SteamMistParticle.Provider(sprites, SteamMistParticle.Preset.POND_MIST));
        LOGGER.info("[KrasyrumClient] Registered 8 custom particle providers.");
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        RandomSource random = level.getRandom();
        BlockPos playerPos = mc.player.blockPosition();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int i = 0; i < 10; i++) {
            int x = playerPos.getX() + random.nextInt(33) - 16;
            int y = playerPos.getY() + random.nextInt(17) - 8;
            int z = playerPos.getZ() + random.nextInt(33) - 16;
            cursor.set(x, y, z);

            FluidState fluid = level.getFluidState(cursor);
            if (!fluid.isEmpty() && level.getBlockState(cursor.above()).isAir()) {
                boolean isBoiling = fluid.getFluidType() == ModFluidTypes.BOILING_WATER_FLUID_TYPE.get();
                boolean isHotspotWater = !isBoiling && level.getBlockState(cursor).is(Blocks.WATER)
                        && level.getBiome(cursor).is(HOTSPOT_BIOME);
                if (isBoiling || isHotspotWater) {
                    double px = x + random.nextDouble();
                    double py = y + fluid.getHeight(level, cursor);
                    double pz = z + random.nextDouble();
                    if (random.nextFloat() < 0.14F) {
                        level.addParticle(ModParticles.STEAM_MIST.get(),
                                px, py + 0.06, pz,
                                (random.nextDouble() - 0.5) * 0.012,
                                0.020 + random.nextDouble() * 0.014,
                                (random.nextDouble() - 0.5) * 0.012);
                    }
                    if (random.nextFloat() < 0.14F) {
                        level.addParticle(ParticleTypes.BUBBLE_POP,
                                px, py + 0.02, pz,
                                0.0, 0.05 + random.nextDouble() * 0.04, 0.0);
                    }
                    if (random.nextFloat() < 0.10F) {
                        level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP,
                                px, Math.max(y + 0.1, py - 0.18), pz,
                                0.0, 0.06, 0.0);
                    }
                    if (random.nextFloat() < 0.08F) {
                        level.addParticle(ParticleTypes.SPLASH,
                                px, py + 0.03, pz,
                                (random.nextDouble() - 0.5) * 0.04,
                                0.09 + random.nextDouble() * 0.04,
                                (random.nextDouble() - 0.5) * 0.04);
                    }
                } else if (level.getBlockState(cursor).is(Blocks.WATER) && level.getBiome(cursor).is(DARK_FOREST_BIOME)) {
                    double px = x + random.nextDouble();
                    double py = y + fluid.getHeight(level, cursor);
                    double pz = z + random.nextDouble();
                    if (random.nextFloat() < 0.06F) {
                        level.addParticle(ModParticles.POND_MIST.get(),
                                px, py + 0.05, pz,
                                (random.nextDouble() - 0.5) * 0.008,
                                0.008,
                                (random.nextDouble() - 0.5) * 0.008);
                    }
                    if (random.nextFloat() < 0.04F) {
                        level.addParticle(ModParticles.FOREST_FIREFLY.get(),
                                px, py + 0.15 + random.nextDouble() * 0.40, pz,
                                (random.nextDouble() - 0.5) * 0.006,
                                0.003 + random.nextDouble() * 0.003,
                                (random.nextDouble() - 0.5) * 0.006);
                    }
                }
                continue;
            }

            BlockState state = level.getBlockState(cursor);
            if (state.getBlock() instanceof EmberLilyPadBlock) {
                double px = x + 0.5 + (random.nextDouble() - 0.5) * 0.7;
                double pz = z + 0.5 + (random.nextDouble() - 0.5) * 0.7;
                if (random.nextFloat() < 0.03F) {
                    level.addParticle(ModParticles.FOREST_FIREFLY.get(),
                            px, y + 0.16 + random.nextDouble() * 0.25, pz,
                            (random.nextDouble() - 0.5) * 0.006,
                            0.002 + random.nextDouble() * 0.003,
                            (random.nextDouble() - 0.5) * 0.006);
                }
                if (random.nextFloat() < 0.02F) {
                    level.addParticle(ModParticles.POND_MIST.get(),
                            px, y + 0.06, pz,
                            (random.nextDouble() - 0.5) * 0.008,
                            0.007,
                            (random.nextDouble() - 0.5) * 0.008);
                }
            }
        }
    }
}
