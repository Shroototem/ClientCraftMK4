package com.clientcraftmk4;

import com.clientcraftmk4.config.ClientCraftConfig;
import com.clientcraftmk4.core.GameContext;
import com.clientcraftmk4.craft.AutoCrafter;
import com.clientcraftmk4.pipeline.ResolvePipeline;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

public class ClientCraftMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCraftConfig.load(FabricLoader.getInstance().getConfigDir());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ResolvePipeline.clearAll();
            ResolvePipeline.clearWarmup();
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ResolvePipeline.shutdown());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            GameContext.onClientTick();
            ResolvePipeline.warmupIfRequested();
            ResolvePipeline.dropCallbackIfScreenClosed();
            AutoCrafter.onClientTick(client);
        });
    }
}
