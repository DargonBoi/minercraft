package com.dargonboi.krasyrum.util.fluid;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidType;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

public class BaseFluidType extends FluidType {
    public BaseFluidType(final Properties properties) {
        super(properties);
    }

    public static IClientFluidTypeExtensions createClientExtensions(final Identifier overlayTexture, final Vector3f fogColor) {
        return new IClientFluidTypeExtensions() {
            @Override
            public @Nullable Identifier getRenderOverlayTexture(Minecraft mc) {
                return overlayTexture;
            }

            @Override
            public void modifyFogColor(Camera camera, float partialTick, ClientLevel level,
                                       int renderDistance, float darkenWorldAmount, Vector4f fluidFogColor) {
                fluidFogColor.set(fogColor.x(), fogColor.y(), fogColor.z(), 1.0F);
            }

            @Override
            public void modifyFogRender(Camera camera, @Nullable FogEnvironment environment, float renderDistance, float partialTick, FogData fogData) {
                fogData.environmentalStart = 1.0F;
                fogData.environmentalEnd = 6.0F;
            }
        };
    }
}
