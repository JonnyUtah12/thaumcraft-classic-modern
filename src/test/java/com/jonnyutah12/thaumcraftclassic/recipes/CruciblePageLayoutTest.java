package com.jonnyutah12.thaumcraftclassic.recipes;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BOOK-R3 (t_c3805f4c) unit guard: the crucible page geometry, re-derived from
 * the original's own arithmetic in
 * {@code thaumcraft.client.gui.GuiResearchRecipe#drawCruciblePage}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchRecipe.java:948-1075}).
 *
 * <p>The expected positions are computed here by transcribing the original's
 * blit and loop arithmetic a second time — the same numbers the layout class
 * cites — so a constant that drifted from the decompile goes red, and the
 * centring grid is swept for every aspect count the shipped rows carry.</p>
 */
class CruciblePageLayoutTest {

    /** The shipped book panel's body region (BookDetailPanelLayout's javadoc numbers). */
    private static final int PANEL_WIDTH = 100;
    private static final int PANEL_BODY_HEIGHT = 146;

    @Test
    void theBlockIsTheOriginalsBackdropBox() {
        // Lines 976-980: a 56x17 strip at (0, 28) and a 56x48 body at (0, 92),
        // both blitted at scale 2 — the widest part is 112, the body's bottom
        // edge is 92 + 48 * 2 = 188.
        assertEquals(56 * 2, CruciblePageLayout.BLOCK_WIDTH);
        assertEquals(92 + 48 * 2, CruciblePageLayout.BLOCK_HEIGHT);
        // Line 971: the label centres on x + 56. Line 1009: result at (48, 36).
        // Line 1020: catalyst at (26, 72).
        assertEquals(56, CruciblePageLayout.HEADER_CENTRE_X);
        assertEquals(48, CruciblePageLayout.RESULT_X);
        assertEquals(36, CruciblePageLayout.RESULT_Y);
        assertEquals(26, CruciblePageLayout.CATALYST_X);
        assertEquals(72, CruciblePageLayout.CATALYST_Y);
        // Lines 989-990: grid origin (28, 128) before the row lift; lines
        // 998-999: 20 px pitch; line 987: three columns.
        assertEquals(28, CruciblePageLayout.GRID_X);
        assertEquals(96 + 32, CruciblePageLayout.GRID_BASE_Y);
        assertEquals(20, CruciblePageLayout.PITCH);
        assertEquals(3, CruciblePageLayout.COLUMNS);
        // Lines 988/990 share the 10 px unit; line 1066: the tag tooltip box is 16.
        assertEquals(10, CruciblePageLayout.ROW_SHIFT_UNIT);
        assertEquals(16, CruciblePageLayout.TAG);
    }

    @Test
    void theAspectGridWalksTheOriginalsCentringLoop() {
        // Transcribe GuiResearchRecipe.java:986-1002 independently and compare
        // every cell for every aspect count the shipped crucible rows use (1..7).
        for (int n = 1; n <= 7; n++) {
            final int rows = (n - 1) / 3;
            final int shift = (3 - n % 3) * 10;
            final int sx = 28;
            final int sy = 96 + 32 - 10 * rows;
            for (int total = 0; total < n; total++) {
                int m = 0;
                if (total / 3 >= rows && (rows > 1 || n < 3)) {
                    m = 1;
                }
                final int vx = sx + total % 3 * 20 + shift * m;
                final int vy = sy + total / 3 * 20;
                final CruciblePageLayout layout = new CruciblePageLayout(0, 0, 1.0F);
                assertEquals(vx, layout.aspectX(total, n),
                        "aspect " + total + " of " + n + " x");
                assertEquals(vy, layout.aspectY(total, n),
                        "aspect " + total + " of " + n + " y");
            }
        }
    }

    @Test
    void theBlockScalesDownNeverUpAndFloorsAtHalf() {
        // The landed crafting posture (RecipePageLayout.scaleFor): fit the box,
        // cap at 1, floor at 0.5.
        assertEquals(1.0F, CruciblePageLayout.scaleFor(1000, 1000), 0.0F);
        assertEquals(CruciblePageLayout.MIN_SCALE, CruciblePageLayout.scaleFor(0, 0), 0.0F);
        final float shipped = CruciblePageLayout.scaleFor(PANEL_WIDTH, PANEL_BODY_HEIGHT);
        assertEquals(Math.min(PANEL_WIDTH / 112.0F, PANEL_BODY_HEIGHT / 188.0F), shipped, 0.001F);
        assertTrue(shipped >= CruciblePageLayout.MIN_SCALE && shipped <= 1.0F);
        // The shipped panel column holds the block; a box below the floor does not.
        assertTrue(CruciblePageLayout.fits(PANEL_WIDTH, PANEL_BODY_HEIGHT));
        assertFalse(CruciblePageLayout.fits(50, 50));
        assertFalse(CruciblePageLayout.fits(PANEL_WIDTH, 0));
    }

    @Test
    void theStationLabelShipsTheOriginalString() throws IOException {
        final JsonObject lang = lang();
        assertEquals("Crucible", lang.get("recipe.type.crucible").getAsString(),
                "the crucible page's station label must be the original's string");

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
        assertEquals(legacy.get("recipe.type.crucible"),
                lang.get("recipe.type.crucible").getAsString(),
                "recipe.type.crucible must be the original en_US.lang string verbatim (line 661)");
    }

    private static JsonObject lang() throws IOException {
        try (java.io.InputStream in = CruciblePageLayoutTest.class
                .getResourceAsStream("/assets/thaumcraft/lang/en_us.json")) {
            org.junit.jupiter.api.Assertions.assertNotNull(in,
                    "assets/thaumcraft/lang/en_us.json is not on the classpath");
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }
}
