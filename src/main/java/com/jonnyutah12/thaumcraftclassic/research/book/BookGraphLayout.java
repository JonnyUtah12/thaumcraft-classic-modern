package com.jonnyutah12.thaumcraftclassic.research.book;

/**
 * BOOK-R4 (t_a8ae6950): the node-grid geometry, measured from the original
 * {@code GuiResearchBrowser} and kept free of any Minecraft/NeoForge type so the
 * game-test server — which never constructs a {@code Screen} — can measure it
 * (D-019). The window draws what this record computes and keeps no geometry of
 * its own.
 *
 * <p>Every constant cites the original source, {@code reference/decompiled/
 * thaumcraft/thaumcraft/client/gui/GuiResearchBrowser.java}:
 * <ul>
 *   <li>the 24 px cell pitch is {@code displayColumn * 24 - panX} at :344-345;</li>
 *   <li>the viewport origin sits 16 px right / 17 px below the pane origin
 *       (:253-254) and is 224x196 (:151, :455-458);</li>
 *   <li>the ARR frame plate was 26x26 at the node origin minus 2 (:384-395) and
 *       the 16x16 item icon sat at the node origin plus 3 (:430-432);</li>
 *   <li>the click rectangle is the node origin through origin+22 inclusive
 *       (:455-464);</li>
 *   <li>prerequisite lines run node-center to node-center, origin plus 11
 *       (:283-286);</li>
 *   <li>a node is drawn while its viewport-relative x/y is within
 *       {@code [-24, 224]} / {@code [-24, 196]} (:346);</li>
 *   <li>the pan bounds are {@code minColumn*24-85}, {@code minRow*24-112},
 *       {@code maxColumn*24-112}, {@code maxRow*24-61} (:110-113), clamped so
 *       the maximum is exclusive by one (:165-179).</li>
 * </ul>
 *
 * <p>The original eased the pan toward its target (0.85 per frame, snap under
 * dist^2 &lt; 4, :217-229) and wiggled the unfinished lines (:815-874); the port
 * drags directly and draws straight lines — BD-174.
 *
 * @param viewLeft viewport left edge, window coordinates
 * @param viewTop viewport top edge, window coordinates
 * @param panX horizontal pan offset, the original's {@code guiMapX}
 * @param panY vertical pan offset, the original's {@code guiMapY}
 * @param minColumn smallest column among the category's placed nodes
 * @param maxColumn largest column among the category's placed nodes
 * @param minRow smallest row among the category's placed nodes
 * @param maxRow largest row among the category's placed nodes
 */
public record BookGraphLayout(
        int viewLeft,
        int viewTop,
        int panX,
        int panY,
        int minColumn,
        int maxColumn,
        int minRow,
        int maxRow) {

    /** The original's cell pitch: {@code displayColumn * 24} (:344-345). */
    public static final int CELL_PITCH = 24;
    /** Viewport origin inside the pane, x (:253). */
    public static final int VIEW_OFFSET_X = 16;
    /** Viewport origin inside the pane, y (:254). */
    public static final int VIEW_OFFSET_Y = 17;
    /** Viewport width (:151, :455). */
    public static final int VIEW_WIDTH = 224;
    /** Viewport height (:151, :456). */
    public static final int VIEW_HEIGHT = 196;
    /** The frame plate starts 2 px before the node origin (:384). */
    public static final int FRAME_INSET = -2;
    /** The ARR frame plate was 26x26 (:384-395). */
    public static final int FRAME_SIZE = 26;
    /** The 16x16 item icon sat 3 px inside the node origin (:430-432). */
    public static final int ICON_INSET = 3;
    /** The item icon size (:430-432). */
    public static final int ICON_SIZE = 16;
    /** The hit rectangle spans origin..origin+22 inclusive (:455-464). */
    public static final int HIT_EXTENT = 22;
    /** Line endpoints sit at the node origin plus 11 (:283-286). */
    public static final int LINE_CENTER_OFFSET = 11;
    /** A node is culled once its viewport-relative coordinate passes -24 (:346). */
    public static final int CULL_MARGIN = 24;

    /** Pan bound offsets from the category bounds (:110-113). */
    public static final int PAN_MIN_X_FROM_MIN_COLUMN = -85;
    public static final int PAN_MIN_Y_FROM_MIN_ROW = -112;
    public static final int PAN_MAX_X_FROM_MAX_COLUMN = -112;
    public static final int PAN_MAX_Y_FROM_MAX_ROW = -61;

    /**
     * The original's node tints: completed draws at full brightness (:354-355),
     * an unlockable node pulses {@code sin(t % 600 / 600 * 2pi) * 0.25 + 0.75}
     * — the original's formula verbatim (:371), sweeping 0.5..1.0 — and a
     * locked node dims to 0.3 (:374-375).
     */
    public static final float KNOWN_SHADE = 1.0F;
    public static final float PULSE_BASE = 0.75F;
    public static final float PULSE_AMPLITUDE = 0.25F;
    public static final double PULSE_PERIOD_TICKS = 600.0D;
    public static final float LOCKED_SHADE = 0.3F;

    /**
     * The original's prerequisite line colors: a completed child draws dark gray
     * {@code (0.1, 0.1, 0.1)} (:291), an available edge draws green
     * {@code (0, 1, 0)} (:296), and a merely visible edge draws blue
     * {@code (0, 0, 1)} (:299), all at opacity 0.6 (:846).
     */
    public static final int LINE_COLOR_COMPLETED = 0x991A1A1A;
    public static final int LINE_COLOR_AVAILABLE = 0x9900FF00;
    public static final int LINE_COLOR_VISIBLE = 0x990000FF;

    /**
     * Port-authored node marker colors (D-004: the original's frame sheets are
     * ARR and stay BD-17/BD-23; these are the vanilla-primitive stand-ins).
     */
    public static final int NODE_PLATE_FILL = 0xFF2B2B40;
    public static final int NODE_ROOT_RING = 0xFFC9A227;
    public static final int NODE_PARENTED_RING = 0xFF7E9CC9;
    public static final int NODE_HIDDEN_RING = 0xFF8A6FB0;
    public static final int VIEWPORT_PLATE_FILL = 0xFF1E1E2E;

    /**
     * Builds the layout for one category frame at the given pan. The pan bounds
     * come from the frame's placed nodes; the original computed them over the
     * whole category list (:110-113), whose virtual entries the port drops
     * (BookFrame javadoc), so the placed nodes are the port's bound source.
     */
    public static BookGraphLayout forCategory(
            int viewLeft, int viewTop, int panX, int panY, Iterable<BookNode> placedNodes) {
        int minColumn = Integer.MAX_VALUE;
        int maxColumn = Integer.MIN_VALUE;
        int minRow = Integer.MAX_VALUE;
        int maxRow = Integer.MIN_VALUE;
        for (BookNode node : placedNodes) {
            minColumn = Math.min(minColumn, node.column());
            maxColumn = Math.max(maxColumn, node.column());
            minRow = Math.min(minRow, node.row());
            maxRow = Math.max(maxRow, node.row());
        }
        if (minColumn > maxColumn) {
            minColumn = maxColumn = minRow = maxRow = 0;
        }
        return new BookGraphLayout(
                viewLeft, viewTop, panX, panY, minColumn, maxColumn, minRow, maxRow);
    }

    /** Node origin x, window coordinates (original :344, :348). */
    public int nodeX(int column) {
        return viewLeft + column * CELL_PITCH - panX;
    }

    /** Node origin y, window coordinates (original :345, :348). */
    public int nodeY(int row) {
        return viewTop + row * CELL_PITCH - panY;
    }

    /** Frame plate left edge (:384). */
    public int frameX(int column) {
        return nodeX(column) + FRAME_INSET;
    }

    /** Frame plate top edge (:384). */
    public int frameY(int row) {
        return nodeY(row) + FRAME_INSET;
    }

    /** Item icon x (:430-432). */
    public int iconX(int column) {
        return nodeX(column) + ICON_INSET;
    }

    /** Item icon y (:430-432). */
    public int iconY(int row) {
        return nodeY(row) + ICON_INSET;
    }

    /** Prerequisite line endpoint x (:283-286). */
    public int lineCenterX(int column) {
        return nodeX(column) + LINE_CENTER_OFFSET;
    }

    /** Prerequisite line endpoint y (:283-286). */
    public int lineCenterY(int row) {
        return nodeY(row) + LINE_CENTER_OFFSET;
    }

    /** Pan bound from the smallest column (:110). */
    public int panMinX() {
        return minColumn * CELL_PITCH + PAN_MIN_X_FROM_MIN_COLUMN;
    }

    /** Pan bound from the smallest row (:111). */
    public int panMinY() {
        return minRow * CELL_PITCH + PAN_MIN_Y_FROM_MIN_ROW;
    }

    /** Pan bound from the largest column, exclusive by one (:112, :174-178). */
    public int panMaxX() {
        return maxColumn * CELL_PITCH + PAN_MAX_X_FROM_MAX_COLUMN - 1;
    }

    /** Pan bound from the largest row, exclusive by one (:113, :176-179). */
    public int panMaxY() {
        return maxRow * CELL_PITCH + PAN_MAX_Y_FROM_MAX_ROW - 1;
    }

    /** Clamps a pan offset into the category's bounds (:165-179). */
    public int clampPanX(int pan) {
        return Math.max(panMinX(), Math.min(pan, panMaxX()));
    }

    /** Clamps a pan offset into the category's bounds (:165-179). */
    public int clampPanY(int pan) {
        return Math.max(panMinY(), Math.min(pan, panMaxY()));
    }

    /** True while the node survives the viewport cull (:346). */
    public boolean inViewport(BookNode node) {
        int relX = node.column() * CELL_PITCH - panX;
        int relY = node.row() * CELL_PITCH - panY;
        return relX >= -CULL_MARGIN && relY >= -CULL_MARGIN
                && relX <= VIEW_WIDTH && relY <= VIEW_HEIGHT;
    }

    /** True while a window coordinate is inside the viewport (:455-458). */
    public boolean inViewportPoint(int mouseX, int mouseY) {
        return mouseX >= viewLeft && mouseY >= viewTop
                && mouseX <= viewLeft + VIEW_WIDTH && mouseY <= viewTop + VIEW_HEIGHT;
    }

    /**
     * The original's node hit test (:455-464): the cursor must be inside the
     * viewport and inside the node's 23x23 rectangle; the first match wins.
     */
    public String nodeAt(java.util.List<BookNode> nodes, int mouseX, int mouseY) {
        if (!inViewportPoint(mouseX, mouseY)) {
            return null;
        }
        for (BookNode node : nodes) {
            int x = nodeX(node.column());
            int y = nodeY(node.row());
            if (mouseX >= x && mouseX <= x + HIT_EXTENT
                    && mouseY >= y && mouseY <= y + HIT_EXTENT) {
                return node.key();
            }
        }
        return null;
    }

    /**
     * The original's edge gate (:287-301): a completed child draws the dark
     * done line; otherwise the edge is drawn only while the child is visible,
     * green when the parent is completed and blue while the parent is merely
     * visible. A hidden child carries no line at all.
     */
    public static LineKind lineKind(BookNode parent, BookNode child) {
        if (child.known()) {
            return LineKind.COMPLETED;
        }
        if (!child.visible()) {
            return LineKind.NONE;
        }
        if (parent.known()) {
            return LineKind.AVAILABLE;
        }
        if (parent.visible()) {
            return LineKind.VISIBLE;
        }
        return LineKind.NONE;
    }

    /** The original's node tint (:354-375). */
    public static float nodeShade(boolean known, boolean unlockable, double renderTicks) {
        if (known) {
            return KNOWN_SHADE;
        }
        if (unlockable) {
            double phase = (renderTicks % PULSE_PERIOD_TICKS) / PULSE_PERIOD_TICKS * (Math.PI * 2.0D);
            return (float) (Math.sin(phase) * PULSE_AMPLITUDE + PULSE_BASE);
        }
        return LOCKED_SHADE;
    }

    /** The four line states the original distinguishes (:287-301). */
    public enum LineKind {
        COMPLETED,
        AVAILABLE,
        VISIBLE,
        NONE
    }
}
