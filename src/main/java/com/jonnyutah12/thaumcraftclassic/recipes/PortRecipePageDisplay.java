package com.jonnyutah12.thaumcraftclassic.recipes;

import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.research.book.BookRecipePage;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.Optional;

/**
 * What a Thaumonomicon page of one of the port's own recipe families draws as
 * its body (BOOK-R3, t_c3805f4c), read out of the live {@link RecipeManager}.
 *
 * <p>The original's recipe page drew the row object its page carried
 * ({@code GuiResearchRecipe}, per-type draw methods at {@code :313} compound,
 * {@code :546} arcane, {@code :948} crucible, {@code :1077} smelting,
 * {@code :1145} infusion, {@code :1348} infusion-enchantment). The port
 * reaches the same guarantee from the other side, exactly as
 * {@link RecipePageDisplay} does for the vanilla-crafting family: the page
 * state carries only the family and the original's recipes-map key
 * ({@link BookRecipePage}), and this class resolves that against the manager
 * the game is actually crafting with. A row gated out by its
 * {@code neoforge:item_exists} conditions is absent from the manager, so its
 * page draws no body — the display can never advertise a craft the pack
 * cannot perform.</p>
 *
 * <p><b>The join.</b> The shipped rows carry a {@code research} field (the
 * entry that gates them) and, except for the arcane family, an
 * {@code original_key} field (the original's {@code ConfigResearch.recipes}
 * key the page names). Resolution is faithful-first: a live row whose
 * {@code original_key} equals the key the page names wins; otherwise the
 * entry's first live row (lowest id) whose {@code research} equals the entry
 * key. The arcane rows carry no {@code original_key} (measured: 0 of 324), so
 * their pages resolve purely through the research gate — for the 59 single-row
 * arcane entries that is the very row the page names; for the multi-row ones
 * the panel draws the entry's first row, the delta BD-173 records.</p>
 *
 * <p>The {@code compound_crafting} and {@code smelting} page kinds have no
 * family here: no live recipe type backs them (the multiblock-shape rows are
 * ledger {@code not_started}, and the one smelting page's furnace row is not
 * shipped), so they keep the text body under the existing no-draw rule.</p>
 */
public sealed interface PortRecipePageDisplay permits PortRecipePageDisplay.CrucibleBody {

    /** The resolved row's id, as it lives in the live manager. */
    ResourceLocation id();

    /**
     * Resolve the row a page reference names.
     *
     * @param ref        the page's family + original recipes-map key, or null
     * @param entryKey   the entry whose page draws the row (the research gate)
     * @param recipes    the live manager
     * @param registries the lookup the row renders its output through
     * @return the row's picture, or empty when no live row answers the page —
     *     the page then draws its text body
     */
    static Optional<PortRecipePageDisplay> resolve(final BookRecipePage ref, final String entryKey,
                                                   final RecipeManager recipes,
                                                   final HolderLookup.Provider registries) {
        if (ref == null || recipes == null) {
            return Optional.empty();
        }
        return switch (ref.family()) {
            case CRUCIBLE -> CrucibleBody.resolve(ref, entryKey, recipes, registries).map(body -> body);
            // The arcane and infusion families land in the later BOOK-R3
            // family commits; until then their pages keep the text body.
            default -> Optional.empty();
        };
    }

    /** The first stack a slot shows, the way {@link RecipePageDisplay} renders an ingredient. */
    static ItemStack display(final Ingredient ingredient) {
        if (ingredient == null || ingredient.isEmpty() || ingredient.hasNoItems()) {
            return ItemStack.EMPTY;
        }
        final ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? ItemStack.EMPTY : items[0].copy();
    }

    /**
     * The crucible page's picture: the recipe's aspect list, the thrown
     * catalyst, and the output ({@code drawCruciblePage} reads exactly
     * {@code rc.aspects}, {@code rc.catalyst} and {@code rc.getRecipeOutput()},
     * {@code GuiResearchRecipe.java:992, 1009, 1020}).
     *
     * @param id       the row's id in the live manager
     * @param aspects  the recipe's aspect list (drawn in the original's
     *                 {@code getAspectsSorted()} order — the row's own list)
     * @param catalyst the thrown item, first accepted stack of the ingredient
     * @param result   the row's output
     */
    record CrucibleBody(ResourceLocation id, AspectList aspects, ItemStack catalyst,
                        ItemStack result) implements PortRecipePageDisplay {

        /**
         * Resolve one crucible page. The crucible rows' {@code original_key}
         * is the research key (measured on the shipped JSONs: 54/54 rows carry
         * {@code original_key == research}), while the page names the
         * original's recipes-map key ({@code "Nitor"}, {@code "BalancedShard_0"}),
         * so the faithful-first pass never fires for this family and the
         * research gate is the join — the card's measured mechanism.
         */
        static Optional<CrucibleBody> resolve(final BookRecipePage ref, final String entryKey,
                                              final RecipeManager recipes,
                                              final HolderLookup.Provider registries) {
            RecipeHolder<CrucibleRecipe> best = null;
            for (final RecipeHolder<CrucibleRecipe> held : crucibleRows(recipes)) {
                if (entryKey != null && entryKey.equals(held.value().research())
                        && (best == null || held.id().compareTo(best.id()) < 0)) {
                    best = held;
                }
            }
            if (best == null) {
                return Optional.empty();
            }
            final CrucibleRecipe row = best.value();
            return Optional.of(new CrucibleBody(best.id(), row.aspects(),
                    display(row.catalyst()), row.getResultItem(registries).copy()));
        }

        /** The live crucible rows — the sweep the probes measure against. */
        public static java.util.List<RecipeHolder<CrucibleRecipe>> crucibleRows(final RecipeManager recipes) {
            return recipes.getAllRecipesFor(
                    com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogCrucible.CRUCIBLE_TYPE.get());
        }
    }
}
