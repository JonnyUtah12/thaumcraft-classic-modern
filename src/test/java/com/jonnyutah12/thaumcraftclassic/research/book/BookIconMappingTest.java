package com.jonnyutah12.thaumcraftclassic.research.book;

import com.jonnyutah12.thaumcraftclassic.registration.ContentMappingCsv;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BOOK-R4 (t_a8ae6950): the node-icon ledger join. The compiled table in
 * {@link BookIconMapping} must be exactly what {@code docs/content-mapping.csv}
 * says — the same re-derivation posture {@code ResearchRecipeLinks} uses for
 * the recipe join: the ledger is the source of truth, the compiled table is
 * the shipped copy, and this test is what keeps them equal.
 *
 * <p>The sweep counts (how many of the shipped graph's item icons resolve) are
 * computed out of {@code entries.json} at test time, never listed here
 * (D-019 rule 3).</p>
 */
class BookIconMappingTest {

    private static final String ENTRIES_RESOURCE = "/data/thaumcraft/research_graph/entries.json";

    private static JsonObject shippedEntries() {
        try (InputStream in = BookIconMappingTest.class.getResourceAsStream(ENTRIES_RESOURCE)) {
            assertTrue(in != null, ENTRIES_RESOURCE + " must be on the classpath");
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The graph's item-icon entries: original icon item id -> how many entries carry it. */
    private static Map<String, Integer> itemIconCounts() {
        final JsonArray entries = shippedEntries().getAsJsonArray("entries");
        final Map<String, Integer> counts = new HashMap<>();
        for (final JsonElement element : entries) {
            final JsonObject entry = element.getAsJsonObject();
            final JsonElement icon = entry.get("icon");
            if (icon == null || !icon.isJsonObject()) {
                continue;
            }
            final JsonObject iconObject = icon.getAsJsonObject();
            if (!"item".equals(string(iconObject, "kind"))) {
                continue;
            }
            counts.merge(string(iconObject, "item"), 1, Integer::sum);
        }
        return counts;
    }

    private static Map<String, String> ledgerItemRows() throws IOException {
        final Path csv = Path.of(System.getProperty("tc.contentMappingFile", ""));
        assertTrue(Files.isRegularFile(csv),
                "content-mapping.csv not wired — run tests through ./gradlew test");
        final Map<String, String> byOriginal = new HashMap<>();
        for (final ContentMappingCsv.Row row : ContentMappingCsv.read(csv)) {
            if ("item".equals(row.kind()) || "block".equals(row.kind())) {
                byOriginal.putIfAbsent(row.originalId(), row.newId());
            }
        }
        return byOriginal;
    }

    @Test
    void theLedgerShipsExactlyThisIconJoin() throws IOException {
        final Map<String, String> ledger = ledgerItemRows();
        final Set<String> iconItems = itemIconCounts().keySet();

        // Every icon item the ledger knows must map to the ledger's new_id.
        for (final String original : iconItems) {
            final String fromLedger = ledger.get(original);
            if (fromLedger == null) {
                continue;
            }
            assertEquals(fromLedger, BookIconMapping.portItem(original),
                    original + " must map to the ledger's new_id");
        }

        // The compiled table may not invent rows: every entry must be a ledger row.
        for (final Map.Entry<String, String> compiled : BookIconMapping.ledgerJoin().entrySet()) {
            assertTrue(ledger.containsKey(compiled.getKey()),
                    "compiled join invents original id " + compiled.getKey()
                            + " — the ledger has no such item/block row");
            assertEquals(ledger.get(compiled.getKey()), compiled.getValue(),
                    "compiled join disagrees with the ledger on " + compiled.getKey());
        }

        // And the ledger's icon-relevant rows must all be compiled in.
        for (final String original : iconItems) {
            if (ledger.containsKey(original)) {
                assertTrue(BookIconMapping.isLedgerMapped(original),
                        original + " has a ledger row but is missing from the compiled join");
            }
        }
    }

    @Test
    void theGraphSweepResolvesEveryItemIcon() {
        final Map<String, Integer> counts = itemIconCounts();
        int total = 0;
        int ledgerMapped = 0;
        int vanillaIdentity = 0;
        int unresolved = 0;
        final Set<String> unresolvedItems = new HashSet<>();
        for (final Map.Entry<String, Integer> icon : counts.entrySet()) {
            total += icon.getValue();
            if (BookIconMapping.isLedgerMapped(icon.getKey())) {
                ledgerMapped += icon.getValue();
            } else if (icon.getKey().startsWith("minecraft:")) {
                vanillaIdentity += icon.getValue();
                assertEquals(icon.getKey(), BookIconMapping.portItem(icon.getKey()),
                        "a vanilla icon id must map to itself");
            } else {
                unresolved += icon.getValue();
                unresolvedItems.add(icon.getKey());
            }
        }
        assertEquals(0, unresolved,
                "item-icon entries with neither a ledger row nor a vanilla id: " + unresolvedItems);
        assertTrue(ledgerMapped > 0 && vanillaIdentity >= 0, "the sweep must resolve the graph");
        assertEquals(total, ledgerMapped + vanillaIdentity);
    }

    @Test
    void unknownAndNullIdsResolveToNothing() {
        assertNull(BookIconMapping.portItem(null));
        assertNull(BookIconMapping.portItem("Thaumcraft:NoSuchOriginal"));
        assertNull(BookIconMapping.portItem("othermod:something"));
        assertTrue(BookIconMapping.portItem("minecraft:gold_nugget").equals("minecraft:gold_nugget"),
                "the graph's one vanilla icon id is its own port id");
    }

    @Test
    void everyCompiledPortIdIsALowercaseNamespacedId() {
        for (final Map.Entry<String, String> compiled : BookIconMapping.ledgerJoin().entrySet()) {
            final String portId = compiled.getValue();
            assertTrue(portId.matches("[a-z0-9_.-]+:[a-z0-9/_.-]+"),
                    compiled.getKey() + " maps to a non-lowercase id " + portId
                            + " — 1.21.1 ids are lowercase (D-001)");
        }
    }

    private static String string(final JsonObject object, final String member) {
        final JsonElement element = object.get(member);
        return element == null || element.isJsonNull() ? null : element.getAsString();
    }
}
