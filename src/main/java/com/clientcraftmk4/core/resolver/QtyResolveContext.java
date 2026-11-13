package com.clientcraftmk4.core.resolver;

import com.clientcraftmk4.core.Constants;
import com.clientcraftmk4.core.CraftModel;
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
import net.minecraft.world.item.crafting.display.SlotDisplay;

import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Feasibility search — the port of MK4's {@code resolveQty}/{@code trySubCraftQty}/
 * {@code tryTagFallbackQty}, running on the journal-rollback {@link WorkMap}. Satisfies
 * {@code qty} crafts of an entry in a single pass: each slot's per-craft need is multiplied
 * by qty, deficits are sub-crafted in bulk ({@code ceil(deficit/subOutput)} crafts,
 * leftovers retained).
 *
 * <p>{@link #resolve} is the single-craft search ({@code qty = 1}): every deficit is then at
 * most 1, so each sub-craft runs once and keeps {@code subOutput - 1} leftovers and the
 * split-deficit path never runs — exactly MK4's {@code resolve}/{@code trySubCraft}/
 * {@code tryTagFallback}.
 *
 * <p>Subtle behaviours preserved (plan §1.4): MAX_DEPTH 10; inProgress re-entry guard;
 * root-output cycle guard; tag fallback at depth ≤ 1 only; sub-recipe order = recipe-book
 * order; tag fallback picks are deterministic (ties by registry id instead of MK4's undefined
 * HashMap order — plan §7.3).
 *
 * <p>Slot order (issue #8): ingredient slots are processed least-flexible-first
 * ({@link RecipeIndex#resolveSlots}) — type-specific ingredients reserve their items before
 * any tag-flexible pool draw, and pool draws prefer the most abundant member (see
 * {@code tryTagFallbackQty}), so a flexible sub-craft like a chest (any {@code #planks})
 * can no longer consume the specific planks a sibling slot like a birch boat needs.
 */
public final class QtyResolveContext {
    private final RecipeIndex index;
    private final TagIndex tags;
    private final RecipeGraph graph;
    private final int gridSize;
    private final long modelGeneration;

    private QtyResolveContext(RecipeIndex index, TagIndex tags, RecipeGraph graph, int gridSize, long modelGeneration) {
        this.index = index;
        this.tags = tags;
        this.graph = graph;
        this.gridSize = gridSize;
        this.modelGeneration = modelGeneration;
    }

    public static QtyResolveContext of(CraftModel model, int gridSize) {
        return new QtyResolveContext(model.recipeIndex(), model.tagIndex(), model.graph(), gridSize, model.modelGeneration());
    }

    /** Test-friendly factory over explicit components (no Minecraft required). */
    public static QtyResolveContext of(RecipeIndex index, TagIndex tags, RecipeGraph graph, int gridSize) {
        return new QtyResolveContext(index, tags, graph, gridSize, -1);
    }

    /** When true, a deficit no single recipe covers may combine recipes one craft at a time. */
    private boolean splitDeficits;

    public void setSplitDeficits(boolean splitDeficits) {
        this.splitDeficits = splitDeficits;
    }

    /** Model generation this context was built from (stale-cache detection). */
    public long modelGeneration() {
        return modelGeneration;
    }

    /** Grid size this context was built for (stale-cache detection). */
    public int gridSize() {
        return gridSize;
    }

    /** Single-craft feasibility: {@link #resolveQty} with {@code qty = 1} (see class doc). */
    public boolean resolve(RecipeDisplayEntry entry, WorkMap work, List<RecipeDisplayId> stepsOut,
                           Set<Item> inProgress, int depth, Item rootOutput) {
        return resolveQty(entry, work, 1, stepsOut, inProgress, depth, rootOutput);
    }

    public boolean resolveQty(RecipeDisplayEntry entry, WorkMap work, int qty,
                              List<RecipeDisplayId> stepsOut, Set<Item> inProgress,
                              int depth, Item rootOutput) {
        if (depth > Constants.MAX_DEPTH || qty <= 0) return false;
        // Root recipes must fit the open grid (sub-recipes are filtered in trySubCraftQty).
        if (depth == 0 && !RecipeDisplays.fitsInGrid(entry.display(), gridSize)) return false;

        List<SlotDisplay> slots = RecipeDisplays.getSlots(entry);
        if (slots == null || slots.isEmpty()) return false;

        Item outputItem = outItem(entry);
        if (outputItem != null && !inProgress.add(outputItem)) return false;
        if (rootOutput == null) rootOutput = outputItem;

        int mark = work.mark();
        int stepsStart = stepsOut != null ? stepsOut.size() : 0;

        // Least-flexible-first slot order (issue #8): type-specific ingredients reserve
        // their items before tag-flexible pool draws.
        for (SlotDisplay slot : index.resolveSlots(entry)) {
            if (slot instanceof SlotDisplay.Empty) continue;

            // Item fast path: no ItemStack alloc per slot (see RecipeDisplays.resolveSlotItem).
            Item item = RecipeDisplays.resolveSlotItem(slot, work, graph, tags);
            if (item == null) {
                work.rollbackTo(mark);
                rollbackSteps(stepsOut, stepsStart);
                if (outputItem != null) inProgress.remove(outputItem);
                return false;
            }
            int id = graph.id(item);
            int need = qty;

            int have = work.get(id);
            int take = Math.min(have, need);
            if (take > 0) work.consume(id, take);
            int deficit = need - take;

            if (deficit > 0) {
                if (!trySubCraftQty(item, deficit, work, stepsOut, inProgress, depth, rootOutput)
                        && !(depth <= 1 && tryTagFallbackQty(slot, item, deficit, work, stepsOut, inProgress, depth, rootOutput))) {
                    work.rollbackTo(mark);
                    rollbackSteps(stepsOut, stepsStart);
                    if (outputItem != null) inProgress.remove(outputItem);
                    return false;
                }
            }
        }

        if (stepsOut != null) stepsOut.add(entry.id());
        if (outputItem != null) inProgress.remove(outputItem);
        return true;
    }

    private boolean trySubCraftQty(Item item, int deficit, WorkMap work,
                                   List<RecipeDisplayId> stepsOut, Set<Item> inProgress,
                                   int depth, Item rootOutput) {
        List<RecipeDisplayEntry> subs = index.get(item);
        if (subs == null) return false;
        for (int i = 0, len = subs.size(); i < len; i++) {
            RecipeDisplayEntry sub = subs.get(i);
            if (!RecipeDisplays.fitsInGrid(sub.display(), gridSize)) continue;
            int subOutput = outCount(sub);
            if (subOutput <= 0) continue;
            // Precomputed required set (pure slot-tree function, see RecipeIndex):
            // one contains instead of a slot walk per candidate per deficit per attempt.
            if (rootOutput != null && index.requiredItems(sub).contains(rootOutput)) continue;

            int crafts = (deficit + subOutput - 1) / subOutput;
            int mark = work.mark();    // MK4: full-map copy per alternative — now O(1)
            if (resolveQty(sub, work, crafts, stepsOut, inProgress, depth + 1, rootOutput)) {
                int produced = crafts * subOutput;
                work.produce(graph.id(item), produced - deficit); // keep leftovers
                return true;
            }
            work.rollbackTo(mark);
        }
        // No single recipe covers the deficit: combine them one craft at a time. Depth-limited
        // like the tag fallback, because this runs on the failure path.
        if (splitDeficits && depth <= 1 && deficit > 1 && subs.size() > 1) {
            int id = graph.id(item);
            int splitMark = work.mark();
            int stepsStart = stepsOut != null ? stepsOut.size() : 0;
            for (int u = 0; u < deficit; u++) {
                if (work.get(id) > 0) {
                    work.consume(id, 1);
                } else if (!trySubCraftQty(item, 1, work, stepsOut, inProgress, depth, rootOutput)) {
                    work.rollbackTo(splitMark);
                    rollbackSteps(stepsOut, stepsStart);
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    private boolean tryTagFallbackQty(SlotDisplay slot, Item alreadyTried, int deficit, WorkMap work,
                                      List<RecipeDisplayId> stepsOut, Set<Item> inProgress,
                                      int depth, Item rootOutput) {
        if (slot instanceof SlotDisplay.WithRemainder d)
            return tryTagFallbackQty(d.input(), alreadyTried, deficit, work, stepsOut, inProgress, depth, rootOutput);

        if (slot instanceof SlotDisplay.TagSlotDisplay d) {
            TagKey<Item> tag = RecipeDisplays.getSlotTag(d);
            // Issue #8: drain the most abundant matching member first (see mostAbundantInWork).
            int need = deficit;
            while (need > 0) {
                int best = mostAbundantInWork(work, tag, alreadyTried);
                if (best < 0) break;
                int take = Math.min(need, work.get(best));
                work.consume(best, take);
                need -= take;
            }
            if (need <= 0) return true;
            List<Item> craftable = tags.craftableMembers(tag);
            if (craftable != null) {
                for (Item alt : craftable) {
                    if (alt.equals(alreadyTried)) continue;
                    if (trySubCraftQty(alt, need, work, stepsOut, inProgress, depth, rootOutput)) return true;
                }
            }
            return false;
        }

        if (slot instanceof SlotDisplay.Composite d) {
            int need = deficit;
            for (SlotDisplay sub : d.contents()) {
                if (need <= 0) break;
                Item it = RecipeDisplays.resolveSlotItem(sub, work, graph, tags);
                if (it == null || it.equals(alreadyTried)) continue;
                int id = graph.id(it);
                int have = work.get(id);
                int take = Math.min(need, have);
                if (take > 0) { work.consume(id, take); need -= take; }
                if (need > 0 && trySubCraftQty(it, need, work, stepsOut, inProgress, depth, rootOutput)) need = 0;
            }
            return need <= 0;
        }
        return false;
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
    private int mostAbundantInWork(WorkMap work, TagKey<Item> tag, Item alreadyTried) {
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

    private static void rollbackSteps(List<RecipeDisplayId> stepsOut, int stepsStart) {
        if (stepsOut != null) while (stepsOut.size() > stepsStart) stepsOut.removeLast();
    }
}
