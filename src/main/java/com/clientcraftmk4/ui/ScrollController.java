package com.clientcraftmk4.ui;

import com.clientcraftmk4.core.GameContext;
//? if >=26.4 {
/*import com.clientcraftmk4.mixin.accessor.RecipeBookComponentAccessor;
*///?}
import com.clientcraftmk4.mixin.accessor.RecipeBookPageAccessor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;

import java.lang.ref.WeakReference;

/**
 * Scroll-wheel dispatch: overlay variant cycling → overlay no-op → book page
 * cycling (plan §13.7). Also owns the active book page reference with its
 * owning-screen guard so closed screens can't hijack scrolling.
 */
public final class ScrollController {
    /** Size of the vanilla recipe book panel, in GUI pixels. */
    public static final int BOOK_WIDTH = 147;
    public static final int BOOK_HEIGHT = 166;

    private static volatile WeakReference<RecipeBookPage> activeRecipeBookPage = new WeakReference<>(null);
    private static volatile WeakReference<Screen> activeRecipeBookScreen = new WeakReference<>(null);
    private static volatile int bookLeft, bookTop;

    private ScrollController() {}

    public static void setActivePage(RecipeBookPage page, int left, int top) {
        // setActivePage runs on every updateCollections: skip the WeakReference churn
        // when the referents haven't actually changed (same page, same screen).
        Screen currentScreen = GameContext.currentScreen();
        if (activeRecipeBookPage.get() != page) activeRecipeBookPage = new WeakReference<>(page);
        if (activeRecipeBookScreen.get() != currentScreen) {
            activeRecipeBookScreen = new WeakReference<>(currentScreen);
        }
        bookLeft = left;
        bookTop = top;
    }

    public static void clearActivePage() {
        if (activeRecipeBookPage.get() != null) activeRecipeBookPage = new WeakReference<>(null);
        if (activeRecipeBookScreen.get() != null) activeRecipeBookScreen = new WeakReference<>(null);
    }

    /** The active page, or null if the owning screen is no longer open or the book is hidden. */
    public static RecipeBookPage activePage() {
        Screen current = GameContext.currentScreen();
        Screen owner = activeRecipeBookScreen.get();
        if (current == null || current != owner) return null;
        RecipeBookPage page = activeRecipeBookPage.get();
        if (page == null || !((RecipeBookPageAccessor) page).getParent().isVisible()) return null;
        return page;
    }

    private static OverlayRecipeComponent overlayOf(RecipeBookPage page) {
        //? if >=26.4 {
        /*return ((RecipeBookComponentAccessor) ((RecipeBookPageAccessor) page).getParent()).getOverlay();
        *///?}
        //? if <26.4 {
        return ((RecipeBookPageAccessor) page).getOverlay();
        //?}
    }

    private static boolean isMouseOverBook(double mouseX, double mouseY) {
        return mouseX >= bookLeft && mouseX < bookLeft + BOOK_WIDTH
                && mouseY >= bookTop && mouseY < bookTop + BOOK_HEIGHT;
    }

    /**
     * Handles a scroll event; returns true when vanilla scrolling must be cancelled.
     * Priority: overlay variant cycle (variants > 1) → overlay visible (no-op, let
     * vanilla continue) → page cycle when hovering the book.
     */
    public static boolean handleScroll(RecipeBookPage page, int totalPages,
                                       double mouseX, double mouseY, double yoffset) {
        if (page == null) return false;
        if (yoffset == 0) return false;

        OverlayRecipeComponent overlay = overlayOf(page);

        // Priority 1: overlay variant cycling
        if (overlay != null && overlay.isVisible() && VariantState.getActiveVariantCount() > 1) {
            int delta = yoffset > 0 ? -1 : 1;
            RecipeDisplayEntry next = VariantState.cycleActiveVariant(delta);
            if (next != null) OverlayBuilder.showVariant(overlay, next);
            return true;
        }

        // Block page cycling when the overlay is open (even with only 1 variant)
        if (overlay != null && overlay.isVisible()) return false;

        // Priority 2: page cycling — only when hovering over the recipe book area
        if (totalPages <= 1) return false;
        if (!isMouseOverBook(mouseX, mouseY)) return false;

        ((RecipeBookPageCycleAccessor) page).clientcraft$cyclePage((int) -Math.signum(yoffset));
        return true;
    }
}
