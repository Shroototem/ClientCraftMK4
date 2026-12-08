package com.clientcraftmk4.mixin;

import com.clientcraftmk4.core.CraftModel;
import com.clientcraftmk4.core.GameContext;
import com.clientcraftmk4.core.RecipeIndex;
import com.clientcraftmk4.craft.AutoCrafter;
import com.clientcraftmk4.mixin.accessor.RecipeBookComponentAccessor;
import com.clientcraftmk4.pipeline.ResolvePipeline;
import com.clientcraftmk4.pipeline.ResolveResult;
import com.clientcraftmk4.ui.ClientCraftTab;
import com.clientcraftmk4.ui.ScrollController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
//? if >=26.4 {
/*import com.clientcraftmk4.ui.OverlayBuilder;
import com.clientcraftmk4.ui.OverlayHost;
import com.clientcraftmk4.ui.VariantState;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
*///?}
//? if <26.4 {
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.recipebook.RecipeBookTabButton;
//?}
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
//? if <26.3 {
/*import org.lwjgl.glfw.GLFW;
*///?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Tab selection / refresh hijack + {@code tryPlaceRecipe} mode dispatch
 * (plan §13.3 / §13.4 / §14.5). The updateCollections inject owns the
 * auto-switch, the scroll-page registration and the pipeline callback.
 */
@Mixin(RecipeBookComponent.class)
public class RecipeBookComponentMixin {

    @Shadow
    private EditBox searchBox;

    @Shadow
    @Final
    private RecipeBookPage recipeBookPage;

    // 26.4 rebuilt the book on TabManager/TabNavigationBar and moved the overlay here.
    //? if >=26.4 {
    /*@Shadow
    @Final
    private TabManager tabManager;

    @Shadow
    private TabNavigationBar tabBar;

    @Shadow
    @Final
    private OverlayRecipeComponent overlay;

    @Shadow
    private void focusOverlay() {}
    *///?}

    //? if <26.4 {
    @Shadow
    private RecipeBookTabButton selectedTab;

    @Shadow
    private int width;

    @Shadow
    private int height;

    @Shadow
    private int xOffset;
    //?}

    @Unique
    private boolean clientcraft$onClientCraftTab() {
        //? if >=26.4 {
        /*return tabManager.getCurrentTab() instanceof RecipeBookComponent.TabInfo tab && tab.category() instanceof ClientCraftTab;
        *///?}
        //? if <26.4 {
        return selectedTab != null && selectedTab.getCategory() instanceof ClientCraftTab;
        //?}
    }

    //? if >=26.4 {
    /*// Index of the ClientCraft tab in this book's tab bar, or -1 (furnace books etc.).
    @Unique
    private int clientcraft$clientCraftTabIndex() {
        if (tabBar == null) return -1;
        List<Tab> tabs = tabBar.getTabs();
        for (int i = 0; i < tabs.size(); i++) {
            if (tabs.get(i) instanceof RecipeBookComponent.TabInfo tab && tab.category() instanceof ClientCraftTab) return i;
        }
        return -1;
    }

    @Inject(method = "tryOpenOverlay", at = @At("HEAD"), cancellable = true)
    private void clientcraft$openIngredientOverlay(RecipeButton button, CallbackInfoReturnable<Boolean> cir) {
        if (overlay.isVisible()) return;
        AbstractWidget self = (AbstractWidget) (Object) this;
        RecipeCollection ingredients = OverlayBuilder.prepareFromButton(button,
                self.getX() + self.getWidth() / 2, self.getY() + 13 + self.getHeight() / 2);
        if (ingredients == null) return;

        ((OverlayHost) overlay).clientcraft$openCustom(button);
        recipeBookPage.setRecipeGridActive(false);
        focusOverlay();
        cir.setReturnValue(true);
    }

    @Inject(method = "hideOverlay", at = @At("HEAD"))
    private void clientcraft$onHideOverlay(CallbackInfo ci) {
        OverlayBuilder.clearActiveGrid();
        VariantState.clear();
    }

    @Inject(method = "tryPlaceRecipe", at = @At("HEAD"), cancellable = true)
    private void clientcraft$onSelect(RecipeCollection results, RecipeDisplayId recipeId, boolean craftAll, CallbackInfo ci) {
        if (clientcraft$handleSelect(results, recipeId, craftAll) != null) ci.cancel();
    }
    *///?}

    //? if <26.4 {
    @Inject(method = "tryPlaceRecipe", at = @At("HEAD"), cancellable = true)
    private void clientcraft$onSelect(RecipeCollection results, RecipeDisplayId recipeId, boolean craftAll, CallbackInfoReturnable<Boolean> cir) {
        Boolean handled = clientcraft$handleSelect(results, recipeId, craftAll);
        if (handled != null) cir.setReturnValue(handled);
    }

    // The last tab the user chose via a tab-button click. Only explicit clicks
    // write this, and only on books that actually have the ClientCraft tab
    // (crafting table / inventory) — furnace & co. tabs are a different book
    // and must never clear the crafting-book memory.
    @Inject(method = "onTabButtonPress", at = @At("HEAD"))
    private void clientcraft$rememberTabChoice(Button button, CallbackInfo ci) {
        if (!(button instanceof RecipeBookTabButton recipeBookTabButton)) return;
        List<RecipeBookTabButton> tabs = ((RecipeBookComponentAccessor) this).getTabButtons();
        for (RecipeBookTabButton tab : tabs) {
            if (tab.getCategory() instanceof ClientCraftTab) {
                ClientCraftTab.lastTabWasClientCraft = recipeBookTabButton.getCategory() instanceof ClientCraftTab;
                break;
            }
        }
    }
    //?}

    /** AutoCrafter dispatch for a ClientCraft-tab click; null = not ours, let vanilla place it. */
    @Unique
    private Boolean clientcraft$handleSelect(RecipeCollection results, RecipeDisplayId recipeId, boolean craftAll) {
        if (!clientcraft$onClientCraftTab()) return null;
        if (recipeId.index() < 0) return false;

        RecipeDisplayEntry target = null;
        for (RecipeDisplayEntry entry : results.getRecipes()) {
            if (entry.id().equals(recipeId)) { target = entry; break; }
        }
        if (target == null) return false;

        //? if >=26.3 {
        boolean ctrlHeld = Minecraft.getInstance().hasControlDown();
        //?}
        //? if <26.3 {
        /*long window = Minecraft.getInstance().getWindow().handle();
        boolean ctrlHeld = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
        *///?}
        AutoCrafter.Mode mode = !craftAll ? AutoCrafter.Mode.ONCE
                : ctrlHeld ? AutoCrafter.Mode.ALL : AutoCrafter.Mode.STACK;

        AutoCrafter.execute(target, mode);
        return true;
    }

    @Inject(method = "updateCollections", at = @At("HEAD"), cancellable = true)
    private void clientcraft$refreshResults(boolean resetCurrentPage, boolean filteringCraftable, CallbackInfo ci) {
        // Auto-switch to the ClientCraft tab whenever it was the last tab the
        // user selected. Runs on every refresh (not once per screen), so it
        // survives opening other inventories in between.
        //? if >=26.4 {
        /*int ccIndex = clientcraft$clientCraftTabIndex();
        if (ccIndex >= 0) {
            // Tab clicks reach here through TabManager's onSelected callback, so the
            // user's choice is recorded before the auto-switch below looks at it.
            if (ClientCraftTab.userSelectingTab) ClientCraftTab.lastTabWasClientCraft = clientcraft$onClientCraftTab();
            if (ClientCraftTab.lastTabWasClientCraft && !clientcraft$onClientCraftTab()) {
                // Switching re-enters updateCollections on the ClientCraft tab, which does the work.
                tabManager.setCurrentTab(tabBar.getTabs().get(ccIndex), false);
                if (clientcraft$onClientCraftTab()) {
                    ci.cancel();
                    return;
                }
            }
        }
        *///?}
        //? if <26.4 {
        if (ClientCraftTab.lastTabWasClientCraft
                && selectedTab != null && !(selectedTab.getCategory() instanceof ClientCraftTab)) {
            List<RecipeBookTabButton> tabs = ((RecipeBookComponentAccessor) this).getTabButtons();
            for (RecipeBookTabButton tab : tabs) {
                if (tab.getCategory() instanceof ClientCraftTab) {
                    selectedTab.unselect();
                    selectedTab = tab;
                    selectedTab.select();
                    break;
                }
            }
        }
        //?}

        if (!clientcraft$onClientCraftTab()) {
            ScrollController.clearActivePage();
            return;
        }

        ClientCraftTab.lastTabWasClientCraft = true;

        //? if >=26.4 {
        /*int bookLeft = ((AbstractWidget) (Object) this).getX();
        int bookTop = ((AbstractWidget) (Object) this).getY();
        *///?}
        //? if <26.4 {
        int bookLeft = (width - ScrollController.BOOK_WIDTH) / 2 - xOffset;
        int bookTop = (height - ScrollController.BOOK_HEIGHT) / 2;
        //?}
        ScrollController.setActivePage(recipeBookPage, bookLeft, bookTop);

        // Register callback so the background thread can refresh the UI when done
        final boolean fc = filteringCraftable;
        ResolvePipeline.setOnPublished(GameContext.currentScreen(), r -> applyFilteredResults(false, fc));

        applyFilteredResults(resetCurrentPage, filteringCraftable);
        ci.cancel();
    }

    @Unique private ResolveResult clientcraft$lastResult;
    @Unique private String clientcraft$lastQuery = "";
    @Unique private boolean clientcraft$lastFiltering;
    @Unique private List<RecipeCollection> clientcraft$lastFiltered;

    @Unique
    private void applyFilteredResults(boolean resetCurrentPage, boolean filteringCraftable) {
        // A published result must not overwrite a vanilla tab's list.
        if (!clientcraft$onClientCraftTab()) return;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;

        // One pipeline snapshot per refresh (was a volatile read per rank comparison
        // plus one per container check); the memoized list below skips the whole
        // filter+sort when nothing it depends on changed.
        ResolveResult rr = ResolvePipeline.current();
        String query = searchBox != null ? searchBox.getValue().toLowerCase(Locale.ROOT) : "";

        List<RecipeCollection> filtered;
        if (rr == clientcraft$lastResult && query.equals(clientcraft$lastQuery)
                && filteringCraftable == clientcraft$lastFiltering && clientcraft$lastFiltered != null) {
            filtered = new ArrayList<>(clientcraft$lastFiltered);
        } else {
            filtered = computeFilteredResults(client, rr, query, filteringCraftable);
            clientcraft$lastResult = rr;
            clientcraft$lastQuery = query;
            clientcraft$lastFiltering = filteringCraftable;
            clientcraft$lastFiltered = filtered;
            // Defensive copy on the way out so vanilla can never mutate the cached list.
            filtered = new ArrayList<>(filtered);
        }

        recipeBookPage.updateCollections(filtered, resetCurrentPage, filteringCraftable);
    }

    @Unique
    private List<RecipeCollection> computeFilteredResults(Minecraft client, ResolveResult rr,
                                                          String query, boolean filteringCraftable) {
        List<RecipeCollection> list = client.player.getRecipeBook()
                .getCollection(ClientCraftTab.INSTANCE);
        List<RecipeCollection> filtered = new ArrayList<>(list);
        filtered.removeIf(coll -> !coll.hasAnySelected());

        CraftModel model = CraftModel.current();
        if (model != null) {
            if (!query.isEmpty()) {
                RecipeIndex index = model.recipeIndex();
                filtered.removeIf(coll -> {
                    for (RecipeDisplayEntry entry : coll.getRecipes()) {
                        String name = index.lowerCaseDisplayName(entry);
                        if (!name.isEmpty() && name.contains(query)) return false;
                    }
                    return true;
                });
            }
        }

        if (filteringCraftable) {
            filtered.removeIf(coll -> {
                if (coll.hasCraftable()) return false;
                for (RecipeDisplayEntry entry : coll.getRecipes()) {
                    if (rr.isContainerCraftable(entry.id())) return false;
                }
                return true;
            });
        }

        filtered.sort(Comparator.comparingInt(rr::rank));
        return filtered;
    }
}
