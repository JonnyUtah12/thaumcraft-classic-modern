package com.jonnyutah12.thaumcraftclassic.render.art;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * t_5de4f4f3 (the focal manipulator device renderer model pass): the
 * {@link FocalManipulatorWorldArt} plan is the original's
 * {@code TileFocalManipulatorRenderer} draw (TileFocalManipulatorRenderer.java:24-50)
 * — the spin, the bob and the table geometry — pinned three ways:
 *
 * <ul>
 *   <li><b>The original's literals.</b> The spin wraps at {@code ticks % 360}
 *   (:34 {@code glRotatef(ticks % 360.0F, 0, 1, 0)}); the bob is
 *   {@code MathHelper.sin(ticks / 14.0F) * 0.2F + 0.2F} (:36, field_70290_d =
 *   hoverStart — MCP "The EntityItem's random initial float height",
 *   fields_1.7.10_mcp_stable_11.csv:2147), read as a height above the table
 *   top; the clock is game time + partial tick (:32,
 *   renderViewEntity.ticksExisted + partialTick).</li>
 *   <li><b>The baked element model.</b> The six table boxes re-derived from
 *   {@code models/item/tilearcaneworkbench.json} (t_3b8cd6dd — the original's
 *   {@code ModelArcaneWorkbench} unwrap over the 128x64 sheet, the TER's
 *   placement already folded in): every from/to corner and every face's uv
 *   rect, normalized by 16 (the 1.21.1 16-grid uv convention the
 *   {@code PortedRendererItemModelsTest} javadoc records).</li>
 *   <li><b>The published texture.</b> The binding is the original's own
 *   {@code textures/models/wandtable.png} (:26 — NOT the workbench's
 *   worktable), and the sheet carries a published {@code asset-mapping.csv}
 *   row (1075, ARR-overlay, D-004).</li>
 * </ul>
 */
class FocalManipulatorWorldArtTest {

    private static final float DELTA = 1e-6F;

    // ------------------------------------------------------------------ spin

    @Test
    void theSpinIsTheOriginalsTickModulusAboutY() {
        // :34 GL11.glRotatef(ticks % 360.0F, 0.0F, 1.0F, 0.0F)
        assertEquals(0.0F, FocalManipulatorWorldArt.focusSpinDegrees(0.0F), DELTA);
        assertEquals(90.0F, FocalManipulatorWorldArt.focusSpinDegrees(90.0F), DELTA);
        assertEquals(0.0F, FocalManipulatorWorldArt.focusSpinDegrees(360.0F), DELTA,
                "a full 360-tick turn wraps to zero — the original's modulus");
        assertEquals(90.0F, FocalManipulatorWorldArt.focusSpinDegrees(450.0F), DELTA);
        assertEquals(280.0F, FocalManipulatorWorldArt.focusSpinDegrees(1000.0F), DELTA);
        assertEquals(359.5F, FocalManipulatorWorldArt.focusSpinDegrees(719.5F), DELTA);
    }

    // ------------------------------------------------------------------- bob

    @Test
    void theBobIsTheOriginalsSinFormula() {
        // :36 field_70290_d = MathHelper.func_76126_a(ticks / 14.0F) * 0.2F + 0.2F
        // (func_76126_a = MathHelper.sin); read as the height above the table top.
        assertEquals(0.2F, FocalManipulatorWorldArt.focusHoverHeight(0.0F), DELTA,
                "sin(0) = 0 -> the base 0.2");
        assertEquals(0.4F, FocalManipulatorWorldArt.focusHoverHeight((float) (14.0 * Math.PI / 2)), DELTA,
                "sin(pi/2) = 1 -> base + amplitude");
        assertEquals(0.2F, FocalManipulatorWorldArt.focusHoverHeight((float) (14.0 * Math.PI)), DELTA,
                "sin(pi) = 0 -> back to the base");
        assertEquals(0.0F, FocalManipulatorWorldArt.focusHoverHeight((float) (14.0 * 3 * Math.PI / 2)), DELTA,
                "sin(3pi/2) = -1 -> base - amplitude");
        // The period is 2*pi*14 ~ 87.96 ticks; the range is [0.0, 0.4].
        for (float ticks = 0.0F; ticks < 200.0F; ticks += 0.25F) {
            final float h = FocalManipulatorWorldArt.focusHoverHeight(ticks);
            assertTrue(h >= 0.0F && h <= 0.4F, "the bob stays inside [0.0, 0.4] at ticks=" + ticks);
        }
        assertEquals(FocalManipulatorWorldArt.focusHoverHeight(0.0F),
                FocalManipulatorWorldArt.focusHoverHeight((float) (2 * Math.PI * 14.0)), 1e-3F,
                "the period is 2*pi*14 ticks");
    }

    // ----------------------------------------------------------------- clock

    @Test
    void theFocusClockIsGameTimePlusPartialTick() {
        // :32 float ticks = Minecraft.getMinecraft().renderViewEntity.ticksExisted + par8
        // (the port substitutes the level's game time — the class javadoc).
        assertEquals(1234.5F, FocalManipulatorWorldArt.focusTicks(1234L, 0.5F), DELTA);
        assertEquals(0.25F, FocalManipulatorWorldArt.focusTicks(0L, 0.25F), DELTA);
    }

    // ---------------------------------------------------------------- table

    /**
     * The six table boxes ARE the baked element model: every from/to corner and
     * every face's uv rect re-derived from
     * {@code models/item/tilearcaneworkbench.json} (the original's
     * {@code ModelArcaneWorkbench} — top 16x8x16 + base 16x4x16 + four 4x4x4
     * corner legs, ModelArcaneWorkbench.java:14-53 — over the 128x64 sheet),
     * normalized by 16.
     */
    @Test
    void theTableBoxesAreTheBakedElementModel() throws IOException {
        final Path root = findRepoRoot();
        final Path json = root.resolve("src/main/resources/assets/thaumcraft/models/"
                + "item/tilearcaneworkbench.json");
        assumeTrue(Files.isRegularFile(json), "the baked workbench model must ship: " + json);
        final JsonObject model = JsonParser.parseString(Files.readString(json, StandardCharsets.UTF_8))
                .getAsJsonObject();
        final JsonArray elements = model.getAsJsonArray("elements");
        assertEquals(6, elements.size(), "the original's table is six boxes (top + base + 4 legs)");
        assertEquals(6, FocalManipulatorWorldArt.TABLE_BOXES.size());

        final List<FocalManipulatorWorldArt.TableBox> boxes = FocalManipulatorWorldArt.TABLE_BOXES;
        for (int i = 0; i < elements.size(); i++) {
            final JsonObject element = elements.get(i).getAsJsonObject();
            final String name = element.get("name").getAsString();
            final FocalManipulatorWorldArt.TableBox box = boxes.stream()
                    .filter(b -> b.name().equals(name))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("the art plan is missing the baked box " + name));
            assertVector("from", element.getAsJsonArray("from"), box.from());
            assertVector("to", element.getAsJsonArray("to"), box.to());
            final JsonObject faces = element.getAsJsonObject("faces");
            assertUv(name + " up", faces.getAsJsonObject("up"), box.uvUp());
            assertUv(name + " down", faces.getAsJsonObject("down"), box.uvDown());
            assertUv(name + " south", faces.getAsJsonObject("south"), box.uvSouth());
            assertUv(name + " north", faces.getAsJsonObject("north"), box.uvNorth());
            assertUv(name + " west", faces.getAsJsonObject("west"), box.uvWest());
            assertUv(name + " east", faces.getAsJsonObject("east"), box.uvEast());
        }
    }

    /** The corner: the JSON's 16-grid coordinate over 16 (block units). */
    private static void assertVector(final String what, final JsonArray json, final float[] actual) {
        assertEquals(3, json.size(), what + " is a 3-vector");
        for (int axis = 0; axis < 3; axis++) {
            assertEquals(json.get(axis).getAsFloat() / 16.0F, actual[axis], DELTA,
                    what + " axis " + axis);
        }
    }

    /** The face rect: the JSON's uv over 16 (the 1.21.1 16-grid convention). */
    private static void assertUv(final String what, final JsonObject face, final float[] actual) {
        final JsonArray uv = face.getAsJsonArray("uv");
        assertEquals(4, uv.size(), what + " is a 4-rect");
        for (int i = 0; i < 4; i++) {
            assertEquals(uv.get(i).getAsFloat() / 16.0F, actual[i], DELTA, what + " uv[" + i + "]");
        }
    }

    // --------------------------------------------------------------- texture

    @Test
    void theTableTextureIsTheOriginalsWandtableBindingAndIsPublished() throws IOException {
        // :26 UtilsFX.bindTexture("textures/models/wandtable.png") — the focal
        // device's own sheet, NOT the workbench's worktable (the two 128x64
        // sheets differ in the table-top pixels, measured 1090/8192 px).
        assertEquals("thaumcraft:textures/models/wandtable.png",
                FocalManipulatorWorldArt.WANDTABLE_TEXTURE.toString());
        final Path root = findRepoRoot();
        final Path mapping = root.resolve("docs/asset-mapping.csv");
        assumeTrue(Files.isRegularFile(mapping), "the asset mapping must ship: " + mapping);
        final String csv = Files.readString(mapping, StandardCharsets.UTF_8);
        assertTrue(csv.contains("textures/models/wandtable.png,textures/models/wandtable.png"),
                "the sheet must carry a published asset-mapping row (D-005) — row 1075, "
                        + "TileFocalManipulatorRenderer (block-entity), ARR-overlay");
    }

    static Path findRepoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isDirectory(dir.resolve("src/main/java"))) {
            dir = dir.getParent();
        }
        assumeTrue(dir != null, "no repo root found from the test working dir");
        return dir;
    }
}