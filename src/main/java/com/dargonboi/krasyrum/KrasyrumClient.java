package com.dargonboi.krasyrum;

import com.dargonboi.krasyrum.block.EmberLilyPadBlock;
import com.dargonboi.krasyrum.client.model.HotspotOverlayBlockStateModel;
import com.dargonboi.krasyrum.client.particle.SteamMistParticle;
import com.dargonboi.krasyrum.fluid.ModFluidTypes;
import com.dargonboi.krasyrum.fluid.ModFluids;
import com.dargonboi.krasyrum.network.UnequipCharmPayload;
import com.dargonboi.krasyrum.util.ModParticles;
import com.dargonboi.krasyrum.util.fluid.BaseFluidType;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSources;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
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
    private static final ResourceKey<Biome> AQUIFER_BIOME = ResourceKey.create(
            Registries.BIOME, Identifier.fromNamespaceAndPath(Krasyrum.MODID, "drowned_abyssal_aquifers"));
    private static final ResourceKey<Biome> ROOT_HOLLOW_BIOME = ResourceKey.create(
            Registries.BIOME, Identifier.fromNamespaceAndPath(Krasyrum.MODID, "root_bound_hollows"));

    public static final KeyMapping.Category KRASYRUM_KEY_CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(Krasyrum.MODID, "krasyrum"));

    public static final KeyMapping UNEQUIP_CHARM_KEY = new KeyMapping(
            "key.krasyrum.unequip_charm",
            InputConstants.KEY_V,
            KRASYRUM_KEY_CATEGORY
    );

    public KrasyrumClient() {
        NeoForge.EVENT_BUS.addListener(KrasyrumClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(KrasyrumClient::onItemTooltip);
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        Identifier id = BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem());
        if (!Krasyrum.MODID.equals(id.getNamespace())) {
            return;
        }
        String path = id.getPath();
        switch (path) {
            case "raw_blue_nanitarium", "raw_red_nanitarium", "raw_veranium", "raw_therium" ->
                    event.getToolTip().add(Component.translatable("tooltip.krasyrum.raw_rare").withStyle(ChatFormatting.GRAY));
            case "raw_tungsten" ->
                    event.getToolTip().add(Component.translatable("tooltip.krasyrum.raw_tungsten").withStyle(ChatFormatting.GRAY));
            case "crushed_blue_nanitarium", "crushed_red_nanitarium", "crushed_veranium", "crushed_therium", "crushed_tungsten" ->
                    event.getToolTip().add(Component.translatable("tooltip.krasyrum.crushed_rare").withStyle(ChatFormatting.GRAY));
            case "purified_blue_nanitarium", "purified_red_nanitarium", "purified_veranium", "purified_therium" ->
                    event.getToolTip().add(Component.translatable("tooltip.krasyrum.purified_rare").withStyle(ChatFormatting.GRAY));
            case "purified_tungsten" ->
                    event.getToolTip().add(Component.translatable("tooltip.krasyrum.purified_tungsten").withStyle(ChatFormatting.GRAY));
            case "tungsten_crucible" ->
                    event.getToolTip().add(Component.translatable("tooltip.krasyrum.tungsten_crucible").withStyle(ChatFormatting.GRAY));
            case "blue_nanitarium_band" -> {
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.blue_nanitarium_band.1").withStyle(ChatFormatting.GREEN));
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.blue_nanitarium_band.2").withStyle(ChatFormatting.GREEN));
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.equip_hint").withStyle(ChatFormatting.GRAY));
            }
            case "red_nanitarium_sigil" -> {
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.red_nanitarium_sigil.1").withStyle(ChatFormatting.GREEN));
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.red_nanitarium_sigil.2").withStyle(ChatFormatting.GREEN));
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.equip_hint").withStyle(ChatFormatting.GRAY));
            }
            case "veranium_spark_charm" -> {
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.veranium_spark_charm.1").withStyle(ChatFormatting.GREEN));
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.veranium_spark_charm.2").withStyle(ChatFormatting.GREEN));
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.veranium_spark_charm.3").withStyle(ChatFormatting.RED));
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.equip_hint").withStyle(ChatFormatting.GRAY));
            }
            case "therium_conduit" -> {
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.therium_conduit.1").withStyle(ChatFormatting.GREEN));
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.therium_conduit.2").withStyle(ChatFormatting.GREEN));
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.equip_hint").withStyle(ChatFormatting.GRAY));
            }
            case "tungsten_ballast" -> {
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.tungsten_ballast.1").withStyle(ChatFormatting.GREEN));
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.tungsten_ballast.2").withStyle(ChatFormatting.GREEN));
                event.getToolTip().add(Component.translatable("tooltip.krasyrum.charm.equip_hint").withStyle(ChatFormatting.GRAY));
            }
            case "krasyrum_portal_core" ->
                    event.getToolTip().add(Component.translatable("tooltip.krasyrum.krasyrum_portal_core").withStyle(ChatFormatting.GRAY));
            default -> {
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(UNEQUIP_CHARM_KEY);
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
        event.registerFluidType(
                BaseFluidType.createClientExtensions(
                        Identifier.fromNamespaceAndPath(Krasyrum.MODID, "textures/misc/in_sulfuric_acid.png"),
                        new Vector3f(0x5F / 255f, 0x7A / 255f, 0x16 / 255f)
                ),
                ModFluidTypes.SULFURIC_ACID_FLUID_TYPE.get()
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
        event.register(
                new FluidModel.Unbaked(
                        new Material(Identifier.fromNamespaceAndPath(Krasyrum.MODID, "blocks/sulfuric_acid_still")),
                        new Material(Identifier.fromNamespaceAndPath(Krasyrum.MODID, "blocks/sulfuric_acid_flow")),
                        new Material(Identifier.fromNamespaceAndPath(Krasyrum.MODID, "misc/in_sulfuric_acid")),
                        FluidTintSources.constant(0xFFFFFFFF)
                ),
                ModFluids.SOURCE_SULFURIC_ACID,
                ModFluids.FLOWING_SULFURIC_ACID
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
        event.registerSpriteSet(ModParticles.ACID_MIST.get(),
                sprites -> new SteamMistParticle.Provider(sprites, SteamMistParticle.Preset.ACID_MIST));
        event.registerSpriteSet(ModParticles.ACID_BUBBLE.get(),
                sprites -> new SteamMistParticle.Provider(sprites, SteamMistParticle.Preset.ACID_BUBBLE));
        event.registerSpriteSet(ModParticles.ACID_DROPLET.get(),
                sprites -> new SteamMistParticle.Provider(sprites, SteamMistParticle.Preset.ACID_DROPLET));
        LOGGER.info("[KrasyrumClient] Registered 11 custom particle providers.");
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        while (UNEQUIP_CHARM_KEY.consumeClick()) {
            if (mc.screen == null) {
                ClientPacketDistributor.sendToServer(new UnequipCharmPayload());
            }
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
                    if (random.nextFloat() < 0.28F) {
                        level.addParticle(ModParticles.STEAM_MIST.get(),
                                px, py + 0.06, pz,
                                (random.nextDouble() - 0.5) * 0.012,
                                0.032 + random.nextDouble() * 0.018,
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
                } else if (level.getBlockState(cursor).is(Blocks.WATER) && level.getBiome(cursor).is(AQUIFER_BIOME)) {
                    double px = x + random.nextDouble();
                    double py = y + fluid.getHeight(level, cursor);
                    double pz = z + random.nextDouble();
                    if (random.nextFloat() < 0.16F) {
                        level.addParticle(ModParticles.POND_MIST.get(),
                                px, py + 0.08, pz,
                                (random.nextDouble() - 0.5) * 0.010,
                                0.008 + random.nextDouble() * 0.006,
                                (random.nextDouble() - 0.5) * 0.010);
                    }
                    if (random.nextFloat() < 0.07F) {
                        level.addParticle(ModParticles.KARST_MOTE.get(),
                                px, py + 0.18 + random.nextDouble() * 0.65, pz,
                                (random.nextDouble() - 0.5) * 0.005,
                                0.004 + random.nextDouble() * 0.004,
                                (random.nextDouble() - 0.5) * 0.005);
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
            if (state.isAir() && level.getBlockState(cursor.above()).isSolid()
                    && level.getBiome(cursor).is(AQUIFER_BIOME)) {
                if (random.nextFloat() < 0.12F) {
                    level.addParticle(ParticleTypes.DRIPPING_WATER,
                            x + 0.2 + random.nextDouble() * 0.6,
                            y + 0.96,
                            z + 0.2 + random.nextDouble() * 0.6,
                            0.0, 0.0, 0.0);
                }
                if (random.nextFloat() < 0.018F) {
                    level.playLocalSound(
                            x + 0.5, y + 0.8, z + 0.5,
                            SoundEvents.POINTED_DRIPSTONE_DRIP_WATER,
                            SoundSource.AMBIENT,
                            0.09F + random.nextFloat() * 0.05F,
                            0.78F + random.nextFloat() * 0.20F,
                            false
                    );
                }
            }
            if (state.isAir() && level.getBiome(cursor).is(ROOT_HOLLOW_BIOME)) {
                if (random.nextFloat() < 0.008F) {
                    level.playLocalSound(
                            x + 0.5, y + 0.5, z + 0.5,
                            random.nextBoolean() ? SoundEvents.WOOD_HIT : SoundEvents.POINTED_DRIPSTONE_DRIP_WATER,
                            SoundSource.AMBIENT,
                            0.07F + random.nextFloat() * 0.04F,
                            0.45F + random.nextFloat() * 0.18F,
                            false
                    );
                }
            }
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
