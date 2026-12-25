package com.jonnyutah12.thaumcraftclassic.recipes;

/**
 * Where a crucible row goes on a Thaumonomicon page (BOOK-R3, t_c3805f4c), in
 * the original's own geometry.
 *
 * <p>Every constant is measured from the original's crucible-page renderer,
 * {@code thaumcraft.client.gui.GuiResearchRecipe#drawCruciblePage}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchRecipe.java:948-1075},
 * reached from the page-kind dispatch at {@code 293-294}): the station label
 * is centred on {@code x + 56} at the block's top (line 971); the backdrop is
 * three regions of the ARR sheet blitted at scale 2 — a 56x17 strip at
 * {@code (0, 28)} → 112x34 (lines 976-978), a 56x48 body at {@code (0, 92)}
 * → 112x96 (lines 979-980, the in-scaled-space {@code +32} translate is 64
 * screen px), and an 11x13 spout at {@code (42, 76)} → 22x26 (lines 981-982)
 * — so the block box is 112 wide by 188 tall; the result item sits at
 * {@code (48, 36)} (line 1009, tooltip box 1032) and the thrown catalyst at
 * {@code (26, 72)} (line 1020, tooltip 1044), both 16x16.</p>
 *
 * <p>The aspect list is the original's own centring arithmetic (lines
 * 986-1002): with {@code n} aspects, {@code rows = (n - 1) / 3} and
 * {@code shift = (3 - n % 3) * 10}; the grid starts at {@code (28, 128 -
 * 10 * rows)} and aspect {@code i} draws at {@code x = 28 + (i % 3) * 20 +
 * shift * m}, {@code y = (128 - 10 * rows) + (i / 3) * 20}, where
 * {@code m = 1} only for the last, short row ({@code i / 3 >= rows &&
 * (rows > 1 || n < 3)}) — that is what centres a 1- or 2-aspect row and the
 * remainder row of a multi-row list. Each tag is 16x16 (tooltip box,
 * line 1066).</p>
 *
 * <p><b>The port's deltas (BD-17, D-004).</b> The backdrop is an ARR sheet
 * this repo never commits: the block is a code-drawn box and every item cell
 * is framed by the vanilla {@code minecraft:container/slot} sprite, the same
 * posture {@link RecipePageLayout} records. The book panel is smaller than
 * the original's 256x181 pane, so the block scales to fit ({@link #scaleFor},
 * floor {@link #MIN_SCALE}, never above 1); the 16x16 items stay native size.</p>
 *
 * @param originX screen x of the block's local (0, 0)
 * @param originY screen y of the block's local (0, 0)
 * @param scale   the fit factor applied to the original's offsets
 */
public record CruciblePageLayout(int originX, int originY, float scale) {

    /** The backdrop's 112 px width (lines 976-980). */
    public static final int BLOCK_WIDTH = 112;
    /** The backdrop's bottom edge — the 112x96 body ends at y 188 (line 980). */
    public static final int BLOCK_HEIGHT = 188;
    /** The station label's centre (line 971). */
    public static final int HEADER_CENTRE_X = 56;
    /** The result item's box (line 1009). */
    public static final int RESULT_X = 48;
    public static final int RESULT_Y = 36;
    /** The thrown catalyst's box (line 1020). */
    public static final int CATALYST_X = 26;
    public static final int CATALYST_Y = 72;
    /** The aspect grid's origin and pitch (lines 989-999). */
    public static final int GRID_X = 28;
    public static final int GRID_BASE_Y = 128;
    public static final int PITCH = 20;
    /** The grid's column count (lines 987-998: {@code % 3}). */
    public static final int COLUMNS = 3;
    /**
     * The original's 10 px unit, used twice: the last-row centring shift
     * {@code (3 - n % 3) * 10} (line 988) and the grid's upward lift
     * {@code 128 - 10 * rows} (line 990).
     */
    public static final int ROW_SHIFT_UNIT = 10;
    /** The vanilla slot sprite's natural size, 1 px larger than the item it frames. */
    public static final int SLOT = 18;
    /** The tag box (line 1066). */
    public static final int TAG = 16;
    /** A block this small is unreadable, so it is not scaled below this. */
    public static final float MIN_SCALE = 0.5F;

    /** The rows the grid needs for {@code n} aspects (line 987). */
    public static int rows(final int aspectCount) {
        return (aspectCount - 1) / COLUMNS;
    }

    /** The last-row centring shift for {@code n} aspects (line 988). */
    public static int shift(final int aspectCount) {
        return (COLUMNS - aspectCount % COLUMNS) * ROW_SHIFT_UNIT;
    }

    /** The grid's top edge for {@code n} aspects (line 990). */
    public static int gridTop(final int aspectCount) {
        return GRID_BASE_Y - ROW_SHIFT_UNIT * rows(aspectCount);
    }

    /** The original's last-row flag for aspect {@code index} of {@code n} (lines 994-996). */
    public static boolean lastRow(final int index, final int aspectCount) {
        return index / COLUMNS >= rows(aspectCount)
                && (rows(aspectCount) > 1 || aspectCount < COLUMNS);
    }

    /** The largest scale at which the block fits the box, never above 1. */
    public static float scaleFor(final int availableWidth, final int availableHeight) {
        if (availableWidth <= 0 || availableHeight <= 0) {
            return MIN_SCALE;
        }
        final float fit = Math.min(availableWidth / (float) BLOCK_WIDTH,
                availableHeight / (float) BLOCK_HEIGHT);
        return Math.max(MIN_SCALE, Math.min(1.0F, fit));
    }

    /** True when the box holds the block at its fitted scale. */
    public static boolean fits(final int availableWidth, final int availableHeight) {
        if (availableHeight <= 0) {
            return false;
        }
        final float scale = scaleFor(availableWidth, availableHeight);
        return Math.round(BLOCK_WIDTH * scale) <= availableWidth
                && Math.round(BLOCK_HEIGHT * scale) <= availableHeight;
    }

    /** Place the block at {@code (left, top)} at the fitted scale. */
    public static CruciblePageLayout fit(final int left, final int top,
                                         final int availableWidth, final int availableHeight) {
        return new CruciblePageLayout(left, top, scaleFor(availableWidth, availableHeight));
    }

    /** Screen x of a local x offset. */
    public int x(final int localX) {
        return originX + Math.round(localX * scale);
    }

    /** Screen y of a local y offset. */
    public int y(final int localY) {
        return originY + Math.round(localY * scale);
    }

    /** A scaled local size. */
    public int size(final int localSize) {
        return Math.round(localSize * scale);
    }

    /** Top-left of the result item. */
    public int resultX() {
        return x(RESULT_X);
    }

    /** Top-left of the result item. */
    public int resultY() {
        return y(RESULT_Y);
    }

    /** Top-left of the vanilla slot square framing the result item. */
    public int resultSlotX() {
        return resultX() - Math.round(scale);
    }

    /** Top-left of the vanilla slot square framing the result item. */
    public int resultSlotY() {
        return resultY() - Math.round(scale);
    }

    /** Top-left of the catalyst item. */
    public int catalystX() {
        return x(CATALYST_X);
    }

    /** Top-left of the catalyst item. */
    public int catalystY() {
        return y(CATALYST_Y);
    }

    /** Top-left of the vanilla slot square framing the catalyst item. */
    public int catalystSlotX() {
        return catalystX() - Math.round(scale);
    }

    /** Top-left of the vanilla slot square framing the catalyst item. */
    public int catalystSlotY() {
        return catalystY() - Math.round(scale);
    }

    /** Top-left of aspect {@code index} of {@code aspectCount}, in the original's grid. */
    public int aspectX(final int index, final int aspectCount) {
        final int shift = lastRow(index, aspectCount) ? shift(aspectCount) : 0;
        return x(GRID_X + index % COLUMNS * PITCH + shift);
    }

    /** Top-left of aspect {@code index} of {@code aspectCount}, in the original's grid. */
    public int aspectY(final int index, final int aspectCount) {
        return y(gridTop(aspectCount) + index / COLUMNS * PITCH);
    }

    /** Top-left of a station label centred on the original's centre line. */
    public int headerX(final int textWidth) {
        return x(HEADER_CENTRE_X) - textWidth / 2;
    }

    /** The scaled size of every slot square the block draws. */
    public int slotSize() {
        return size(SLOT);
    }
}
