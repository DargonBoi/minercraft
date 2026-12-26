package com.dargonboi.krasyrum.util;

import com.dargonboi.krasyrum.Krasyrum;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, Krasyrum.MODID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STEAM_MIST =
            PARTICLE_TYPES.register("steam_mist", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GEYSER_POOF =
            PARTICLE_TYPES.register("geyser_poof", () -> new SimpleParticleType(true));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GEYSER_PLUME =
            PARTICLE_TYPES.register("geyser_plume", () -> new SimpleParticleType(true));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FUMAROLE_STEAM =
            PARTICLE_TYPES.register("fumarole_steam", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VENT_SMOKE =
            PARTICLE_TYPES.register("vent_smoke", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> KARST_MOTE =
            PARTICLE_TYPES.register("karst_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FOREST_FIREFLY =
            PARTICLE_TYPES.register("forest_firefly", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> POND_MIST =
            PARTICLE_TYPES.register("pond_mist", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ACID_MIST =
            PARTICLE_TYPES.register("acid_mist", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ACID_BUBBLE =
            PARTICLE_TYPES.register("acid_bubble", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ACID_DROPLET =
            PARTICLE_TYPES.register("acid_droplet", () -> new SimpleParticleType(false));

    public static void register(IEventBus eventBus) {
        PARTICLE_TYPES.register(eventBus);
    }
}
