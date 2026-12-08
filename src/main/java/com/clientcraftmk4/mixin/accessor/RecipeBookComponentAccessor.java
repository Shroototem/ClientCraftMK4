package com.clientcraftmk4.mixin.accessor;

import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
//? if <26.4 {
import net.minecraft.client.gui.screens.recipebook.RecipeBookTabButton;
//?}
//? if >=26.4 {
/*import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(RecipeBookComponent.class)
public interface RecipeBookComponentAccessor {

    //? if <26.4 {
    @Accessor("tabButtons")
    List<RecipeBookTabButton> getTabButtons();
    //?}

    // 26.4 moved the overlay from RecipeBookPage up to RecipeBookComponent.
    //? if >=26.4 {
    /*@Accessor("overlay")
    OverlayRecipeComponent getOverlay();
    *///?}
}
