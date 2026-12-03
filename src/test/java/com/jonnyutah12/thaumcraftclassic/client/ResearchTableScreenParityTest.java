package com.jonnyutah12.thaumcraftclassic.client;

import com.jonnyutah12.thaumcraftclassic.player.PlayerKnowledgeData;
import com.jonnyutah12.thaumcraftclassic.player.PlayerKnowledgeData.AspectEntry;
import com.jonnyutah12.thaumcraftclassic.research.HexUtils.Hex;
import com.jonnyutah12.thaumcraftclassic.research.NoteScreenModel;
import com.jonnyutah12.thaumcraftclassic.research.ResearchNoteData;
import com.jonnyutah12.thaumcraftclassic.research.ResearchNoteData.HexEntry;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The research table's window, measured against the original's own
 * {@code GuiResearchTable} — TC-M7-04-m2b-iii (t_590193c0), the screen half of
 * the m2b split that never got filed.
 *
 * <p>Every literal below is transcribed from
 * {@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchTable.java}
 * with the line it comes from, in the repo's parity-probe idiom (see
 * {@code tiles.CrucibleGuiParityTest}): the port's constants and the port's
 * source shape are asserted, never a re-typed guess. The card's job is the
 * interaction and art remainder, so the probe walks it in three parts —
 * the original's blit rectangles as named constants, the original's six button
 * sounds as the arm→sound map, and the window's source, which must draw the
 * sheet/tag/orb/sheet-runes path and must not keep the flat colour-block grid.</p>
 */
class ResearchTableScreenParityTest {

    private static final String SCREEN_SOURCE =
            "src/main/java/com/jonnyutah12/thaumcraftclassic/client/ResearchTableScreen.java";

    // ------------------------------------------------------- the original's blits

    /**
     * Every {@code func_73729_b} (blit) of the original's window is a named
     * rectangle in {@link ContainerLayout}: the sheet, the panel's two pieces,
     * the two page rails, the combine plate and its cooldown wash, the camera
     * plate, and the copy-cost plate.
     */
    @Test
    void everyOriginalBlitIsANamedRectangle() {
        assertEquals("thaumcraft:textures/gui/guiresearchtable2.png",
                ContainerLayout.RT_SHEET.toString(), "the window's sheet (:113,235)");
        // :236 — blit(0, 0, 0, 0, 255, 167)
        assertEquals(255, ContainerLayout.RT_PANEL_PIECE_WIDTH, "the top piece's width (:236)");
        assertEquals(167, ContainerLayout.RT_PANEL_PIECE_HEIGHT, "the top piece's height (:236)");
        // :237 — blit(40, 167, 0, 166, 184, 88)
        assertEquals(40, ContainerLayout.RT_STRIP_PIECE_X, "the player strip's x (:237)");
        assertEquals(167, ContainerLayout.RT_STRIP_PIECE_Y, "the player strip's y (:237)");
        assertEquals(166, ContainerLayout.RT_STRIP_PIECE_V, "the player strip's V (:237)");
        assertEquals(184, ContainerLayout.RT_STRIP_PIECE_WIDTH, "the player strip's width (:237)");
        assertEquals(88, ContainerLayout.RT_STRIP_PIECE_HEIGHT, "the player strip's height (:237)");
        // :239 / :243 — the rails, (208,208) and (184,208) inside 24x8
        assertEquals(208, ContainerLayout.RT_RAIL_NEXT_U, "the forward rail's U (:239)");
        assertEquals(208, ContainerLayout.RT_RAIL_NEXT_V, "the forward rail's V (:239)");
        assertEquals(184, ContainerLayout.RT_RAIL_PREV_U, "the back rail's U (:243)");
        assertEquals(208, ContainerLayout.RT_RAIL_PREV_V, "the back rail's V (:243)");
        // :247 / :251 — the combine plate and its cooldown wash, both 32x16
        assertEquals(184, ContainerLayout.RT_COMBINE_U, "the combine plate's U (:247)");
        assertEquals(184, ContainerLayout.RT_COMBINE_V, "the combine plate's V (:247)");
        assertEquals(184, ContainerLayout.RT_COMBINE_COOLDOWN_U, "the cooldown wash's U (:251)");
        assertEquals(168, ContainerLayout.RT_COMBINE_COOLDOWN_V, "the cooldown wash's V (:251)");
        // :255 — the camera plate (232,200) 24x24; :114 — the copy plate (184,224) 48x16
        assertEquals(232, ContainerLayout.RT_DUPE_U, "the camera plate's U (:255)");
        assertEquals(200, ContainerLayout.RT_DUPE_V, "the camera plate's V (:255)");
        assertEquals(184, ContainerLayout.RT_COPY_PLATE_U, "the copy-cost plate's U (:114)");
        assertEquals(224, ContainerLayout.RT_COPY_PLATE_V, "the copy-cost plate's V (:114)");
        // The plates' points are the ones the layout already pinned
        assertEquals(35, ContainerLayout.RT_COMBINE_X, "the combine plate's x (:247)");
        assertEquals(139, ContainerLayout.RT_COMBINE_Y, "the combine plate's y (:247)");
        assertEquals(27, ContainerLayout.RT_PAGE_PREV_X, "the back rail's x (:243)");
        assertEquals(51, ContainerLayout.RT_PAGE_NEXT_X, "the forward rail's x (:239)");
        assertEquals(37, ContainerLayout.RT_DUPE_X, "the camera plate's x (:255)");
        assertEquals(5, ContainerLayout.RT_DUPE_Y, "the camera plate's y (:255)");
    }

    /**
     * The orb ({@code :869-900}): a 16 px quad, a U window that steps one eighth
     * of the particle sheet per client tick, both spans 0.0624375, and the
     * colour-blind rule dividing every channel by 1.8.
     */
    @Test
    void theOrbsFramesAndSpansAreTheOnesTheReferenceCarries() {
        assertEquals(16, ContainerLayout.RT_ORB_SIZE, "the orb quad is 16 px (:894-897)");
        assertEquals(8, ContainerLayout.RT_ORB_FRAMES, "part = ticksExisted % 8 (:886)");
        assertClose(0.5F, ContainerLayout.RT_ORB_U_BASE, 0.0001F, "u = 0.5 + part/8 (:887)");
        assertClose(0.5F, ContainerLayout.RT_ORB_V_BASE, 0.0001F, "v sits at 0.5 (:889)");
        assertClose(0.0624375F, ContainerLayout.RT_ORB_SPAN, 0.000001F, "both spans (:888,890)");
        assertClose(1.8F, ContainerLayout.RT_ORB_COLOUR_BLIND_DIVISOR, 0.0001F, "the colour-blind divisor (:875-879)");
        // The whole eight-frame cycle, in order, and its wrap.
        for (int part = 0; part < ContainerLayout.RT_ORB_FRAMES; part++) {
            assertClose(0.5F + part / 8.0F, ContainerLayout.orbFrameU(part), 0.0001F,
                    "frame " + part + " of the cycle (:886-887)");
        }
        assertClose(ContainerLayout.orbFrameU(0), ContainerLayout.orbFrameU(8), 0.0001F,
                "the cycle wraps at 8 ticks (:886)");
        assertClose(1.0F / 1.8F, ContainerLayout.orbChannelColourBlind(1.0F), 0.0001F, ":875-879");
    }

    /** The tooltip's component preview ({@code :331-350}) and its two plate points. */
    @Test
    void theComponentPreviewIsTheOriginalS() {
        assertEquals(16, ContainerLayout.RT_PREVIEW_QUAD, "drawTexturedQuadFull is a 16 px quad (:339)");
        assertClose(1.25F, ContainerLayout.RT_PREVIEW_SCALE, 0.0001F, "glScaled(1.25, 1.25) (:338)");
        assertEquals(6, ContainerLayout.RT_PREVIEW_BACK1_X, "the first plate at mx+6 (:337)");
        assertEquals(24, ContainerLayout.RT_PREVIEW_BACK2_X, "the second plate at mx+24 (:342-344)");
        assertEquals(6, ContainerLayout.RT_PREVIEW_BACK_Y, "both plates at my+6 (:337)");
        assertEquals(8, ContainerLayout.RT_PREVIEW_TAG1_X, "the first component tag (:346-348)");
        assertEquals(26, ContainerLayout.RT_PREVIEW_TAG2_X, "the second component tag (:346-348)");
        assertEquals("thaumcraft:textures/aspects/_back.png",
                ContainerLayout.ASPECT_BACK_SHEET.toString(), "the plate sheet (:335)");
        assertEquals("thaumcraft:textures/aspects/_unknown.png",
                ContainerLayout.ASPECT_UNKNOWN_SHEET.toString(), "the veil sheet (:542)");
        assertEquals("thaumcraft:textures/gui/hex1.png",
                ContainerLayout.HEX1_SHEET.toString(), "the blank hex (:394)");
        assertEquals("thaumcraft:textures/gui/hex2.png",
                ContainerLayout.HEX2_SHEET.toString(), "the hover highlight (:416)");
        assertEquals("thaumcraft:textures/misc/parchment3.png",
                ContainerLayout.PARCHMENT_SHEET.toString(), "the sheet's parchment (:455)");
        assertEquals("thaumcraft:textures/misc/script.png",
                ContainerLayout.SCRIPT_SHEET.toString(), "the rune strip (:601)");
    }

    // ------------------------------------------------- the original's six sounds

    /**
     * The six {@code playButton*} methods ({@code :770-858}) as the port's sound
     * table: the sound path, the volume and the pitch rule of each, every number
     * the reference passes to {@code playSound}.
     */
    @Test
    void theSixButtonSoundsAreTheReferenceS() {
        assertSound(NoteScreenModel.UiSound.BUTTON_CLICK, "cameraclack", 0.4F, false, ":778-780");
        assertSound(NoteScreenModel.UiSound.BUTTON_ASPECT, "hhoff", 0.2F, true, ":793-795");
        assertSound(NoteScreenModel.UiSound.BUTTON_COMBINE, "hhon", 0.3F, false, ":808-810");
        assertSound(NoteScreenModel.UiSound.BUTTON_WRITE, "write", 0.2F, false, ":823-825");
        assertSound(NoteScreenModel.UiSound.BUTTON_ERASE, "erase", 0.2F, true, ":838-840");
        assertSound(NoteScreenModel.UiSound.BUTTON_SCROLL, "key", 0.3F, false, ":853-855");
    }

    private static void assertSound(final NoteScreenModel.UiSound sound, final String path,
                                    final float volume, final boolean randomPitch, final String cite) {
        assertEquals(path, sound.soundPath(), "the sound of " + sound + " (" + cite + ")");
        assertClose(volume, sound.volume(), 0.0001F, "the volume of " + sound + " (" + cite + ")");
        assertEquals(randomPitch, sound.pitchRandomised(),
                "the pitch rule of " + sound + ": 1 + rand*0.1 only where the reference rolls one (" + cite + ")");
    }

    /**
     * The arm→sound map: every call site of the reference's six methods, in the
     * order it plays them. The combine button plays the click THEN the combine
     * ({@code :632-633}); the erase arm the combine THEN the erase
     * ({@code :731-732}); the rails the scroll ({@code :653,659}); the clear
     * boxes one aspect each ({@code :666,676}); the copy plate a click
     * ({@code :688}); the shift-compound a combine ({@code :702}).
     */
    @Test
    void eachClickArmPlaysTheSoundsTheReferencePlays() {
        assertEquals(List.of(NoteScreenModel.UiSound.BUTTON_CLICK, NoteScreenModel.UiSound.BUTTON_COMBINE),
                NoteScreenModel.ClickAction.COMBINE.sounds(), ":632-633");
        assertEquals(List.of(NoteScreenModel.UiSound.BUTTON_SCROLL),
                NoteScreenModel.ClickAction.PAGE_PREV.sounds(), ":653");
        assertEquals(List.of(NoteScreenModel.UiSound.BUTTON_SCROLL),
                NoteScreenModel.ClickAction.PAGE_NEXT.sounds(), ":659");
        assertEquals(List.of(NoteScreenModel.UiSound.BUTTON_ASPECT),
                NoteScreenModel.ClickAction.CLEAR_ONE.sounds(), ":666");
        assertEquals(List.of(NoteScreenModel.UiSound.BUTTON_ASPECT),
                NoteScreenModel.ClickAction.CLEAR_TWO.sounds(), ":676");
        assertEquals(List.of(NoteScreenModel.UiSound.BUTTON_COMBINE, NoteScreenModel.UiSound.BUTTON_ERASE),
                NoteScreenModel.ClickAction.ERASE.sounds(), ":731-732");
        assertEquals(List.of(NoteScreenModel.UiSound.BUTTON_CLICK),
                NoteScreenModel.ClickAction.DUPLICATE.sounds(), ":688");
        assertEquals(List.of(NoteScreenModel.UiSound.BUTTON_COMBINE),
                NoteScreenModel.ClickAction.SHIFT_COMBINE.sounds(), ":702");
    }

    /**
     * The drag machine's sounds: the pick-up plays one aspect ({@code :141}) and
     * only when the press ARMS the drag; a write onto an empty hex plays the
     * combine THEN the write ({@code :157-158}); a drop on a select well one
     * aspect ({@code :180,188}); a pick-up on the pool cell plays nothing
     * ({@code :193-202}). All five arms, from one scripted press/release pair.
     */
    @Test
    void theDragArmsPlayTheSoundsTheReferencePlays() {
        final String tag = firstPoolTag();
        final NoteScreenModel model = new NoteScreenModel(
                noteWithGrid(), knowledge(List.of(new AspectEntry(tag, (short) 3))));

        // The press arms the drag and plays one hhoff (:138-144).
        final NoteScreenModel.Press press = model.pressAt(12, 42);
        assertTrue(press.started(), "the press arms the drag (:142)");
        assertEquals(tag, press.tag());
        assertEquals(List.of(NoteScreenModel.UiSound.BUTTON_ASPECT), press.sounds(), ":141");
        // A second press while the drag is armed arms nothing and plays nothing (:135).
        assertFalse(model.pressAt(12, 42).started(), "the isMouseButtonDown gate (:135)");
        assertEquals(List.of(), model.pressAt(12, 42).sounds(), "no second hhoff (:135)");

        // A release over an empty hex is a write: the combine jingle THEN the write.
        final String emptyKey = model.note().hexEntries().entrySet().stream()
                .filter(cell -> cell.getValue().type() == 0)
                .map(Map.Entry::getKey).findFirst().orElseThrow();
        final Hex emptyHex = Hex.fromKey(emptyKey);
        final int writeX = NoteScreenModel.GRID_CENTRE_X + (int) Math.round(emptyHex.toPixel(9).x());
        final int writeY = NoteScreenModel.GRID_CENTRE_Y + (int) Math.round(emptyHex.toPixel(9).y());
        final NoteScreenModel.Drop write = model.releaseAt(writeX, writeY);
        assertEquals(NoteScreenModel.DropKind.HEX, write.kind(), "an empty hex takes the write (:152-156)");
        assertEquals(List.of(NoteScreenModel.UiSound.BUTTON_COMBINE, NoteScreenModel.UiSound.BUTTON_WRITE),
                write.sounds(), ":157-158");

        // A release on the first select well: one hhoff (:176-181).
        model.pressAt(12, 42);
        final NoteScreenModel.Drop slot = model.releaseAt(
                NoteScreenModel.DROP1_X, NoteScreenModel.DROP_Y);
        assertEquals(NoteScreenModel.DropKind.SELECT_ONE, slot.kind(), "the drop box is ±16 about (20,146) (:177)");
        assertEquals(List.of(NoteScreenModel.UiSound.BUTTON_ASPECT), slot.sounds(), ":180");

        // A release back on the pool cell fills a slot and plays NOTHING (:193-202).
        model.setSelect1(null);
        model.pressAt(12, 42);
        final NoteScreenModel.Drop pickup = model.releaseAt(12, 42);
        assertEquals(NoteScreenModel.DropKind.POOL_PICKUP_ONE, pickup.kind());
        assertEquals(List.of(), pickup.sounds(), "the pick-up arm is silent (:193-202)");
    }

    /** The drop boxes and the press area are the original's own rects. */
    @Test
    void theDragTargetsAreTheOriginalSBoxes() {
        assertEquals(10, NoteScreenModel.POOL_X, "the pool's x (:136)");
        assertEquals(40, NoteScreenModel.POOL_Y, "the pool's y (:137)");
        assertEquals(80, NoteScreenModel.POOL_PRESS_SIZE, "the press area is 80x80 (:138)");
        assertEquals(20, NoteScreenModel.DROP1_X, "the first drop box (:177)");
        assertEquals(79, NoteScreenModel.DROP2_X, "the second drop box (:185)");
        assertEquals(146, NoteScreenModel.DROP_Y, "both drop boxes' y (:177)");
        assertEquals(16, NoteScreenModel.DROP_RADIUS, "the boxes are ±16 (:178-179)");
        assertEquals(169, NoteScreenModel.GRID_CENTRE_X, "the hex target's centre x (:153)");
        assertEquals(83, NoteScreenModel.GRID_CENTRE_Y, "the hex target's centre y (:154)");
        // The port's own copy of the same numbers, shared with the menu's anchors.
        assertEquals(20, ContainerLayout.RT_DROP1_X);
        assertEquals(79, ContainerLayout.RT_DROP2_X);
        assertEquals(146, ContainerLayout.RT_DROP_Y);
        assertEquals(16, ContainerLayout.RT_DROP_RADIUS);
        assertEquals(80, ContainerLayout.RT_ASPECT_AREA);
    }

    // ------------------------------------------ the table's bonus pool, BD-26's term

    /**
     * The original reads its tile's {@code bonusAspects} in every pool gate:
     * a cell is payable when the pool OR the bonus has one ({@code :754}), faded
     * only when NEITHER does ({@code :274}), and the frame-drop rule uses the
     * same sum ({@code :292-302}). The note window has no bonus pool (BD-26) and
     * must behave exactly as before when the seam is left empty.
     */
    @Test
    void thePoolBonusSeamIsTheOriginalSPayableGate() {
        final String tag = firstPoolTag();
        final PlayerKnowledgeData zeroPool = knowledge(List.of(new AspectEntry(tag, (short) 0)));

        // The note window: seam untouched, a 0-pool cell is faded and unpayable.
        final NoteScreenModel plain = new NoteScreenModel(null, zeroPool);
        assertTrue(plain.poolCells().get(0).faded(), "pool 0 and no bonus is faded (:274)");
        assertEquals(0, plain.payableAmount(tag), "the seam defaults to the empty pool (BD-26)");
        assertEquals(null, plain.aspectAt(10, 40, false), "an unpayable cell cannot be clicked (:754)");
        plain.setSelect1(tag);
        plain.clearUnpayableSelections();
        assertEquals(null, plain.select1(), "a 0-pool selection is dropped every frame (:292-296)");

        // The research table: the same cell, with the table's bonus of 2.
        final NoteScreenModel table = new NoteScreenModel(null, zeroPool);
        table.setPoolBonus(Map.of(tag, 2));
        assertEquals(2, table.bonusFor(tag), "the bonus arrives from the menu's rows");
        assertEquals(2, table.payableAmount(tag), "pool 0 + bonus 2 is payable (:754)");
        final NoteScreenModel.PoolCell cell = table.poolCells().get(0);
        assertFalse(cell.faded(), "a bonus-fed cell is NOT faded (:274)");
        assertEquals(2, cell.bonus(), "the sparkle term is the bonus (:282)");
        assertEquals(0, cell.amount(), "the amount glyph is the pool alone (:281)");
        assertEquals(tag, table.aspectAt(10, 40, false), "a bonus-fed cell CAN be clicked (:754)");
        table.setSelect1(tag);
        table.clearUnpayableSelections();
        assertEquals(tag, table.select1(), "a bonus-fed selection survives (:292-296)");
        assertEquals(0, table.bonusFor("no_such_aspect"), "an unknown tag has no bonus");
    }

    // ------------------------------------------------------- the window's own art

    /**
     * The window's source: it draws the original's sheets, the landed tag
     * renderer, the orb, the drag machine, the sheet's hex grid and its drifting
     * runes — and it no longer draws a cell as the aspect's colour block.
     */
    @Test
    void theWindowDrawsTheOriginalSPathNotTheStandIn() {
        final String source = readSource(SCREEN_SOURCE);
        // The panel and every plate come off the original's sheet (D-004 gate).
        assertTrue(source.contains("ContainerLayout.RT_SHEET"), "the window's sheet (:235)");
        assertTrue(source.contains("ScreenPanel.drawSheet("), "the sheet blit path (:73729_b)");
        assertTrue(source.contains("RT_PANEL_PIECE_WIDTH"), "the top piece (:236)");
        assertTrue(source.contains("RT_STRIP_PIECE"), "the player strip (:237)");
        assertTrue(source.contains("RT_RAIL_NEXT_U"), "the forward rail (:239)");
        assertTrue(source.contains("RT_RAIL_PREV_U"), "the back rail (:243)");
        assertTrue(source.contains("RT_COMBINE_COOLDOWN_U"), "the combine cooldown wash (:251)");
        assertTrue(source.contains("RT_DUPE_U"), "the camera plate (:255)");
        assertTrue(source.contains("RT_COPY_PLATE_U"), "the copy-cost plate (:114)");
        // The tags: m2d's landed renderer, not a colour block.
        assertTrue(source.contains("AspectTagRenderer.drawTag("), "UtilsFX.drawTag's port (:277,305,309)");
        assertFalse(source.contains("aspect.getColor()"),
                "the grid's colour-block stand-in must be gone (the card's own admission)");
        assertTrue(source.contains("RT_FADED_ALPHA"), "the 0.33F faded alpha (:285)");
        // The orb: the combine plate's (:248) and the drag's (:147).
        assertTrue(source.contains("ContainerLayout.orbFrameU("), "the orb's frame cycle (:886-887)");
        assertTrue(source.contains("NoteScreenModel.orbColour("), "the orb's animated tint (:860-866)");
        // The drag machine: the press, the release, the sound lists — all the model's.
        assertTrue(source.contains(".pressAt("), "the press arm (:135-145)");
        assertTrue(source.contains(".releaseAt("), "the release arm (:150-208)");
        assertTrue(source.contains(".clickAt("), "the click arms (:623-724)");
        assertTrue(source.contains("mouseReleased"), "the release half of isMouseButtonDown (:150)");
        assertTrue(source.contains("playAll("), "the arms play the model's sound lists (:770-858)");
        // The sheet half: parchment, hexes, tags, veils, connections, runes.
        assertTrue(source.contains("PARCHMENT_SHEET"), "the parchment (:455)");
        assertTrue(source.contains("HEX1_SHEET"), "the blank hex (:394)");
        assertTrue(source.contains("HEX2_SHEET"), "the hover highlight (:416)");
        assertTrue(source.contains("SCRIPT_SHEET"), "the rune strip (:601)");
        assertTrue(source.contains("ASPECT_UNKNOWN_SHEET"), "the undiscovered veil (:542)");
        assertTrue(source.contains("ASPECT_BACK_SHEET"), "the component preview's plate (:335)");
        assertTrue(source.contains(".hexCells("), "the hex grid, off the landed note path (:500-561)");
        assertTrue(source.contains(".connections("), "the connection sweep (:505,570-597)");
        assertTrue(source.contains("SheetRunes"), "the drifting runes (:457-498,599-621)");
        // The pool and the bonus arrive from the menu, never a client-side guess.
        assertTrue(source.contains(".poolAt("), "the pool from the menu's synced rows (:265)");
        assertTrue(source.contains(".bonusAt("), "the table's bonus from the menu's synced rows (:274)");
        assertTrue(source.contains("setPoolBonus("), "the bonus feeds the shared payable gate (:754)");
        // The card's rule: a stand-in is named, never kept quietly.
        assertTrue(source.contains("stand-in"), "every part left stood-in is named");
    }

    /** The copy plate's gate and header, as the reference's hover panel ({@code :104-130}). */
    @Test
    void theCopyPlateGateIsTheReferenceS() {
        assertEquals("tc.research.copy", NoteScreenModel.COPY_HEADER_KEY, "the panel's header (:111)");
        assertEquals(100, NoteScreenModel.COPY_PANEL_X, "the panel's plate x (:114)");
        assertEquals(21, NoteScreenModel.COPY_PANEL_Y, "the panel's plate y (:114)");
        assertEquals(48, NoteScreenModel.COPY_PANEL_W, "the plate is 48 wide (:114)");
        assertEquals(16, NoteScreenModel.COPY_PANEL_H, "the plate is 16 tall (:114)");
        assertEquals(12, NoteScreenModel.COPY_HEADER_Y, "the header sits at y 12 (:129)");
        assertEquals(148, NoteScreenModel.COPY_TAG_X, "the tags hang right of the plate (:124)");
        assertEquals(16, NoteScreenModel.COPY_TAG_STEP, "one tag per 16 px (:124)");
        assertEquals(37, NoteScreenModel.DUPE_X, "the camera plate's x, the hover target (:105)");
        assertEquals(24, NoteScreenModel.DUPE_SIZE, "its 24x24 box (:107)");
        final String source = readSource(SCREEN_SOURCE);
        assertTrue(source.contains("canDuplicate()"), "the plate gate: RESEARCHDUPE + a finished note (:104,254)");
        assertTrue(source.contains("COPY_HEADER_KEY") || source.contains("tc.research.copy"),
                "the panel's header text (:111)");
    }

    // ------------------------------------------------------------------ fixtures

    /** A note with a required, an empty and a placed hex — the three cell types. */
    private static ResearchNoteData noteWithGrid() {
        final Map<String, HexEntry> grid = new LinkedHashMap<>();
        grid.put("0:0", new HexEntry("aqua", 1));
        grid.put("1:0", new HexEntry("ignis", 0));
        grid.put("-1:1", new HexEntry("aqua", 2));
        return new ResearchNoteData("TESTKEY", 0, false, 0, grid);
    }

    private static String firstPoolTag() {
        return "aqua";
    }

    private static PlayerKnowledgeData knowledge(final List<AspectEntry> aspects) {
        return new PlayerKnowledgeData(List.of(), aspects, List.of(), List.of(), List.of());
    }

    private static String readSource(final String relativePath) {
        final Path source = repoRoot().resolve(relativePath);
        assertTrue(Files.isRegularFile(source), "expected " + source);
        try {
            return Files.readString(source, StandardCharsets.UTF_8);
        } catch (final IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    private static Path repoRoot() {
        final Path csv = Path.of(System.getProperty("tc.contentMappingFile", ""));
        final Path root = csv.getParent().getParent();
        assertTrue(Files.isDirectory(root), "repo root off the content-mapping path: " + root);
        return root;
    }
    /** JUnit has no (float, float, float, String) form; this is the delta-with-message the probe needs. */
    private static void assertClose(final float expected, final float actual, final float delta,
                                    final String message) {
        org.junit.jupiter.api.Assertions.assertEquals(expected, actual, delta, message);
    }

}