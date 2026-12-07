package com.jonnyutah12.thaumcraftclassic.research;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * t_cf05544b (BOOK-3b scope 1): the four research display keys the original
 * Thaumcraft 4.2.3.5 never defined.
 *
 * <p>The original registered {@code CAP_iron} and {@code ROD_wood} as bare
 * autoUnlock stubs ({@code ConfigResearch.java:212} and {@code :276}:
 * {@code new ResearchItem("CAP_iron", "THAUMATURGY").setAutoUnlock()
 * .registerResearchItem();}) — no name, no text, no pages — and its
 * {@code en_US.lang} carries no string for either. Measured 2026-12-05
 * against the player's extracted reference lang: the graph's display fields
 * expose 712 keys (201 name + 201 text + 310 page), the original lang defines
 * 708 of them, and the four that are missing are exactly the two stub
 * entries' name/text pair. The port authors those four in
 * {@code assets/thaumcraft/lang/en_us.json} under D-016 (port-authored wording
 * for a display need the original never filled), and this class pins the whole
 * chain:</p>
 *
 * <ul>
 *   <li>the two stub entries exist in the shipped graph with their original
 *       {@code tc.research_name.*} / {@code tc.research_text.*} keys, still
 *       carrying the original's virtual+autoUnlock registration, and still
 *       without {@code nameEnUs}/{@code textEnUs} — the graph stays the
 *       verbatim extraction, the authored wording rides the lang file
 *       ({@code ResearchGraphDataTest.UNKNOWN_DISPLAY_ENTRIES} pins the same
 *       nulls from the inventory side);</li>
 *   <li>the four authored keys resolve from the shipped lang resource — the
 *       resource the vanilla {@code LanguageManager} reads out of the jar —
 *       to non-empty values that are not the raw key, so no build (code-only
 *       or overlay) leaks a raw key on the note tooltip surface;</li>
 *   <li>on a build whose wired {@code tc.originalLangFile} resolves, the
 *       authored four are exactly the set difference between the graph's
 *       display keys and the original lang: a graph edit that drops another
 *       string, or an original lang that grows one of these, reddens this
 *       class. The property is wired at
 *       {@code ../reference/assets/thaumcraft/lang/en_US.lang}, which only
 *       resolves from a checkout two levels under the reference tree, so a
 *       worktree run skips this arm by design (the skip is the reference
 *       tree's absence, not a vacuous pass — the other two arms run
 *       everywhere).</li>
 * </ul>
 *
 * <p>The shipped surface that renders these keys is the research note tooltip:
 * {@code ItemResearchNotes.appendHoverText} translatable()s
 * {@code entry.nameKey()}/{@code entry.textKey()} (:372-373). The
 * Thaumonomicon's own listing reads the graph's {@code nameEnUs} and drops
 * virtual entries, so the note is the one path;
 * {@code ResearchNoteItemGameTest#stubWandComponentNotesNameTheirResearch}
 * covers it in-game.</p>
 */
class ResearchAuthoredKeysTest {

    /** Entry key -> its two display keys, the original's registration order. */
    private static final Map<String, String[]> STUB_ENTRIES = Map.of(
            "CAP_iron", new String[] {"tc.research_name.CAP_iron", "tc.research_text.CAP_iron"},
            "ROD_wood", new String[] {"tc.research_name.ROD_wood", "tc.research_text.ROD_wood"});

    private static JsonObject shippedLang() {
        try (InputStream in = ResearchAuthoredKeysTest.class
                .getResourceAsStream("/assets/thaumcraft/lang/en_us.json")) {
            assertNotNull(in, "assets/thaumcraft/lang/en_us.json is not on the classpath");
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, String> parseLang(final Path file) throws IOException {
        final Map<String, String> lang = new LinkedHashMap<>();
        for (final String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            final String trimmed = line.replace("\r", "");
            final int equals = trimmed.indexOf('=');
            if (equals > 0 && !trimmed.startsWith("#")) {
                lang.put(trimmed.substring(0, equals).trim(), trimmed.substring(equals + 1));
            }
        }
        return lang;
    }

    @Test
    void theStubEntriesExistInTheShippedGraphWithTheirOriginalKeys() {
        final ResearchGraph graph = ResearchGraphLoader.loadDefault();
        assertTrue(graph.problems().isEmpty(),
                "the shipped graph failed structural validation: " + graph.problems());
        for (final Map.Entry<String, String[]> stub : STUB_ENTRIES.entrySet()) {
            final ResearchEntryData entry = graph.entry(stub.getKey());
            assertNotNull(entry, "the shipped graph lost stub entry " + stub.getKey());
            assertEquals(stub.getValue()[0], entry.nameKey(),
                    stub.getKey() + ": nameKey drifted from the original registration");
            assertEquals(stub.getValue()[1], entry.textKey(),
                    stub.getKey() + ": textKey drifted from the original registration");
            assertTrue(entry.flags() != null && entry.flags().virtual() && entry.flags().autoUnlock(),
                    stub.getKey() + " must keep the original's virtual+autoUnlock registration");
            assertNull(entry.nameEnUs(),
                    stub.getKey() + ": the graph stays the verbatim extraction; the authored name rides en_us.json");
            assertNull(entry.textEnUs(),
                    stub.getKey() + ": the graph stays the verbatim extraction; the authored text rides en_us.json");
        }
    }

    @Test
    void theAuthoredStringsResolveFromTheShippedLangResource() {
        final JsonObject lang = shippedLang();
        for (final String[] pair : STUB_ENTRIES.values()) {
            for (final String key : pair) {
                assertTrue(lang.has(key),
                        key + " is missing from the shipped en_us.json; the note tooltip would render the raw key");
                assertTrue(lang.get(key).isJsonPrimitive(), key + " does not ship a string value");
                final String value = lang.get(key).getAsString();
                assertTrue(!value.isEmpty(), key + " ships an empty value");
                assertTrue(!key.equals(value), key + " resolves to its own raw key");
            }
        }
    }

    @Test
    void theAuthoredFourAreTheOnlyGraphDisplayKeysWithoutAnOriginalString() throws IOException {
        final Path original = Path.of(System.getProperty("tc.originalLangFile", ""));
        Assumptions.assumeTrue(Files.isRegularFile(original),
                "the reference tree (reference/assets/thaumcraft/lang/en_US.lang) is not present");

        final Map<String, String> legacy = parseLang(original);
        final ResearchGraph graph = ResearchGraphLoader.loadDefault();
        final TreeSet<String> graphKeys = new TreeSet<>();
        for (final ResearchEntryData entry : graph.entries()) {
            if (entry.nameKey() != null) {
                graphKeys.add(entry.nameKey());
            }
            if (entry.textKey() != null) {
                graphKeys.add(entry.textKey());
            }
            if (entry.pages() != null) {
                for (final ResearchPageData page : entry.pages()) {
                    if (page.textKey() != null) {
                        graphKeys.add(page.textKey());
                    }
                }
            }
        }
        graphKeys.removeAll(legacy.keySet());

        final TreeSet<String> authored = new TreeSet<>();
        for (final String[] pair : STUB_ENTRIES.values()) {
            authored.add(pair[0]);
            authored.add(pair[1]);
        }
        assertEquals(authored, graphKeys,
                "the graph-referenced display keys the original lang does not define "
                        + "drifted from the authored four");

        // Closing the loop: every key in that difference is now defined by the
        // shipped lang, so the union of the original lang and the committed
        // authored keys covers the whole graph display set.
        final JsonObject lang = shippedLang();
        for (final String key : graphKeys) {
            assertTrue(lang.has(key),
                    key + " is in neither the original lang nor the shipped en_us.json");
        }
    }
}