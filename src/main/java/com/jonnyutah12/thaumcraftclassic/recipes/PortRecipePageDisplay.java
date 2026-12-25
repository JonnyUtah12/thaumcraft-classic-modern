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
public sealed interface PortRecipePageDisplay permits PortRecipePageDisplay.CrucibleBody,
        PortRecipePageDisplay.ArcaneBody {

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
            case ARCANE -> ArcaneBody.resolve(ref, entryKey, recipes).map(body -> body);
            // The infusion families land in the final BOOK-R3 family commit;
            // until then their pages keep the text body.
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

    /**
     * The arcane page's picture: the row's aspect list, its output, and the
     * 3x3 ingredient grid as the original laid it out — shaped rows walk
     * {@code items[i + j * rw]} over {@code (16 + i * 32, 66 + j * 32)}
     * ({@code GuiResearchRecipe.java:651-676}), shapeless rows walk the flat
     * list over {@code (16 + i % 3 * 32, 66 + i / 3 * 32)} ({@code :705-716}),
     * both capped at nine cells.
     *
     * @param id      the row's id in the live manager
     * @param aspects the recipe's aspect list (drawn in the row's own sorted
     *                order, one centred row — {@code :591-605})
     * @param result  the row's output ({@code :624})
     * @param cells   nine display stacks, index {@code row * 3 + column},
     *                {@link ItemStack#EMPTY} for a blank cell
     */
    record ArcaneBody(ResourceLocation id, AspectList aspects, ItemStack result,
                      java.util.List<ItemStack> cells) implements PortRecipePageDisplay {

        /**
         * Resolve one arcane page. The arcane rows carry no {@code original_key}
         * (measured: 0 of 324), so the join is the research gate alone: a live
         * row whose {@code research} is the entry, or whose {@code research_all}
         * names it (the sceptre rows gate on three entries at once). The lowest
         * id wins — the original cycled the gate's whole array, the delta
         * BD-173 records.
         */
        static Optional<ArcaneBody> resolve(final BookRecipePage ref, final String entryKey,
                                            final RecipeManager recipes) {
            RecipeHolder<ArcaneWorkbenchRecipe> best = null;
            for (final RecipeHolder<ArcaneWorkbenchRecipe> held : arcaneRows(recipes)) {
                if (entryKey != null && gatesEntry(held.value(), entryKey)
                        && (best == null || held.id().compareTo(best.id()) < 0)) {
                    best = held;
                }
            }
            if (best == null) {
                return Optional.empty();
            }
            final ArcaneWorkbenchRecipe row = best.value();
            final java.util.List<ItemStack> cells = new java.util.ArrayList<>(
                    java.util.Collections.nCopies(9, ItemStack.EMPTY));
            if (!row.pattern().isEmpty()) {
                final int width = Math.min(row.width(), ArcanePageLayout.COLUMNS);
                final int height = Math.min(row.height(), ArcanePageLayout.ROWS);
                for (int j = 0; j < height && j < row.pattern().size(); j++) {
                    final String line = row.pattern().get(j);
                    for (int i = 0; i < width && i < line.length(); i++) {
                        final char symbol = line.charAt(i);
                        if (symbol != ' ') {
                            final Ingredient ingredient = row.key().get(String.valueOf(symbol));
                            if (ingredient != null) {
                                cells.set(j * 3 + i, display(ingredient));
                            }
                        }
                    }
                }
            } else {
                final java.util.List<Ingredient> ingredients = row.ingredients();
                for (int i = 0; i < ingredients.size() && i < 9; i++) {
                    cells.set(i, display(ingredients.get(i)));
                }
            }
            return Optional.of(new ArcaneBody(best.id(), row.aspects(), row.output().copy(),
                    java.util.List.copyOf(cells)));
        }

        /** The research gate the original's page array was built from. */
        public static boolean gatesEntry(final ArcaneWorkbenchRecipe row, final String entryKey) {
            return entryKey.equals(row.research()) || row.researchAll().contains(entryKey);
        }

        /** The live arcane rows — the sweep the probes measure against. */
        public static java.util.List<RecipeHolder<ArcaneWorkbenchRecipe>> arcaneRows(
                final RecipeManager recipes) {
            return recipes.getAllRecipesFor(
                    com.jonnyutah12.thaumcraftclassic.registration.catalog
                            .CatalogArcaneWorkbench.ARCANE_WORKBENCH_TYPE.get());
        }
    }
}
