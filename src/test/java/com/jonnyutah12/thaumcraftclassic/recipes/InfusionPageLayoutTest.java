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
 * BOOK-R3b (t_7f1ec44b) unit guard: the infusion page geometry, re-derived
 * from the original's own arithmetic in
 * {@code thaumcraft.client.gui.GuiResearchRecipe#drawInfusionPage}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchRecipe.java:1145-1346}).
 *
 * <p>The expected positions are computed here by transcribing the original's
 * blit, ring and loop arithmetic a second time — the same numbers the layout
 * class cites, including its {@code MathHelper} sine-table quantisation — so a
 * constant that drifted from the decompile goes red.</p>
 */
class InfusionPageLayoutTest {

    /** The shipped book panel's body region (BookDetailPanelLayout's javadoc numbers). */
    private static final int PANEL_WIDTH = 100;
    private static final int PANEL_BODY_HEIGHT = 146;

    /** The original's 1.7.10 MathHelper sine table, built the same way. */
    private static final float[] SIN_TABLE = new float[4096];

    static {
        for (int i = 0; i < 4096; i++) {
            SIN_TABLE[i] = (float) Math.sin(i * (Math.PI * 2 / 4096));
        }
    }

    @Test
    void theBlockIsTheOriginalsBackdropBox() {
        // Line 1177: the 60x44 altar body blitted at scale 2 — 120 wide; the
        // instability line at y + 194 (line 1168) ends its 10 px row at 204.
        assertEquals(120, InfusionPageLayout.BLOCK_WIDTH);
        assertEquals(194 + 10, InfusionPageLayout.BLOCK_HEIGHT);
        // Lines 1164, 1168: label and instability line centre on x + 56.
        assertEquals(56, InfusionPageLayout.HEADER_CENTRE_X);
        assertEquals(194, InfusionPageLayout.INSTABILITY_Y);
        // Line 1214: result at (48, 28); line 1225: input at (48, 94).
        assertEquals(48, InfusionPageLayout.RESULT_X);
        assertEquals(28, InfusionPageLayout.RESULT_Y);
        assertEquals(48, InfusionPageLayout.INPUT_X);
        assertEquals(94, InfusionPageLayout.INPUT_Y);
        // Lines 1249-1250, 1256-1257: ring centre (56, 102), radius 40, item
        // offset -8; line 1246: the first angle is -90.
        assertEquals(56, InfusionPageLayout.COMPONENT_CENTRE_X);
        assertEquals(102, InfusionPageLayout.COMPONENT_CENTRE_Y);
        assertEquals(40, InfusionPageLayout.COMPONENT_RADIUS);
        assertEquals(-8, InfusionPageLayout.COMPONENT_ITEM_OFFSET);
        assertEquals(-90.0F, InfusionPageLayout.COMPONENT_START_ANGLE, 0.0F);
        // Lines 1182-1185, 1193-1194: grid (8, 164 - 10 * rows), pitch 20,
        // 5 columns, shift unit 10; line 1337: the tag box is 16.
        assertEquals(8, InfusionPageLayout.ASPECT_BASE_X);
        assertEquals(164, InfusionPageLayout.ASPECT_BASE_Y);
        assertEquals(20, InfusionPageLayout.ASPECT_PITCH);
        assertEquals(5, InfusionPageLayout.ASPECT_COLUMNS);
        assertEquals(10, InfusionPageLayout.ROW_SHIFT_UNIT);
        assertEquals(16, InfusionPageLayout.TAG);
    }

    @Test
    void theComponentRingWalksTheOriginalsTable() {
        // Transcribe lines 1244-1252 for every component count the shipped
        // rows carry (2..9): pieSlice is INTEGER division, the trigonometry is
        // the MathHelper table, and the ring must stay inside the block box.
        for (int count = 2; count <= 9; count++) {
            final float pieSlice = 360 / count;
            float currentRot = -90.0F;
            for (int a = 0; a < count; a++) {
                final float radians = currentRot / 180.0F * (float) Math.PI;
                final int xx = (int) (SIN_TABLE[((int) (radians * 651.8986F) + 1024) & 4095] * 40.0F) - 8;
                final int yy = (int) (SIN_TABLE[(int) (radians * 651.8986F) & 4095] * 40.0F) - 8;
                assertEquals(56 + xx, InfusionPageLayout.componentLocalX(a, count),
                        "component " + a + " of " + count + " x");
                assertEquals(102 + yy, InfusionPageLayout.componentLocalY(a, count),
                        "component " + a + " of " + count + " y");
                assertTrue(56 + xx >= 0 && 56 + xx + 16 <= InfusionPageLayout.BLOCK_WIDTH,
                        "component " + a + " of " + count + " leaves the block box in x");
                assertTrue(102 + yy >= 0 && 102 + yy + 16 <= InfusionPageLayout.BLOCK_HEIGHT,
                        "component " + a + " of " + count + " leaves the block box in y");
                currentRot += pieSlice;
            }
        }
    }

    @Test
    void theAspectGridTranscribesTheOriginalsCentring() {
        // Transcribe lines 1182-1197 for every tag count the shipped rows
        // carry (2..7) and check the grid stays inside the block box.
        for (int n = 1; n <= 7; n++) {
            final int rows = (n - 1) / 5;
            final int shift = (5 - n % 5) * 10;
            for (int i = 0; i < n; i++) {
                final int m = i / 5 >= rows && (rows > 1 || n < 5) ? 1 : 0;
                final InfusionPageLayout layout = new InfusionPageLayout(0, 0, 1.0F);
                assertEquals(8 + i % 5 * 20 + shift * m, layout.aspectX(i, n),
                        "aspect " + i + " of " + n + " x");
                assertEquals(164 - 10 * rows + i / 5 * 20, layout.aspectY(i, n),
                        "aspect " + i + " of " + n + " y");
                assertTrue(layout.aspectX(i, n) >= 0
                                && layout.aspectX(i, n) + 16 <= InfusionPageLayout.BLOCK_WIDTH,
                        "aspect " + i + " of " + n + " leaves the block box");
                assertTrue(layout.aspectY(i, n) >= 0
                                && layout.aspectY(i, n) + 16 <= InfusionPageLayout.BLOCK_HEIGHT,
                        "aspect " + i + " of " + n + " leaves the block box vertically");
            }
        }
    }

    @Test
    void theBlockScalesDownNeverUpAndFloorsAtHalf() {
        assertEquals(1.0F, InfusionPageLayout.scaleFor(1000, 1000), 0.0F);
        assertEquals(InfusionPageLayout.MIN_SCALE, InfusionPageLayout.scaleFor(0, 0), 0.0F);
        // The instability line draws native-size at local y 194, so the shipped
        // fit is (146 - 10) / 194 — the ArcanePageLayout native-row lesson.
        final float shipped = InfusionPageLayout.scaleFor(PANEL_WIDTH, PANEL_BODY_HEIGHT);
        assertEquals(Math.min(PANEL_WIDTH / 120.0F,
                        Math.min(PANEL_BODY_HEIGHT / 204.0F, (PANEL_BODY_HEIGHT - 10) / 194.0F)),
                shipped, 0.001F);
        assertTrue(shipped >= InfusionPageLayout.MIN_SCALE && shipped <= 1.0F);
        assertTrue(InfusionPageLayout.fits(PANEL_WIDTH, PANEL_BODY_HEIGHT));
        assertTrue(Math.round(194 * shipped) + 10 <= PANEL_BODY_HEIGHT);
        assertFalse(InfusionPageLayout.fits(50, 50));
        assertFalse(InfusionPageLayout.fits(PANEL_WIDTH, 0));
    }

    @Test
    void theStationLabelAndInstabilityWordsShipTheOriginalStrings() throws IOException {
        final JsonObject lang = lang();
        assertEquals("Arcane Infusion", lang.get("recipe.type.infusion").getAsString(),
                "the infusion page's station label must be the original's string");
        assertEquals("Instability:", lang.get("tc.inst").getAsString());
        assertEquals("Negligible", lang.get("tc.inst.0").getAsString());
        assertEquals("Dangerous", lang.get("tc.inst.5").getAsString());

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
        assertEquals(legacy.get("recipe.type.infusion"), lang.get("recipe.type.infusion").getAsString(),
                "recipe.type.infusion must be the original en_US.lang string verbatim (line 662)");
        // The instability words carry the original's § colour codes, dropped per
        // D-016; tc.inst's trailing space goes with the file's no-trailing-space
        // posture, so compare the stripped forms.
        assertEquals(legacy.get("tc.inst").replaceAll("§.", ""), lang.get("tc.inst").getAsString(),
                "tc.inst must be the original en_US.lang string without § codes (line 736)");
        for (int level = 0; level <= 5; level++) {
            assertEquals(legacy.get("tc.inst." + level).replaceAll("§.", ""),
                    lang.get("tc.inst." + level).getAsString(),
                    "tc.inst." + level + " must be the original en_US.lang string without § codes"
                            + " (line " + (737 + level) + ")");
        }
    }

    private static JsonObject lang() throws IOException {
        try (InputStream in = InfusionPageLayoutTest.class
                .getResourceAsStream("/assets/thaumcraft/lang/en_us.json")) {
            assertNotNull(in, "assets/thaumcraft/lang/en_us.json is not on the classpath");
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }
}
