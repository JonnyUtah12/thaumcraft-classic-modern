package com.jonnyutah12.thaumcraftclassic.research;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The research sheet's drifting runes — TC-M7-04-m2b-iii (t_590193c0).
 *
 * <p>Every number is {@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchTable.java}
 * 's own, cited at the constant. The probe asserts the <b>set</b> of outcomes
 * the ledger can produce — the ramp, the plateau, the fade, the removal, the two
 * spawn refusals, the whole spread window — not one seeded stream, which is what
 * {@code docs/testing.md} asks of a gate that replays a scripted draw.</p>
 */
class SheetRunesTest {

    @Test
    void theLedgersNumbersAreTheOnesTheReferenceCarries() {
        assertEquals(250L, SheetRunes.CHECK_INTERVAL_MS, "the 250 ms spawn gate (:458-459)");
        assertEquals(120, SheetRunes.SPREAD, "nextInt(120) - 60 on each axis (:460-461)");
        assertEquals(15000L, SheetRunes.DECAY_BASE_MS, "decay = lastCheck + 15000 (:471)");
        assertEquals(10000, SheetRunes.DECAY_JITTER_MS, "plus nextInt(10000) (:471)");
        assertEquals(16, SheetRunes.FRAME_COUNT, "the frame roll is nextInt(16) (:472)");
        assertClose(0.5F, SheetRunes.PLATEAU_ALPHA, 0.0001F, "the envelope's plateau (:488)");
        assertClose(0.25F, SheetRunes.RAMP_END, 0.0001F, "the ramp ends at a quarter of the life (:489)");
        assertClose(0.5F, SheetRunes.FADE_START, 0.0001F, "the fade starts at half the life (:491)");
        assertClose(0.66F, SheetRunes.DRAW_SCALE, 0.0001F, "the draw call scales the envelope by 0.66 (:495)");
        assertEquals(10, SheetRunes.QUAD_SIZE, "the rune quad is 10 px (:615-618)");
    }

    /**
     * The envelope ({@code :487-493}) walked across a whole life: the ramp, the
     * plateau on both sides of its boundaries, the fade, and silence after the
     * rune's decay — the set of values the ledger can hand the draw call.
     */
    @Test
    void theEnvelopeRunsRampPlateauFadeAndSilence() {
        final long start = 1_000L;
        final long decay = start + 10_000L;
        // progress 0.1 -> 0.1 * 2
        assertClose(0.2F, SheetRunes.envelope(start, decay, start + 1_000L), 0.001F, "the ramp (:489-490)");
        // progress exactly at the ramp's end is on the plateau, not the ramp
        assertClose(0.5F, SheetRunes.envelope(start, decay, start + 2_500L), 0.001F, "the plateau begins (:488)");
        assertClose(0.5F, SheetRunes.envelope(start, decay, start + 4_000L), 0.001F, "the plateau holds (:488)");
        // progress exactly at the fade's start is still the plateau
        assertClose(0.5F, SheetRunes.envelope(start, decay, start + 5_000L), 0.001F, "the fade begins above half (:491)");
        // progress 0.75 -> 1 - 0.75
        assertClose(0.25F, SheetRunes.envelope(start, decay, start + 7_500L), 0.001F, "the fade (:492)");
        assertClose(0.0F, SheetRunes.envelope(start, decay, decay), 0.001F, "silence at the decay (:492)");
        // A rune asked about before it starts is invisible, and a zero-length
        // life is invisible: no negative alpha can reach the draw call.
        assertClose(0.0F, SheetRunes.envelope(start, decay, start - 500L), 0.001F, "before it spawns");
        assertClose(0.0F, SheetRunes.envelope(start, start, start), 0.001F, "a zero-length life");
    }

    /** The draw alpha is the envelope times 0.66 — the original's own scaling. */
    @Test
    void theDrawAlphaScalesTheEnvelope() {
        final long start = 0L;
        final long decay = 1_000L;
        assertClose(0.5F * 0.66F, SheetRunes.drawAlpha(start, decay, 400L), 0.001F, ":488 + :495");
        assertClose(0.2F * 0.66F, SheetRunes.drawAlpha(start, decay, 100L), 0.001F, "the ramp, scaled");
    }

    /**
     * The ledger's life cycle ({@code :481-497}): a rune whose decay has passed
     * is REMOVED and never drawn again; a live rune is drawn every frame.
     */
    @Test
    void theLedgerDrawsLiveRunesAndRemovesExpiredOnes() {
        final SheetRunes runes = new SheetRunes();
        runes.add(new SheetRunes.Rune(0, 0, 0L, 1_000L, 3));
        runes.add(new SheetRunes.Rune(2, -1, 0L, 5_000L, 9));
        assertEquals(2, runes.size());

        final List<SheetRunes.Rune> at500 = runes.visible(500L);
        assertEquals(2, at500.size(), "both live at 500");
        assertEquals(List.of("0:0", "2:-1"), at500.stream().map(SheetRunes.Rune::key).toList(),
                "the draw walk keeps the ledger's order (:480-484)");

        final List<SheetRunes.Rune> at1500 = runes.visible(1_500L);
        assertEquals(1, at1500.size(), "the expired rune is gone (:482-484)");
        assertEquals("2:-1", at1500.get(0).key());
        assertEquals(1, runes.size(), "removal is not a filter — the ledger shrank (:483)");
        assertTrue(runes.visible(9_000L).isEmpty(), "the last one expires too");
        assertEquals(0, runes.size());
    }

    /**
     * The spawn gate ({@code :463}): a rune never lands on an existing rune and
     * never on one of the note's own hexes. All three outcomes, from one ledger.
     */
    @Test
    void aRuneRefusesAnOccupiedHexAndANoteHex() {
        final SheetRunes runes = new SheetRunes();
        final Set<String> noteHexes = Set.of("1:0", "-1:1");
        assertTrue(runes.canOccupy("0:0", noteHexes), "a free hex is fair game (:463)");
        assertFalse(runes.canOccupy("1:0", noteHexes), "a note hex is not (:463)");
        runes.add(new SheetRunes.Rune(0, 0, 0L, 1_000L, 0));
        assertFalse(runes.canOccupy("0:0", noteHexes), "a hex that already has a rune is not (:463)");
        assertTrue(runes.canOccupy("5:5", Set.of()), "a note-less sheet can still host runes (:457)");
    }

    /** A note with no key clears the ledger — the original empties it there ({@code :566}). */
    @Test
    void aNotelessSheetClearsTheLedger() {
        final SheetRunes runes = new SheetRunes();
        runes.add(new SheetRunes.Rune(1, 1, 0L, 9_000L, 2));
        assertEquals(1, runes.size());
        runes.clear();
        assertEquals(0, runes.size());
        assertTrue(runes.visible(100L).isEmpty());
    }

    /**
     * The roll window ({@code :460-461}): {@code nextInt(120) - 60} spans exactly
     * −60..59 on each axis, so the spawn can land on any hex of the 150 px sheet
     * around the grid centre. Every offset of the window, not one draw.
     */
    @Test
    void theSpawnRollSpreadsAcrossTheSheet() {
        for (int draw = 0; draw < SheetRunes.SPREAD; draw++) {
            final int offset = SheetRunes.spreadOffset(draw);
            assertTrue(offset >= -60 && offset < 60, "offset out of the ±60 window: " + offset);
        }
        assertEquals(-60, SheetRunes.spreadOffset(0), "the roll's first value (:460)");
        assertEquals(59, SheetRunes.spreadOffset(119), "the roll's last value (:460)");
        assertEquals(0, SheetRunes.spreadOffset(60), "the centre of the window");
    }

    /**
     * The frame window of the script strip ({@code :609-610}): U runs
     * {@code 0.0625 * rune} to {@code 0.0625 * (rune + 1)} — one sixteenth of the
     * sheet per frame. Every frame of the roll, on a 256-texel sheet.
     */
    @Test
    void theFrameWindowIsOneSixteenthOfTheStrip() {
        for (int frame = 0; frame < SheetRunes.FRAME_COUNT; frame++) {
            assertEquals(frame * 16, SheetRunes.frameColumn(frame, 256), "the U of frame " + frame);
            assertEquals(16, SheetRunes.frameWidth(256), "one sixteenth of the strip");
            assertTrue(SheetRunes.rotated(frame), "every rolled frame is below 16 (:604-606)");
        }
        assertEquals(0, SheetRunes.frameColumn(0, 256));
        assertEquals(240, SheetRunes.frameColumn(15, 256), "the last frame sits at 15/16 of the strip");
    }

    /** The rune's map key is the original's {@code "q:r"} string ({@code :484}). */
    @Test
    void theRuneKeyIsTheHexKey() {
        assertEquals("0:0", new SheetRunes.Rune(0, 0, 0L, 1L, 0).key());
        assertEquals("3:-2", new SheetRunes.Rune(3, -2, 0L, 1L, 0).key());
        assertEquals(Map.of("3:-2", 1).keySet().iterator().next(),
                new SheetRunes.Rune(3, -2, 0L, 1L, 0).key(),
                "the ledger keys runes the way the grid keys hexes (:484)");
    }
    /** JUnit has no (float, float, float, String) form; this is the delta-with-message the probe needs. */
    private static void assertClose(final float expected, final float actual, final float delta,
                                    final String message) {
        org.junit.jupiter.api.Assertions.assertEquals(expected, actual, delta, message);
    }

}