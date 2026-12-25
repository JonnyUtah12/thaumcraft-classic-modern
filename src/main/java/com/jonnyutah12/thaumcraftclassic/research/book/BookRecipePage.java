package com.jonnyutah12.thaumcraftclassic.research.book;

import com.jonnyutah12.thaumcraftclassic.research.ResearchEntryData;
import com.jonnyutah12.thaumcraftclassic.research.ResearchPageData;

/**
 * The recipe-page reference an entry's detail panel resolves a live row from
 * (BOOK-R3, t_c3805f4c).
 *
 * <p>The original's recipe pages carried the recipe <b>object</b> itself:
 * {@code ConfigResearch} built each page from {@code recipes.get("<Key>")}
 * (e.g. {@code ConfigResearch.java:776} gives ARCTABLE
 * {@code new ResearchPage((List) recipes.get("ArcTable"))}), so the page and
 * the row were the same object by construction. The shipped graph kept the
 * page's half of that pair — {@code entries.json} pages carry the original's
 * recipes-map key in {@code recipe} (or, for the array pages the original
 * cycled through every second, in {@code recipes}) — and the port's own recipe
 * rows carry a {@code research} field (measured on the shipped JSONs: crucible
 * 54/54, infusion 63/63, infusion_enchantment 24/24, arcane_workbench 109/324
 * — the 215 rows without it are the wand/sceptre assembly rows, which gate on
 * {@code research_all} and never appear on a page), so a page of one of these
 * four families resolves a live row by itself; no ledger join is needed (the
 * ledger join — {@link ResearchRecipeLinks} — is only for the vanilla-crafting
 * family, whose rows have nowhere to carry a research key).</p>
 *
 * <p><b>Why a plain record (D-019 rule 2).</b> This class imports no
 * Minecraft/NeoForge/Mojang type: it reads the shipped graph's page data and
 * names the family plus the key the page carries. The row <b>id</b> is not here
 * — resolving the key against the live {@code RecipeManager} is the client's
 * and the game probe's job
 * ({@link com.jonnyutah12.thaumcraftclassic.recipes.PortRecipePageDisplay}),
 * so a row the pack gated out of the manager draws no body, exactly as the
 * vanilla-crafting path already degrades to its text body.</p>
 *
 * <p><b>The one-row-per-entry rule.</b> The unified book screen has no per-page
 * pager (BD-64), so an entry draws one body: the reference of the <b>first</b>
 * of its pages that is one of the four port families. The original paged one
 * row per page and cycled a page's array of rows once per second
 * ({@code GuiResearchRecipe.java:265-268, 549-558}); the port's static panel
 * shows the first — recorded as BD-173.</p>
 *
 * <p>The two remaining page kinds are deliberately absent from
 * {@link Family}: {@code compound_crafting} pages name a {@code recipeGroup}
 * whose shape list lived in the original's code ({@code ConfigRecipes.java:57}
 * {@code recipes.put("ArcTable", Arrays.asList(new AspectList(), 1, 2, 1,
 * items)}) — the multiblock-shape sandbox pages; the port registers no such
 * recipe type and the ledger row {@code Thaumcraft:recipe.244.multiblock_structure}
 * is {@code not_started}), and the one {@code smelting} page carries an input
 * item with no shipped furnace row. Neither has a live row to resolve, so both
 * draw their text body under the existing no-draw rule — pinned by
 * {@code ThaumonomiconPortRecipePageGameTest}.</p>
 *
 * @param family   the recipe family the page belongs to
 * @param namedKey the original {@code ConfigResearch.recipes} key the page
 *                 carries (for an array page: its first key — the row the
 *                 original drew at cycle 0)
 */
public record BookRecipePage(Family family, String namedKey) {

    /** The four page kinds whose rows the port registers as live recipe types. */
    public enum Family {
        /** {@code arcane_crafting} pages → {@code thaumcraft:arcane_workbench} rows. */
        ARCANE(ResearchPageData.Type.ARCANE_CRAFTING),
        /** {@code crucible_crafting} pages → {@code thaumcraft:crucible} rows. */
        CRUCIBLE(ResearchPageData.Type.CRUCIBLE_CRAFTING),
        /** {@code infusion_crafting} pages → {@code thaumcraft:infusion} rows. */
        INFUSION(ResearchPageData.Type.INFUSION_CRAFTING),
        /** {@code infusion_enchantment} pages → {@code thaumcraft:infusion_enchantment} rows. */
        INFUSION_ENCHANTMENT(ResearchPageData.Type.INFUSION_ENCHANTMENT);

        private final ResearchPageData.Type pageType;

        Family(final ResearchPageData.Type pageType) {
            this.pageType = pageType;
        }

        /** The shipped page kind this family draws. */
        public ResearchPageData.Type pageType() {
            return this.pageType;
        }
    }

    /**
     * The reference of the first port-family page of {@code entry}, or null
     * when the entry has none (or its page carries no key — no shipped page
     * of these families lacks one; the null guard keeps a malformed graph
     * page from producing a reference that could resolve nothing).
     */
    public static BookRecipePage of(final ResearchEntryData entry) {
        if (entry == null || entry.pages() == null) {
            return null;
        }
        for (final ResearchPageData page : entry.pages()) {
            if (page == null || page.type() == null) {
                continue;
            }
            for (final Family family : Family.values()) {
                if (family.pageType() != page.type()) {
                    continue;
                }
                final String key = page.recipe() != null ? page.recipe()
                        : page.recipes() != null && !page.recipes().isEmpty()
                                ? page.recipes().get(0) : null;
                if (key != null) {
                    return new BookRecipePage(family, key);
                }
            }
        }
        return null;
    }
}
