package com.clientcraftmk4.mixin;

import com.clientcraftmk4.ui.ClientCraftTab;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Marks tab changes the user made (click / keyboard: vanilla plays the click sound
 * for exactly those). The 26.4+ recipe book switches tabs through {@link TabManager},
 * so {@code RecipeBookComponentMixin} reads this flag to remember the user's choice.
 */
@Mixin(TabManager.class)
public class TabManagerMixin {

    @Inject(method = "setCurrentTab(Lnet/minecraft/client/gui/components/tabs/Tab;Z)V", at = @At("HEAD"))
    private void clientcraft$markUserSelection(Tab tab, boolean playSound, CallbackInfo ci) {
        ClientCraftTab.userSelectingTab = playSound;
    }

    @Inject(method = "setCurrentTab(Lnet/minecraft/client/gui/components/tabs/Tab;Z)V", at = @At("RETURN"))
    private void clientcraft$clearUserSelection(Tab tab, boolean playSound, CallbackInfo ci) {
        ClientCraftTab.userSelectingTab = false;
    }
}
