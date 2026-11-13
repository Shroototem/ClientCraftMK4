package com.clientcraftmk4.config;

import com.clientcraftmk4.pipeline.ResolvePipeline;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public class ClientCraftConfigScreen extends Screen {
    private final Screen parent;

    public ClientCraftConfigScreen(Screen parent) {
        super(Component.literal("ClientCraftMK4 Config"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2 - 100;
        int y = this.height / 2 - 50;

        addToggle(centerX, y, "Search In Containers", ClientCraftConfig.searchContainers,
                value -> ClientCraftConfig.searchContainers = value);
        addToggle(centerX, y + 26, "Quick Count Mode", ClientCraftConfig.quickCountMode,
                value -> ClientCraftConfig.quickCountMode = value);
        addRenderableWidget(new DelaySlider(centerX, y + 52, 200, 20, ClientCraftConfig.delayTicks));
        addToggle(centerX, y + 78, "Debug Logging", ClientCraftConfig.debugLogging,
                value -> ClientCraftConfig.debugLogging = value);

        addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
                .bounds(centerX, y + 114, 200, 20).build());
    }

    private void addToggle(int x, int y, String label, boolean initial, Consumer<Boolean> onChange) {
        addRenderableWidget(CycleButton.onOffBuilder(initial)
                .create(x, y, 200, 20, Component.literal(label), (button, value) -> onChange.accept(value)));
    }

    @Override
    public void onClose() {
        ClientCraftConfig.save();
        ResolvePipeline.clearAll();
        //? if >=26.2 {
        minecraft.gui.setScreen(parent);
        //?}
        //? if <26.2 {
        /*minecraft.setScreen(parent);*/
        //?}
    }

    private static class DelaySlider extends AbstractSliderButton {
        DelaySlider(int x, int y, int width, int height, int initial) {
            super(x, y, width, height, Component.literal("Delay In Ticks: " + initial), initial / 20.0);
        }

        @Override
        protected void updateMessage() {
            int ticks = (int) Math.round(this.value * 20);
            setMessage(Component.literal("Delay In Ticks: " + ticks));
        }

        @Override
        protected void applyValue() {
            ClientCraftConfig.delayTicks = (int) Math.round(this.value * 20);
        }
    }
}
