package com.jonnyutah12.thaumcraftclassic.research.book;

import com.jonnyutah12.thaumcraftclassic.research.ResearchDetailModel;
import com.jonnyutah12.thaumcraftclassic.research.ResearchEntryData;
import com.jonnyutah12.thaumcraftclassic.research.ResearchGraph;
import com.jonnyutah12.thaumcraftclassic.research.ResearchGraphLoader;
import com.jonnyutah12.thaumcraftclassic.research.ResearchPageData;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BOOK-R3 (t_c3805f4c) unit guard: the page → row reference the detail panel
 * carries ({@link BookRecipePage}), derived entirely from the shipped graph.
 *
 * <p>The expected set is re-derived here from {@code entries.json} at test
 * time (D-019 rule 3): for every entry, the reference must be the first of
 * its pages that is one of the four port families, naming that page's
 * {@code recipe} key (or the first key of a {@code recipes} array — the row
 * the original drew at cycle 0). The two kinds with no live rows —
 * {@code compound_crafting} (the multiblock-shape groups, whose ledger row
 * {@code Thaumcraft:recipe.244.multiblock_structure} is {@code not_started})
 * and {@code smelting} (no shipped furnace row) — must never produce a
 * reference: those pages keep the text body under the existing no-draw rule.</p>
 */
class BookRecipePageTest {

    /** The four page kinds that have live port recipe types, as page-type order. */
    private static final List<ResearchPageData.Type> PORT_PAGE_TYPES = List.of(
            ResearchPageData.Type.ARCANE_CRAFTING, ResearchPageData.Type.CRUCIBLE_CRAFTING,
            ResearchPageData.Type.INFUSION_CRAFTING, ResearchPageData.Type.INFUSION_ENCHANTMENT);

    @Test
    void theReferenceIsTheFirstPortFamilyPageOfEveryEntry() {
        final ResearchGraph graph = graph();
        final Map<BookRecipePage.Family, Integer> perFamily =
                new EnumMap<>(BookRecipePage.Family.class);
        int withReference = 0;
        for (final ResearchEntryData entry : graph.entries()) {
            BookRecipePage expected = null;
            for (final ResearchPageData page : pagesOf(entry)) {
                final BookRecipePage.Family family = familyOf(page.type());
                if (family == null) {
                    continue;
                }
                final String key = page.recipe() != null ? page.recipe()
                        : page.recipes() != null && !page.recipes().isEmpty()
                                ? page.recipes().get(0) : null;
                if (key != null) {
                    expected = new BookRecipePage(family, key);
                    break;
                }
            }
            final BookRecipePage actual = BookRecipePage.of(entry);
            if (expected == null) {
                assertNull(actual, entry.key() + " has no port-family page, so it must carry no reference");
                continue;
            }
            assertNotNull(actual, entry.key() + " must carry the reference of its first port-family page");
            assertEquals(expected.family(), actual.family(), entry.key() + " family");
            assertEquals(expected.namedKey(), actual.namedKey(), entry.key() + " named key");
            withReference++;
            perFamily.merge(actual.family(), 1, Integer::sum);
        }
        // Every shipped page of a port family belongs to an entry that carries a
        // reference of that family (an entry may hold several such pages — the
        // reference is the first — so this is a floor, and it is data-derived).
        final Map<BookRecipePage.Family, Integer> entriesWithFamilyPage =
                new EnumMap<>(BookRecipePage.Family.class);
        for (final ResearchEntryData entry : graph.entries()) {
            for (final ResearchPageData page : pagesOf(entry)) {
                final BookRecipePage.Family family = familyOf(page.type());
                if (family != null) {
                    entriesWithFamilyPage.merge(family, 1, Integer::sum);
                    break;
                }
            }
        }
        assertEquals(entriesWithFamilyPage, perFamily,
                "every entry with a port-family page must reference one");
        assertTrue(withReference > 0, "the shipped graph has recipe pages");
    }

    @Test
    void compoundAndSmeltingPagesNeverProduceAReference() {
        final ResearchGraph graph = graph();
        int compoundEntries = 0;
        int compoundOnly = 0;
        for (final ResearchEntryData entry : graph.entries()) {
            boolean hasPortFamilyPage = false;
            boolean hasCompoundOrSmelting = false;
            boolean hasCompound = false;
            for (final ResearchPageData page : pagesOf(entry)) {
                if (familyOf(page.type()) != null) {
                    hasPortFamilyPage = true;
                }
                if (page.type() == ResearchPageData.Type.COMPOUND_CRAFTING) {
                    hasCompound = true;
                    hasCompoundOrSmelting = true;
                }
                if (page.type() == ResearchPageData.Type.SMELTING) {
                    hasCompoundOrSmelting = true;
                }
            }
            if (hasCompound) {
                compoundEntries++;
            }
            if (hasCompoundOrSmelting && !hasPortFamilyPage) {
                assertNull(BookRecipePage.of(entry),
                        entry.key() + " has only compound/smelting pages — no live row exists "
                                + "for those kinds (multiblock_structure is ledger not_started; "
                                + "the smelting page has no shipped furnace row), so the page "
                                + "must draw its text body");
                compoundOnly++;
            }
        }
        // The shipped graph carries nine compound-page entries (the
        // multiblock-shape groups, ARCTABLE ... ADVALCHEMYFURNACE); five of
        // them have no other recipe page kind, so those five fall back to text.
        assertEquals(9, compoundEntries,
                "the shipped graph has nine compound-page entries");
        assertEquals(5, compoundOnly,
                "five compound-page entries have no live-row-backed page and fall back to text");
        for (final BookRecipePage.Family family : BookRecipePage.Family.values()) {
            assertTrue(family.pageType() != ResearchPageData.Type.COMPOUND_CRAFTING
                            && family.pageType() != ResearchPageData.Type.SMELTING,
                    "no family may claim the compound or smelting page kinds");
        }
    }

    @Test
    void theEntryDetailCarriesThePageRowThePanelResolves() {
        final ResearchGraph graph = graph();
        final ResearchDetailModel details = new ResearchDetailModel(graph);
        for (final ResearchEntryData entry : graph.entries()) {
            final ResearchDetailModel.Detail detail = details.detail(entry.key(), null);
            assertNotNull(detail, entry.key() + " must resolve a detail");
            final BookRecipePage expected = BookRecipePage.of(entry);
            if (expected == null) {
                assertNull(detail.pageRow(), entry.key() + " carries no page row");
            } else {
                assertNotNull(detail.pageRow(), entry.key() + " must carry its page row");
                assertSame(expected.family(), detail.pageRow().family(), entry.key());
                assertEquals(expected.namedKey(), detail.pageRow().namedKey(), entry.key());
            }
        }
    }

    // ------------------------------------------------------------------------- sources

    private static BookRecipePage.Family familyOf(final ResearchPageData.Type type) {
        if (type == null) {
            return null;
        }
        for (final BookRecipePage.Family family : BookRecipePage.Family.values()) {
            if (family.pageType() == type) {
                return family;
            }
        }
        return null;
    }

    private static List<ResearchPageData> pagesOf(final ResearchEntryData entry) {
        return entry.pages() == null ? List.of() : entry.pages();
    }

    private static ResearchGraph graph() {
        final String path = System.getProperty("tc.researchDataDir");
        assertNotNull(path, "system property 'tc.researchDataDir' is not set — run tests through ./gradlew test");
        final Path dir = Path.of(path);
        assertTrue(Files.isDirectory(dir), "research data dir not found at " + dir);
        try (Reader categories = Files.newBufferedReader(dir.resolve("categories.json"));
             Reader entries = Files.newBufferedReader(dir.resolve("entries.json"))) {
            return ResearchGraphLoader.load(categories, entries);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
