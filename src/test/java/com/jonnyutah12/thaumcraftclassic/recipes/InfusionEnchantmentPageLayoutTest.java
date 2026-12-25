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
 * BOOK-R3b (t_7f1ec44b) unit guard: the infusion-enchantment page geometry,
 * re-derived from the original's own arithmetic in
 * {@code thaumcraft.client.gui.GuiResearchRecipe#drawInfusionEnchantingPage}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchRecipe.java:1348-1483}).
 *
 * <p>The ring and grid transcriptions mirror {@link InfusionPageLayoutTest}
 * against this page's own cited lines — the original repeats the arithmetic
 * here, and so does the port.</p>
 */
class InfusionEnchantmentPageLayoutTest {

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
        // Line 1376: the 60x44 altar body blitted at scale 2 — 120 wide; the
        // instability line at y + 194 (line 1361) ends its 10 px row at 204.
        assertEquals(120, InfusionEnchantmentPageLayout.BLOCK_WIDTH);
        assertEquals(194 + 10, InfusionEnchantmentPageLayout.BLOCK_HEIGHT);
        // Lines 1357, 1361, 1364, 1368: label, instability, name and XP all
        // centre on x + 56; the name sits at y + 24, the XP line at y + 40.
        assertEquals(56, InfusionEnchantmentPageLayout.HEADER_CENTRE_X);
        assertEquals(24, InfusionEnchantmentPageLayout.NAME_Y);
        assertEquals(40, InfusionEnchantmentPageLayout.XP_Y);
        assertEquals(194, InfusionEnchantmentPageLayout.INSTABILITY_Y);
        // Lines 1407, 1410-1411, 1417-1418: ring at (56, 102), radius 40,
        // item offset -8, first angle -90.
        assertEquals(56, InfusionEnchantmentPageLayout.COMPONENT_CENTRE_X);
        assertEquals(102, InfusionEnchantmentPageLayout.COMPONENT_CENTRE_Y);
        assertEquals(40, InfusionEnchantmentPageLayout.COMPONENT_RADIUS);
        assertEquals(-8, InfusionEnchantmentPageLayout.COMPONENT_ITEM_OFFSET);
        assertEquals(-90.0F, InfusionEnchantmentPageLayout.COMPONENT_START_ANGLE, 0.0F);
        // Lines 1381-1384, 1392-1393: grid (8, 164 - 10 * rows), pitch 20,
        // 5 columns, shift unit 10; line 1474: the tag box is 16.
        assertEquals(8, InfusionEnchantmentPageLayout.ASPECT_BASE_X);
        assertEquals(164, InfusionEnchantmentPageLayout.ASPECT_BASE_Y);
        assertEquals(20, InfusionEnchantmentPageLayout.ASPECT_PITCH);
        assertEquals(5, InfusionEnchantmentPageLayout.ASPECT_COLUMNS);
        assertEquals(10, InfusionEnchantmentPageLayout.ROW_SHIFT_UNIT);
        assertEquals(16, InfusionEnchantmentPageLayout.TAG);
    }

    @Test
    void theComponentRingWalksTheOriginalsTable() {
        // Transcribe lines 1404-1414 for every component count the shipped
        // rows carry (2..3) and, since the arithmetic is the infusion page's,
        // the whole shipped infusion range too (2..9).
        for (int count = 2; count <= 9; count++) {
            final float pieSlice = 360 / count;
            float currentRot = -90.0F;
            for (int a = 0; a < count; a++) {
                final float radians = currentRot / 180.0F * (float) Math.PI;
                final int xx = (int) (SIN_TABLE[((int) (radians * 651.8986F) + 1024) & 4095] * 40.0F) - 8;
                final int yy = (int) (SIN_TABLE[(int) (radians * 651.8986F) & 4095] * 40.0F) - 8;
                assertEquals(56 + xx, InfusionEnchantmentPageLayout.componentLocalX(a, count),
                        "component " + a + " of " + count + " x");
                assertEquals(102 + yy, InfusionEnchantmentPageLayout.componentLocalY(a, count),
                        "component " + a + " of " + count + " y");
                currentRot += pieSlice;
            }
        }
    }

    @Test
    void theAspectGridTranscribesTheOriginalsCentring() {
        // Transcribe lines 1381-1396 for every tag count the shipped rows
        // carry (2..5) and check the grid stays inside the block box.
        for (int n = 1; n <= 7; n++) {
            final int rows = (n - 1) / 5;
            final int shift = (5 - n % 5) * 10;
            for (int i = 0; i < n; i++) {
                final int m = i / 5 >= rows && (rows > 1 || n < 5) ? 1 : 0;
                final InfusionEnchantmentPageLayout layout =
                        new InfusionEnchantmentPageLayout(0, 0, 1.0F);
                assertEquals(8 + i % 5 * 20 + shift * m, layout.aspectX(i, n),
                        "aspect " + i + " of " + n + " x");
                assertEquals(164 - 10 * rows + i / 5 * 20, layout.aspectY(i, n),
                        "aspect " + i + " of " + n + " y");
                assertTrue(layout.aspectX(i, n) >= 0
                                && layout.aspectX(i, n) + 16 <= InfusionEnchantmentPageLayout.BLOCK_WIDTH,
                        "aspect " + i + " of " + n + " leaves the block box");
            }
        }
    }

    @Test
    void theBlockScalesDownNeverUpAndFloorsAtHalf() {
        assertEquals(1.0F, InfusionEnchantmentPageLayout.scaleFor(1000, 1000), 0.0F);
        assertEquals(InfusionEnchantmentPageLayout.MIN_SCALE,
                InfusionEnchantmentPageLayout.scaleFor(0, 0), 0.0F);
        final float shipped = InfusionEnchantmentPageLayout.scaleFor(PANEL_WIDTH, PANEL_BODY_HEIGHT);
        assertEquals(Math.min(PANEL_WIDTH / 120.0F,
                        Math.min(PANEL_BODY_HEIGHT / 204.0F, (PANEL_BODY_HEIGHT - 10) / 194.0F)),
                shipped, 0.001F);
        assertTrue(shipped >= InfusionEnchantmentPageLayout.MIN_SCALE && shipped <= 1.0F);
        assertTrue(InfusionEnchantmentPageLayout.fits(PANEL_WIDTH, PANEL_BODY_HEIGHT));
        assertTrue(Math.round(194 * shipped) + 10 <= PANEL_BODY_HEIGHT);
        assertFalse(InfusionEnchantmentPageLayout.fits(50, 50));
        assertFalse(InfusionEnchantmentPageLayout.fits(PANEL_WIDTH, 0));
    }

    @Test
    void theStationLabelAndXpLineShipTheOriginalStrings() throws IOException {
        final JsonObject lang = lang();
        assertEquals("Infusion Enchantment", lang.get("recipe.type.infusionenchantment").getAsString(),
                "the infusion-enchantment page's station label must be the original's string");
        assertEquals("%s levels", lang.get("gui.thaumcraft.infusion_enchantment.levels").getAsString(),
                "the XP line must render the original's hardcoded \"N levels\" (GuiResearchRecipe.java:1366)");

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
        assertEquals(legacy.get("recipe.type.infusionenchantment"),
                lang.get("recipe.type.infusionenchantment").getAsString(),
                "recipe.type.infusionenchantment must be the original en_US.lang string verbatim"
                        + " (line 663)");
    }

    private static JsonObject lang() throws IOException {
        try (InputStream in = InfusionEnchantmentPageLayoutTest.class
                .getResourceAsStream("/assets/thaumcraft/lang/en_us.json")) {
            assertNotNull(in, "assets/thaumcraft/lang/en_us.json is not on the classpath");
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }
}
