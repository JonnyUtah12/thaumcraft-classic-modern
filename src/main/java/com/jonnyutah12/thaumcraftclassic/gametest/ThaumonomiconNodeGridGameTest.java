package com.jonnyutah12.thaumcraftclassic.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.registration.ContentMappingCsv;
import com.jonnyutah12.thaumcraftclassic.research.ResearchManager;
import com.jonnyutah12.thaumcraftclassic.research.book.BookEdge;
import com.jonnyutah12.thaumcraftclassic.research.book.BookFrame;
import com.jonnyutah12.thaumcraftclassic.research.book.BookGraphLayout;
import com.jonnyutah12.thaumcraftclassic.research.book.BookIconMapping;
import com.jonnyutah12.thaumcraftclassic.research.book.BookNode;
import com.jonnyutah12.thaumcraftclassic.research.book.ThaumonomiconBook;
import com.jonnyutah12.thaumcraftclassic.research.book.ThaumonomiconHost;
import com.jonnyutah12.thaumcraftclassic.research.book.ThaumonomiconKnowledge;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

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

/**
 * BOOK-R4 (t_a8ae6950): the node-grid view, measured on the dedicated
 * game-test server through the {@link ThaumonomiconHost} seam — the same
 * {@link ThaumonomiconBook} frames the client screen draws from (D-019: the
 * harness never constructs a {@code Screen}, so the view's measurable half is
 * the frame plus {@link BookGraphLayout}'s geometry).
 *
 * <p>Every expected set is parsed out of the shipped
 * {@code data/thaumcraft/research_graph/entries.json} at test time and the
 * icon join out of {@code docs/content-mapping.csv} (wired as
 * {@code tc.contentMappingFile}); no research key, category key, or item id
 * is listed in this file.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ThaumonomiconNodeGridGameTest {

    private ThaumonomiconNodeGridGameTest() {
    }

    @GameTest(template = "empty")
    public static void nodeGridPlacesEveryPlacedEntryAtTheOriginalCoordinates(final GameTestHelper helper) {
        final JsonArray entries = shippedEntries(helper);
        // Expected: per category, the placed (non-virtual) entries' keys and
        // their original column/row — parsed from the shipped JSON.
        final Map<String, Map<String, int[]>> expected = new HashMap<>();
        int placedTotal = 0;
        for (final JsonElement element : entries) {
            final JsonObject entry = element.getAsJsonObject();
            if (flag(entry, "virtual")) {
                continue;
            }
            placedTotal++;
            expected.computeIfAbsent(entry.get("category").getAsString(), k -> new HashMap<>())
                    .put(entry.get("key").getAsString(),
                            new int[]{entry.get("column").getAsInt(), entry.get("row").getAsInt()});
        }

        final ThaumonomiconBook book = ThaumonomiconBook.open(ResearchManager.graph(), ThaumonomiconKnowledge.all());
        int nodeTotal = 0;
        for (final var tab : book.tabs()) {
            book.selectCategory(tab.categoryKey());
            final BookFrame frame = book.frame();
            final Map<String, int[]> want = expected.getOrDefault(tab.categoryKey(), Map.of());
            helper.assertTrue(frame.nodes().size() == want.size(),
                    "category " + tab.categoryKey() + " places " + frame.nodes().size()
                            + " nodes but entries.json places " + want.size());
            final Set<String> seen = new HashSet<>();
            for (final BookNode node : frame.nodes()) {
                final int[] at = want.get(node.key());
                helper.assertTrue(at != null,
                        "node " + node.key() + " is not a placed entry of " + tab.categoryKey()
                                + " in entries.json");
                helper.assertTrue(node.column() == at[0] && node.row() == at[1],
                        "node " + node.key() + " must sit at the graph's column/row "
                                + at[0] + "/" + at[1] + ", got " + node.column() + "/" + node.row());
                // The layout places it at the original's pitch from there.
                final BookGraphLayout layout =
                        BookGraphLayout.forCategory(0, 0, 0, 0, frame.nodes());
                helper.assertTrue(
                        layout.nodeX(node.column()) == node.column() * BookGraphLayout.CELL_PITCH
                                && layout.nodeY(node.row()) == node.row() * BookGraphLayout.CELL_PITCH,
                        "layout must place " + node.key() + " at column*24/row*24 at pan 0");
                helper.assertTrue(seen.add(node.key()), "node " + node.key() + " placed twice");
            }
            nodeTotal += frame.nodes().size();
        }
        helper.assertTrue(nodeTotal == placedTotal,
                "the grid must place every placed entry of the shipped graph: "
                        + nodeTotal + " nodes vs " + placedTotal + " placed entries");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nodeClickOpensTheEntryThroughTheLayoutHitTest(final GameTestHelper helper) {
        final RecordingHost host = new RecordingHost();
        ThaumonomiconHost.install(host);
        try {
            final ThaumonomiconBook book =
                    ThaumonomiconBook.open(ResearchManager.graph(), ThaumonomiconKnowledge.all());
            helper.assertTrue(ThaumonomiconHost.openBook(book),
                    "the installed host must accept the open");
            helper.assertTrue(host.shown == book,
                    "the host must be handed the book the probe drives");

            int clicks = 0;
            for (final var tab : host.shown.tabs()) {
                host.shown.selectCategory(tab.categoryKey());
                final BookFrame frame = host.shown.frame();
                for (final BookNode node : frame.visibleNodes()) {
                    // Pan the node into the viewport center and click its
                    // center: the original's hit test (:455-464) must return
                    // it, and the row arm (selectEntry) must open its page.
                    final BookGraphLayout layout = BookGraphLayout.forCategory(0, 0,
                            node.column() * BookGraphLayout.CELL_PITCH - BookGraphLayout.VIEW_WIDTH / 2,
                            node.row() * BookGraphLayout.CELL_PITCH - BookGraphLayout.VIEW_HEIGHT / 2,
                            frame.nodes());
                    final String hit = layout.nodeAt(frame.nodes(),
                            layout.nodeX(node.column()) + BookGraphLayout.HIT_EXTENT / 2,
                            layout.nodeY(node.row()) + BookGraphLayout.HIT_EXTENT / 2);
                    helper.assertTrue(node.key().equals(hit),
                            "clicking the node's center must hit " + node.key() + ", hit " + hit);
                    helper.assertTrue(host.shown.selectEntry(hit),
                            "the hit node must open: " + hit);
                    helper.assertTrue(!host.shown.frame().onGraph(),
                            "after the click the frame shows the entry, not the graph: " + hit);
                    clicks++;
                }
            }
            helper.assertTrue(clicks > 0, "the grid offered no clickable nodes");
            helper.succeed();
        } finally {
            ThaumonomiconHost.uninstall();
        }
    }

    @GameTest(template = "empty")
    public static void hiddenNodesFollowTheOriginalsGate(final GameTestHelper helper) {
        final JsonArray entries = shippedEntries(helper);
        String hiddenKey = null;
        for (final JsonElement element : entries) {
            final JsonObject entry = element.getAsJsonObject();
            if (flag(entry, "hidden")) {
                hiddenKey = entry.get("key").getAsString();
                break;
            }
        }
        helper.assertTrue(hiddenKey != null, "the shipped graph carries hidden entries to gate");
        final String key = hiddenKey;

        // No knowledge: the hidden node stays invisible and carries no line.
        final ThaumonomiconBook none =
                ThaumonomiconBook.open(ResearchManager.graph(), ThaumonomiconKnowledge.NONE);
        none.selectEntry(key);
        helper.assertTrue(!nodeOf(helper, none, key).visible(),
                "a hidden entry must stay invisible with no knowledge: " + key);
        for (final BookEdge edge : none.frame().edges()) {
            helper.assertTrue(!edge.childKey().equals(key) && !edge.parentKey().equals(key),
                    "a hidden node must carry no prerequisite line: " + key);
        }

        // The plain key reveals and completes it.
        final ThaumonomiconBook plain = ThaumonomiconBook.open(ResearchManager.graph(),
                ThaumonomiconKnowledge.of(Set.of(key)));
        plain.selectEntry(key);
        helper.assertTrue(nodeOf(helper, plain, key).visible(), "the plain key reveals the hidden entry");
        helper.assertTrue(nodeOf(helper, plain, key).known(), "the plain key marks the node completed");

        // The note @-key reveals it (the original's clue-unlock visibility).
        final ThaumonomiconBook clue = ThaumonomiconBook.open(ResearchManager.graph(),
                ThaumonomiconKnowledge.of(Set.of("@" + key)));
        clue.selectEntry(key);
        helper.assertTrue(nodeOf(helper, clue, key).visible(), "the @-key reveals the hidden entry");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nodeIconsResolveThroughTheLedgerAgainstTheLiveRegistry(final GameTestHelper helper) {
        final Path csv = Path.of(System.getProperty("tc.contentMappingFile", ""));
        helper.assertTrue(Files.isRegularFile(csv),
                "content-mapping.csv must be wired to the game-test JVM (tc.contentMappingFile)");
        final Map<String, String> ledger;
        try {
            ledger = new HashMap<>();
            for (final ContentMappingCsv.Row row : ContentMappingCsv.read(csv)) {
                if ("item".equals(row.kind()) || "block".equals(row.kind())) {
                    ledger.putIfAbsent(row.originalId(), row.newId());
                }
            }
        } catch (IOException e) {
            helper.fail("reading content-mapping.csv: " + e);
            return;
        }

        final JsonArray entries = shippedEntries(helper);
        int itemIcons = 0;
        int unresolved = 0;
        int registered = 0;
        int notRegistered = 0;
        for (final JsonElement element : entries) {
            final JsonObject entry = element.getAsJsonObject();
            final JsonElement icon = entry.get("icon");
            if (icon == null || !icon.isJsonObject()
                    || !"item".equals(string(icon.getAsJsonObject(), "kind"))) {
                continue;
            }
            itemIcons++;
            final String original = string(icon.getAsJsonObject(), "item");
            final String fromLedger = ledger.get(original);
            final String expected = fromLedger != null ? fromLedger
                    : (original.startsWith("minecraft:") ? original : null);
            final String actual = BookIconMapping.portItem(original);
            helper.assertTrue(java.util.Objects.equals(expected, actual),
                    "icon item " + original + " of entry " + entry.get("key").getAsString()
                            + " must map to " + expected + " per the ledger, mapped " + actual);
            if (actual == null) {
                unresolved++;
                continue;
            }
            if (BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(actual))) {
                registered++;
            } else {
                notRegistered++;
            }
        }
        helper.assertTrue(itemIcons > 0, "the shipped graph carries item icons to resolve");
        helper.assertTrue(unresolved == 0,
                "every item icon resolves through the ledger or the vanilla identity; "
                        + unresolved + " did not");
        helper.assertTrue(registered > 0,
                "at least some mapped icon items must be registered to draw (registered "
                        + registered + ", not registered " + notRegistered + ")");
        System.out.println("DIAG icon-sweep entries=" + itemIcons + " unresolved=" + unresolved
                + " registered=" + registered + " notRegistered=" + notRegistered);
        helper.succeed();
    }

    // ------------------------------------------------------------------ helpers

    /** A stand-in for the client's display: it records the book it was shown. */
    private static final class RecordingHost implements ThaumonomiconHost {
        private ThaumonomiconBook shown;

        @Override
        public void open(final ThaumonomiconBook book) {
            this.shown = book;
        }
    }

    private static JsonArray shippedEntries(final GameTestHelper helper) {
        try (InputStream in = ThaumonomiconNodeGridGameTest.class.getResourceAsStream(
                "/data/thaumcraft/research_graph/entries.json")) {
            helper.assertTrue(in != null, "entries.json must be on the mod classpath");
            return JsonParser
                    .parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject()
                    .getAsJsonArray("entries");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static BookNode nodeOf(final GameTestHelper helper,
                                   final ThaumonomiconBook book, final String key) {
        for (final BookNode node : book.frame().nodes()) {
            if (node.key().equals(key)) {
                return node;
            }
        }
        helper.fail("node " + key + " is not in the frame of " + book.categoryKey());
        return null; // unreachable: fail throws
    }

    private static boolean flag(final JsonObject entry, final String name) {
        final JsonElement flags = entry.get("flags");
        if (flags == null || !flags.isJsonObject()) {
            return false;
        }
        final JsonElement value = flags.getAsJsonObject().get(name);
        return value != null && value.getAsBoolean();
    }

    private static String string(final JsonObject object, final String member) {
        final JsonElement element = object.get(member);
        return element == null || element.isJsonNull() ? null : element.getAsString();
    }
}
