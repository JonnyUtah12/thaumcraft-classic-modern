package com.jonnyutah12.thaumcraftclassic.research.book;

import com.jonnyutah12.thaumcraftclassic.research.ResearchGraph;
import com.jonnyutah12.thaumcraftclassic.research.ResearchGraphLoader;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BOOK-R4 (t_a8ae6950): the node-grid geometry, measured against the shipped
 * graph. Every expected value is either a constant cited from the original
 * {@code GuiResearchBrowser} (the citations live in {@link BookGraphLayout})
 * or computed out of the shipped data at test time — no research key and no
 * per-category literal appears here (D-019 rule 3).
 */
class BookGraphLayoutTest {

    private static ResearchGraph graph() {
        return ResearchGraphLoader.loadDefault();
    }

    private static ThaumonomiconBook open() {
        return ThaumonomiconBook.open(graph(), ThaumonomiconKnowledge.all());
    }

    private static List<BookNode> nodesOf(final String categoryKey) {
        final ThaumonomiconBook book = open();
        assertTrue(book.selectCategory(categoryKey), "the shipped graph must carry " + categoryKey);
        return book.frame().nodes();
    }

    private static BookGraphLayout layoutAt(final List<BookNode> nodes, final int panX, final int panY) {
        return BookGraphLayout.forCategory(0, 0, panX, panY, nodes);
    }

    @Test
    void constantsMatchTheOriginalsMeasurements() {
        // GuiResearchBrowser.java citations: cell pitch :344, viewport origin
        // :253-254, viewport size :151/:455-458, frame :384-395, icon :430-432,
        // hit rect :455-464, line center :283-286, cull margin :346, pan bound
        // offsets :110-113.
        assertEquals(24, BookGraphLayout.CELL_PITCH);
        assertEquals(16, BookGraphLayout.VIEW_OFFSET_X);
        assertEquals(17, BookGraphLayout.VIEW_OFFSET_Y);
        assertEquals(224, BookGraphLayout.VIEW_WIDTH);
        assertEquals(196, BookGraphLayout.VIEW_HEIGHT);
        assertEquals(-2, BookGraphLayout.FRAME_INSET);
        assertEquals(26, BookGraphLayout.FRAME_SIZE);
        assertEquals(3, BookGraphLayout.ICON_INSET);
        assertEquals(16, BookGraphLayout.ICON_SIZE);
        assertEquals(22, BookGraphLayout.HIT_EXTENT);
        assertEquals(11, BookGraphLayout.LINE_CENTER_OFFSET);
        assertEquals(24, BookGraphLayout.CULL_MARGIN);
        assertEquals(-85, BookGraphLayout.PAN_MIN_X_FROM_MIN_COLUMN);
        assertEquals(-112, BookGraphLayout.PAN_MIN_Y_FROM_MIN_ROW);
        assertEquals(-112, BookGraphLayout.PAN_MAX_X_FROM_MAX_COLUMN);
        assertEquals(-61, BookGraphLayout.PAN_MAX_Y_FROM_MAX_ROW);
    }

    @Test
    void placementFollowsTheOriginalsColumnRowPitch() {
        for (final var tab : open().tabs()) {
            final List<BookNode> nodes = nodesOf(tab.categoryKey());
            final BookGraphLayout layout = layoutAt(nodes, 0, 0);
            for (final BookNode node : nodes) {
                assertEquals(node.column() * BookGraphLayout.CELL_PITCH, layout.nodeX(node.column()),
                        "node x must be column*24 - panX + viewLeft at pan 0 for " + node.key());
                assertEquals(node.row() * BookGraphLayout.CELL_PITCH, layout.nodeY(node.row()),
                        "node y must be row*24 - panY + viewTop at pan 0 for " + node.key());
                assertEquals(layout.nodeX(node.column()) + BookGraphLayout.FRAME_INSET,
                        layout.frameX(node.column()));
                assertEquals(layout.nodeY(node.row()) + BookGraphLayout.FRAME_INSET,
                        layout.frameY(node.row()));
                assertEquals(layout.nodeX(node.column()) + BookGraphLayout.ICON_INSET,
                        layout.iconX(node.column()));
                assertEquals(layout.nodeX(node.column()) + BookGraphLayout.LINE_CENTER_OFFSET,
                        layout.lineCenterX(node.column()));
                assertEquals(layout.nodeY(node.row()) + BookGraphLayout.LINE_CENTER_OFFSET,
                        layout.lineCenterY(node.row()));
            }
        }
    }

    @Test
    void panShiftsEveryNodeByTheSameDelta() {
        for (final var tab : open().tabs()) {
            final List<BookNode> nodes = nodesOf(tab.categoryKey());
            final BookGraphLayout zero = layoutAt(nodes, 0, 0);
            final BookGraphLayout panned = layoutAt(nodes, 37, -53);
            for (final BookNode node : nodes) {
                assertEquals(zero.nodeX(node.column()) - 37, panned.nodeX(node.column()));
                assertEquals(zero.nodeY(node.row()) + 53, panned.nodeY(node.row()));
            }
        }
    }

    @Test
    void panBoundsComeFromTheCategoryBoundsAndClamp() {
        for (final var tab : open().tabs()) {
            final List<BookNode> nodes = nodesOf(tab.categoryKey());
            assertFalse(nodes.isEmpty(), "category " + tab.categoryKey() + " places no nodes");
            final BookGraphLayout layout = layoutAt(nodes, 0, 0);
            int minColumn = Integer.MAX_VALUE;
            int maxColumn = Integer.MIN_VALUE;
            int minRow = Integer.MAX_VALUE;
            int maxRow = Integer.MIN_VALUE;
            for (final BookNode node : nodes) {
                minColumn = Math.min(minColumn, node.column());
                maxColumn = Math.max(maxColumn, node.column());
                minRow = Math.min(minRow, node.row());
                maxRow = Math.max(maxRow, node.row());
            }
            // The original's bounds (:110-113), with the exclusive-by-one max
            // the original's clamp applies (:174-179).
            assertEquals(minColumn * 24 - 85, layout.panMinX(), "panMinX of " + tab.categoryKey());
            assertEquals(minRow * 24 - 112, layout.panMinY(), "panMinY of " + tab.categoryKey());
            assertEquals(maxColumn * 24 - 112 - 1, layout.panMaxX(), "panMaxX of " + tab.categoryKey());
            assertEquals(maxRow * 24 - 61 - 1, layout.panMaxY(), "panMaxY of " + tab.categoryKey());

            assertEquals(layout.panMinX(), layout.clampPanX(layout.panMinX() - 100));
            assertEquals(layout.panMaxX(), layout.clampPanX(layout.panMaxX() + 100));
            assertEquals(layout.panMinY(), layout.clampPanY(layout.panMinY() - 100));
            assertEquals(layout.panMaxY(), layout.clampPanY(layout.panMaxY() + 100));
            final int inside = (layout.panMinX() + layout.panMaxX()) / 2;
            assertEquals(inside, layout.clampPanX(inside));
        }
    }

    @Test
    void hitTestRoundTripsEveryVisibleNode() {
        for (final var tab : open().tabs()) {
            final List<BookNode> nodes = nodesOf(tab.categoryKey());
            for (final BookNode node : nodes) {
                // Pan the node to the viewport center — the original's hit
                // test only answers inside the viewport (:455-458), so each
                // node is tested in a layout that shows it.
                final BookGraphLayout layout = BookGraphLayout.forCategory(0, 0,
                        node.column() * BookGraphLayout.CELL_PITCH - BookGraphLayout.VIEW_WIDTH / 2,
                        node.row() * BookGraphLayout.CELL_PITCH - BookGraphLayout.VIEW_HEIGHT / 2,
                        nodes);
                final int centerX = layout.nodeX(node.column()) + BookGraphLayout.HIT_EXTENT / 2;
                final int centerY = layout.nodeY(node.row()) + BookGraphLayout.HIT_EXTENT / 2;
                assertEquals(node.key(), layout.nodeAt(nodes, centerX, centerY),
                        "the node's own center must hit the node");
                // The rectangle's corners are inclusive (:455-464).
                assertEquals(node.key(), layout.nodeAt(nodes,
                        layout.nodeX(node.column()), layout.nodeY(node.row())));
                assertEquals(node.key(), layout.nodeAt(nodes,
                        layout.nodeX(node.column()) + BookGraphLayout.HIT_EXTENT,
                        layout.nodeY(node.row()) + BookGraphLayout.HIT_EXTENT));
            }
        }
    }

    @Test
    void hitTestRefusesPointsOutsideTheViewport() {
        final List<BookNode> nodes = nodesOf(open().tabs().get(0).categoryKey());
        final BookGraphLayout layout = BookGraphLayout.forCategory(100, 100, 0, 0, nodes);
        assertNull(layout.nodeAt(nodes, 99, 200), "left of the viewport");
        assertNull(layout.nodeAt(nodes, 100 + BookGraphLayout.VIEW_WIDTH + 1, 200), "right of the viewport");
        assertNull(layout.nodeAt(nodes, 200, 99), "above the viewport");
        assertNull(layout.nodeAt(nodes, 200, 100 + BookGraphLayout.VIEW_HEIGHT + 1), "below the viewport");
    }

    @Test
    void cullMatchesTheOriginalsViewportTest() {
        // A node is drawn while its viewport-relative coordinate is within
        // [-24, 224] / [-24, 196] (GuiResearchBrowser.java:346).
        final BookNode node = new BookNode("K", "name", 5, 5, BookNode.Kind.PARENTED, false, true);
        final List<BookNode> nodes = List.of(node);
        // relX = 5*24 - panX; relY = 5*24 - panY.
        assertTrue(BookGraphLayout.forCategory(0, 0, 5 * 24 + 24, 5 * 24 + 24, nodes).inViewport(node),
                "rel -24 is inside");
        assertFalse(BookGraphLayout.forCategory(0, 0, 5 * 24 + 25, 5 * 24, nodes).inViewport(node),
                "rel -25 is culled");
        assertTrue(BookGraphLayout.forCategory(0, 0, 5 * 24 - 224, 5 * 24 - 196, nodes).inViewport(node),
                "rel 224/196 is inside");
        assertFalse(BookGraphLayout.forCategory(0, 0, 5 * 24 - 225, 5 * 24, nodes).inViewport(node),
                "rel 225 is culled");
    }

    @Test
    void lineKindFollowsTheOriginalsGate() {
        // The gate is :287-301: completed child -> done line; hidden child ->
        // no line; visible child with completed parent -> green; with merely
        // visible parent -> blue; invisible parent -> no line.
        final BookNode parentKnown = node("P", true, true);
        final BookNode parentVisible = node("P", false, true);
        final BookNode parentInvisible = node("P", false, false);
        final BookNode childKnown = node("C", true, true);
        final BookNode childVisible = node("C", false, true);
        final BookNode childHidden = node("C", false, false);

        assertEquals(BookGraphLayout.LineKind.COMPLETED, BookGraphLayout.lineKind(parentVisible, childKnown));
        assertEquals(BookGraphLayout.LineKind.NONE, BookGraphLayout.lineKind(parentKnown, childHidden));
        assertEquals(BookGraphLayout.LineKind.AVAILABLE, BookGraphLayout.lineKind(parentKnown, childVisible));
        assertEquals(BookGraphLayout.LineKind.VISIBLE, BookGraphLayout.lineKind(parentVisible, childVisible));
        assertEquals(BookGraphLayout.LineKind.NONE, BookGraphLayout.lineKind(parentInvisible, childVisible));
    }

    @Test
    void nodeShadeMatchesTheOriginalsTints() {
        // :354-375: known 1.0, locked 0.3, and the unlockable pulse
        // sin(t % 600 / 600 * 2pi) * 0.25 + 0.75 — the original's formula
        // verbatim, so the pulse sweeps 0.5..1.0 over its period.
        assertEquals(1.0F, BookGraphLayout.nodeShade(true, false, 0), 0.0001F);
        assertEquals(0.3F, BookGraphLayout.nodeShade(false, false, 0), 0.0001F);
        assertEquals(BookGraphLayout.PULSE_BASE,
                BookGraphLayout.nodeShade(false, true, 0), 0.0001F);
        assertEquals(BookGraphLayout.PULSE_BASE + BookGraphLayout.PULSE_AMPLITUDE,
                BookGraphLayout.nodeShade(false, true, 600.0 / 4.0), 0.0001F);
        assertEquals(BookGraphLayout.PULSE_BASE - BookGraphLayout.PULSE_AMPLITUDE,
                BookGraphLayout.nodeShade(false, true, 600.0 * 3.0 / 4.0), 0.0001F);
        for (double t = 0; t < 600; t += 7) {
            final float shade = BookGraphLayout.nodeShade(false, true, t);
            assertTrue(shade >= BookGraphLayout.PULSE_BASE - BookGraphLayout.PULSE_AMPLITUDE - 0.0001F
                            && shade <= BookGraphLayout.PULSE_BASE + BookGraphLayout.PULSE_AMPLITUDE + 0.0001F,
                    "the pulse must stay inside 0.5..1.0, got " + shade + " at t=" + t);
        }
    }

    @Test
    void everyPlacedGraphEntryGetsANode() {
        // The node set is the shipped graph's placed entries — counted out of
        // the graph itself, never listed here.
        int placed = 0;
        for (final var entry : graph().entries()) {
            if (entry.flags() == null || !entry.flags().virtual()) {
                placed++;
            }
        }
        int nodes = 0;
        for (final var tab : open().tabs()) {
            nodes += nodesOf(tab.categoryKey()).size();
        }
        assertEquals(placed, nodes,
                "every placed entry of the shipped graph must be a node of its category");
    }

    @Test
    void hiddenNodesFollowTheGateUnderPartialKnowledge() {
        // A hidden entry is invisible until its plain key or its @-key is known
        // (BookNode's gate, the original's :357-364).
        String hiddenKey = null;
        for (final var entry : graph().entries()) {
            if (entry.flags() != null && entry.flags().hidden()) {
                hiddenKey = entry.key();
                break;
            }
        }
        assertTrue(hiddenKey != null, "the shipped graph carries hidden entries to gate");
        final String key = hiddenKey;

        final ThaumonomiconBook none = ThaumonomiconBook.open(graph(), ThaumonomiconKnowledge.NONE);
        none.selectEntry(key);
        assertFalse(nodeOf(none, key).visible(), "a hidden entry stays invisible with no knowledge");

        final ThaumonomiconBook plain =
                ThaumonomiconBook.open(graph(), ThaumonomiconKnowledge.of(Set.of(key)));
        plain.selectEntry(key);
        assertTrue(nodeOf(plain, key).visible(), "the plain key reveals the hidden entry");
        assertTrue(nodeOf(plain, key).known(), "the plain key marks the node completed");

        final ThaumonomiconBook clue =
                ThaumonomiconBook.open(graph(), ThaumonomiconKnowledge.of(Set.of("@" + key)));
        clue.selectEntry(key);
        assertTrue(nodeOf(clue, key).visible(), "the note @-key reveals the hidden entry");
        // The port's BookNode gate marks the node known on knowsAny (plain or
        // @-key) — the shipped TC-M3-03-s semantics, pinned here as-is.
        assertTrue(nodeOf(clue, key).known(), "the @-key marks the node known in the port's gate");
    }

    private static BookNode nodeOf(final ThaumonomiconBook book, final String key) {
        return book.frame().nodes().stream().filter(n -> n.key().equals(key)).findFirst().orElseThrow();
    }

    private static BookNode node(final String key, final boolean known, final boolean visible) {
        return new BookNode(key, "name", 0, 0, BookNode.Kind.PARENTED, known, visible);
    }
}
