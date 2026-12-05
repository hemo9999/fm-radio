package com.fmradio.client;

import com.fmradio.FmRadioMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;

public final class FmRadioClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        RadioManager.get().init();
        RadioHud.register();

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> RadioManager.get().stop());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> RadioManager.get().shutdown());

        FmRadioMod.LOGGER.info("[FM Radio] Client ready with {} station(s).",
                RadioManager.get().getStations().size());
    }

    public static void openRadioScreen() {
        MinecraftClient client = MinecraftClient.getInstance();
        client.setScreen(new com.fmradio.client.gui.RadioScreen());
    }
}
