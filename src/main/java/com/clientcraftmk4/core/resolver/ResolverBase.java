package com.clientcraftmk4.core.resolver;

import com.clientcraftmk4.core.InventoryProvider;
import com.clientcraftmk4.core.RecipeDisplays;
import com.clientcraftmk4.core.RecipeGraph;
import com.clientcraftmk4.core.RecipeGraph.GraphFlatData;
import com.clientcraftmk4.core.RecipeIndex;
import com.clientcraftmk4.core.TagIndex;
import com.clientcraftmk4.core.WorkMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;

import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;

/**
 * State and helpers shared by {@link ResolveContext} and {@link QtyResolveContext}: the model
 * components a context was built from, the memoised recipe outputs, and the tag-pool scan.
 */
public abstract sealed class ResolverBase permits ResolveContext, QtyResolveContext {
    protected final RecipeIndex index;
    protected final TagIndex tags;
    protected final RecipeGraph graph;
    protected final int gridSize;
    private final long modelGeneration;

    ResolverBase(RecipeIndex index, TagIndex tags, RecipeGraph graph, int gridSize, long modelGeneration) {
        this.index = index;
        this.tags = tags;
        this.graph = graph;
        this.gridSize = gridSize;
        this.modelGeneration = modelGeneration;
    }

    /** Model generation this context was built from (stale-cache detection). */
    public long modelGeneration() {
        return modelGeneration;
    }

    /** Grid size this context was built for (stale-cache detection). */
    public int gridSize() {
        return gridSize;
    }

    /**
     * Memoised recipe outputs. The live inventory map is immutable once published (the
     * provider builds fresh maps per read and never mutates them), so map *identity* is an
     * exact change detector: same object ⟹ same content ⟹ cached outputs valid. A changed
     * live map clears the cache, reproducing uncached behavior exactly.
     */
    private Map<Item, Integer> outBasis = null;
    private final Map<RecipeDisplayId, ResolvedOutput> outCache = new HashMap<>();

    private record ResolvedOutput(Item item, int count) {}

    /** Recipe output item under the live inventory (null = unresolvable), memoised. */
    public Item outItem(RecipeDisplayEntry entry) {
        return outFor(entry).item();
    }

    /** Recipe output count under the live inventory (0 = unresolvable), memoised. */
    public int outCount(RecipeDisplayEntry entry) {
        return outFor(entry).count();
    }

    private ResolvedOutput outFor(RecipeDisplayEntry entry) {
        Map<Item, Integer> live = InventoryProvider.latest().inventory();
        if (live != outBasis) {
            outCache.clear();
            outBasis = live;
        }
        ResolvedOutput o = outCache.get(entry.id());
        if (o == null) {
            ItemStack s = RecipeDisplays.resolveSlot(entry.display().result(), live, tags, false);
            o = s.isEmpty() ? new ResolvedOutput(null, 0) : new ResolvedOutput(s.getItem(), s.getCount());
            outCache.put(entry.id(), o);
        }
        return o;
    }

    /**
     * Scans the working map for the most abundant item matching {@code tag}, other than
     * {@code alreadyTried}, and returns its flat id (-1 if none). The global tag indices miss
     * sub-crafted leftovers, hence the working-map scan. Membership is a BitSet read — the
     * registry {@code holder.is(tag)} walk is only the pre-graph fallback. Issue #8: drawing
     * from the most abundant member leaves scarce types (the ones a specific recipe may still
     * need) untouched; ties go to the lower registry id, so the scan order does not matter.
     */
    protected int mostAbundantInWork(WorkMap work, TagKey<Item> tag, Item alreadyTried) {
        GraphFlatData f = graph.flat();
        BitSet bits = tags.flatTagBits(tag);
        int best = -1, bestCount = 0;
        for (int i = 0; i < work.presentSize(); i++) {
            int pid = work.presentIdAt(i);
            int count = work.get(pid);
            if (count <= 0 || count < bestCount) continue;
            Item it = f.idToItem()[pid];
            if (it.equals(alreadyTried)) continue;
            if (count == bestCount && BuiltInRegistries.ITEM.getId(it) >= BuiltInRegistries.ITEM.getId(f.idToItem()[best])) continue;
            boolean matches = bits != null ? bits.get(pid) : it.builtInRegistryHolder().is(tag);
            if (matches) {
                best = pid;
                bestCount = count;
            }
        }
        return best;
    }
}
