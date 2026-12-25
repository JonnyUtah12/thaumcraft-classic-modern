package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.research.ResearchDetailModel;
import com.jonnyutah12.thaumcraftclassic.research.ResearchEntryData;
import com.jonnyutah12.thaumcraftclassic.research.ResearchGraph;
import com.jonnyutah12.thaumcraftclassic.research.ResearchManager;
import com.jonnyutah12.thaumcraftclassic.research.ResearchPageData;
import com.jonnyutah12.thaumcraftclassic.research.book.BookDetailPanelLayout;
import com.jonnyutah12.thaumcraftclassic.research.book.BookRecipePage;
import com.jonnyutah12.thaumcraftclassic.recipes.ArcanePageLayout;
import com.jonnyutah12.thaumcraftclassic.recipes.ArcaneWorkbenchRecipe;
import com.jonnyutah12.thaumcraftclassic.recipes.CruciblePageLayout;
import com.jonnyutah12.thaumcraftclassic.recipes.CrucibleRecipe;
import com.jonnyutah12.thaumcraftclassic.recipes.PortRecipePageDisplay;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;


import java.util.List;
import java.util.Optional;

/**
 * BOOK-R3 (t_c3805f4c): the Thaumonomicon page bodies for the port's own
 * recipe families, measured through the {@code ResearchDetailModel} seam
 * against the live {@link RecipeManager} (D-019: the harness is a dedicated
 * server, so the probes measure wiring, geometry and data — never pixels).
 *
 * <p>The original's recipe pages carried the row object
 * ({@code GuiResearchRecipe}: crucible {@code :948}, arcane {@code :546},
 * infusion {@code :1145}, infusion-enchantment {@code :1348}, compound
 * {@code :313}, smelting {@code :1077}). The port's rows carry a
 * {@code research} field, so a page resolves its row by itself through
 * {@link BookRecipePage} + {@link PortRecipePageDisplay}; a page whose row is
 * not in the live manager draws its text body (the BD-64 rule, extended).</p>
 *
 * <ul>
 *   <li>{@link #cruciblePagesResolveTheirRowFromTheLiveManager}: every entry
 *       whose first port-family page is a crucible page resolves exactly the
 *       live crucible row its research key gates (lowest id), and an entry
 *       whose crucible rows the pack gated out resolves none.</li>
 *   <li>{@link #theCrucibleBodyIsTheRowsOwnPicture}: the resolved picture is
 *       the row's own output, catalyst and aspect list — the three fields the
 *       original's crucible page drew.</li>
 *   <li>{@link #compoundPagesResolveNoBody}: the nine multiblock-shape entries
 *       (compound pages) resolve no body — the port registers no such recipe
 *       type and the ledger row is {@code not_started} — so they draw text.</li>
 *   <li>{@link #theSmeltingPageHasNoLiveRowToDraw}: the graph's one smelting
 *       page has no shipped furnace row (zero live smelting recipes) and the
 *       smelting page kind never produces a page reference: the text fallback
 *       covers it, pinned.</li>
 *   <li>{@link #theCrucibleBlockFitsTheBookPanel}: the original's 112x188
 *       crucible block fits the shipped panel's body region scaled down,
 *       never up, inside the column.</li>
 *   <li>{@link #arcanePagesResolveTheirRowFromTheLiveManager}: every entry
 *       whose first port-family page is an arcane page resolves exactly the
 *       live arcane row its research gate names (plain {@code research} or a
 *       name of a {@code research_all} group; lowest id), and an entry with no
 *       gated row resolves none.</li>
 *   <li>{@link #theArcaneBodyIsTheRowsOwnPicture}: the resolved arcane picture
 *       is the row's own output, aspect list and 3x3 grid (shaped rows from
 *       {@code pattern}+{@code key}, shapeless rows from the flat list).</li>
 *   <li>{@link #theArcaneBlockFitsTheBookPanel}: the arcane block fits the
 *       shipped panel region with every grid cell and aspect-row position
 *       inside the column.</li>
 * </ul>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ThaumonomiconPortRecipePageGameTest {

    private ThaumonomiconPortRecipePageGameTest() {
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void cruciblePagesResolveTheirRowFromTheLiveManager(final GameTestHelper helper) {
        final ResearchGraph graph = ResearchManager.graph();
        final RecipeManager recipes = helper.getLevel().getRecipeManager();
        final ResearchDetailModel details = new ResearchDetailModel(graph);

        int resolved = 0;
        int gatedOut = 0;
        for (final ResearchEntryData entry : graph.entries()) {
            final ResearchDetailModel.Detail detail = details.detail(entry.key(), null);
            final BookRecipePage ref = detail.pageRow();
            if (ref == null || ref.family() != BookRecipePage.Family.CRUCIBLE) {
                continue;
            }
            // The expected row, derived from the live manager: the lowest-id
            // crucible row whose research gate is this entry.
            RecipeHolder<CrucibleRecipe> expected = null;
            for (final RecipeHolder<CrucibleRecipe> held
                    : PortRecipePageDisplay.CrucibleBody.crucibleRows(recipes)) {
                if (entry.key().equals(held.value().research())
                        && (expected == null || held.id().compareTo(expected.id()) < 0)) {
                    expected = held;
                }
            }
            final Optional<PortRecipePageDisplay> body = PortRecipePageDisplay.resolve(
                    ref, entry.key(), recipes, helper.getLevel().registryAccess());
            if (expected == null) {
                helper.assertTrue(body.isEmpty(),
                        entry.key() + " has no live crucible row, so its page must draw no body, "
                                + "got " + body.map(PortRecipePageDisplay::id).orElse(null));
                gatedOut++;
                continue;
            }
            helper.assertTrue(body.isPresent(),
                    entry.key() + " gates live crucible row " + expected.id()
                            + ", so its page must draw a body");
            helper.assertTrue(expected.id().equals(body.get().id()),
                    entry.key() + " must draw its lowest-id gated row " + expected.id()
                            + ", got " + body.get().id());
            resolved++;
        }
        helper.assertTrue(resolved > 0,
                "the shipped graph has crucible pages with live rows; resolved " + resolved
                        + ", gated-out " + gatedOut);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theCrucibleBodyIsTheRowsOwnPicture(final GameTestHelper helper) {
        final ResearchGraph graph = ResearchManager.graph();
        final RecipeManager recipes = helper.getLevel().getRecipeManager();
        final ResearchDetailModel details = new ResearchDetailModel(graph);

        // The first crucible-reference entry (by key) that has a live row.
        String chosenKey = null;
        for (final ResearchEntryData entry : graph.entries()) {
            final BookRecipePage ref = details.detail(entry.key(), null).pageRow();
            if (ref != null && ref.family() == BookRecipePage.Family.CRUCIBLE
                    && PortRecipePageDisplay.resolve(ref, entry.key(), recipes,
                            helper.getLevel().registryAccess()).isPresent()) {
                chosenKey = entry.key();
                break;
            }
        }
        helper.assertTrue(chosenKey != null, "at least one crucible page must resolve a live row");

        final BookRecipePage ref = details.detail(chosenKey, null).pageRow();
        final String probeKey = chosenKey;
        final PortRecipePageDisplay body = PortRecipePageDisplay
                .resolve(ref, chosenKey, recipes, helper.getLevel().registryAccess())
                .orElseThrow(() -> new AssertionError(
                        probeKey + " resolved nothing on the second pass"));
        helper.assertTrue(body instanceof PortRecipePageDisplay.CrucibleBody,
                chosenKey + " is a crucible page, got " + body.getClass().getSimpleName());
        final PortRecipePageDisplay.CrucibleBody crucible =
                (PortRecipePageDisplay.CrucibleBody) body;

        // The body is the row's own picture: the row the id names in the live
        // manager carries the same output, catalyst and aspect list.
        final CrucibleRecipe row = recipes.byKey(crucible.id())
                .map(h -> (CrucibleRecipe) h.value())
                .orElseThrow(() -> new AssertionError(
                        probeKey + " resolved " + crucible.id() + ", which the live manager lacks"));
        final ItemStack expectedOut = row.getResultItem(helper.getLevel().registryAccess());
        helper.assertTrue(ItemStack.isSameItemSameComponents(expectedOut, crucible.result())
                        && expectedOut.getCount() == crucible.result().getCount(),
                chosenKey + "'s body result must be the row's output, got " + crucible.result()
                        + " vs " + expectedOut);
        helper.assertTrue(ItemStack.isSameItemSameComponents(
                        row.catalyst().getItems()[0], crucible.catalyst()),
                chosenKey + "'s body catalyst must be the row's catalyst first stack, got "
                        + crucible.catalyst());
        final List<Aspect> expectedAspects = row.aspects().getAspectsSorted();
        final List<Aspect> bodyAspects = crucible.aspects().getAspectsSorted();
        helper.assertTrue(expectedAspects.size() == bodyAspects.size(),
                chosenKey + "'s body must carry the row's aspect list, got " + bodyAspects.size()
                        + " tags vs " + expectedAspects.size());
        for (int i = 0; i < expectedAspects.size(); i++) {
            final Aspect aspect = expectedAspects.get(i);
            helper.assertTrue(aspect == bodyAspects.get(i)
                            && row.aspects().getAmount(aspect) == crucible.aspects().getAmount(aspect),
                    chosenKey + " aspect " + i + " must match the row (tag and amount)");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void compoundPagesResolveNoBody(final GameTestHelper helper) {
        final ResearchGraph graph = ResearchManager.graph();
        final RecipeManager recipes = helper.getLevel().getRecipeManager();
        final ResearchDetailModel details = new ResearchDetailModel(graph);

        int compoundOnly = 0;
        for (final ResearchEntryData entry : graph.entries()) {
            boolean hasCompound = false;
            boolean hasPortFamily = false;
            for (final ResearchPageData page : entry.pages() == null
                    ? List.<ResearchPageData>of() : entry.pages()) {
                if (page.type() == ResearchPageData.Type.COMPOUND_CRAFTING) {
                    hasCompound = true;
                }
                if (page.type() == ResearchPageData.Type.ARCANE_CRAFTING
                        || page.type() == ResearchPageData.Type.CRUCIBLE_CRAFTING
                        || page.type() == ResearchPageData.Type.INFUSION_CRAFTING
                        || page.type() == ResearchPageData.Type.INFUSION_ENCHANTMENT) {
                    hasPortFamily = true;
                }
            }
            if (!hasCompound || hasPortFamily) {
                continue;
            }
            compoundOnly++;
            final BookRecipePage ref = details.detail(entry.key(), null).pageRow();
            helper.assertTrue(ref == null,
                    entry.key() + " has only compound pages — the multiblock-shape groups live "
                            + "in the original's code (ConfigRecipes.java:57) and the ledger row "
                            + "Thaumcraft:recipe.244.multiblock_structure is not_started, so no "
                            + "live row can back the page");
        }
        helper.assertTrue(compoundOnly == 5,
                "the shipped graph has five multiblock-shape entries whose only recipe pages are "
                        + "compound pages (e.g. ARCTABLE), got " + compoundOnly);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theSmeltingPageHasNoLiveRowToDraw(final GameTestHelper helper) {
        final ResearchGraph graph = ResearchManager.graph();
        final RecipeManager recipes = helper.getLevel().getRecipeManager();
        final ResearchDetailModel details = new ResearchDetailModel(graph);

        // The original's smelting page resolved the input through the live
        // furnace recipes (GuiResearchRecipe.java:1078-1083). The graph's one
        // smelting page names a Thaumcraft item as its input (read from the
        // shipped entries.json below), and no live furnace row in the pack
        // takes a Thaumcraft item — measured over every live smelting recipe,
        // vanilla ones included — so the page has nothing to draw and the text
        // body covers it (the BD-64 no-draw rule).
        final com.google.gson.JsonObject entries = loadEntriesJson();
        int smeltingPages = 0;
        for (final com.google.gson.JsonElement element : entries.getAsJsonArray("entries")) {
            final com.google.gson.JsonObject entry = element.getAsJsonObject();
            final com.google.gson.JsonElement pages = entry.get("pages");
            if (pages == null || !pages.isJsonArray()) {
                continue;
            }
            for (final com.google.gson.JsonElement pageElement : pages.getAsJsonArray()) {
                final com.google.gson.JsonObject page = pageElement.getAsJsonObject();
                if (!"smelting".equals(optString(page, "type"))) {
                    continue;
                }
                smeltingPages++;
                final String inputId = page.getAsJsonObject("input").get("item").getAsString();
                final String namespace = inputId.contains(":")
                        ? inputId.substring(0, inputId.indexOf(':')).toLowerCase(java.util.Locale.ROOT)
                        : "minecraft";
                helper.assertTrue("thaumcraft".equals(namespace),
                        "the smelting page's input is a Thaumcraft item (" + inputId
                                + ") — if the data changed, re-measure which live rows could back it");
                // No live furnace row accepts a Thaumcraft item.
                int accepting = 0;
                for (final RecipeHolder<?> held : recipes.getAllRecipesFor(RecipeType.SMELTING)) {
                    for (final net.minecraft.world.item.crafting.Ingredient ingredient
                            : held.value().getIngredients()) {
                        for (final ItemStack stack : ingredient.getItems()) {
                            if ("thaumcraft".equals(net.minecraft.core.registries.BuiltInRegistries.ITEM
                                    .getKey(stack.getItem()).getNamespace())) {
                                accepting++;
                            }
                        }
                    }
                }
                helper.assertTrue(accepting == 0,
                        "no live smelting row may accept a Thaumcraft item, got " + accepting
                                + " — the smelting page would then need its row drawn");
                // The smelting page kind never produces a page reference.
                final String key = entry.get("key").getAsString();
                final BookRecipePage ref = details.detail(key, null).pageRow();
                if (ref != null) {
                    helper.assertTrue(ref.family().pageType() != ResearchPageData.Type.SMELTING,
                            "no family may claim the smelting page kind");
                }
            }
        }
        helper.assertTrue(smeltingPages == 1,
                "the shipped graph has exactly one smelting page (the CRUCIBLE entry), got "
                        + smeltingPages);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void arcanePagesResolveTheirRowFromTheLiveManager(final GameTestHelper helper) {
        final ResearchGraph graph = ResearchManager.graph();
        final RecipeManager recipes = helper.getLevel().getRecipeManager();
        final ResearchDetailModel details = new ResearchDetailModel(graph);

        int resolved = 0;
        int gatedOut = 0;
        for (final ResearchEntryData entry : graph.entries()) {
            final BookRecipePage ref = details.detail(entry.key(), null).pageRow();
            if (ref == null || ref.family() != BookRecipePage.Family.ARCANE) {
                continue;
            }
            // The expected row, derived from the live manager: the lowest-id
            // arcane row whose research gate names this entry (the plain
            // research field or one name of a research_all group).
            RecipeHolder<ArcaneWorkbenchRecipe> expected = null;
            for (final RecipeHolder<ArcaneWorkbenchRecipe> held
                    : PortRecipePageDisplay.ArcaneBody.arcaneRows(recipes)) {
                if (PortRecipePageDisplay.ArcaneBody.gatesEntry(held.value(), entry.key())
                        && (expected == null || held.id().compareTo(expected.id()) < 0)) {
                    expected = held;
                }
            }
            final Optional<PortRecipePageDisplay> body = PortRecipePageDisplay.resolve(
                    ref, entry.key(), recipes, helper.getLevel().registryAccess());
            if (expected == null) {
                helper.assertTrue(body.isEmpty(),
                        entry.key() + " gates no live arcane row, so its page must draw no body, "
                                + "got " + body.map(PortRecipePageDisplay::id).orElse(null));
                gatedOut++;
                continue;
            }
            helper.assertTrue(body.isPresent(),
                    entry.key() + " gates live arcane row " + expected.id()
                            + ", so its page must draw a body");
            helper.assertTrue(expected.id().equals(body.get().id()),
                    entry.key() + " must draw its lowest-id gated row " + expected.id()
                            + ", got " + body.get().id());
            resolved++;
        }
        helper.assertTrue(resolved > 0,
                "the shipped graph has arcane pages with live rows; resolved " + resolved
                        + ", gated-out " + gatedOut);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theArcaneBodyIsTheRowsOwnPicture(final GameTestHelper helper) {
        final ResearchGraph graph = ResearchManager.graph();
        final RecipeManager recipes = helper.getLevel().getRecipeManager();
        final ResearchDetailModel details = new ResearchDetailModel(graph);

        // The first arcane-reference entry (by key) that has a live row.
        String chosenKey = null;
        for (final ResearchEntryData entry : graph.entries()) {
            final BookRecipePage ref = details.detail(entry.key(), null).pageRow();
            if (ref != null && ref.family() == BookRecipePage.Family.ARCANE
                    && PortRecipePageDisplay.resolve(ref, entry.key(), recipes,
                            helper.getLevel().registryAccess()).isPresent()) {
                chosenKey = entry.key();
                break;
            }
        }
        helper.assertTrue(chosenKey != null, "at least one arcane page must resolve a live row");

        final BookRecipePage ref = details.detail(chosenKey, null).pageRow();
        final String probeKey = chosenKey;
        final PortRecipePageDisplay body = PortRecipePageDisplay
                .resolve(ref, chosenKey, recipes, helper.getLevel().registryAccess())
                .orElseThrow(() -> new AssertionError(
                        probeKey + " resolved nothing on the second pass"));
        helper.assertTrue(body instanceof PortRecipePageDisplay.ArcaneBody,
                chosenKey + " is an arcane page, got " + body.getClass().getSimpleName());
        final PortRecipePageDisplay.ArcaneBody arcane =
                (PortRecipePageDisplay.ArcaneBody) body;

        // The body is the row's own picture.
        final ArcaneWorkbenchRecipe row = recipes.byKey(arcane.id())
                .map(h -> (ArcaneWorkbenchRecipe) h.value())
                .orElseThrow(() -> new AssertionError(
                        probeKey + " resolved " + arcane.id() + ", which the live manager lacks"));
        helper.assertTrue(ItemStack.isSameItemSameComponents(row.output(), arcane.result())
                        && row.output().getCount() == arcane.result().getCount(),
                chosenKey + "'s body result must be the row's output, got " + arcane.result()
                        + " vs " + row.output());
        final List<Aspect> expectedAspects = row.aspects().getAspectsSorted();
        final List<Aspect> bodyAspects = arcane.aspects().getAspectsSorted();
        helper.assertTrue(expectedAspects.size() == bodyAspects.size(),
                chosenKey + "'s body must carry the row's aspect list, got " + bodyAspects.size()
                        + " tags vs " + expectedAspects.size());
        for (int i = 0; i < expectedAspects.size(); i++) {
            final Aspect aspect = expectedAspects.get(i);
            helper.assertTrue(aspect == bodyAspects.get(i)
                            && row.aspects().getAmount(aspect) == arcane.aspects().getAmount(aspect),
                    chosenKey + " aspect " + i + " must match the row (tag and amount)");
        }
        // The grid: shaped rows fill cells from pattern+key, shapeless rows
        // walk the flat ingredient list — re-derived here from the row data.
        int expectedCells = 0;
        for (int cell = 0; cell < 9; cell++) {
            if (!arcane.cells().get(cell).isEmpty()) {
                expectedCells++;
            }
        }
        helper.assertTrue(expectedCells > 0,
                chosenKey + "'s grid must carry the row's ingredients");
        if (!row.pattern().isEmpty()) {
            for (int j = 0; j < Math.min(row.height(), 3) && j < row.pattern().size(); j++) {
                final String line = row.pattern().get(j);
                for (int i = 0; i < Math.min(row.width(), 3) && i < line.length(); i++) {
                    final char symbol = line.charAt(i);
                    final var ingredient = symbol == ' ' ? null : row.key().get(String.valueOf(symbol));
                    final ItemStack cell = arcane.cells().get(j * 3 + i);
                    helper.assertTrue((ingredient == null || ingredient.hasNoItems())
                                    ? cell.isEmpty()
                                    : ItemStack.isSameItemSameComponents(ingredient.getItems()[0], cell),
                            chosenKey + " grid cell (" + i + "," + j + ") must be the key's ingredient");
                }
            }
        } else {
            for (int i = 0; i < Math.min(row.ingredients().size(), 9); i++) {
                final ItemStack cell = arcane.cells().get(i);
                helper.assertTrue(ItemStack.isSameItemSameComponents(
                                row.ingredients().get(i).getItems()[0], cell),
                        chosenKey + " shapeless cell " + i + " must be the row's ingredient");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theArcaneBlockFitsTheBookPanel(final GameTestHelper helper) {
        final BookDetailPanelLayout panel = new BookDetailPanelLayout(148, 38, 100, 226, 9);
        final int right = panel.left() + panel.width();
        helper.assertTrue(ArcanePageLayout.fits(panel.width(), panel.bodyHeight()),
                "the arcane block must fit the book's " + panel.width() + "x"
                        + panel.bodyHeight() + " region");
        final float scale = ArcanePageLayout.scaleFor(panel.width(), panel.bodyHeight());
        helper.assertTrue(scale > ArcanePageLayout.MIN_SCALE && scale <= 1.0F,
                "the block fits scaled down, never enlarged, got " + scale);
        final ArcanePageLayout layout = ArcanePageLayout.fit(
                panel.bodyCenteredLeft(Math.round(ArcanePageLayout.BLOCK_WIDTH * scale)),
                panel.bodyTop(), panel.width(), panel.bodyHeight());
        helper.assertTrue(layout.x(0) >= panel.left()
                        && layout.x(0) + layout.size(ArcanePageLayout.BLOCK_WIDTH) <= right + 1,
                "the block's frame is inside the panel column");
        helper.assertTrue(layout.y(0) >= panel.bodyTop()
                        && layout.y(0) + layout.size(ArcanePageLayout.BLOCK_HEIGHT) <= panel.bottom(),
                "the block's frame is inside the body region");
        for (int cell = 0; cell < 9; cell++) {
            final int x = layout.cellX(cell);
            final int y = layout.cellY(cell);
            helper.assertTrue(x >= panel.left() && x + 16 <= right
                            && y >= panel.bodyTop() && y + 16 <= panel.bottom(),
                    "grid cell " + cell + " draws outside the panel at (" + x + "," + y + ")");
        }
        for (int n = 1; n <= 6; n++) {
            for (int i = 0; i < n; i++) {
                final int x = layout.aspectX(i, n);
                final int y = layout.aspectY();
                helper.assertTrue(x >= panel.left() && x + 16 <= right
                                && y >= panel.bodyTop() && y + 16 <= panel.bottom(),
                        "aspect " + i + " of " + n + " draws outside the panel at (" + x + "," + y + ")");
            }
        }
        helper.succeed();
    }

    private static com.google.gson.JsonObject loadEntriesJson() {
        try (java.io.InputStream in = ThaumonomiconPortRecipePageGameTest.class.getResourceAsStream(
                "/data/" + ThaumcraftClassic.MOD_ID + "/research_graph/entries.json")) {
            if (in == null) {
                throw new IllegalStateException("entries.json is not on the classpath");
            }
            return com.google.gson.JsonParser.parseString(
                            new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String optString(final com.google.gson.JsonObject object, final String field) {
        final com.google.gson.JsonElement element = object.get(field);
        return element == null || element.isJsonNull() ? null : element.getAsString();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theCrucibleBlockFitsTheBookPanel(final GameTestHelper helper) {
        // The shipped panel column (the same box ThaumonomiconRecipePageGameTest
        // pins for the crafting block).
        final BookDetailPanelLayout panel = new BookDetailPanelLayout(148, 38, 100, 226, 9);
        final int right = panel.left() + panel.width();
        helper.assertTrue(CruciblePageLayout.fits(panel.width(), panel.bodyHeight()),
                "the crucible block must fit the book's " + panel.width() + "x"
                        + panel.bodyHeight() + " region");
        final float scale = CruciblePageLayout.scaleFor(panel.width(), panel.bodyHeight());
        helper.assertTrue(scale > CruciblePageLayout.MIN_SCALE && scale <= 1.0F,
                "the block fits scaled down, never enlarged, got " + scale);
        final CruciblePageLayout layout = CruciblePageLayout.fit(
                panel.bodyCenteredLeft(Math.round(CruciblePageLayout.BLOCK_WIDTH * scale)),
                panel.bodyTop(), panel.width(), panel.bodyHeight());
        helper.assertTrue(layout.x(0) >= panel.left()
                        && layout.x(0) + layout.size(CruciblePageLayout.BLOCK_WIDTH) <= right + 1,
                "the block's frame is inside the panel column");
        helper.assertTrue(layout.y(0) >= panel.bodyTop()
                        && layout.y(0) + layout.size(CruciblePageLayout.BLOCK_HEIGHT) <= panel.bottom(),
                "the block's frame is inside the body region");
        helper.assertTrue(layout.resultX() + 16 <= right && layout.resultY() >= panel.bodyTop()
                        && layout.resultY() + 16 <= panel.bottom(),
                "the result cell draws inside the panel");
        helper.assertTrue(layout.catalystX() + 16 <= right && layout.catalystY() >= panel.bodyTop()
                        && layout.catalystY() + 16 <= panel.bottom(),
                "the catalyst cell draws inside the panel");
        // The widest aspect row (7 tags -> 3 columns + centring shift) stays inside.
        for (int n = 1; n <= 7; n++) {
            for (int i = 0; i < n; i++) {
                final int x = layout.aspectX(i, n);
                final int y = layout.aspectY(i, n);
                helper.assertTrue(x >= panel.left() && x + 16 <= right
                                && y >= panel.bodyTop() && y + 16 <= panel.bottom(),
                        "aspect " + i + " of " + n + " draws outside the panel at (" + x + "," + y + ")");
            }
        }
        helper.succeed();
    }
}
