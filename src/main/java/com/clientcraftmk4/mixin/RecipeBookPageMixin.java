package com.clientcraftmk4.mixin;

import com.clientcraftmk4.ui.OverlayBuilder;
import com.clientcraftmk4.ui.RecipeBookPageCycleAccessor;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Page cycling for the scroll wheel (plan §5.4 A4) and, before 26.4, the
 * right-click → ingredient-grid overlay (plan §13.6). 26.4 moved the overlay to
 * {@code RecipeBookComponent}, where {@code RecipeBookComponentMixin} opens it.
 */
@Mixin(RecipeBookPage.class)
public class RecipeBookPageMixin implements RecipeBookPageCycleAccessor {

    @Shadow
    private int currentPage;

    @Shadow
    private int totalPages;

    @Shadow
    private void updateButtonsForPage() {}

    @Override
    public void clientcraft$cyclePage(int delta) {
        int next = currentPage + delta;
        if (next >= 0 && next < totalPages) {
            currentPage = next;
            updateButtonsForPage();
        }
    }

    // Right mouse button id: 26.3 renumbered mouse buttons (left 0→1, right 1→3).
    //? if >=26.3 {
    @Unique private static final int RIGHT_BUTTON = 3;
    //?}
    //? if <26.3 {
    /*@Unique private static final int RIGHT_BUTTON = 1;
    *///?}

    //? if <26.4 {
    @Shadow
    @Final
    private List<RecipeButton> buttons;

    @Shadow
    @Final
    private OverlayRecipeComponent overlay;

    @Shadow
    private RecipeDisplayId lastClickedRecipe;

    @Shadow
    private RecipeCollection lastClickedRecipeCollection;

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void clientcraft$onRightClick(MouseButtonEvent event, int left, int top, int width, int height, boolean bl, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() != RIGHT_BUTTON) return;
        if (overlay.isVisible()) return;

        for (RecipeButton button : buttons) {
            if (!button.visible) continue;
            if (!button.isMouseOver(event.x(), event.y())) continue;

            RecipeCollection ingredients = OverlayBuilder.prepareFromButton(button, left + width / 2, top + 13 + height / 2);
            if (ingredients == null) return;

            OverlayBuilder.initOverlay(overlay, ingredients);

            // This return skips vanilla's reset, so the caller would otherwise re-place the last left-click.
            lastClickedRecipe = null;
            lastClickedRecipeCollection = null;
            cir.setReturnValue(true);
            return;
        }
    }
    //?}
}
