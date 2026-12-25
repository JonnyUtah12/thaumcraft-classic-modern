package com.jonnyutah12.thaumcraftclassic.recipes;

/**
 * Where an infusion-altar row goes on a Thaumonomicon page (BOOK-R3b,
 * t_7f1ec44b), in the original's own geometry.
 *
 * <p>Every constant is measured from the original's infusion-page renderer,
 * {@code thaumcraft.client.gui.GuiResearchRecipe#drawInfusionPage}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchRecipe.java:1145-1346},
 * reached from the page-kind dispatch): the station label is centred on
 * {@code x + 56} at the block's top ({@code :1164}) and the instability line
 * {@code tc.inst + " " + tc.inst.<min(5, instability/2)>} centred on the same
 * line at {@code y + 194} ({@code :1165-1168}); the backdrop is two regions of
 * the ARR sheet blitted at scale 2 — a 56x17 strip at {@code (0, 20)} → 112x34
 * ({@code :1173-1175}) and a 60x44 altar body at {@code (0, 58)} → 120x88
 * ({@code :1176-1177}, the in-scaled-space {@code +19} translate is 38 screen
 * px) — so the block box is 120 wide, and the instability line's 10 px text
 * row ending at 204 makes it 204 tall; the result item sits at {@code (48, 28)}
 * ({@code :1214}, tooltip box the same, {@code :1277}) and the infused input
 * item at {@code (48, 94)} ({@code :1225}, tooltip {@code :1289}), both 16x16.</p>
 *
 * <p>The components sit on a circle around {@code (56, 102)} ({@code :1256-1257}):
 * with {@code le} components the original steps {@code pieSlice = 360 / le}
 * degrees — <b>integer</b> division, so a 7-component ring spans 357°, not 360°
 * ({@code :1245}) — from {@code -90°}, placing component {@code a} at
 * {@code (56 + (int)(cos(rot) * 40) - 8, 102 + (int)(sin(rot) * 40) - 8)}
 * ({@code :1248-1252}). The trigonometry is the original's own
 * {@code MathHelper} table: a 4096-entry sine table indexed
 * {@code (int)(radians * 651.8986F) & 4095} — the quantisation moves a few
 * shipped rings a pixel off {@code Math.cos}, so this class reproduces the
 * table, not the library call.</p>
 *
 * <p>The aspect list is the original's own centring arithmetic ({@code :1182-1197}):
 * with {@code n} tags, {@code rows = (n - 1) / 5} and {@code shift = (5 - n % 5) * 10};
 * the grid starts at {@code (8, 164 - 10 * rows)} and tag {@code i} draws at
 * {@code x = 8 + (i % 5) * 20 + shift * m}, {@code y = (164 - 10 * rows) + (i / 5) * 20},
 * where {@code m = 1} only when {@code i / 5 >= rows && (rows > 1 || n < 5)} —
 * that centres a short single row and the remainder row of a tall list, and
 * leaves a full row flush left. Each tag is 16x16 (tooltip box, {@code :1337}).</p>
 *
 * <p><b>The port's deltas (BD-17, D-004).</b> The backdrop is an ARR sheet this
 * repo never commits: the block is a code-drawn box and every item cell is
 * framed by the vanilla {@code minecraft:container/slot} sprite, the same
 * posture {@link RecipePageLayout} and {@link CruciblePageLayout} record. The
 * book panel is smaller than the original's 256x181 pane, so the block scales
 * to fit ({@link #scaleFor}, floor {@link #MIN_SCALE}, never above 1); the
 * 16x16 tags and the text rows stay native size, which is what binds the fit
 * ({@link #INSTABILITY_Y} + {@link #TEXT_HEIGHT}, the {@link ArcanePageLayout}
 * lesson).</p>
 *
 * @param originX screen x of the block's local (0, 0)
 * @param originY screen y of the block's local (0, 0)
 * @param scale   the fit factor applied to the original's offsets
 */
public record InfusionPageLayout(int originX, int originY, float scale) {

    /** The altar body's 120 px width (line 1177). */
    public static final int BLOCK_WIDTH = 120;
    /** The instability line's row is the block's bottom: 194 + 10 (lines 1168, 1177). */
    public static final int BLOCK_HEIGHT = 204;
    /** The station label's and instability line's centre (lines 1164, 1168). */
    public static final int HEADER_CENTRE_X = 56;
    /** The instability line's top (line 1168). */
    public static final int INSTABILITY_Y = 194;
    /** The result item's box (line 1214). */
    public static final int RESULT_X = 48;
    public static final int RESULT_Y = 28;
    /** The infused input item's box (line 1225). */
    public static final int INPUT_X = 48;
    public static final int INPUT_Y = 94;
    /** The component ring's centre (lines 1256-1257). */
    public static final int COMPONENT_CENTRE_X = 56;
    public static final int COMPONENT_CENTRE_Y = 102;
    /** The component ring's radius and the item's offset from its slot point (lines 1249-1250). */
    public static final int COMPONENT_RADIUS = 40;
    public static final int COMPONENT_ITEM_OFFSET = -8;
    /** The first component's angle (line 1246). */
    public static final float COMPONENT_START_ANGLE = -90.0F;
    /** The aspect grid's origin and pitch (lines 1184-1185, 1193-1194). */
    public static final int ASPECT_BASE_X = 8;
    public static final int ASPECT_BASE_Y = 164;
    public static final int ASPECT_PITCH = 20;
    /** The grid's column count (lines 1182-1183: {@code % 5}). */
    public static final int ASPECT_COLUMNS = 5;
    /**
     * The original's 10 px unit, used twice: the last-row centring shift
     * {@code (5 - n % 5) * 10} (line 1183) and the grid's upward lift
     * {@code 164 - 10 * rows} (line 1185).
     */
    public static final int ROW_SHIFT_UNIT = 10;
    /** The vanilla slot sprite's natural size, 1 px larger than the item it frames. */
    public static final int SLOT = 18;
    /** The tag box (line 1337). */
    public static final int TAG = 16;
    /** A drawn text row's height — the instability line stays native size. */
    public static final int TEXT_HEIGHT = 10;
    /** A block this small is unreadable, so it is not scaled below this. */
    public static final float MIN_SCALE = 0.5F;
    /** The original's {@code MathHelper} table index constant (1.7.10 MathHelper: {@code * 651.8986F}). */
    static final float SINE_TABLE_INDEX = 651.8986F;

    /** The rows the grid needs for {@code n} aspects (line 1182). */
    public static int rows(final int aspectCount) {
        return (aspectCount - 1) / ASPECT_COLUMNS;
    }

    /** The last-row centring shift for {@code n} aspects (line 1183). */
    public static int shift(final int aspectCount) {
        return (ASPECT_COLUMNS - aspectCount % ASPECT_COLUMNS) * ROW_SHIFT_UNIT;
    }

    /** The grid's top edge for {@code n} aspects (line 1185). */
    public static int gridTop(final int aspectCount) {
        return ASPECT_BASE_Y - ROW_SHIFT_UNIT * rows(aspectCount);
    }

    /** The original's last-row flag for aspect {@code index} of {@code n} (lines 1189-1191). */
    public static boolean lastRow(final int index, final int aspectCount) {
        return index / ASPECT_COLUMNS >= rows(aspectCount)
                && (rows(aspectCount) > 1 || aspectCount < ASPECT_COLUMNS);
    }

    /**
     * The original's rotation for component {@code index} of {@code count}
     * (lines 1245-1251): {@code pieSlice = 360 / le} is <b>integer</b> division,
     * so a 7-ring steps 51° and spans 357°.
     */
    public static float componentAngle(final int index, final int count) {
        return COMPONENT_START_ANGLE + index * (360 / count);
    }

    /** The original's {@code MathHelper.sin}: the 4096-entry table, not the library call. */
    static float tableSin(final float radians) {
        return sineTableValue((int) (radians * SINE_TABLE_INDEX) & 4095);
    }

    /** The original's {@code MathHelper.cos}: the same table, a quarter turn over. */
    static float tableCos(final float radians) {
        return sineTableValue(((int) (radians * SINE_TABLE_INDEX) + 1024) & 4095);
    }

    /** One entry of the original's sine table: {@code (float) Math.sin(i * 2PI / 4096)}. */
    private static float sineTableValue(final int index) {
        return (float) Math.sin(index * (Math.PI * 2 / 4096));
    }

    /** The original's degrees-to-radians step (line 1249: {@code rot / 180.0F * PI}). */
    static float toRadians(final float degrees) {
        return degrees / 180.0F * (float) Math.PI;
    }

    /** Local x of component {@code index} of {@code count} (lines 1248-1252). */
    public static int componentLocalX(final int index, final int count) {
        final float radians = toRadians(componentAngle(index, count));
        return COMPONENT_CENTRE_X + (int) (tableCos(radians) * COMPONENT_RADIUS) + COMPONENT_ITEM_OFFSET;
    }

    /** Local y of component {@code index} of {@code count} (lines 1248-1252). */
    public static int componentLocalY(final int index, final int count) {
        final float radians = toRadians(componentAngle(index, count));
        return COMPONENT_CENTRE_Y + (int) (tableSin(radians) * COMPONENT_RADIUS) + COMPONENT_ITEM_OFFSET;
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
     * The largest scale at which the block fits the box, never above 1. The tags
     * and the instability line draw at native size at scaled positions (the
     * landed {@code AspectTagRenderer} posture — items stay native), so the fit
     * accounts for the instability line's bottom edge {@code round(194 * s) + 10}
     * as well as the block box — the {@link ArcanePageLayout#scaleFor} lesson.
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
    public static InfusionPageLayout fit(final int left, final int top,
                                         final int availableWidth, final int availableHeight) {
        return new InfusionPageLayout(left, top, scaleFor(availableWidth, availableHeight));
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

    /** Top-left of the infused input item. */
    public int inputX() {
        return x(INPUT_X);
    }

    /** Top-left of the infused input item. */
    public int inputY() {
        return y(INPUT_Y);
    }

    /** Top-left of the vanilla slot square framing the input item. */
    public int inputSlotX() {
        return inputX() - Math.round(scale);
    }

    /** Top-left of the vanilla slot square framing the input item. */
    public int inputSlotY() {
        return inputY() - Math.round(scale);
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
