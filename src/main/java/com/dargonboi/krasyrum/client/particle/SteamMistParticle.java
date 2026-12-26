package com.dargonboi.krasyrum.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Translucent atmospheric steam and geyser vapor particle with smooth alpha
 * fade-in/fade-out, gradual expansion, and randomized wind drift.
 */
public class SteamMistParticle extends SingleQuadParticle {

    private final float maxAlpha;
    private final float startScale;
    private final float endScale;
    private final float driftPhase;
    private final boolean fullbright;
    private final SpriteSet sprites;

    protected SteamMistParticle(
            ClientLevel level,
            double x, double y, double z,
            double vx, double vy, double vz,
            SpriteSet sprites,
            TextureAtlasSprite initialSprite,
            Preset preset
    ) {
        super(level, x, y, z, initialSprite);
        this.sprites = sprites;
        this.fullbright = preset.fullbright;
        this.lifetime = preset.minLifetime + this.random.nextInt(preset.lifetimeVariance);
        this.maxAlpha = preset.minAlpha + this.random.nextFloat() * (preset.maxAlpha - preset.minAlpha);
        this.startScale = preset.baseScale * (0.75F + this.random.nextFloat() * 0.5F);
        this.endScale = this.startScale * preset.growthMultiplier;
        this.quadSize = this.startScale;
        this.alpha = 0.0F;
        this.gravity = preset.gravity;
        this.hasPhysics = preset.hasPhysics;
        this.driftPhase = this.random.nextFloat() * Mth.TWO_PI;
        this.roll = this.random.nextFloat() * Mth.TWO_PI;
        this.oRoll = this.roll;

        this.xd = vx + (this.random.nextDouble() - 0.5) * preset.horizontalJitter;
        this.yd = vy + preset.verticalBias * (0.8 + this.random.nextDouble() * 0.4);
        this.zd = vz + (this.random.nextDouble() - 0.5) * preset.horizontalJitter;

        float tintJitter = (this.random.nextFloat() - 0.5F) * 0.08F;
        this.rCol = Mth.clamp(preset.red + tintJitter, 0.0F, 1.0F);
        this.gCol = Mth.clamp(preset.green + tintJitter, 0.0F, 1.0F);
        this.bCol = Mth.clamp(preset.blue + tintJitter, 0.0F, 1.0F);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.oRoll = this.roll;

        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }

        float progress = (float) this.age / (float) this.lifetime;

        // Smooth fade-in (0..0.2) and fade-out (0.55..1.0)
        float fade;
        if (progress < 0.2F) {
            float t = progress / 0.2F;
            fade = t * t * (3.0F - 2.0F * t);
        } else if (progress > 0.55F) {
            float t = 1.0F - ((progress - 0.55F) / 0.45F);
            fade = t * t;
        } else {
            fade = 1.0F;
        }
        this.alpha = this.maxAlpha * fade;
        this.quadSize = Mth.lerp(progress, this.startScale, this.endScale);

        // Gentle wind sway and buoyant slowing
        double sway = Math.sin(this.age * 0.14 + this.driftPhase) * 0.0012;
        this.xd = this.xd * 0.96 + sway;
        this.zd = this.zd * 0.96 + Math.cos(this.age * 0.12 + this.driftPhase) * 0.0012;
        this.yd = this.yd * 0.97 - this.gravity;
        this.roll += 0.015F;

        this.setSpriteFromAge(this.sprites);
        this.move(this.xd, this.yd, this.zd);
    }

    @Override
    protected int getLightCoords(float partialTick) {
        return this.fullbright ? 0xF000F0 : super.getLightCoords(partialTick);
    }

    @Override
    public SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    public record Preset(
            int minLifetime,
            int lifetimeVariance,
            float minAlpha,
            float maxAlpha,
            float baseScale,
            float growthMultiplier,
            float gravity,
            boolean hasPhysics,
            double horizontalJitter,
            double verticalBias,
            float red,
            float green,
            float blue,
            boolean fullbright
    ) {
        public static final Preset STEAM_MIST = new Preset(
                52, 26,
                0.18F, 0.26F,
                0.24F, 1.65F,
                -0.0007F, false,
                0.012, 0.028,
                0.93F, 0.95F, 0.98F,
                false
        );

        public static final Preset GEYSER_POOF = new Preset(
                28, 22,
                0.22F, 0.34F,
                0.22F, 2.2F,
                -0.001F, false,
                0.08, 0.04,
                0.90F, 0.94F, 0.96F,
                false
        );

        public static final Preset GEYSER_PLUME = new Preset(
                24, 18,
                0.24F, 0.38F,
                0.14F, 1.6F,
                0.006F, true,
                0.04, 0.08,
                0.86F, 0.94F, 0.98F,
                false
        );

        public static final Preset FUMAROLE_STEAM = new Preset(
                58, 28,
                0.18F, 0.26F,
                0.20F, 1.75F,
                -0.0009F, false,
                0.009, 0.036,
                0.94F, 0.93F, 0.86F,
                false
        );

        public static final Preset VENT_SMOKE = new Preset(
                44, 30,
                0.28F, 0.44F,
                0.16F, 2.15F,
                -0.0012F, false,
                0.012, 0.042,
                0.22F, 0.24F, 0.28F,
                false
        );

        public static final Preset KARST_MOTE = new Preset(
                90, 60,
                0.42F, 0.78F,
                0.055F, 1.15F,
                -0.00008F, false,
                0.005, 0.002,
                0.84F, 0.95F, 0.99F,
                true
        );

        public static final Preset FOREST_FIREFLY = new Preset(
                85, 55,
                0.45F, 0.78F,
                0.055F, 1.12F,
                -0.00004F, false,
                0.0055, 0.0018,
                0.99F, 0.72F, 0.30F,
                true
        );

        public static final Preset POND_MIST = new Preset(
                30, 20,
                0.12F, 0.22F,
                0.14F, 1.35F,
                -0.0003F, false,
                0.008, 0.008,
                0.86F, 0.90F, 0.95F,
                false
        );

        // Layer 1: Visible translucent chartreuse-yellow caustic mist drifting 1.5..2.5 blocks upward
        public static final Preset ACID_MIST = new Preset(
                56, 30,
                0.20F, 0.28F,
                0.20F, 1.45F,
                -0.0005F, false,
                0.012, 0.022,
                0.78F, 0.92F, 0.28F,
                false
        );

        // Layer 2: Crisp bright lime-yellow popping bubbles right at the acid surface
        public static final Preset ACID_BUBBLE = new Preset(
                10, 8,
                0.74F, 0.94F,
                0.10F, 1.45F,
                0.0002F, false,
                0.004, 0.010,
                0.82F, 0.96F, 0.32F,
                true
        );

        // Layer 3: Tiny upward-hopping caustic sputter droplets
        public static final Preset ACID_DROPLET = new Preset(
                12, 8,
                0.82F, 0.96F,
                0.075F, 0.90F,
                0.014F, true,
                0.032, 0.095,
                0.88F, 0.96F, 0.38F,
                true
        );
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final Preset preset;

        public Provider(SpriteSet sprites, Preset preset) {
            this.sprites = sprites;
            this.preset = preset;
        }

        @Override
        public Particle createParticle(
                SimpleParticleType type, ClientLevel level,
                double x, double y, double z,
                double vx, double vy, double vz,
                RandomSource random
        ) {
            return new SteamMistParticle(level, x, y, z, vx, vy, vz, this.sprites, this.sprites.get(random), this.preset);
        }
    }
}
