package com.jonnyutah12.thaumcraftclassic.research.book;

import com.jonnyutah12.thaumcraftclassic.research.ResearchEntryData;

import java.util.ArrayDeque;

/**
 * BOOK-R2 (t_3372924c): the "Research Completed!" completion toast — the port
 * of {@code client/gui/GuiResearchPopup} (134 lines) as a Minecraft-free model
 * (D-019). The original is NOT a hover card: {@code
 * PacketResearchComplete.onMessage} ({@code
 * common/lib/network/playerdata/PacketResearchComplete.java:47-51}) queues
 * every non-{@code @}, non-virtual completion into it, and {@code
 * ClientTickEventsFML.renderTick} ({@code client/lib/ClientTickEventsFML.java:283-286})
 * runs {@code updateResearchWindow()} every render tick, globally — in-world
 * and over any open GUI. The client overlay
 * ({@code client/CompletionToastClientEvents}) draws what this class computes
 * and keeps no state of its own.
 *
 * <p><b>The queue</b> ({@code GuiResearchPopup.java:32-40, 62-132}): FIFO, one
 * entry shown per {@link #DURATION_MS}; {@code researchTime} starts only while
 * idle ({@code :33-35}) and resets per item when the head pops ({@code
 * :125-130}); an empty queue parks it at 0. The head pops on the first read
 * after the duration elapses and that read draws nothing, exactly as the
 * original's else-branch ({@code :124-131}).</p>
 *
 * <p><b>The slide</b> ({@code GuiResearchPopup.java:64-83}, transcribed
 * exactly): with {@code t = elapsed / 3000}, fold {@code u = t * 2} into a
 * triangle wave, scale it by 4, subtract it from 1 clamped at 0, and take the
 * fourth power; the panel sits at {@code y = -(int)(e * 36)}. The {@code *4}
 * factor (missed by the split card's summary) makes the slide complete at
 * {@code t = 1/8} and {@code t = 7/8}: the panel is fully hidden at the edges
 * of the window and fully at {@code y = 0} for the middle 75 %.</p>
 *
 * <p><b>The panel</b> ({@code GuiResearchPopup.java:25, 88-121}): the VANILLA
 * {@code textures/gui/achievement/achievement_background.png} (not ARR —
 * D-004-safe), a 160x32 piece at UV (96, 202) drawn at x = 0 (top-left, not
 * centred); the header {@value #HEADER_TEXT} at (+30, +7) in the original's
 * literal colour {@code -256} (a hardcoded English string in the original —
 * quoted verbatim under D-016); the entry name at (+30, +18) in {@code -1}
 * (white), scaled down — never up — to fit {@value #NAME_MAX_WIDTH} px; and
 * the icon at (+8, +8).</p>
 */
public final class CompletionToastModel {

    /** {@code :64} — one entry per 3000 ms. */
    public static final long DURATION_MS = 3000L;

    /** {@code :88} — the achievement-panel piece: 160x32 at UV (96, 202). */
    public static final int PANEL_WIDTH = 160;
    public static final int PANEL_HEIGHT = 32;
    public static final int TEXTURE_U = 96;
    public static final int TEXTURE_V = 202;

    /** {@code :83} — the slide travel: {@code y = 0 - (int)(e * 36)}. */
    public static final int SLIDE_TRAVEL_PX = 36;

    /** {@code :89} — the original's hardcoded English header, verbatim (D-016). */
    public static final String HEADER_TEXT = "Research Completed!";
    /** {@code :89} — the colour literal {@code -256} (yellow), verbatim. */
    public static final int HEADER_COLOR = -256;
    /** {@code :92, :98} — the name colour literal {@code -1} (white), verbatim. */
    public static final int NAME_COLOR = -1;

    /** {@code :89} — header at (panel + 30, panel + 7). */
    public static final int HEADER_X = 30;
    public static final int HEADER_Y = 7;
    /** {@code :92} — name at (panel + 30, panel + 18) unscaled. */
    public static final int NAME_X = 30;
    public static final int NAME_Y = 18;
    /** {@code :91, :94} — the name fits 125 px; wider names scale by 125/width. */
    public static final int NAME_MAX_WIDTH = 125;
    /** {@code :96} — the scaled arm translates to {@code panel + 16 + 2/scale}. */
    public static final int NAME_SCALED_BASE_Y = 16;
    public static final float NAME_SCALED_Y_BIAS = 2.0F;

    /** {@code :115-116} — the icon at (panel + 8, panel + 8). */
    public static final int ICON_X = 8;
    public static final int ICON_Y = 8;

    /**
     * The original's any-meta wildcard ({@code ResearchItem.setIcon} stores
     * damage 32767 and {@code InventoryUtils.cycleItemStack}
     * ({@code common/lib/utils/InventoryUtils.java:547-581}) then cycles the
     * item's subtypes once per second at draw time). The port has no subtype
     * enumeration, so a wildcard icon draws the item's base variant — BD-172.
     */
    public static final int WILDCARD_META = 32767;

    /** One queued completion: the key, the label to draw, and the graph icon. */
    public record Toast(String key, String name, ResearchEntryData.Icon icon) {
    }

    /** The head of the queue with its window progress {@code t in [0, 1]}. */
    public record Active(Toast toast, double progress) {
    }

    private final ArrayDeque<Toast> queue = new ArrayDeque<>();
    private long researchTime;

    /**
     * {@code GuiResearchPopup.queueResearchInformation} ({@code :32-40}): the
     * timer starts only while idle — a completion arriving while a toast shows
     * queues behind it without touching the running timer.
     */
    public void queue(final Toast toast, final long nowMillis) {
        if (researchTime == 0L) {
            researchTime = nowMillis;
        }
        queue.addLast(toast);
    }

    /**
     * {@code GuiResearchPopup.updateResearchWindow} ({@code :62-132}): advance
     * the queue at {@code nowMillis} and return the head to draw, or null when
     * nothing draws this frame (empty queue, or the frame that pops an expired
     * head — the original's else-branch pops and draws nothing).
     */
    public Active current(final long nowMillis) {
        if (queue.isEmpty() || researchTime == 0L) {
            return null;
        }
        final double progress = (nowMillis - researchTime) / (double) DURATION_MS;
        if (inWindow(progress)) {
            return new Active(queue.peekFirst(), progress);
        }
        queue.pollFirst();
        researchTime = queue.isEmpty() ? 0L : nowMillis;
        return null;
    }

    /** {@code :65} — the draw window is {@code !(t < 0) && !(t > 1)}. */
    public static boolean inWindow(final double progress) {
        return !(progress < 0.0) && !(progress > 1.0);
    }

    /**
     * {@code :69-81} — the easing, transcribed exactly: triangle-fold
     * {@code t * 2}, scale by 4, subtract from 1 clamped at 0, fourth power.
     */
    public static double slideEase(final double progress) {
        double value = progress * 2.0;
        if (value > 1.0) {
            value = 2.0 - value;
        }
        value *= 4.0;
        value = 1.0 - value;
        if (value < 0.0) {
            value = 0.0;
        }
        value *= value;
        value *= value;
        return value;
    }

    /** {@code :82-83} — {@code y = 0 - (int)(e * 36)}; the panel's top-left x is 0. */
    public static int panelY(final double ease) {
        return 0 - (int) (ease * SLIDE_TRAVEL_PX);
    }

    /**
     * {@code :90-94} — the name fits {@value #NAME_MAX_WIDTH} px unscaled; a
     * wider name scales by {@code 125 / width} (down only — the original's
     * branch is only entered when the width exceeds 125).
     */
    public static float nameScale(final int textWidth) {
        if (textWidth <= NAME_MAX_WIDTH) {
            return 1.0F;
        }
        return (float) NAME_MAX_WIDTH / (float) textWidth;
    }

    /** {@code :96} — the scaled arm's translate: {@code panelY + 16 + 2 / scale}. */
    public static float nameScaledY(final int panelY, final float scale) {
        return panelY + NAME_SCALED_BASE_Y + NAME_SCALED_Y_BIAS / scale;
    }

    /** Queue length (the original's {@code theResearch.size()}). */
    public int size() {
        return queue.size();
    }

    /** The running timer ({@code 0} while idle). */
    public long startedAt() {
        return researchTime;
    }

    /** Empty the queue and park the timer at 0 (the original's empty state). */
    public void clear() {
        queue.clear();
        researchTime = 0L;
    }
}
