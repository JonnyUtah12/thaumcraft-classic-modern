package com.jonnyutah12.thaumcraftclassic.research.book;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jonnyutah12.thaumcraftclassic.research.ResearchEntryData;
import com.jonnyutah12.thaumcraftclassic.research.ResearchGraph;
import com.jonnyutah12.thaumcraftclassic.research.ResearchGraphLoader;
import com.jonnyutah12.thaumcraftclassic.research.ResearchPageData;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * t_77554687: the 1.7.10 page-markup mapping, pinned one probe per measured
 * code plus the combined fixture, over the inventory the sibling measurement
 * task committed ({@code docs/research-page-formatting-inventory.json},
 * t_aa83fa15 @ 2ef6f355 — 19 codes, 990 occurrences).
 *
 * <p>The probes assert the EXACT segment list {@link PageMarkup#translate}
 * produces, so an unmapped code — one that falls through as raw text — reddens
 * the fixture that carries it. The corpus probes reconcile the shipped graph
 * against the inventory in both directions (the card's INPUT rule: a code in
 * the values but not the inventory, or the reverse, fails here) and sweep
 * every shipped page value, entry text and entry name for raw-code leakage.
 * The structural probes pin the D-019 seam (the mapping imports no Minecraft
 * type) and the window's wiring (the screen routes page text through the
 * mapping; the old {@code <BR>}-to-two-spaces placeholder is gone).</p>
 *
 * <p>The style expectations are the 1.7.10 palette's own — identical to
 * 1.21.1's legacy palette, which the decompiled {@code ChatFormatting} carries
 * (verified against {@code ChatFormatting.java:17-38} and
 * {@code Style.applyLegacyFormat}, {@code Style.java:393-427}).</p>
 */
class PageMarkupTest {

    private static final char SECTION = '\u00a7';

    // ------------------------------ the measured codes, one probe each

    /** §0 §2 §3 §4 §5 §6 §7 §8 §c §e — the 10 measured colour codes (inventory: section-colour). */
    @Test
    void everyMeasuredSectionColourCodeMapsToItsLegacyColour() {
        final Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put(SECTION + "0", 0x000000); // BLACK
        expected.put(SECTION + "2", 0x00AA00); // DARK_GREEN
        expected.put(SECTION + "3", 0x00AAAA); // DARK_AQUA
        expected.put(SECTION + "4", 0xAA0000); // DARK_RED
        expected.put(SECTION + "5", 0xAA00AA); // DARK_PURPLE
        expected.put(SECTION + "6", 0xFFAA00); // GOLD
        expected.put(SECTION + "7", 0xAAAAAA); // GRAY
        expected.put(SECTION + "8", 0x555555); // DARK_GRAY
        expected.put(SECTION + "c", 0xFF5555); // RED
        expected.put(SECTION + "e", 0xFFFF55); // YELLOW
        assertEquals(10, expected.size(), "the inventory measures exactly these 10 colour codes");
        for (final Map.Entry<String, Integer> code : expected.entrySet()) {
            assertEquals(List.of(new PageMarkup.Text("word",
                            new PageMarkup.MarkupStyle(code.getValue(), false, false, false, false, false))),
                    PageMarkup.translate(code.getKey() + "word"),
                    code.getKey() + " (" + code.getValue() + ") must map to its legacy palette colour, not raw text");
        }
    }

    /** §l §m §n §o — the 4 measured format codes (inventory: section-format). */
    @Test
    void everyMeasuredSectionFormatCodeMapsToItsFlag() {
        assertEquals(List.of(new PageMarkup.Text("word",
                        new PageMarkup.MarkupStyle(null, true, false, false, false, false))),
                PageMarkup.translate(SECTION + "lword"), "§l is bold");
        assertEquals(List.of(new PageMarkup.Text("word",
                        new PageMarkup.MarkupStyle(null, false, false, false, true, false))),
                PageMarkup.translate(SECTION + "mword"), "§m is strikethrough");
        assertEquals(List.of(new PageMarkup.Text("word",
                        new PageMarkup.MarkupStyle(null, false, false, true, false, false))),
                PageMarkup.translate(SECTION + "nword"), "§n is underline");
        assertEquals(List.of(new PageMarkup.Text("word",
                        new PageMarkup.MarkupStyle(null, false, true, false, false, false))),
                PageMarkup.translate(SECTION + "oword"), "§o is italic");
    }

    /** §r — the reset: colour and every flag back to the empty style. */
    @Test
    void resetClearsColourAndEveryFlag() {
        assertEquals(List.of(
                        new PageMarkup.Text("styled",
                                new PageMarkup.MarkupStyle(0xAA00AA, true, false, false, false, false)),
                        new PageMarkup.Text("plain", PageMarkup.MarkupStyle.EMPTY)),
                PageMarkup.translate(SECTION + "5" + SECTION + "lstyled" + SECTION + "rplain"),
                "§r must yield the empty style (Style.applyLegacyFormat's RESET)");
    }

    /** A colour code clears k/l/m/n/o — applyLegacyFormat's legacy flag behaviour. */
    @Test
    void colourCodeClearsFormatFlags() {
        assertEquals(List.of(
                        new PageMarkup.Text("bold",
                                new PageMarkup.MarkupStyle(null, true, false, false, false, false)),
                        new PageMarkup.Text("green",
                                new PageMarkup.MarkupStyle(0x00AA00, false, false, false, false, false))),
                PageMarkup.translate(SECTION + "lbold" + SECTION + "2green"),
                "§2 after §l must clear bold (the colour clears the flags)");
    }

    /** <BR> — the hard break the original wrapped on (TCFontRenderer.java:630-631). */
    @Test
    void breakTagBecomesTheHardBreak() {
        assertEquals(List.of(
                        new PageMarkup.Text("a", PageMarkup.MarkupStyle.EMPTY),
                        new PageMarkup.Break(),
                        new PageMarkup.Text("b", PageMarkup.MarkupStyle.EMPTY)),
                PageMarkup.translate("a<BR>b"), "<BR> must map to a Break, not survive as text");
    }

    /** <LINE> — the rule (no faithful 1.21.1 equivalent; the documented substitute). */
    @Test
    void lineTagBecomesTheRule() {
        assertEquals(List.of(
                        new PageMarkup.Text("a", PageMarkup.MarkupStyle.EMPTY),
                        new PageMarkup.Rule(),
                        new PageMarkup.Text("b", PageMarkup.MarkupStyle.EMPTY)),
                PageMarkup.translate("a<LINE>b"), "<LINE> must map to a Rule, not survive as text");
    }

    /** <IMG>...</IMG> — the payload carried in the original's grammar, never dropped. */
    @Test
    void imgTagCarriesTheOriginalPayloadGrammar() {
        // The inventory's verbatim RESEARCH.3 payload: domain:path:x:y:width:height:scale
        final List<PageMarkup.Segment> segments = PageMarkup.translate(
                "you discovered.<IMG>thaumcraft:textures/misc/research1.png:0:0:255:208:.5</IMG>You will");
        assertEquals(3, segments.size());
        assertEquals(new PageMarkup.Text("you discovered.", PageMarkup.MarkupStyle.EMPTY), segments.get(0));
        final PageMarkup.Image image = (PageMarkup.Image) segments.get(1);
        assertTrue(image.parsed(), "the measured payload grammar must parse");
        assertEquals("thaumcraft:textures/misc/research1.png:0:0:255:208:.5", image.payload());
        assertEquals("thaumcraft", image.domain());
        assertEquals("textures/misc/research1.png", image.path());
        assertEquals(0, image.x());
        assertEquals(0, image.y());
        assertEquals(255, image.width());
        assertEquals(208, image.height());
        assertEquals(0.5f, image.scale());
        assertEquals(new PageMarkup.Text("You will", PageMarkup.MarkupStyle.EMPTY), segments.get(2));
    }

    /** The combined fixture: several codes in one page value, asserted segment-exact. */
    @Test
    void theCombinedFixtureExercisesSeveralCodesInOnePageValue() {
        final String fixture = SECTION + "5Thaumometer" + SECTION + "0<BR>"
                + SECTION + "l      " + SECTION + "n(1) Exploration" + SECTION + "r<BR>"
                + SECTION + "mstruck" + SECTION + "r <LINE> after" + SECTION + "r<BR>"
                + "<IMG>thaumcraft:textures/misc/research1.png:0:0:255:208:.5</IMG>end";
        assertEquals(List.of(
                        new PageMarkup.Text("Thaumometer",
                                new PageMarkup.MarkupStyle(0xAA00AA, false, false, false, false, false)),
                        new PageMarkup.Break(),
                        // §l/§n are format flags: they keep the black §0 set
                        // (applyLegacyFormat clears the flags on a COLOUR, never
                        // the colour on a flag) until the §r.
                        new PageMarkup.Text("      ",
                                new PageMarkup.MarkupStyle(0x000000, true, false, false, false, false)),
                        new PageMarkup.Text("(1) Exploration",
                                new PageMarkup.MarkupStyle(0x000000, true, false, true, false, false)),
                        new PageMarkup.Break(),
                        new PageMarkup.Text("struck",
                                new PageMarkup.MarkupStyle(null, false, false, false, true, false)),
                        new PageMarkup.Text(" ", PageMarkup.MarkupStyle.EMPTY),
                        new PageMarkup.Rule(),
                        new PageMarkup.Text(" after", PageMarkup.MarkupStyle.EMPTY),
                        new PageMarkup.Break(),
                        new PageMarkup.Image("thaumcraft:textures/misc/research1.png:0:0:255:208:.5",
                                "thaumcraft", "textures/misc/research1.png", 0, 0, 255, 208, 0.5f, true),
                        new PageMarkup.Text("end", PageMarkup.MarkupStyle.EMPTY)),
                PageMarkup.translate(fixture),
                "the combined fixture must map every code it carries, in order, with no raw code left");
    }

    // ------------------------------ the deterministic fallbacks

    /** An unknown § pair is dropped — 1.21.1 renders a raw section sign literally. */
    @Test
    void unknownSectionPairIsDroppedNotLeaked() {
        assertEquals(List.of(new PageMarkup.Text("ab", PageMarkup.MarkupStyle.EMPTY)),
                PageMarkup.translate("a" + SECTION + "zb"), "§z is not a legacy code: drop it, never leak it");
        assertEquals(List.of(new PageMarkup.Text("ab", PageMarkup.MarkupStyle.EMPTY)),
                PageMarkup.translate("a" + SECTION + "xb"),
                "a section sign followed by a non-code letter is an unknown pair, not a code");
    }

    /** A trailing section sign with no code character is dropped. */
    @Test
    void trailingSectionSignIsDropped() {
        assertEquals(List.of(new PageMarkup.Text("ab", PageMarkup.MarkupStyle.EMPTY)),
                PageMarkup.translate("ab" + SECTION));
    }

    /** Legacy codes are lowercase, as ChatFormatting carries them; uppercase falls to the fallback. */
    @Test
    void sectionCodesAreLowercaseLikeTheOriginals() {
        assertEquals(List.of(new PageMarkup.Text("bold", PageMarkup.MarkupStyle.EMPTY)),
                PageMarkup.translate(SECTION + "Lbold"), "§L is not a legacy code (ChatFormatting is lowercase)");
        assertEquals(List.of(new PageMarkup.Text("bold",
                        new PageMarkup.MarkupStyle(null, true, false, false, false, false))),
                PageMarkup.translate(SECTION + "lbold"), "§l is");
    }

    /** An image closer with no open <IMG> carries nothing: dropped, not leaked. */
    @Test
    void unmatchedImageCloserIsDropped() {
        assertEquals(List.of(new PageMarkup.Text("xy", PageMarkup.MarkupStyle.EMPTY)),
                PageMarkup.translate("x</IMG>y"));
    }

    /** An unclosed <IMG> consumes to end of string as its payload (the original threw there). */
    @Test
    void unclosedImageConsumesToEndOfString() {
        final List<PageMarkup.Segment> segments = PageMarkup.translate("x<IMG>payload-no-close");
        assertEquals(2, segments.size());
        assertEquals(new PageMarkup.Text("x", PageMarkup.MarkupStyle.EMPTY), segments.get(0));
        final PageMarkup.Image image = (PageMarkup.Image) segments.get(1);
        assertEquals("payload-no-close", image.payload());
        assertFalse(image.parsed(), "a payload without the seven fields is carried unparsed, never fatal");
    }

    /** A payload that does not parse is carried verbatim, unparsed — never dropped, never fatal. */
    @Test
    void unparsedPayloadIsCarriedNotFatal() {
        final List<PageMarkup.Segment> segments = PageMarkup.translate("<IMG>garbage</IMG>");
        assertEquals(1, segments.size());
        final PageMarkup.Image image = (PageMarkup.Image) segments.get(0);
        assertEquals("garbage", image.payload());
        assertFalse(image.parsed());
    }

    /** Any other angle text stays literal, exactly as the original rendered it. */
    @Test
    void unknownAngleTextStaysLiteral() {
        assertEquals(List.of(new PageMarkup.Text("a<Foo>b", PageMarkup.MarkupStyle.EMPTY)),
                PageMarkup.translate("a<Foo>b"),
                "the original's renderer recognised only its own tags (TCFontRenderer.java:622-655)");
    }

    /** The self-closing spellings the original renderer also accepted (measured zero in the file). */
    @Test
    void selfClosingSpellingAliasesAreAccepted() {
        assertEquals(List.of(new PageMarkup.Break()), PageMarkup.translate("<BR/>"));
        assertEquals(List.of(new PageMarkup.Rule()), PageMarkup.translate("<LINE/>"));
    }

    /** Null, empty and clean text are safe; clean text is one run in the empty style. */
    @Test
    void cleanTextAndNullAndEmptyAreSafe() {
        assertEquals(List.of(), PageMarkup.translate(null));
        assertEquals(List.of(), PageMarkup.translate(""));
        assertEquals(List.of(new PageMarkup.Text("plain text", PageMarkup.MarkupStyle.EMPTY)),
                PageMarkup.translate("plain text"));
    }

    /** The inventory's 15 literal '%' chars are prose, not format specifiers: never touched. */
    @Test
    void percentProseIsNotMarkup() {
        final String fixture = "a % chance that b % more.";
        assertEquals(List.of(new PageMarkup.Text(fixture, PageMarkup.MarkupStyle.EMPTY)),
                PageMarkup.translate(fixture));
    }

    // ------------------------------ the inventory reconciliation (the card's INPUT rule)

    /**
     * The shipped graph's page values carry EXACTLY the inventory's codes —
     * spellings and occurrence counts, both directions. A code in the values
     * but not the inventory (or the reverse) reddens here: reconcile before
     * mapping, as the card demands.
     */
    @Test
    void thePagesCarryExactlyTheInventorysCodesAndCounts() throws Exception {
        final Map<String, Integer> inventory = inventoryCodeCounts();
        final Map<String, Integer> found = new TreeMap<>();
        for (final String raw : corpusPageValues()) {
            scanCodes(raw, found);
        }
        final Map<String, Integer> expected = new TreeMap<>(inventory);
        assertEquals(expected, found,
                "the shipped graph's page values must carry exactly the measured inventory's codes"
                        + " (docs/research-page-formatting-inventory.json, t_aa83fa15)");
    }

    /**
     * No raw 1.7.10 code survives into any mapped segment, over every shipped
     * page value, entry text and entry name — the acceptance criterion, swept
     * over the whole corpus the window can draw.
     */
    @Test
    void noRawCodeSurvivesIntoMappedSegmentsAcrossTheShippedCorpus() {
        final ResearchGraph graph = ResearchGraphLoader.loadDefault();
        final List<String> pages = corpusPageValues();
        int values = 0;
        int breaks = 0;
        int rules = 0;
        int images = 0;
        for (final ResearchEntryData entry : graph.entries()) {
            for (final String raw : List.of(nullSafe(entry.nameEnUs()), nullSafe(entry.textEnUs()))) {
                if (raw.isEmpty()) {
                    continue;
                }
                values++;
                final List<PageMarkup.Segment> segments = PageMarkup.translate(raw);
                for (final PageMarkup.Segment segment : segments) {
                    if (segment instanceof PageMarkup.Text text) {
                        assertFalse(text.text().isEmpty(), "no empty Text segments");
                        assertNoRawCodeIn(text.text());
                    } else if (segment instanceof PageMarkup.Break) {
                        breaks++;
                    } else if (segment instanceof PageMarkup.Rule) {
                        rules++;
                    } else if (segment instanceof PageMarkup.Image) {
                        images++;
                    }
                }
            }
            for (final ResearchPageData page : pageList(entry)) {
                final String raw = nullSafe(page.textEnUs());
                if (raw.isEmpty()) {
                    continue;
                }
                values++;
                for (final PageMarkup.Segment segment : PageMarkup.translate(raw)) {
                    if (segment instanceof PageMarkup.Text text) {
                        assertFalse(text.text().isEmpty(), "no empty Text segments");
                        assertNoRawCodeIn(text.text());
                    } else if (segment instanceof PageMarkup.Break) {
                        breaks++;
                    } else if (segment instanceof PageMarkup.Rule) {
                        rules++;
                    } else if (segment instanceof PageMarkup.Image) {
                        images++;
                    }
                }
            }
        }
        assertTrue(values >= 309, "the corpus must cover the 309 measured page values, saw " + values);
        // Every tag in the corpus became its segment kind: the counts are the
        // inventory's tag occurrences (the entry texts/names carry no tags per
        // the measurement, so pages-only counts match the corpus totals).
        assertEquals(countTag(pages, "<BR>") + countTag(pages, "<BR/>"), breaks,
                "every <BR>/<BR/> must become exactly one Break");
        assertEquals(countTag(pages, "<LINE>") + countTag(pages, "<LINE/>"), rules,
                "every <LINE>/<LINE/> must become exactly one Rule");
        assertEquals(countTag(pages, "<IMG>"), images,
                "every <IMG> must become exactly one Image");
    }

    // ------------------------------ the structural seam (D-019) and the window's wiring

    /** D-019 rule 2: the measurable half imports no Minecraft/NeoForge/Mojang type. */
    @Test
    void theMappingImportsNoMinecraftType() throws Exception {
        final String source = stripComments(readSource("research/book/PageMarkup.java"));
        final List<String> offenders = new ArrayList<>();
        for (final String line : source.split("\n")) {
            final String trimmed = line.trim();
            if (trimmed.startsWith("import ")
                    && !trimmed.startsWith("import java.")) {
                offenders.add(trimmed);
            }
        }
        assertTrue(offenders.isEmpty(),
                "the markup mapping must import no Minecraft/NeoForge/Mojang type (D-019 rule 2): " + offenders);
    }

    /** The window routes page text through the mapping; the raw-markup placeholder is gone. */
    @Test
    void theScreenRoutesPageTextThroughTheMapping() throws Exception {
        final String source = stripComments(readSource("client/ThaumonomiconScreen.java"));
        assertTrue(source.contains("PageMarkup.translate"),
                "the panel's wrap path must map the 1.7.10 page markup, not draw it raw");
        assertFalse(source.contains(".replace(\"<BR>\""),
                "the old <BR>-to-two-spaces placeholder leaked the rest of the markup raw");
        assertTrue(source.contains("RowKind.RULE") && source.contains("RowKind.IMAGE"),
                "the <LINE>/<IMG> substitutes must be drawn as their own rows");
    }

    // ------------------------------ helpers

    /** The inventory's code -> occurrence-count map, read from the committed JSON. */
    private static Map<String, Integer> inventoryCodeCounts() throws Exception {
        final Path root = Path.of(System.getProperty("tc.repoRootDir", ""));
        assertTrue(root != null && !root.toString().isEmpty(), "tc.repoRootDir not wired — run tests through ./gradlew test");
        final Path inventory = root.resolve("docs/research-page-formatting-inventory.json");
        assertTrue(Files.isRegularFile(inventory), "the measured inventory is missing: " + inventory);
        final JsonObject json = JsonParser.parseString(Files.readString(inventory)).getAsJsonObject();
        final JsonArray codes = json.getAsJsonArray("codes");
        assertNotNull(codes);
        final Map<String, Integer> out = new LinkedHashMap<>();
        for (int i = 0; i < codes.size(); i++) {
            final JsonObject code = codes.get(i).getAsJsonObject();
            out.put(code.get("spelling").getAsString(), code.get("occurrences").getAsInt());
        }
        assertEquals(19, out.size(), "the inventory measures 19 distinct codes");
        return out;
    }

    /** Every page textEnUs value the shipped graph carries (the inventory's 309-page scope). */
    private static List<String> corpusPageValues() {
        final List<String> out = new ArrayList<>();
        for (final ResearchEntryData entry : ResearchGraphLoader.loadDefault().entries()) {
            for (final ResearchPageData page : pageList(entry)) {
                final String raw = nullSafe(page.textEnUs());
                if (!raw.isEmpty()) {
                    out.add(raw);
                }
            }
        }
        return out;
    }

    private static List<ResearchPageData> pageList(final ResearchEntryData entry) {
        return entry.pages() == null ? List.of() : entry.pages();
    }

    private static String nullSafe(final String value) {
        return value == null ? "" : value;
    }

    /**
     * The test's own code detector, independent of the mapping: every section
     * sign must be followed by a legacy code (else the values carry a code the
     * inventory never measured — reconcile), every recognized tag is counted,
     * and every '<' must open a recognized tag (the inventory's
     * angleBracketAccounting: all 620 angle characters sit inside classified
     * tags). Spelling matches the inventory's exactly.
     */
    private static void scanCodes(final String raw, final Map<String, Integer> found) {
        int i = 0;
        while (i < raw.length()) {
            final char c = raw.charAt(i);
            if (c == SECTION) {
                assertTrue(i + 1 < raw.length() && isLegacyCodeChar(raw.charAt(i + 1)),
                        "a section sign outside the inventory's code set appears in the page values —"
                                + " reconcile before mapping (the card's INPUT rule): ..."
                                + raw.substring(Math.max(0, i - 20), Math.min(raw.length(), i + 20)) + "...");
                bump(found, String.valueOf(SECTION) + raw.charAt(i + 1));
                i += 2;
            } else if (c == '<') {
                boolean matched = false;
                for (final String tag : List.of("<BR/>", "<BR>", "<LINE/>", "<LINE>", "<IMG>", "</IMG>")) {
                    if (raw.startsWith(tag, i)) {
                        bump(found, tag);
                        i += tag.length();
                        matched = true;
                        break;
                    }
                }
                assertTrue(matched,
                        "a '<' outside the inventory's classified tags appears in the page values —"
                                + " reconcile before mapping (the card's INPUT rule): ..."
                                + raw.substring(Math.max(0, i - 20), Math.min(raw.length(), i + 20)) + "...");
            } else {
                i++;
            }
        }
    }

    private static boolean isLegacyCodeChar(final char code) {
        return (code >= '0' && code <= '9') || (code >= 'a' && code <= 'f')
                || code == 'k' || code == 'l' || code == 'm' || code == 'n' || code == 'o' || code == 'r';
    }

    private static void bump(final Map<String, Integer> map, final String key) {
        map.merge(key, 1, Integer::sum);
    }

    private static int countTag(final List<String> values, final String tag) {
        int count = 0;
        for (final String raw : values) {
            int i = 0;
            while ((i = raw.indexOf(tag, i)) >= 0) {
                count++;
                i += tag.length();
            }
        }
        return count;
    }

    private static void assertNoRawCodeIn(final String mapped) {
        assertFalse(mapped.indexOf(SECTION) >= 0,
                "a mapped segment must never carry a raw section sign: " + mapped);
        for (final String tag : List.of("<BR/>", "<BR>", "<LINE/>", "<LINE>", "<IMG>", "</IMG>")) {
            assertFalse(mapped.contains(tag), "a mapped segment must never carry the raw tag " + tag + ": " + mapped);
        }
    }

    private static String stripComments(final String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
    }

    private static String readSource(final String relativeUnderModPackage) throws Exception {
        final String suffix = "src/main/java/com/jonnyutah12/thaumcraftclassic/" + relativeUnderModPackage;
        Path source = Path.of(System.getProperty("user.dir")).toAbsolutePath().resolve(suffix);
        Path walk = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (int i = 0; i < 6 && !Files.isRegularFile(source); i++) {
            source = walk.resolve(suffix);
            walk = walk.getParent();
        }
        assertTrue(Files.isRegularFile(source), "expected the source at " + source);
        return Files.readString(source, java.nio.charset.StandardCharsets.UTF_8);
    }
}