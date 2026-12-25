package com.jonnyutah12.thaumcraftclassic.recipes;

/**
 * Where an arcane-workbench row goes on a Thaumonomicon page (BOOK-R3,
 * t_c3805f4c), in the original's own geometry.
 *
 * <p>Every constant is measured from the original's arcane-page renderer,
 * {@code thaumcraft.client.gui.GuiResearchRecipe#drawArcaneCraftingPage}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchRecipe.java:546-753},
 * reached from the page-kind dispatch at {@code :287-288}): the station label
 * is centred on {@code x + 56} at the block's top ({@code :648-649}); the
 * backdrop is two regions of the ARR sheet blitted at scale 2 — a 52x52 strip
 * at {@code (2, 27)} → 104x104 at {@code (4, 54)} ({@code :573}) and a 16x16
 * slot frame at {@code (20, 7)} → 32x32 at {@code (40, 14)} ({@code :574}) —
 * plus a dim 12x12 pedestal glyph at {@code (0, 164)} → 24x24 at alpha 0.4
 * ({@code :579-580}), so the block box is 112 wide by 188 tall; the result
 * item sits at {@code (48, 22)} ({@code :624-625}, its tooltip box at
 * {@code y + 27}, {@code :641}) and the 3x3 ingredient grid runs from
 * {@code (16, 66)} with a 32 px pitch ({@code :663-664} shaped,
 * {@code :711-712} shapeless, both capped at 3 columns and 3 rows).</p>
 *
 * <p>The aspect list is one row above the grid ({@code :591-605}): with
 * {@code n} tags, tag {@code i} draws at {@code x = 14 + 18 * i +
 * (5 - n) * 8}, {@code y = 172} — the {@code (5 - n) * 8} term centres the
 * row against the 5-tag maximum the original sized for (the shipped rows carry
 * up to 6 tags, which the same formula places flush to the block's right
 * edge). Each tag is 16x16 (tooltip box, {@code :600-602}).</p>
 *
 * <p><b>The port's deltas (BD-17, D-004).</b> The backdrop and the pedestal
 * glyph are ARR art this repo never commits: the block is a code-drawn box and
 * every item cell is framed by the vanilla {@code minecraft:container/slot}
 * sprite, the same posture {@link RecipePageLayout} and
 * {@link CruciblePageLayout} record. The book panel is smaller than the
 * original's 256x181 pane, so the block scales to fit ({@link #scaleFor},
 * floor {@link #MIN_SCALE}, never above 1); the 16x16 items stay native size.</p>
 *
 * @param originX screen x of the block's local (0, 0)
 * @param originY screen y of the block's local (0, 0)
 * @param scale   the fit factor applied to the original's offsets
 */
public record ArcanePageLayout(int originX, int originY, float scale) {

    /** The backdrop strip's 104 px span plus margins — 112 wide (lines 573-580). */
    public static final int BLOCK_WIDTH = 112;
    /** The pedestal glyph and aspect row end at y 188 (lines 580, 593). */
    public static final int BLOCK_HEIGHT = 188;
    /** The station label's centre (line 649). */
    public static final int HEADER_CENTRE_X = 56;
    /** The result item's box (lines 624-625). */
    public static final int RESULT_X = 48;
    public static final int RESULT_Y = 22;
    /** The result tooltip's box starts 5 px below the item's top (line 641). */
    public static final int RESULT_TIP_Y = 27;
    /** The 3x3 ingredient grid's origin and pitch (lines 663-664, 711-712). */
    public static final int GRID_X = 16;
    public static final int GRID_Y = 66;
    public static final int PITCH = 32;
    /** Both grid arms cap at 3 columns and 3 rows (lines 655-656, 707). */
    public static final int COLUMNS = 3;
    public static final int ROWS = 3;
    /** The aspect row: base x, pitch, the 5-tag centring width, and its y (line 593). */
    public static final int ASPECT_BASE_X = 14;
    public static final int ASPECT_PITCH = 18;
    public static final int ASPECT_CENTRE_TAGS = 5;
    public static final int ASPECT_ROW_Y = 172;
    /** The vanilla slot sprite's natural size, 1 px larger than the item it frames. */
    public static final int SLOT = 18;
    /** The tag box (lines 600-602). */
    public static final int TAG = 16;
    /** A block this small is unreadable, so it is not scaled below this. */
    public static final float MIN_SCALE = 0.5F;

    /** The grid column of cell {@code index} (shapeless arm: {@code i % 3}). */
    public static int cellColumn(final int index) {
        return index % COLUMNS;
    }

    /** The grid row of cell {@code index} (shapeless arm: {@code i / 3}). */
    public static int cellRow(final int index) {
        return index / COLUMNS;
    }

    /** Top-left x of grid cell {@code index}. */
    public int cellX(final int index) {
        return x(GRID_X + cellColumn(index) * PITCH);
    }

    /** Top-left y of grid cell {@code index}. */
    public int cellY(final int index) {
        return y(GRID_Y + cellRow(index) * PITCH);
    }

    /** Top-left of the slot square framing grid cell {@code index}. */
    public int cellSlotX(final int index) {
        return cellX(index) - Math.round(scale);
    }

    /** Top-left of the slot square framing grid cell {@code index}. */
    public int cellSlotY(final int index) {
        return cellY(index) - Math.round(scale);
    }

    /**
     * The largest scale at which the block fits the box, never above 1. The
     * aspect row draws its tags at native 16 px size (the landed
     * {@code AspectTagRenderer} posture — items stay native), so the fit
     * accounts for the row's bottom edge {@code round(172 * s) + 16}, not
     * just the scaled block box.
     */
    public static float scaleFor(final int availableWidth, final int availableHeight) {
        if (availableWidth <= 0 || availableHeight - TAG <= 0) {
            return MIN_SCALE;
        }
        final float fit = Math.min(availableWidth / (float) BLOCK_WIDTH,
                Math.min(availableHeight / (float) BLOCK_HEIGHT,
                        (availableHeight - TAG) / (float) ASPECT_ROW_Y));
        return Math.max(MIN_SCALE, Math.min(1.0F, fit));
    }

    /** True when the box holds the block at its fitted scale, tags included. */
    public static boolean fits(final int availableWidth, final int availableHeight) {
        if (availableHeight <= 0) {
            return false;
        }
        final float scale = scaleFor(availableWidth, availableHeight);
        return Math.round(BLOCK_WIDTH * scale) <= availableWidth
                && Math.round(BLOCK_HEIGHT * scale) <= availableHeight
                && Math.round(ASPECT_ROW_Y * scale) + TAG <= availableHeight;
    }

    /** Place the block at {@code (left, top)} at the fitted scale. */
    public static ArcanePageLayout fit(final int left, final int top,
                                       final int availableWidth, final int availableHeight) {
        return new ArcanePageLayout(left, top, scaleFor(availableWidth, availableHeight));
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

    /** Top-left of aspect {@code index} of {@code aspectCount} (line 593). */
    public int aspectX(final int index, final int aspectCount) {
        return x(ASPECT_BASE_X + ASPECT_PITCH * index
                + (ASPECT_CENTRE_TAGS - aspectCount) * 8);
    }

    /** Top-left of aspect {@code index} of {@code aspectCount} (line 593). */
    public int aspectY() {
        return y(ASPECT_ROW_Y);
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
