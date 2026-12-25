package com.dargonboi.krasyrum.util.fluid;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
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
                int depth = 0;
                ClientLevel level = Minecraft.getInstance().level;
                if (level != null) {
                    BlockPos camPos = camera.blockPosition();
                    for (int dy = 1; dy <= 12; dy++) {
                        if (level.getFluidState(camPos.above(dy)).isEmpty()) {
                            break;
                        }
                        depth++;
                    }
                }
                // Keep the top 3-5 blocks readable for shore rims/silt, then deepen into moody geothermal fog below
                float t = Mth.clamp((depth - 4.0F) / 7.0F, 0.0F, 1.0F);
                fogData.environmentalStart = Mth.lerp(t, 1.5F, 0.5F);
                fogData.environmentalEnd = Mth.lerp(t, 16.5F, 10.5F);
            }
        };
    }
}
