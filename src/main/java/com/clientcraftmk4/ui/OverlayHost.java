package com.clientcraftmk4.ui;

import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import org.jspecify.annotations.Nullable;

/**
 * Implemented on {@code OverlayRecipeComponent} by its mixin. On 26.4+ the vanilla
 * {@code init} builds its own recipe buttons, so the ingredient-grid overlay is
 * opened through this instead (no-op on older versions, which use {@code init}).
 */
public interface OverlayHost {
    /** Shows the overlay sized to the ingredient-grid UI; keeps the current opener when {@code opener} is null. */
    void clientcraft$openCustom(@Nullable RecipeButton opener);
}
