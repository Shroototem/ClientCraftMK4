package com.clientcraftmk4.mixin.accessor;

import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RecipeBookPage.class)
public interface RecipeBookPageAccessor {

    //? if <26.4 {
    @Accessor("overlay")
    OverlayRecipeComponent getOverlay();
    //?}

    @Accessor("totalPages")
    int getTotalPages();

    @Accessor("parent")
    RecipeBookComponent<?> getParent();
}
