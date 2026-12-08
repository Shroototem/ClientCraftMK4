package com.clientcraftmk4.mixin;

import com.clientcraftmk4.ui.ClientCraftTab;
import net.minecraft.client.gui.screens.recipebook.CraftingRecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Injects the ClientCraft tab into the crafting recipe book's tab list. */
@Mixin(CraftingRecipeBookComponent.class)
public class CraftingRecipeBookComponentMixin {

    @ModifyArg(
            method = "<init>",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookComponent;<init>(Lnet/minecraft/world/inventory/RecipeBookMenu;Ljava/util/List;)V"),
            index = 1
    )
    private static List<RecipeBookComponent.TabInfo> clientcraft$addTab(List<RecipeBookComponent.TabInfo> tabs) {
        List<RecipeBookComponent.TabInfo> extended = new ArrayList<>(tabs);
        // 26.4 added a tab name (shown as the tab button's narration/tooltip message).
        //? if >=26.4 {
        /*extended.add(new RecipeBookComponent.TabInfo(Items.CRAFTING_TABLE.getDefaultInstance(), Optional.empty(), ClientCraftTab.INSTANCE,
                Component.literal("ClientCraft")));
        *///?}
        //? if <26.4 {
        extended.add(new RecipeBookComponent.TabInfo(Items.CRAFTING_TABLE.getDefaultInstance(), Optional.empty(), ClientCraftTab.INSTANCE));
        //?}
        return extended;
    }
}
