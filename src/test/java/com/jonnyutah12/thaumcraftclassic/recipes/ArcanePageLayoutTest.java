package com.jonnyutah12.thaumcraftclassic.recipes;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BOOK-R3 (t_c3805f4c) unit guard: the arcane page geometry, re-derived from
 * the original's own arithmetic in
 * {@code thaumcraft.client.gui.GuiResearchRecipe#drawArcaneCraftingPage}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchRecipe.java:546-753}).
 *
 * <p>The expected positions are computed here by transcribing the original's
 * blit and loop arithmetic a second time — the same numbers the layout class
 * cites — so a constant that drifted from the decompile goes red.</p>
 */
class ArcanePageLayoutTest {

    /** The shipped book panel's body region (BookDetailPanelLayout's javadoc numbers). */
    private static final int PANEL_WIDTH = 100;
    private static final int PANEL_BODY_HEIGHT = 146;

    @Test
    void theBlockIsTheOriginalsBackdropBox() {
        // Line 573: a 52x52 strip at (2, 27) blitted at scale 2 — 104x104 at
        // (4, 54); line 574: a 16x16 slot frame at (20, 7) — 32x32 at (40, 14);
        // line 580: a 12x12 pedestal glyph at (0, 164) — 24x24, ending at 188.
        assertEquals(112, ArcanePageLayout.BLOCK_WIDTH);
        assertEquals(164 + 12 * 2, ArcanePageLayout.BLOCK_HEIGHT);
        // Line 649: the label centres on x + 56. Lines 624-625: result at
        // (48, 22); line 641: its tooltip box starts at y + 27.
        assertEquals(56, ArcanePageLayout.HEADER_CENTRE_X);
        assertEquals(48, ArcanePageLayout.RESULT_X);
        assertEquals(22, ArcanePageLayout.RESULT_Y);
        assertEquals(27, ArcanePageLayout.RESULT_TIP_Y);
        // Lines 663-664 / 711-712: grid from (16, 66), 32 px pitch, 3x3 cap.
        assertEquals(16, ArcanePageLayout.GRID_X);
        assertEquals(66, ArcanePageLayout.GRID_Y);
        assertEquals(32, ArcanePageLayout.PITCH);
        assertEquals(3, ArcanePageLayout.COLUMNS);
        assertEquals(3, ArcanePageLayout.ROWS);
        // Line 593: tags at 14 + 18 * i + (5 - n) * 8, y 172; tooltip box 16.
        assertEquals(14, ArcanePageLayout.ASPECT_BASE_X);
        assertEquals(18, ArcanePageLayout.ASPECT_PITCH);
        assertEquals(5, ArcanePageLayout.ASPECT_CENTRE_TAGS);
        assertEquals(172, ArcanePageLayout.ASPECT_ROW_Y);
        assertEquals(16, ArcanePageLayout.TAG);
    }

    @Test
    void theGridCellsWalkTheOriginalsPitch() {
        // Shaped arm (lines 655-664): cell (i, j) draws at (16 + i * 32,
        // 66 + j * 32); shapeless arm (lines 707-712): flat index i walks
        // column i % 3, row i / 3 — the same nine boxes.
        final ArcanePageLayout layout = new ArcanePageLayout(0, 0, 1.0F);
        for (int index = 0; index < 9; index++) {
            final int i = index % 3;
            final int j = index / 3;
            assertEquals(16 + i * 32, layout.cellX(index), "cell " + index + " x");
            assertEquals(66 + j * 32, layout.cellY(index), "cell " + index + " y");
        }
    }

    @Test
    void theAspectRowCentresAgainstTheFiveTagWidth() {
        // Transcribe line 593 independently for every tag count the shipped
        // rows carry (1..6) and check the row stays inside the block box.
        for (int n = 1; n <= 6; n++) {
            for (int i = 0; i < n; i++) {
                final ArcanePageLayout layout = new ArcanePageLayout(0, 0, 1.0F);
                assertEquals(14 + 18 * i + (5 - n) * 8, layout.aspectX(i, n),
                        "aspect " + i + " of " + n + " x");
                assertEquals(172, layout.aspectY(), "aspect y");
                assertTrue(layout.aspectX(i, n) >= 0
                                && layout.aspectX(i, n) + 16 <= ArcanePageLayout.BLOCK_WIDTH,
                        "aspect " + i + " of " + n + " leaves the block box");
            }
        }
    }

    @Test
    void theBlockScalesDownNeverUpAndFloorsAtHalf() {
        assertEquals(1.0F, ArcanePageLayout.scaleFor(1000, 1000), 0.0F);
        assertEquals(ArcanePageLayout.MIN_SCALE, ArcanePageLayout.scaleFor(0, 0), 0.0F);
        // The aspect row draws its tags native-size at local y 172, so the
        // shipped fit is (146 - 16) / 172, not 146 / 188.
        final float shipped = ArcanePageLayout.scaleFor(PANEL_WIDTH, PANEL_BODY_HEIGHT);
        assertEquals(Math.min(PANEL_WIDTH / 112.0F,
                        (PANEL_BODY_HEIGHT - 16) / 172.0F), shipped, 0.001F);
        assertTrue(shipped >= ArcanePageLayout.MIN_SCALE && shipped <= 1.0F);
        assertTrue(ArcanePageLayout.fits(PANEL_WIDTH, PANEL_BODY_HEIGHT));
        // The tag row's bottom edge is the binding constraint at this panel.
        assertTrue(Math.round(172 * shipped) + 16 <= PANEL_BODY_HEIGHT);
        assertFalse(ArcanePageLayout.fits(50, 50));
        assertFalse(ArcanePageLayout.fits(PANEL_WIDTH, 0));
    }

    @Test
    void theStationLabelShipsTheOriginalString() throws IOException {
        final JsonObject lang = lang();
        assertEquals("Arcane Workbench", lang.get("recipe.type.arcane").getAsString(),
                "the arcane page's station label must be the original's string");

        final Path original = Path.of(System.getProperty("tc.originalLangFile", ""));
        Assumptions.assumeTrue(Files.isRegularFile(original),
                "the reference tree (reference/assets/thaumcraft/lang/en_US.lang) is not present");
        final Map<String, String> legacy = new LinkedHashMap<>();
        for (final String line : Files.readAllLines(original, StandardCharsets.UTF_8)) {
            final String trimmed = line.replace("\r", "");
            final int equals = trimmed.indexOf('=');
            if (equals > 0 && !trimmed.startsWith("#")) {
                legacy.put(trimmed.substring(0, equals).trim(), trimmed.substring(equals + 1).trim());
            }
        }
        assertEquals(legacy.get("recipe.type.arcane"),
                lang.get("recipe.type.arcane").getAsString(),
                "recipe.type.arcane must be the original en_US.lang string verbatim (line 660)");
    }

    private static JsonObject lang() throws IOException {
        try (InputStream in = ArcanePageLayoutTest.class
                .getResourceAsStream("/assets/thaumcraft/lang/en_us.json")) {
            assertNotNull(in, "assets/thaumcraft/lang/en_us.json is not on the classpath");
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }
}
