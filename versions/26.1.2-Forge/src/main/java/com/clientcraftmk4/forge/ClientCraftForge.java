package com.clientcraftmk4.forge;

import com.clientcraftmk4.config.ClientCraftConfig;
import com.clientcraftmk4.config.ClientCraftConfigScreen;
import com.clientcraftmk4.core.GameContext;
import com.clientcraftmk4.craft.AutoCrafter;
import com.clientcraftmk4.pipeline.ResolvePipeline;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.GameShuttingDownEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod(ClientCraftForge.MOD_ID)
public final class ClientCraftForge {
    public static final String MOD_ID = "clientcraftmk4";

    public ClientCraftForge(FMLJavaModLoadingContext context) {
        if (FMLEnvironment.dist != Dist.CLIENT) return;

        ClientCraftConfig.load(FMLPaths.CONFIGDIR.get());
        // Forge's mod list "Config" button (replaces the Mod Menu integration on Fabric).
        context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new ClientCraftConfigScreen(parent)));

        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> {
            ResolvePipeline.clearAll();
            ResolvePipeline.clearWarmup();
        });
        GameShuttingDownEvent.BUS.addListener(event -> ResolvePipeline.shutdown());
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
            GameContext.onClientTick();
            ResolvePipeline.warmupIfRequested();
            ResolvePipeline.dropCallbackIfScreenClosed();
            AutoCrafter.onClientTick(Minecraft.getInstance());
        });
    }
}
