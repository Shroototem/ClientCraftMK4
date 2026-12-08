package com.clientcraftmk4.neoforge;

import com.clientcraftmk4.config.ClientCraftConfig;
import com.clientcraftmk4.config.ClientCraftConfigScreen;
import com.clientcraftmk4.core.GameContext;
import com.clientcraftmk4.craft.AutoCrafter;
import com.clientcraftmk4.pipeline.ResolvePipeline;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;

/** Client-only entrypoint: {@code dist = CLIENT} keeps it from loading on dedicated servers. */
@Mod(value = ClientCraftNeoForge.MOD_ID, dist = Dist.CLIENT)
public final class ClientCraftNeoForge {
    public static final String MOD_ID = "clientcraftmk4";

    public ClientCraftNeoForge(ModContainer container) {
        ClientCraftConfig.load(FMLPaths.CONFIGDIR.get());
        // Mods list "Config" button (replaces the Mod Menu integration on Fabric).
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (mod, parent) -> new ClientCraftConfigScreen(parent));

        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> {
            ResolvePipeline.clearAll();
            ResolvePipeline.clearWarmup();
        });
        NeoForge.EVENT_BUS.addListener(GameShuttingDownEvent.class, event -> ResolvePipeline.shutdown());
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> {
            GameContext.onClientTick();
            ResolvePipeline.warmupIfRequested();
            ResolvePipeline.dropCallbackIfScreenClosed();
            AutoCrafter.onClientTick(Minecraft.getInstance());
        });
    }
}
