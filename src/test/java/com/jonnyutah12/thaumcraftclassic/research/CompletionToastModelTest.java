package com.jonnyutah12.thaumcraftclassic.research;

import com.jonnyutah12.thaumcraftclassic.registration.ContentMappingCsv;
import com.jonnyutah12.thaumcraftclassic.research.book.CompletionToastModel;
import com.jonnyutah12.thaumcraftclassic.research.book.CompletionToastQueue;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BOOK-R2 (t_3372924c): the "Research Completed!" completion toast model —
 * the easing curve, the FIFO queue timing, the panel geometry, the name-scale
 * rule and the icon-mapping sweep, all pinned against the original's
 * transcribed numbers ({@code reference/decompiled/thaumcraft/thaumcraft/
 * client/gui/GuiResearchPopup.java}, 134 lines) and the shipped data (D-019:
 * the expected sets are read out of {@code entries.json} and the
 * content-mapping ledger at test time, never listed here).
 */
class CompletionToastModelTest {

    // ---------------------------------------------------------- the slide easing

    /**
     * The original's easing ({@code GuiResearchPopup.java:69-81}) transcribed
     * line by line, independently of the model: triangle-fold {@code t*2},
     * scale by 4, subtract from 1 clamped at 0, then the fourth power.
     */
    private static double originalEase(final double t) {
        double v = t * 2.0;
        if (v > 1.0) {
            v = 2.0 - v;
        }
        v *= 4.0;
        v = 1.0 - v;
        if (v < 0.0) {
            v = 0.0;
        }
        v *= v;
        v *= v;
        return v;
    }

    @Test
    void slideEaseIsTheOriginalFormulaAtSampledProgress() {
        // The exact literals of the transcription: hidden at the window edges,
        // fully in (e = 0, y = 0) from t = 1/8 to t = 7/8 — the *4 factor at
        // :74 makes the quartic settle after an eighth of the window, not half.
        assertEquals(1.0, CompletionToastModel.slideEase(0.0), 0.0);
        assertEquals(0.0625, CompletionToastModel.slideEase(0.0625), 1e-12);
        assertEquals(0.0, CompletionToastModel.slideEase(0.125), 0.0);
        assertEquals(0.0, CompletionToastModel.slideEase(0.5), 0.0);
        assertEquals(0.0, CompletionToastModel.slideEase(0.875), 0.0);
        assertEquals(0.0625, CompletionToastModel.slideEase(0.9375), 1e-12);
        assertEquals(1.0, CompletionToastModel.slideEase(1.0), 0.0);

        // Sweep: the model equals the transcription everywhere, stays in
        // [0, 1], and is exactly 0 across the middle three quarters.
        for (int i = 0; i <= 1000; i++) {
            final double t = i / 1000.0;
            final double e = CompletionToastModel.slideEase(t);
            assertEquals(originalEase(t), e, 0.0, "easing differs from the transcription at t=" + t);
            assertTrue(e >= 0.0 && e <= 1.0, "easing left [0,1] at t=" + t);
            if (t >= 0.125 && t <= 0.875) {
                assertEquals(0.0, e, 0.0, "the panel must sit at y=0 across the middle of the window, t=" + t);
            }
        }
    }

    @Test
    void panelYIsTheOriginalTruncationOfEaseTimes36() {
        // :82-83 — y = 0 - (int)(e * 36): fully hidden at -36, settled at 0,
        // and the (int) truncation toward zero (t=0.0625 → e=0.0625 → 2.25 → -2).
        assertEquals(-36, CompletionToastModel.panelY(CompletionToastModel.slideEase(0.0)));
        assertEquals(-2, CompletionToastModel.panelY(CompletionToastModel.slideEase(0.0625)));
        assertEquals(0, CompletionToastModel.panelY(CompletionToastModel.slideEase(0.5)));
        assertEquals(-2, CompletionToastModel.panelY(CompletionToastModel.slideEase(0.9375)));
        assertEquals(-36, CompletionToastModel.panelY(CompletionToastModel.slideEase(1.0)));
    }

    // ------------------------------------------------------------- the queue

    @Test
    void queueShowsOneEntryPerDurationAndParksWhenEmpty() {
        final CompletionToastModel model = new CompletionToastModel();
        final long t0 = 100_000L;
        final CompletionToastModel.Toast a = new CompletionToastModel.Toast("A", "Alpha", null);
        final CompletionToastModel.Toast b = new CompletionToastModel.Toast("B", "Beta", null);
        final CompletionToastModel.Toast c = new CompletionToastModel.Toast("C", "Gamma", null);

        assertNull(model.current(t0), "an empty queue draws nothing");

        model.queue(a, t0);
        model.queue(b, t0 + 500L);
        model.queue(c, t0 + 900L);
        // :33-35 — the timer started at t0 and the later arrivals did not touch it.
        assertEquals(t0, model.startedAt());

        assertEquals(a, model.current(t0).toast());
        assertEquals(0.0, model.current(t0).progress(), 0.0);
        assertEquals(a, model.current(t0 + 2999L).toast());
        // :65 — the window is !(t<0) && !(t>1): exactly 3000 ms still draws.
        assertEquals(a, model.current(t0 + 3000L).toast());
        // :124-131 — the first read past the window pops the head and draws nothing.
        assertNull(model.current(t0 + 3001L));
        assertEquals(2, model.size());
        // :126-127 — the timer reset to the pop tick: B now owns a fresh window.
        assertEquals(t0 + 3001L, model.startedAt());
        assertEquals(b, model.current(t0 + 3002L).toast());
        assertTrue(model.current(t0 + 3002L).progress() < 0.001);

        assertNull(model.current(t0 + 6010L));  // B pops
        assertEquals(c, model.current(t0 + 6011L).toast());
        assertNull(model.current(t0 + 9012L));  // C pops into an empty queue
        // :128-130 — empty parks the timer at 0.
        assertEquals(0L, model.startedAt());
        assertEquals(0, model.size());

        // A fresh completion after the idle park restarts the timer (:33-35).
        model.queue(a, t0 + 20_000L);
        assertEquals(t0 + 20_000L, model.startedAt());
        assertEquals(a, model.current(t0 + 20_000L).toast());
    }

    // ------------------------------------------------- geometry + literals

    @Test
    void panelGeometryAndLiteralsAreTheOriginals() {
        assertEquals(3000L, CompletionToastModel.DURATION_MS);          // :64
        assertEquals(160, CompletionToastModel.PANEL_WIDTH);             // :88
        assertEquals(32, CompletionToastModel.PANEL_HEIGHT);             // :88
        assertEquals(96, CompletionToastModel.TEXTURE_U);                // :88
        assertEquals(202, CompletionToastModel.TEXTURE_V);               // :88
        assertEquals(36, CompletionToastModel.SLIDE_TRAVEL_PX);          // :83
        assertEquals("Research Completed!", CompletionToastModel.HEADER_TEXT); // :89 verbatim (D-016)
        assertEquals(-256, CompletionToastModel.HEADER_COLOR);           // :89 literal
        assertEquals(-1, CompletionToastModel.NAME_COLOR);               // :92/:98 literal
        assertEquals(30, CompletionToastModel.HEADER_X);                 // :89
        assertEquals(7, CompletionToastModel.HEADER_Y);                  // :89
        assertEquals(30, CompletionToastModel.NAME_X);                   // :92
        assertEquals(18, CompletionToastModel.NAME_Y);                   // :92
        assertEquals(125, CompletionToastModel.NAME_MAX_WIDTH);          // :91/:94
        assertEquals(16, CompletionToastModel.NAME_SCALED_BASE_Y);       // :96
        assertEquals(2.0F, CompletionToastModel.NAME_SCALED_Y_BIAS);     // :96
        assertEquals(8, CompletionToastModel.ICON_X);                    // :115
        assertEquals(8, CompletionToastModel.ICON_Y);                    // :116
        assertEquals(32767, CompletionToastModel.WILDCARD_META);         // InventoryUtils.java:551
    }

    @Test
    void nameScalesDownOnlyAndTheScaledArmCarriesTheOriginalBias() {
        // :90-98 — width <= 125 draws unscaled at (+30, +18); wider names
        // scale by 125/width and translate to panel + 16 + 2/scale.
        assertEquals(1.0F, CompletionToastModel.nameScale(125));
        assertEquals(1.0F, CompletionToastModel.nameScale(10));
        assertEquals(125.0F / 126.0F, CompletionToastModel.nameScale(126), 1e-6);
        assertEquals(0.5F, CompletionToastModel.nameScale(250));
        assertEquals(20.0F, CompletionToastModel.nameScaledY(0, 0.5F), 0.0);   // 0 + 16 + 4
        assertEquals(18.0F, CompletionToastModel.nameScaledY(0, 1.0F), 0.0);   // 0 + 16 + 2
        assertEquals(-18.0F, CompletionToastModel.nameScaledY(-36, 1.0F), 0.0); // -36 + 16 + 2
    }

    // ------------------------------------------------------------- the gate

    @Test
    void clueKeysNeverToastAndVirtualEntriesNeverToast() {
        // PacketResearchComplete.java:41 — the @ arm is the clue notification,
        // not the toast; :39 — an empty key is dropped by the outer guard.
        assertFalse(CompletionToastQueue.toastsForKey("@SOMETHING"));
        assertFalse(CompletionToastQueue.toastsForKey(""));
        assertFalse(CompletionToastQueue.toastsForKey(null));
        assertTrue(CompletionToastQueue.toastsForKey("PLAINKEY"));

        // :47 — isVirtual() completions never toast; a key the graph lacks has
        // nothing to draw.
        assertFalse(CompletionToastQueue.toastsForEntry(null));
        assertFalse(CompletionToastQueue.toastsForEntry(entryWithFlags(true)));
        assertTrue(CompletionToastQueue.toastsForEntry(entryWithFlags(false)));
        assertTrue(CompletionToastQueue.toastsForEntry(
                new ResearchEntryData("K", "C", 0, 0, null, null, null, null, null,
                        null, null, null, null, 0, null, "Name", null, null, null)));
    }

    private static ResearchEntryData entryWithFlags(final boolean virtual) {
        final ResearchEntryData.Flags flags = new ResearchEntryData.Flags(
                false, false, false, false, virtual, false, false, false, false);
        return new ResearchEntryData("K", "C", 0, 0, null, null, null, null, flags,
                null, null, null, null, 0, null, "Name", null, null, null);
    }

    // ------------------------------------------- the queue over the real graph

    @Test
    void enqueueDrawsTheGraphsOwnNameAndEveryToastedEntryIsNamed() {
        final ResearchGraph graph = ResearchGraphLoader.loadDefault();
        CompletionToastQueue.reset();
        try {
            // Data-derived: the first non-virtual entry.
            ResearchEntryData named = null;
            for (final ResearchEntryData entry : graph.entries()) {
                if (entry.flags() == null || !entry.flags().virtual()) {
                    named = entry;
                    break;
                }
            }
            assertNotNull(named, "the shipped graph must have non-virtual entries");

            CompletionToastQueue.enqueue(graph, named.key(), 1_000L);
            final CompletionToastModel.Active first = CompletionToastQueue.model().current(1_000L);
            assertNotNull(first);
            assertEquals(named.key(), first.toast().key());
            assertEquals(named.nameEnUs(), first.toast().name());
            assertSame(named.icon(), first.toast().icon());

            // Every entry the toast can actually show carries the graph's own
            // nameEnUs (D-016): the only unnamed entries in the shipped graph
            // are the two virtual stubs, and the :47 virtual gate drops them
            // before a name is ever read — the key fallback in enqueue is
            // defensive for a future unnamed, non-virtual entry.
            for (final ResearchEntryData entry : graph.entries()) {
                final boolean virtual = entry.flags() != null && entry.flags().virtual();
                if (!virtual) {
                    assertTrue(entry.nameEnUs() != null && !entry.nameEnUs().isEmpty(),
                            entry.key() + " is toastable but carries no nameEnUs — the toast "
                                    + "would fall back to the key; update this contract on purpose");
                }
            }

            // A virtual entry of the shipped graph never queues (:47).
            CompletionToastQueue.reset();
            ResearchEntryData virtual = null;
            for (final ResearchEntryData entry : graph.entries()) {
                if (entry.flags() != null && entry.flags().virtual()) {
                    virtual = entry;
                    break;
                }
            }
            assertNotNull(virtual, "the shipped graph carries virtual entries; the gate is unobservable without one");
            CompletionToastQueue.enqueue(graph, virtual.key(), 1_000L);
            assertNull(CompletionToastQueue.model().current(1_000L),
                    virtual.key() + " is virtual — the original's :47 gate must not toast it");
            assertEquals(0, CompletionToastQueue.model().size());
        } finally {
            CompletionToastQueue.reset();
        }
    }

    // ------------------------------------------------------- the icon sweep

    /**
     * The icon-mapping sweep (unit half): every {@code kind:"item"} icon of
     * the shipped graph maps to the port ONLY through the content-mapping
     * ledger — the normalized original id must be that row's {@code new_id}
     * (D-001), so no sprite is ever invented. The ledger's own
     * {@code implementation_status} splits the icons into ledger-done and
     * ledger-pending; the LIVE-REGISTRY truth — which of those actually have a
     * drawable item, including ledger-done blocks with no item form — is
     * pinned game-side by {@code CompletionToastGameTest}.
     */
    @Test
    void everyItemIconMapsThroughTheLedgerAndTheUnregisteredSetIsRecorded() throws Exception {
        final ResearchGraph graph = ResearchGraphLoader.loadDefault();
        final Map<String, ContentMappingCsv.Row> itemRowsByOriginalId = new java.util.LinkedHashMap<>();
        for (final ContentMappingCsv.Row row : ContentMappingCsv.read(
                Path.of(System.getProperty("tc.contentMappingFile", "")))) {
            if ("item".equals(row.kind()) || "block".equals(row.kind())) {
                itemRowsByOriginalId.putIfAbsent(row.originalId(), row);
            }
        }

        final Set<String> ledgerDone = new LinkedHashSet<>();
        final Set<String> ledgerPending = new LinkedHashSet<>();
        int textureIcons = 0;
        for (final ResearchEntryData entry : graph.entries()) {
            final ResearchEntryData.Icon icon = entry.icon();
            if (icon == null) {
                continue;
            }
            if ("texture".equals(icon.kind())) {
                textureIcons++; // the original's icon_resource ARR quad — BD-172 skip
                continue;
            }
            if (!"item".equals(icon.kind())) {
                continue;
            }
            final String normalized = normalize(icon.item());
            if (normalized.startsWith("minecraft:")) {
                ledgerDone.add(normalized); // a vanilla id is shipped by the game itself
                continue;
            }
            final ContentMappingCsv.Row row = itemRowsByOriginalId.get(icon.item());
            assertNotNull(row, entry.key() + " icon '" + icon.item()
                    + "' has no content-mapping item/block row — the icon would need an invented mapping");
            assertEquals(normalized, row.newId(), entry.key() + " icon '" + icon.item()
                    + "' must map through the ledger's new_id (D-001), not a guess");
            if ("done".equals(row.implementationStatus())) {
                ledgerDone.add(row.newId());
            } else {
                ledgerPending.add(row.newId());
            }
        }

        assertEquals(27, textureIcons,
                "the shipped graph's ARR (kind:texture) icon count changed — BD-172 records this skip set");
        // The ledger-pending set: 16 distinct ids at this commit (elemental
        // tools, traveller boots, bath salts, the primal set, the jar-node
        // item, the void fortress pieces, the sanity pair, the bone bow). A
        // change here means the ledger moved — update on purpose. The
        // reservoir left this set with TC-M4-07-r (t_c69f9092): its content
        // row flipped done/tested when the block + same-id item registered.
        assertEquals(16, ledgerPending.size(),
                "the ledger-pending icon set changed size — update the record deliberately: " + ledgerPending);
        for (final String id : List.of("thaumcraft:itemprimalcrusher", "thaumcraft:bootstraveller",
                "thaumcraft:primalarrow")) {
            assertTrue(ledgerPending.contains(id), "expected " + id + " in the ledger-pending set");
        }
        assertEquals(50, ledgerDone.size() - 1, // minus the one vanilla id
                "the ledger-done icon count changed, got " + ledgerDone.size());
    }

    /** The frozen id contract (D-001): lowercased namespace and path. */
    private static String normalize(final String originalItem) {
        final int colon = originalItem.indexOf(':');
        if (colon < 0) {
            return originalItem.toLowerCase(Locale.ROOT);
        }
        return originalItem.substring(0, colon).toLowerCase(Locale.ROOT)
                + ":" + originalItem.substring(colon + 1).toLowerCase(Locale.ROOT);
    }
}
