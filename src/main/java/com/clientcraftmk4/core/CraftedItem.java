package com.clientcraftmk4.core;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;

import java.util.List;

public record CraftedItem(
        Item item,
        int outputCount,
        List<IngredientEdge> ingredients,
        RecipeDisplayId recipeId,
        int gridSize,
        int depth
) implements RecipeNode {}
