package com.jonnyutah12.thaumcraftclassic.recipes;

/**
 * Where an infusion-enchantment row goes on a Thaumonomicon page (BOOK-R3b,
 * t_7f1ec44b), in the original's own geometry.
 *
 * <p>Every constant is measured from the original's infusion-enchantment page
 * renderer, {@code thaumcraft.client.gui.GuiResearchRecipe#drawInfusionEnchantingPage}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchRecipe.java:1348-1483}):
 * the station label is centred on {@code x + 56} at the block's top
 * ({@code :1357}) and the instability line {@code tc.inst + " " + tc.inst.<min(5,
 * instability/2)>} on the same line at {@code y + 194} ({@code :1358-1361}); the
 * cycling enchantment name (level {@code 1 + millis/1000 % maxLevel},
 * {@code :1354}) centres at {@code y + 24} in {@code 0x705090} ({@code :1362-1364})
 * and the XP line {@code recipeXP * level + " levels"} at {@code y + 40} in
 * {@code 0x508850} ({@code :1365-1368}); the backdrop is the 60x44 altar body
 * blitted at scale 2 at {@code (0, 58)} → 120x88 ({@code :1373-1376}) — the
 * infusion page's top strip is absent here — so the block box is 120 wide, and
 * the instability line's 10 px text row ending at 204 makes it 204 tall.</p>
 *
 * <p>The components circle and the aspect grid are the infusion page's own
 * arithmetic at the same anchors: the ring steps {@code 360 / le} degrees
 * (<b>integer</b> division) from {@code -90°} around {@code (56, 102)} at radius
 * 40 with the item offset {@code -8} ({@code :1404-1414}), and the tags run
 * {@code (8, 164 - 10 * rows)} at a 20 px pitch with the last-row centring
 * {@code (5 - n % 5) * 10} ({@code :1381-1396}); the tag amounts draw scaled by
 * the cycling level ({@code getAmount(tag) * level}, {@code :1394}). See
 * {@link InfusionPageLayout} for the {@code MathHelper} table the ring's
 * trigonometry reproduces.</p>
 *
 * <p><b>The port's deltas (BD-17, D-004).</b> The backdrop is ARR art this repo
 * never commits: the block is a code-drawn box (the same posture
 * {@link CruciblePageLayout} records); this page has no item cell to frame — the
 * enchanted item is the one on the altar, not one the page carries. The book
 * panel is smaller than the original's 256x181 pane, so the block scales to fit
 * ({@link #scaleFor}, floor {@link #MIN_SCALE}, never above 1); the 16x16 tags
 * and the text rows stay native size, which is what binds the fit.</p>
 *
 * @param originX screen x of the block's local (0, 0)
 * @param originY screen y of the block's local (0, 0)
 * @param scale   the fit factor applied to the original's offsets
 */
public record InfusionEnchantmentPageLayout(int originX, int originY, float scale) {

    /** The altar body's 120 px width (line 1376). */
    public static final int BLOCK_WIDTH = 120;
    /** The instability line's row is the block's bottom: 194 + 10 (lines 1361, 1376). */
    public static final int BLOCK_HEIGHT = 204;
    /** The station label's, name's, XP's and instability line's centre (lines 1357, 1361, 1364, 1368). */
    public static final int HEADER_CENTRE_X = 56;
    /** The cycling enchantment name's top (line 1364). */
    public static final int NAME_Y = 24;
    /** The XP line's top (line 1368). */
    public static final int XP_Y = 40;
    /** The instability line's top (line 1361). */
    public static final int INSTABILITY_Y = 194;
    /** The component ring's centre (lines 1417-1418). */
    public static final int COMPONENT_CENTRE_X = 56;
    public static final int COMPONENT_CENTRE_Y = 102;
    /** The component ring's radius and the item's offset from its slot point (lines 1410-1411). */
    public static final int COMPONENT_RADIUS = 40;
    public static final int COMPONENT_ITEM_OFFSET = -8;
    /** The first component's angle (line 1407). */
    public static final float COMPONENT_START_ANGLE = -90.0F;
    /** The aspect grid's origin and pitch (lines 1383-1384, 1392-1393). */
    public static final int ASPECT_BASE_X = 8;
    public static final int ASPECT_BASE_Y = 164;
    public static final int ASPECT_PITCH = 20;
    /** The grid's column count (lines 1381-1382: {@code % 5}). */
    public static final int ASPECT_COLUMNS = 5;
    /**
     * The original's 10 px unit, used twice: the last-row centring shift
     * {@code (5 - n % 5) * 10} (line 1382) and the grid's upward lift
     * {@code 164 - 10 * rows} (line 1384).
     */
    public static final int ROW_SHIFT_UNIT = 10;
    /** The vanilla slot sprite's natural size, 1 px larger than the item it frames. */
    public static final int SLOT = 18;
    /** The tag box (line 1474). */
    public static final int TAG = 16;
    /** A drawn text row's height — the name, XP and instability rows stay native size. */
    public static final int TEXT_HEIGHT = 10;
    /** A block this small is unreadable, so it is not scaled below this. */
    public static final float MIN_SCALE = 0.5F;

    /** The rows the grid needs for {@code n} aspects (line 1381). */
    public static int rows(final int aspectCount) {
        return (aspectCount - 1) / ASPECT_COLUMNS;
    }

    /** The last-row centring shift for {@code n} aspects (line 1382). */
    public static int shift(final int aspectCount) {
        return (ASPECT_COLUMNS - aspectCount % ASPECT_COLUMNS) * ROW_SHIFT_UNIT;
    }

    /** The grid's top edge for {@code n} aspects (line 1384). */
    public static int gridTop(final int aspectCount) {
        return ASPECT_BASE_Y - ROW_SHIFT_UNIT * rows(aspectCount);
    }

    /** The original's last-row flag for aspect {@code index} of {@code n} (lines 1388-1390). */
    public static boolean lastRow(final int index, final int aspectCount) {
        return index / ASPECT_COLUMNS >= rows(aspectCount)
                && (rows(aspectCount) > 1 || aspectCount < ASPECT_COLUMNS);
    }

    /**
     * The original's rotation for component {@code index} of {@code count}
     * (lines 1406-1412): {@code pieSlice = 360 / le} is <b>integer</b> division.
     */
    public static float componentAngle(final int index, final int count) {
        return COMPONENT_START_ANGLE + index * (360 / count);
    }

    /** Local x of component {@code index} of {@code count} — the original's table trigonometry. */
    public static int componentLocalX(final int index, final int count) {
        final float radians = InfusionPageLayout.toRadians(componentAngle(index, count));
        return COMPONENT_CENTRE_X
                + (int) (InfusionPageLayout.tableCos(radians) * COMPONENT_RADIUS) + COMPONENT_ITEM_OFFSET;
    }

    /** Local y of component {@code index} of {@code count} — the original's table trigonometry. */
    public static int componentLocalY(final int index, final int count) {
        final float radians = InfusionPageLayout.toRadians(componentAngle(index, count));
        return COMPONENT_CENTRE_Y
                + (int) (InfusionPageLayout.tableSin(radians) * COMPONENT_RADIUS) + COMPONENT_ITEM_OFFSET;
    }

    /** Screen x of component {@code index} of {@code count}. */
    public int componentX(final int index, final int count) {
        return x(componentLocalX(index, count));
    }

    /** Screen y of component {@code index} of {@code count}. */
    public int componentY(final int index, final int count) {
        return y(componentLocalY(index, count));
    }

    /** Top-left of aspect {@code index} of {@code aspectCount}, in the original's grid. */
    public int aspectX(final int index, final int aspectCount) {
        final int shift = lastRow(index, aspectCount) ? shift(aspectCount) : 0;
        return x(ASPECT_BASE_X + index % ASPECT_COLUMNS * ASPECT_PITCH + shift);
    }

    /** Top-left of aspect {@code index} of {@code aspectCount}, in the original's grid. */
    public int aspectY(final int index, final int aspectCount) {
        return y(gridTop(aspectCount) + index / ASPECT_COLUMNS * ASPECT_PITCH);
    }

    /**
     * The largest scale at which the block fits the box, never above 1 — the
     * same three terms {@link InfusionPageLayout#scaleFor} binds on (the block
     * box, and the native-size instability row at {@link #INSTABILITY_Y}).
     */
    public static float scaleFor(final int availableWidth, final int availableHeight) {
        if (availableWidth <= 0 || availableHeight - TEXT_HEIGHT <= 0) {
            return MIN_SCALE;
        }
        final float fit = Math.min(availableWidth / (float) BLOCK_WIDTH,
                Math.min(availableHeight / (float) BLOCK_HEIGHT,
                        (availableHeight - TEXT_HEIGHT) / (float) INSTABILITY_Y));
        return Math.max(MIN_SCALE, Math.min(1.0F, fit));
    }

    /** True when the box holds the block at its fitted scale, text row included. */
    public static boolean fits(final int availableWidth, final int availableHeight) {
        if (availableHeight <= 0) {
            return false;
        }
        final float scale = scaleFor(availableWidth, availableHeight);
        return Math.round(BLOCK_WIDTH * scale) <= availableWidth
                && Math.round(BLOCK_HEIGHT * scale) <= availableHeight
                && Math.round(INSTABILITY_Y * scale) + TEXT_HEIGHT <= availableHeight;
    }

    /** Place the block at {@code (left, top)} at the fitted scale. */
    public static InfusionEnchantmentPageLayout fit(final int left, final int top,
                                                    final int availableWidth, final int availableHeight) {
        return new InfusionEnchantmentPageLayout(left, top, scaleFor(availableWidth, availableHeight));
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

    /** Top-left of a centred line drawn on the original's centre line. */
    public int headerX(final int textWidth) {
        return x(HEADER_CENTRE_X) - textWidth / 2;
    }

    /** The scaled size of every slot square the block draws. */
    public int slotSize() {
        return size(SLOT);
    }
}
