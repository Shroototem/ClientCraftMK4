package com.clientcraftmk4.mixin;

import com.clientcraftmk4.core.CraftModel;
import com.clientcraftmk4.core.GameContext;
import com.clientcraftmk4.core.RecipeDisplays;
import com.clientcraftmk4.mixin.accessor.RecipeCollectionAccessor;
import com.clientcraftmk4.pipeline.ResolvePipeline;
import com.clientcraftmk4.pipeline.ResolveResult;
import com.clientcraftmk4.ui.OverlayBuilder;
import com.clientcraftmk4.ui.OverlayHost;
import com.clientcraftmk4.ui.VariantState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import net.minecraft.client.input.MouseButtonEvent;
//? if >=26.4 {
/*import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
*///?}
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//?}
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * Thin shim over vanilla's {@code OverlayRecipeComponent}: click handling
 * (variant arrows / grid craft, plan §14.3) and grid rendering all defer to
 * {@link OverlayBuilder} / {@link VariantState}. Constants and layout math live
 * here for render; the logic lives in named classes.
 */
@Mixin(OverlayRecipeComponent.class)
public class OverlayRecipeComponentMixin implements OverlayHost {

    @Shadow
    private RecipeCollection collection;

    // 26.4 rebuilt the overlay as an AbstractContainerWidget: visibility and position
    // live in AbstractWidget, and recipes are placed through the book's RecipePlacer.
    //? if >=26.4 {
    /*@Shadow
    @Final
    private List<?> recipeButtons;

    @Shadow
    private @Nullable RecipeButton opener;

    @Shadow
    @Final
    private RecipeBookComponent.RecipePlacer recipePlacer;
    *///?}

    //? if <26.4 {
    @Shadow
    private boolean isVisible;

    @Shadow
    private @Nullable RecipeDisplayId lastRecipeClicked;

    @Inject(method = "setVisible", at = @At("HEAD"))
    private void clientcraft$onSetVisible(boolean visible, CallbackInfo ci) {
        if (!visible) {
            OverlayBuilder.clearActiveGrid();
            VariantState.clear();
        }
    }
    //?}

    @Unique
    private boolean clientcraft$visible() {
        //? if >=26.4 {
        /*return ((AbstractWidget) (Object) this).isVisible();
        *///?}
        //? if <26.4 {
        return this.isVisible;
        //?}
    }

    /** Forgets the last clicked overlay recipe so vanilla doesn't replay it (no such field on 26.4+). */
    @Unique
    private void clientcraft$clearLastClicked() {
        //? if <26.4 {
        clientcraft$clearLastClicked();
        //?}
    }

    @Override
    public void clientcraft$openCustom(@Nullable RecipeButton opener) {
        //? if >=26.4 {
        /*if (opener != null) this.opener = opener;
        // No vanilla buttons: the grid UI is drawn and clicked by this mixin.
        this.recipeButtons.clear();
        int gridPixelSize = 3 * TILE_SIZE;
        int w = gridPixelSize + 2 * BORDER + RESULT_PANEL_GAP + RESULT_PANEL_WIDTH;
        int h = gridPixelSize + 2 * BORDER + COUNTER_HEIGHT;
        AbstractWidget self = (AbstractWidget) (Object) this;
        self.setRectangle(w + 2 * UI_MARGIN, h + 2 * UI_MARGIN, uiOriginX() - UI_MARGIN, uiOriginY() - UI_MARGIN);
        self.setVisible(true);
        *///?}
    }

    @Unique
    private static final Identifier OVERLAY_RECIPE = Identifier.withDefaultNamespace("recipe_book/overlay_recipe");

    @Unique private static final int TILE_SIZE = 24;
    @Unique private static final int BORDER = 4;
    @Unique private static final int COUNTER_HEIGHT = 14;
    @Unique private static final int ARROW_BTN_WIDTH = 14;
    @Unique private static final int ARROW_BTN_COLOR = 0xFF6A6A6A;
    @Unique private static final int RESULT_PANEL_WIDTH = 28;
    @Unique private static final int RESULT_PANEL_GAP = 3;
    @Unique private static final int UI_MARGIN = 5;
    // Mouse button ids: 26.3 renumbered them (left 0→1, right 1→3).
    //? if >=26.3 {
    @Unique private static final int LEFT_BUTTON = 1;
    @Unique private static final int RIGHT_BUTTON = 3;
    //?}
    //? if <26.3 {
    /*@Unique private static final int LEFT_BUTTON = 0;
    @Unique private static final int RIGHT_BUTTON = 1;
    *///?}

    /**
     * Single-entry tooltip cache: grid/result stacks are stable object refs between
     * overlay rebuilds and their tooltip content is a pure function of the stack, so
     * rebuilding the Component list every frame while hovering is pure waste.
     * Identity-keyed — a rebuilt overlay swaps stack instances and recomputes once.
     */
    @Unique private ItemStack clientcraft$tipStack;
    @Unique private List<net.minecraft.network.chat.Component> clientcraft$tipLines = List.of();

    @Unique
    private List<net.minecraft.network.chat.Component> clientcraft$tooltipFor(ItemStack stack) {
        if (stack != clientcraft$tipStack) {
            clientcraft$tipStack = stack;
            clientcraft$tipLines = Screen.getTooltipFromItem(Minecraft.getInstance(), stack);
        }
        return clientcraft$tipLines;
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void clientcraft$onMouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (!clientcraft$visible()) return;
        OverlayBuilder.IngredientGrid grid = OverlayBuilder.getActiveGrid();
        if (grid == null) return;

        int mouseX = (int) event.x();
        int mouseY = (int) event.y();

        int gridPixelSize = 3 * TILE_SIZE;
        int overlayW = gridPixelSize + 2 * BORDER;
        int overlayH = gridPixelSize + 2 * BORDER + COUNTER_HEIGHT;
        int uiX = uiOriginX();
        int uiY = uiOriginY();

        // Only clicks inside the UI area are ours; anything outside falls
        // through to vanilla, which closes the overlay.
        if (mouseX < uiX - UI_MARGIN || mouseX > uiX + overlayW + RESULT_PANEL_GAP + RESULT_PANEL_WIDTH + UI_MARGIN
                || mouseY < uiY - UI_MARGIN || mouseY > uiY + overlayH + UI_MARGIN) {
            clientcraft$clearLastClicked();
            cir.setReturnValue(false);
            return;
        }

        // Every click starts by clearing the previous action. Otherwise a right-click
        // that consumes without acting (e.g. on the output panel) leaves the last
        // crafted recipe in this field, and RecipeBookPage replays it as a craft.
        clientcraft$clearLastClicked();

        // Right-click on an ingredient tile → navigate to that item's recipe
        if (event.button() == RIGHT_BUTTON) {
            int col = (mouseX - (uiX + BORDER)) / TILE_SIZE;
            int row = (mouseY - (uiY + BORDER)) / TILE_SIZE;
            if (col >= 0 && col < 3 && row >= 0 && row < 3) {
                ItemStack stack = grid.get(row * 3 + col);
                if (!stack.isEmpty()) {
                    openIngredientRecipe(stack.getItem());
                    cir.setReturnValue(true);
                    return;
                }
            }
            cir.setReturnValue(true);
            return;
        }

        if (event.button() != LEFT_BUTTON) {
            cir.setReturnValue(true);
            return;
        }

        // Variant arrows (left/right)
        int counterY = uiY + gridPixelSize + 2 * BORDER;
        if (VariantState.getActiveVariantCount() > 1 && mouseY >= counterY && mouseY <= counterY + COUNTER_HEIGHT) {
            int leftBtn = uiX + BORDER;
            int leftBtnRight = leftBtn + ARROW_BTN_WIDTH;
            int rightBtnLeft = uiX + overlayW - BORDER - ARROW_BTN_WIDTH;
            int rightBtnRight = rightBtnLeft + ARROW_BTN_WIDTH;

            boolean handled = false;
            if (mouseX >= leftBtn && mouseX <= leftBtnRight) {
                RecipeDisplayEntry entry = VariantState.cycleActiveVariant(-1);
                if (entry != null) OverlayBuilder.showVariant((OverlayRecipeComponent) (Object) this, entry);
                handled = true;
            } else if (mouseX >= rightBtnLeft && mouseX <= rightBtnRight) {
                RecipeDisplayEntry entry = VariantState.cycleActiveVariant(1);
                if (entry != null) OverlayBuilder.showVariant((OverlayRecipeComponent) (Object) this, entry);
                handled = true;
            }

            if (handled) {
                clientcraft$clearLastClicked();
                cir.setReturnValue(true);
                return;
            }
        }

        // Check result slot click → craft current variant
        int panelY = uiY + (gridPixelSize + 2 * BORDER - RESULT_PANEL_WIDTH) / 2;
        int panelX = uiX + overlayW + RESULT_PANEL_GAP;
        boolean inResult = mouseX >= panelX && mouseX <= panelX + RESULT_PANEL_WIDTH
                && mouseY >= panelY && mouseY <= panelY + RESULT_PANEL_WIDTH;

        if (inResult) {
            RecipeDisplayEntry target = VariantState.getActiveVariant();
            RecipeCollection activeColl = VariantState.getActiveCollection();
            // Only act on a recipe the planner can craft from the physical inventory. This
            // also rejects a 3x3 recipe viewed from the 2x2 inventory, which would otherwise
            // be placed as its top-left 2x2 subset and could craft a different item.
            if (target != null && activeColl != null && OverlayBuilder.canCraft(target)) {
                //? if >=26.4 {
                /*// The book's placer is tryPlaceRecipe, whose inject runs the AutoCrafter.
                this.recipePlacer.placeRecipe(activeColl, target.id(), event.hasShiftDown());
                *///?}
                //? if <26.4 {
                // Setting these makes vanilla's subsequent tryPlaceRecipe fire —
                // no extra AutoCrafter call here, that would double-craft (§14.4).
                this.lastRecipeClicked = target.id();
                this.collection = activeColl;
                //?}
                cir.setReturnValue(true);
                return;
            }
        }

        // Click inside the UI that isn't an action: consume it so the overlay
        // stays open instead of closing.
        clientcraft$clearLastClicked();
        cir.setReturnValue(true);
    }

    @Unique
    private int uiOriginX() {
        int gridPixelSize = 3 * TILE_SIZE;
        int totalW = gridPixelSize + 2 * BORDER + RESULT_PANEL_GAP + RESULT_PANEL_WIDTH;
        return VariantState.getOverlayCenterX() - totalW / 2;
    }

    @Unique
    private int uiOriginY() {
        int gridPixelSize = 3 * TILE_SIZE;
        int totalH = gridPixelSize + 2 * BORDER + COUNTER_HEIGHT;
        return VariantState.getOverlayCenterY() - totalH / 2;
    }

    /** Rebuilds the overlay around the recipe(s) producing {@code item}. */
    @Unique
    private void openIngredientRecipe(Item item) {
        CraftModel model = CraftModel.current();
        if (model == null) return;
        List<RecipeDisplayEntry> recipes = model.recipeIndex().get(item);
        if (recipes == null || recipes.isEmpty()) return;

        ResolveResult rr = ResolvePipeline.current();
        List<RecipeDisplayEntry> variants = new ArrayList<>();
        for (RecipeDisplayEntry entry : recipes) {
            if (rr.count(entry.id()) > 0 || rr.isContainerCraftable(entry.id())) {
                variants.add(entry);
            }
        }
        if (variants.isEmpty()) variants.addAll(recipes);

        RecipeCollection coll = new RecipeCollection(variants);
        RecipeCollectionAccessor acc = (RecipeCollectionAccessor) coll;
        for (RecipeDisplayEntry entry : variants) {
            acc.displayable().add(entry.id());
            if (rr.count(entry.id()) > 0 || rr.isContainerCraftable(entry.id())) {
                acc.craftable().add(entry.id());
            }
        }

        int initialIndex = 0;
        for (int i = 0; i < variants.size(); i++) {
            if (rr.count(variants.get(i).id()) > 0) {
                initialIndex = i;
                break;
            }
        }

        RecipeDisplayEntry target = variants.get(initialIndex);
        RecipeCollection ingredientCollection = OverlayBuilder.buildIngredientCollection(target);
        if (ingredientCollection == null) return;

        VariantState.setActiveVariants(variants, initialIndex, coll);
        OverlayBuilder.initOverlay((OverlayRecipeComponent) (Object) this, ingredientCollection);
        clientcraft$clearLastClicked();
    }

    //? if >=26.4 {
    /*@Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
    private void clientcraft$renderIngredientGrid(GuiGraphicsExtractor context, CallbackInfo ci) {
        if (clientcraft$renderGrid(context, context.mouseX(), context.mouseY())) ci.cancel();
    }
    *///?}
    //? if <26.4 {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void clientcraft$renderIngredientGrid(GuiGraphicsExtractor context, int mouseX, int mouseY, float deltaTicks, CallbackInfo ci) {
        if (clientcraft$renderGrid(context, mouseX, mouseY)) ci.cancel();
    }
    //?}

    @Unique
    private void clientcraft$blitPanel(GuiGraphicsExtractor context, int x, int y, int w, int h) {
        //? if >=26.4 {
        /*context.blitSprite(GuiPipeline.TEXTURED, OVERLAY_RECIPE, x, y, w, h);
        *///?}
        //? if <26.4 {
        context.blitSprite(RenderPipelines.GUI_TEXTURED, OVERLAY_RECIPE, x, y, w, h);
        //?}
    }

    @Unique
    private void clientcraft$itemTooltip(GuiGraphicsExtractor context, ItemStack stack, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        //? if >=26.4 {
        /*context.setTooltipForNextFrame(mc.font, stack, mouseX, mouseY);
        *///?}
        //? if <26.4 {
        context.setComponentTooltipForNextFrame(mc.font, clientcraft$tooltipFor(stack), mouseX, mouseY,
                stack.get(DataComponents.TOOLTIP_STYLE));
        //?}
    }

    /** Draws the ingredient-grid UI; false when the overlay isn't showing one (vanilla draws). */
    @Unique
    private boolean clientcraft$renderGrid(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        if (!clientcraft$visible()) return false;

        OverlayBuilder.IngredientGrid grid = OverlayBuilder.getActiveGrid();
        if (grid == null) return false;

        OverlayBuilder.refreshActiveGridForFrame();

        int gridPixelSize = 3 * TILE_SIZE;
        int overlayW = gridPixelSize + 2 * BORDER;
        int overlayH = gridPixelSize + 2 * BORDER + COUNTER_HEIGHT;
        int lineColor = 0xFF373737;
        int backdropColor = 0xBF000000;

        int uiX = uiOriginX();
        int uiY = uiOriginY();

        int panelWidth = RESULT_PANEL_WIDTH + RESULT_PANEL_GAP;
        context.fill(uiX - UI_MARGIN, uiY - UI_MARGIN,
                uiX + overlayW + panelWidth + UI_MARGIN, uiY + overlayH + UI_MARGIN, backdropColor);

        clientcraft$blitPanel(context, uiX, uiY, overlayW, gridPixelSize + 2 * BORDER);

        context.fill(uiX, uiY + gridPixelSize + 2 * BORDER,
                uiX + overlayW, uiY + overlayH, 0xFF555555);
        context.fill(uiX, uiY + gridPixelSize + 2 * BORDER,
                uiX + overlayW, uiY + gridPixelSize + 2 * BORDER + 1, lineColor);

        // The overlay always draws a 3x3 reference grid, but the inventory only exposes
        // a 2x2 crafting grid. When the viewed recipe needs more than that, mark only the
        // top-left gridSize x gridSize cells as usable: dim the rest and outline the area
        // the player can actually fill, so an uncraftable recipe is visually obvious.
        int gridSize = GameContext.gridSize();
        RecipeDisplayEntry active = VariantState.getActiveVariant();
        boolean tooLargeForGrid = active != null && !RecipeDisplays.fitsInGrid(active.display(), gridSize);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int idx = row * 3 + col;
                int tileX = uiX + BORDER + col * TILE_SIZE;
                int tileY = uiY + BORDER + row * TILE_SIZE;
                boolean outsideGrid = tooLargeForGrid && (row >= gridSize || col >= gridSize);

                int color = outsideGrid ? 0xFF2B2B2B
                          : grid.hasCraftable(idx) ? 0xFF8B8B8B
                          : grid.isInContainer(idx) ? 0xFF7B2FBE : 0xFF555555;
                context.fill(tileX, tileY, tileX + TILE_SIZE, tileY + TILE_SIZE, color);

                if (col > 0) context.fill(tileX, tileY, tileX + 1, tileY + TILE_SIZE, lineColor);
                if (row > 0) context.fill(tileX, tileY, tileX + TILE_SIZE, tileY + 1, lineColor);

                ItemStack stack = grid.get(idx);
                if (!stack.isEmpty()) {
                    int ix = tileX + 4, iy = tileY + 4;
                    context.item(stack, ix, iy);
                    context.itemDecorations(Minecraft.getInstance().font, stack, ix, iy);

                    if (mouseX >= tileX && mouseX < tileX + TILE_SIZE && mouseY >= tileY && mouseY < tileY + TILE_SIZE) {
                        clientcraft$itemTooltip(context, stack, mouseX, mouseY);
                    }
                }

                // Dim ingredients that fall outside the usable grid after the item is
                // drawn, so the whole out-of-bounds region reads as disabled.
                if (outsideGrid) {
                    context.fill(tileX, tileY, tileX + TILE_SIZE, tileY + TILE_SIZE, 0x99000000);
                }
            }
        }

        if (tooLargeForGrid) {
            int usableW = gridSize * TILE_SIZE;
            int usableH = gridSize * TILE_SIZE;
            int bx = uiX + BORDER;
            int by = uiY + BORDER;
            int warning = 0xFFFF5555;
            // Inset outline marking the cells that fit the open crafting grid.
            context.fill(bx, by, bx + usableW, by + 1, warning);
            context.fill(bx, by + usableH - 1, bx + usableW, by + usableH, warning);
            context.fill(bx, by, bx + 1, by + usableH, warning);
            context.fill(bx + usableW - 1, by, bx + usableW, by + usableH, warning);
        }

        int count = VariantState.getActiveVariantCount();

        // Result panel: the current variant's output item + count, to the right
        // of the ingredient grid, so recipes with different output amounts are
        // distinguishable while cycling variants.
        if (active != null) {
            ItemStack result = grid.result();
            if (!result.isEmpty()) {
                int panelY = uiY + (gridPixelSize + 2 * BORDER - RESULT_PANEL_WIDTH) / 2;
                int panelX = uiX + overlayW + RESULT_PANEL_GAP;
                clientcraft$blitPanel(context, panelX, panelY, RESULT_PANEL_WIDTH, RESULT_PANEL_WIDTH);
                context.fill(panelX + BORDER, panelY + BORDER,
                        panelX + RESULT_PANEL_WIDTH - BORDER, panelY + RESULT_PANEL_WIDTH - BORDER, 0xFF8B8B8B);

                int iconX = panelX + (RESULT_PANEL_WIDTH - 16) / 2;
                int iconY = panelY + (RESULT_PANEL_WIDTH - 16) / 2;
                context.item(result, iconX, iconY);
                context.itemDecorations(Minecraft.getInstance().font, result, iconX, iconY);

                if (mouseX >= panelX && mouseX < panelX + RESULT_PANEL_WIDTH
                        && mouseY >= panelY && mouseY < panelY + RESULT_PANEL_WIDTH) {
                    clientcraft$itemTooltip(context, result, mouseX, mouseY);
                }
            }
        }

        if (count > 1) {
            Font font = Minecraft.getInstance().font;
            int index = VariantState.getActiveVariantIndex();
            String text = (index + 1) + "/" + count;
            int textW = font.width(text);
            int textX = uiX + (overlayW - textW) / 2;
            int counterY = uiY + gridPixelSize + 2 * BORDER;
            int textY = counterY + (COUNTER_HEIGHT - font.lineHeight) / 2 + 1;

            int btnTop = counterY + 1;
            int btnBot = counterY + COUNTER_HEIGHT;
            int leftBtnRight = uiX + BORDER + ARROW_BTN_WIDTH;
            int rightBtnLeft = uiX + overlayW - BORDER - ARROW_BTN_WIDTH;

            context.fill(uiX + BORDER, btnTop, leftBtnRight, btnBot, ARROW_BTN_COLOR);
            context.fill(rightBtnLeft, btnTop, rightBtnLeft + ARROW_BTN_WIDTH, btnBot, ARROW_BTN_COLOR);

            context.text(font, text, textX, textY, 0xFFFFFFFF);

            int leftArrowX = uiX + BORDER + (ARROW_BTN_WIDTH - font.width("<")) / 2;
            int rightArrowX = rightBtnLeft + (ARROW_BTN_WIDTH - font.width(">")) / 2;
            context.text(font, "<", leftArrowX, textY, 0xFFFFFFFF);
            context.text(font, ">", rightArrowX, textY, 0xFFFFFFFF);
        }

        return true;
    }
}
