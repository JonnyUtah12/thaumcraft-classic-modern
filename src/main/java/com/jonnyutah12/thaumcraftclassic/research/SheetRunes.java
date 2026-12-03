package com.jonnyutah12.thaumcraftclassic.research;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The drifting background runes of the research sheet — the port of
 * {@code GuiResearchTable}'s {@code runes} map and its {@code Rune} class
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchTable.java:58,62,457-498,599-621,912-926}).
 * TC-M7-04-m2b-iii (t_590193c0).
 *
 * <p>The original drew them only on the <b>sheet</b> half of the window, under
 * the inserted note: every {@value #CHECK_INTERVAL_MS} ms it rolled a pixel
 * inside ±{@value #SPREAD} px of the grid centre, turned it into a hex of size 9
 * and, when that hex was neither an existing
 * rune nor one of the note's own hexes, added a rune that lives for
 * {@value #DECAY_BASE_MS} ms plus a jitter of up to {@value #DECAY_JITTER_MS}
 * ms. The alpha envelope is its own
 * ({@code :487-493}): a ramp up over the first quarter of the life, a flat
 * {@value #PLATEAU_ALPHA} through the middle, a fade over the last half — and
 * the whole envelope is multiplied by {@value #DRAW_SCALE} before the
 * {@code drawRune} call ({@code :495}).</p>
 *
 * <p><b>Why this class is headless.</b> The envelope, the spawn gate and the
 * decay removal are pure arithmetic on times and coordinates, so they live here
 * — like {@link NoteScreenModel}, with no Minecraft, NeoForge or Mojang import —
 * and {@code client.ResearchTableScreen} supplies the randomness (the original
 * read {@code mc.level.random}, {@code :460-461,471-472}) and draws the frame.
 * {@code SheetRunesTest} then asserts the <b>set</b> of outcomes — the ramp, the
 * plateau, the fade, the removal, the two spawn refusals — instead of one seeded
 * stream, which is what {@code docs/testing.md} asks of a gate that re-runs a
 * scripted draw.</p>
 */
public final class SheetRunes {

    /** {@code :458-459} — the spawn roll is gated by a 250 ms deadline. */
    public static final long CHECK_INTERVAL_MS = 250L;
    /** {@code :460-461} — the roll is {@code nextInt(120) - 60} on each axis. */
    public static final int SPREAD = 120;
    /** {@code :471} — every rune lives 15 s plus a jitter of up to 10 s. */
    public static final long DECAY_BASE_MS = 15000L;
    /** {@code :472} — {@code decay = lastRuneCheck + 15000 + nextInt(10000)}. */
    public static final int DECAY_JITTER_MS = 10000;
    /** {@code :472} — the frame index is {@code nextInt(16)} of the script sheet. */
    public static final int FRAME_COUNT = 16;
    /** {@code :488} — the envelope's plateau. */
    public static final float PLATEAU_ALPHA = 0.5F;
    /** {@code :489-490} — the ramp: below a quarter of the life, {@code progress * 2}. */
    public static final float RAMP_END = 0.25F;
    /** {@code :491-492} — the fade: above half the life, {@code 1 - progress}. */
    public static final float FADE_START = 0.5F;
    /** {@code :495} — the whole envelope is scaled by 0.66 at the draw call. */
    public static final float DRAW_SCALE = 0.66F;
    /** {@code :615-618} — the rune quad is 10x10, centred on the hex pixel. */
    public static final int QUAD_SIZE = 10;

    /** One rune, the original's inner class ({@code :912-926}) as a record. */
    public record Rune(int q, int r, long start, long decay, int frame) {

        /** The original's map key: {@code rune.q + ":" + rune.r} ({@code :484}). */
        public String key() {
            return q + ":" + r;
        }
    }

    /** The original's {@code HashMap<String, Rune>}, keyed by {@code "q:r"}. */
    private final Map<String, Rune> runes = new LinkedHashMap<>();

    /**
     * The original's spawn gate ({@code :463}): a rune lands on a hex that is
     * not already a rune and not one of the note's hexes.
     *
     * @param key      the rolled hex's {@code "q:r"} key
     * @param noteHexes the note's own hex keys ({@code note.hexes})
     */
    public boolean canOccupy(final String key, final Collection<String> noteHexes) {
        return !this.runes.containsKey(key) && !noteHexes.contains(key);
    }

    /** Add one rune. The caller has already run {@link #canOccupy}. */
    public void add(final Rune rune) {
        this.runes.put(rune.key(), rune);
    }

    /**
     * The runes visible at {@code now}, with the expired ones removed — the
     * original's loop ({@code :481-497}): {@code if (rune.decay < time) remove,
     * else draw}.
     */
    public List<Rune> visible(final long now) {
        final List<Rune> live = new ArrayList<>(this.runes.size());
        for (final Map.Entry<String, Rune> entry : new ArrayList<>(this.runes.entrySet())) {
            final Rune rune = entry.getValue();
            if (rune.decay() < now) {
                this.runes.remove(entry.getKey());
            } else {
                live.add(rune);
            }
        }
        return live;
    }

    /** The current count — {@code :478}'s {@code if (this.runes.size() > 0)} gate. */
    public int size() {
        return this.runes.size();
    }

    /** {@code :566} — a note with no key (or no note at all) clears every rune. */
    public void clear() {
        this.runes.clear();
    }

    /**
     * The envelope ({@code :487-493}): {@code progress} is the fraction of the
     * life elapsed, the ramp is {@code progress * 2} below {@value #RAMP_END},
     * the fade is {@code 1 - progress} above {@value #FADE_START}, and the
     * middle sits at {@value #PLATEAU_ALPHA}.
     */
    public static float envelope(final long start, final long decay, final long now) {
        if (decay <= start) {
            return 0.0F;
        }
        final float progress = (float) (now - start) / (float) (decay - start);
        if (progress < 0.0F) {
            return 0.0F;
        }
        if (progress < RAMP_END) {
            return progress * 2.0F;
        }
        if (progress > FADE_START) {
            return Math.max(0.0F, 1.0F - progress);
        }
        return PLATEAU_ALPHA;
    }

    /** The alpha the draw call receives: the envelope times {@value #DRAW_SCALE}. */
    public static float drawAlpha(final long start, final long decay, final long now) {
        return envelope(start, decay, now) * DRAW_SCALE;
    }

    /**
     * The script sheet's U of a frame, in texels: the sheet is a
     * {@value #FRAME_COUNT}-frame strip and the original sampled
     * {@code 0.0625 * rune} to {@code 0.0625 * (rune + 1)} of U
     * ({@code :609-610}).
     */
    public static int frameColumn(final int frame, final int sheetSize) {
        return Math.round(sheetSize * frame / (float) FRAME_COUNT);
    }

    /** The same U span in texels: one {@value #FRAME_COUNT}th of the sheet. */
    public static int frameWidth(final int sheetSize) {
        return Math.round(sheetSize / (float) FRAME_COUNT);
    }

    /** The original's rotation gate ({@code :604-606}): frames below 16 rotate 90°. */
    public static boolean rotated(final int frame) {
        return frame < FRAME_COUNT;
    }

    /** The rolled offset of one axis, {@code nextInt(SPREAD) - SPREAD/2} ({@code :460}). */
    public static int spreadOffset(final int draw) {
        return draw - SPREAD / 2;
    }
}
