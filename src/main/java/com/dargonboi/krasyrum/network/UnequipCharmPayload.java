package com.dargonboi.krasyrum.network;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.charm.CharmHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-to-server packet sent by the Unequip Krasyrum Charm keybind to pop the most recent charm.
 */
public record UnequipCharmPayload() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<UnequipCharmPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(Krasyrum.MODID, "unequip_charm"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UnequipCharmPayload> STREAM_CODEC =
            StreamCodec.unit(new UnequipCharmPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UnequipCharmPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer) {
                CharmHelper.unequip(serverPlayer, 0);
            }
        });
    }
}
