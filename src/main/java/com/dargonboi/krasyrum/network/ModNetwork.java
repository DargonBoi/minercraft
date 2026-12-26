package com.dargonboi.krasyrum.network;

import com.dargonboi.krasyrum.Krasyrum;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = Krasyrum.MODID)
public final class ModNetwork {

    private ModNetwork() {}

    @SubscribeEvent
    public static void onRegisterPayloadHandlers(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
                UnequipCharmPayload.TYPE,
                UnequipCharmPayload.STREAM_CODEC,
                UnequipCharmPayload::handle
        );
    }
}
