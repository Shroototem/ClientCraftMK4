package com.clientcraftmk4.pipeline;

import com.clientcraftmk4.core.InventorySnapshot;
import com.clientcraftmk4.core.TagIndex;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The complete, immutable result snapshot published by the pipeline (plan §4.4).
 * Replaces MK4's ten volatile fields: readers do one volatile read of
 * {@link ResolvePipeline#current()} and get a fully consistent snapshot.
 */
public record ResolveResult(
        List<RecipeCollection> collections,
        Map<RecipeDisplayId, Integer> counts,
        Set<RecipeDisplayId> containerCraftable,
        Set<Item> containerAvailableItems,
        // Rank per collection this result built (0 craftable, 1 container-only, 2 neither).
        // Its key set is exactly the ClientCraft tab's own collections.
        Map<RecipeCollection, Integer> ranks,
        long cacheKey,
        long modelGeneration,
        // The snapshot this result was computed from (immutable): anchors incremental
        // resolves, which diff it against the new snapshot to find changed items.
        InventorySnapshot snapshot,
        // The tag data this result was computed with: incremental resolves diff it against
        // the current data to find tags whose craftable-member order changed. Null if unknown.
        TagIndex.InventoryTags tagState,
        // How this result split each source collection, so the next resolve can reuse them.
        CollectionAssembler.Assembly assembly
) {
    public static final ResolveResult EMPTY = new ResolveResult(
            List.of(), Map.of(), Set.of(), Set.of(), Map.of(), 0, 0,
            InventorySnapshot.EMPTY, null, null);

    /** Returns a copy with a different collection list (used for the first-open placeholder). */
    public ResolveResult withCollections(List<RecipeCollection> c) {
        return new ResolveResult(c, counts, containerCraftable, containerAvailableItems,
                ranks, cacheKey, modelGeneration, snapshot, tagState, assembly);
    }

    /** Craft count of a recipe (0 = not craftable from the inventory). */
    public int count(RecipeDisplayId id) {
        return counts.getOrDefault(id, 0);
    }

    /** True when the recipe is craftable only with container contents. */
    public boolean isContainerCraftable(RecipeDisplayId id) {
        return containerCraftable.contains(id);
    }

    /** Sort rank of a collection; collections this result didn't build rank last (2). */
    public int rank(RecipeCollection collection) {
        return ranks.getOrDefault(collection, 2);
    }

    /** True for collections this result built, i.e. the ClientCraft tab's own. */
    public boolean isAutoCraft(RecipeCollection collection) {
        return ranks.containsKey(collection);
    }
}
