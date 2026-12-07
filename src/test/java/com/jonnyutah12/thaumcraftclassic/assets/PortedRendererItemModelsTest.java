package com.jonnyutah12.thaumcraftclassic.assets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * t_3b8cd6dd (BD-17 follow-up): the two item models whose original draw was a
 * custom renderer ported over the original's own model textures —
 * {@code trunkspawner} and {@code tilearcaneworkbench}.
 *
 * <p><b>The originals.</b> {@code ItemTrunkSpawnerRenderer} (registered at
 * {@code ClientProxy.java:404}) drew the vanilla {@code ModelChest} over
 * {@code textures/models/trunk.png} ({@code ItemTrunkSpawnerRenderer.java:26,39});
 * the vanilla chest boxes are copied box-for-box by TC's own
 * {@code ModelTrunk.java:15-33} — lid 14x5x14 at texture (0,0) with rotation
 * point (1,7,15), body 14x10x14 at texture (0,19) with rotation point (1,6,1),
 * knob 2x4x1 at texture (0,0) with rotation point (8,7,15), texture 64x64 — and
 * match the 1.12.2 MCP {@code ModelChest} verbatim. {@code TileArcaneWorkbenchRenderer}
 * (a TER, {@code TileArcaneWorkbenchRenderer.java:23,27}) drew
 * {@code ModelArcaneWorkbench} over {@code textures/models/worktable.png}: top
 * 16x8x16 at texture (0,0) rotation point (-8,0,-8), base 16x4x16 at texture
 * (0,32) rotation point (-8,12,-8), four legs 4x4x4 at texture (72,0)
 * ({@code ModelArcaneWorkbench.java:14-53}), texture 128x64.</p>
 *
 * <p><b>The port (D-025).</b> Both renderers drew STATIC geometry — no per-frame
 * or tile-data-driven pixels — so the port bakes that geometry as element models
 * over the published model textures instead of registering a client item renderer
 * (the port ships no {@code IClientItemRenderer} registration, and D-018's
 * per-meta mechanism is model-based, so a renderer route would be the odd one
 * out). Model space in 1.7.10 is +Y-down ({@code ModelBiped}'s head sits at
 * y[-8..0] and renders upright); the item space is +Y-up, so the chest boxes
 * convert as {@code item_y = 16 - model_y}: body y[0..10], lid y[9..14] (the
 * original's 1-unit rim overlap kept), knob y[7..11] on the north face; the
 * table converts through the TER's own placement (translate y+1.0, rotate 180
 * about X): top slab y[8..16], legs y[4..8], base shelf y[0..4].</p>
 *
 * <p><b>The bake trap this test also pins.</b> A model rooted at
 * {@code minecraft:item/generated} is re-baked by 1.21.1's
 * {@code ItemModelGenerator.generateBlockModel} (reached because
 * {@code ModelBakery.loadBlockModel} maps {@code builtin/generated} to
 * GENERATION_MARKER and the bake routes root==GENERATION_MARKER through the
 * generator), which rebuilds the element list from layer0..layer4 ONLY —
 * declared {@code elements} are dropped and a model with no layer0 renders
 * nothing. The parent is therefore {@code minecraft:block/block} (the vanilla
 * element-model root, measured in the 1.21.1 client jar: it carries the
 * gui_light + display transforms and no textures of its own).</p>
 *
 * <p><b>The UVs.</b> Every rectangle is the 1.7.10 {@code ModelBox} unwrap of
 * the original box (MCP-decompiled constructor: quads i[0]=east
 * (tx+d+w, ty+d, d, h), i[1]=west (tx, ty+d, d, h), i[2]=y_min (tx+d, ty, w,
 * d), i[3]=y_max (tx+d+w, ty, w, d) v-flipped, i[4]=north (tx+d, ty+d, w, h),
 * i[5]=south (tx+d+w+d, ty+d, w, h)), expressed in the 1.21.1 uv convention —
 * texture pixels on the 16-grid (measured: {@code models/block/button_pressed.json}
 * in the 1.21.1 client jar maps its 5..11 x 6..10 top face to uv [5,6,11,10] on
 * the 16x16 stone texture). trunk.png is 64x64 (u=v=px/4), worktable.png is
 * 128x64 (u=px/8, v=px/4). The side-row face order is west|north|east|south;
 * both textures are symmetric under re-ordering of the side row (worktable:
 * verified repeating wood/felt pattern; trunk: the lid's metal bands land on
 * west+east exactly where the unwrap puts them — px x=0 and x=40 of the
 * y[14..19] side row), so the mapping is visually pinned, not assumed.</p>
 */
class PortedRendererItemModelsTest {

    private static final String NAMESPACE = "thaumcraft";

    /** The two ported models: file path, sprite reference, element name -> box. */
    private record Case(String path, String textureKey, String sprite, List<Box> boxes) {
    }

    /** An element box in item space: name, from[x,y,z], to[x,y,z]. */
    private record Box(String name, float[] from, float[] to) {
    }

    private static final List<Box> TRUNK_BOXES = List.of(
            // body 14x10x14: ModelTrunk chestBelow addBox(0,0,0,14,10,14) rotPoint(1,6,1), ModelTrunk.java:29-33
            new Box("body", new float[] {1, 0, 1}, new float[] {15, 10, 15}),
            // lid 14x5x14: chestLid addBox(0,-5,-14,14,5,14) rotPoint(1,7,15), ModelTrunk.java:20-23;
            // the lid's bottom sits 1 unit into the body's top — the original's rim overlap, kept
            new Box("lid", new float[] {1, 9, 1}, new float[] {15, 14, 15}),
            // knob 2x4x1: chestKnob addBox(-1,-2,-15,2,4,1) rotPoint(8,7,15), ModelTrunk.java:24-28;
            // north face of the chest (the model's z[0..1] side, opposite the lid hinge at z=15)
            new Box("knob", new float[] {7, 7, 0}, new float[] {9, 11, 1}));

    private static final List<Box> WORKBENCH_BOXES = List.of(
            // top 16x8x16: ModelArcaneWorkbench.Top addBox(0,0,0,16,8,16) rotPoint(-8,0,-8), :17-22
            new Box("top", new float[] {0, 8, 0}, new float[] {16, 16, 16}),
            // base 16x4x16: Base addBox(0,0,0,16,4,16) rotPoint(-8,12,-8), :23-28
            new Box("base", new float[] {0, 0, 0}, new float[] {16, 4, 16}),
            // legs 4x4x4 at texture (72,0), :29-52 — corner positions through the TER's
            // translate(x+0.5, y+1.0, z+0.5) + 180-about-X placement: item = (model+8, 16-model_y, 8-model_z)
            new Box("leg1", new float[] {11, 4, 11}, new float[] {15, 8, 15}),
            new Box("leg2", new float[] {1, 4, 1}, new float[] {5, 8, 5}),
            new Box("leg3", new float[] {11, 4, 1}, new float[] {15, 8, 5}),
            new Box("leg4", new float[] {1, 4, 11}, new float[] {5, 8, 15}));

    private static final Case TRUNK_SPAWNER =
            new Case("trunkspawner", "trunk", "thaumcraft:models/trunk", TRUNK_BOXES);
    private static final Case ARCANE_WORKBENCH =
            new Case("tilearcaneworkbench", "worktable", "thaumcraft:models/worktable", WORKBENCH_BOXES);

    // ------------------------------------------------------------------ probes

    /**
     * Each ported model is the original renderer's geometry: the exact element
     * boxes above, every face on the original's own model texture, and the
     * element-model parent ({@code minecraft:block/block}) — never
     * {@code minecraft:item/generated}, whose bake route drops elements.
     */
    @Test
    void everyPortedRendererModelCarriesTheOriginalsGeometry() {
        for (final Case c : List.of(TRUNK_SPAWNER, ARCANE_WORKBENCH)) {
            final JsonObject model = model(c.path());
            final String parent = model.has("parent") ? model.get("parent").getAsString() : "<none>";
            assertEquals("minecraft:block/block", parent,
                    c.path() + " must parent minecraft:block/block: a model rooted at "
                            + "minecraft:item/generated is re-baked by ItemModelGenerator, which "
                            + "rebuilds elements from layer0..layer4 ONLY and drops declared elements "
                            + "(ModelBakery.loadBlockModel maps builtin/generated to GENERATION_MARKER; "
                            + "measured in the 1.21.1 decompiled sources)");

            final JsonArray elements = model.has("elements") ? model.getAsJsonArray("elements") : null;
            assertNotNull(elements, c.path() + " declares no elements — the ported renderer geometry is missing");
            assertEquals(c.boxes().size(), elements.size(),
                    c.path() + " element count: the original renderer drew " + c.boxes().size()
                            + " boxes, the model carries " + elements.size());

            for (final Box box : c.boxes()) {
                final JsonObject element = elementByName(elements, box.name(), c.path());
                assertArrayEquals(box.from(), floats(element, "from"),
                        c.path() + "/" + box.name() + " from[]: the original box position "
                                + "(cited per box in the test javadoc)");
                assertArrayEquals(box.to(), floats(element, "to"),
                        c.path() + "/" + box.name() + " to[]: the original box extent");
                final JsonObject faces = element.has("faces") ? element.getAsJsonObject("faces") : null;
                assertNotNull(faces, c.path() + "/" + box.name() + " declares no faces");
                for (final String dir : List.of("north", "east", "south", "west", "up", "down")) {
                    assertTrue(faces.has(dir), c.path() + "/" + box.name() + " is missing the " + dir + " face");
                    final JsonObject face = faces.getAsJsonObject(dir);
                    assertTrue(face.has("uv"), c.path() + "/" + box.name() + "/" + dir + " has no uv");
                    assertEquals("#" + c.textureKey(), face.get("texture").getAsString(),
                            c.path() + "/" + box.name() + "/" + dir + " must draw the original's model texture");
                }
            }
            // the sprite itself: the original's own model texture, published row (asset-mapping.csv)
            final JsonObject textures = model.has("textures") ? model.getAsJsonObject("textures") : null;
            assertNotNull(textures, c.path() + " declares no textures");
            assertEquals(c.sprite(), textures.get(c.textureKey()).getAsString(),
                    c.path() + " sprite: the original renderer bound " + c.sprite().substring(NAMESPACE.length() + 1)
                            + ".png (cited per renderer in the test javadoc)");
            assertEquals(c.sprite(), textures.get("particle").getAsString(),
                    c.path() + " particle sprite: the item's particle must be the same original art");
        }
    }

    /**
     * The UV rectangles follow the 1.7.10 {@code ModelBox} unwrap on the
     * original texture sizes (trunk.png 64x64 -> u=v=px/4; worktable.png
     * 128x64 -> u=px/8, v=px/4), in the 1.21.1 uv convention (texture pixels on
     * the 16-grid). These pins span both textures' scale factors, both unwrap
     * rows (top strip + side strip) and the knob's asymmetric box — a wrong
     * scale factor, a swapped strip or a mis-assigned side face reddens by name.
     */
    @Test
    void uvRectsFollowTheModelBoxUnwrapOfTheOriginalTextures() {
        // trunk.png (64x64): lid up = px (14,0)-(28,14) -> [3.5, 0, 7, 3.5]
        assertEquals("[3.5, 0.0, 7.0, 3.5]",
                uv("trunkspawner", "lid", "up"),
                "trunkspawner/lid/up: the ModelChest lid's top face unwrap (ModelTrunk.java:20) on trunk.png");
        // body north = px (14,33)-(28,43) -> [3.5, 8.25, 7, 10.75]
        assertEquals("[3.5, 8.25, 7.0, 10.75]",
                uv("trunkspawner", "body", "north"),
                "trunkspawner/body/north: the chest body's front face unwrap (the metal-banded side)");
        // knob north = px (1,1)-(3,5) -> [0.25, 0.25, 0.75, 1.25]; knob south = px (4,1)-(6,5)
        assertEquals("[0.25, 0.25, 0.75, 1.25]",
                uv("trunkspawner", "knob", "north"),
                "trunkspawner/knob/north: the 2x4x1 knob's front face unwrap on trunk.png");
        assertEquals("[1.0, 0.25, 1.5, 1.25]",
                uv("trunkspawner", "knob", "south"),
                "trunkspawner/knob/south: the knob's back face (w=2 strip, the asymmetric-box pin)");
        // worktable.png (128x64): top up = px (16,0)-(32,16) -> [2, 0, 4, 4] (the green felt surface)
        assertEquals("[2.0, 0.0, 4.0, 4.0]",
                uv("tilearcaneworkbench", "top", "up"),
                "tilearcaneworkbench/top/up: the tabletop's felt surface unwrap (ModelArcaneWorkbench.java:17-22)");
        // top south = px (48,16)-(64,24) -> [6, 4, 8, 6]
        assertEquals("[6.0, 4.0, 8.0, 6.0]",
                uv("tilearcaneworkbench", "top", "south"),
                "tilearcaneworkbench/top/south: the last side-strip rectangle (tx+d+w+d) — side-order pin");
        // base up = px (16,32)-(32,48) -> [2, 8, 4, 12]
        assertEquals("[2.0, 8.0, 4.0, 12.0]",
                uv("tilearcaneworkbench", "base", "up"),
                "tilearcaneworkbench/base/up: the lower shelf unwrap at texture (0,32) (ModelArcaneWorkbench.java:23-28)");
        // leg up = px (76,0)-(80,4) -> [9.5, 0, 10, 1]; leg south = px (84,4)-(88,8) -> [10.5, 1, 11, 2]
        assertEquals("[9.5, 0.0, 10.0, 1.0]",
                uv("tilearcaneworkbench", "leg1", "up"),
                "tilearcaneworkbench/leg1/up: the leg unwrap at texture (72,0) (ModelArcaneWorkbench.java:29-52)");
        assertEquals("[10.5, 1.0, 11.0, 2.0]",
                uv("tilearcaneworkbench", "leg4", "south"),
                "tilearcaneworkbench/leg4/south: the leg side-strip far rectangle");
    }

    /**
     * The blocker check of the card, as a gate: every sprite the ported models
     * name is a PUBLISHED {@code new_asset} row of {@code docs/asset-mapping.csv}
     * (D-004: textures are overlay-only, no new PNG ships; the ledger row is the
     * published-path contract). trunk.png and worktable.png are the rows this
     * card's blocker check verified before any code was written.
     */
    @Test
    void everyPortedSpriteIsAPublishedLedgerRow() throws IOException {
        final Set<String> declared = declaredAssets();
        final List<String> misses = new ArrayList<>();
        for (final Case c : List.of(TRUNK_SPAWNER, ARCANE_WORKBENCH)) {
            final String target = "textures/" + c.sprite().substring(NAMESPACE.length() + 1) + ".png";
            if (!declared.contains(target)) {
                misses.add(c.path() + " -> " + c.sprite() + ": " + target
                        + " is not a new_asset row of docs/asset-mapping.csv (D-004 publishes the "
                        + "original texture through the overlay only; an unpublished sprite renders magenta)");
            }
        }
        assertEquals(List.of(), misses,
                "the ported renderer models name sprites the overlay does not publish");
    }

    // ------------------------------------------------------------------ helpers

    private static String uv(final String path, final String elementName, final String dir) {
        final JsonObject model = model(path);
        final JsonObject element = elementByName(model.getAsJsonArray("elements"), elementName, path);
        final JsonObject face = element.getAsJsonObject("faces").getAsJsonObject(dir);
        final JsonArray uv = face.getAsJsonArray("uv");
        assertNotNull(uv, path + "/" + elementName + "/" + dir + " has no uv array");
        assertEquals(4, uv.size(), path + "/" + elementName + "/" + dir + " uv must have 4 components");
        final StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < uv.size(); i++) {
            sb.append(i > 0 ? ", " : "").append(uv.get(i).getAsFloat());
        }
        return sb.append("]").toString();
    }

    private static JsonObject elementByName(final JsonArray elements, final String name, final String path) {
        assertNotNull(elements, path + " declares no elements");
        for (final var el : elements) {
            final JsonObject o = el.getAsJsonObject();
            if (o.has("name") && name.equals(o.get("name").getAsString())) {
                return o;
            }
        }
        throw new AssertionError(path + " has no element named \"" + name + "\" — the ported renderer's "
                + "boxes are named after the original model's parts (cited in the test javadoc); found: "
                + names(elements));
    }

    private static String names(final JsonArray elements) {
        final List<String> out = new ArrayList<>();
        for (final var el : elements) {
            final JsonObject o = el.getAsJsonObject();
            out.add(o.has("name") ? o.get("name").getAsString() : "<unnamed>");
        }
        return out.toString();
    }

    private static float[] floats(final JsonObject element, final String key) {
        final JsonArray arr = element.has(key) ? element.getAsJsonArray(key) : null;
        assertNotNull(arr, "element is missing \"" + key + "\"");
        assertEquals(3, arr.size(), "\"" + key + "\" must have 3 components");
        final float[] out = new float[3];
        for (int i = 0; i < 3; i++) {
            out[i] = arr.get(i).getAsFloat();
        }
        return out;
    }

    private static JsonObject model(final String path) {
        final Path file = modelRoot().resolve(path + ".json");
        assertTrue(Files.isRegularFile(file), "the client looks for models/item/" + path
                + ".json for the registered id thaumcraft:" + path + "; " + file + " is not shipped");
        try {
            final var parsed = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            assertTrue(parsed.isJsonObject(), file + " does not parse to a JSON object");
            return parsed.getAsJsonObject();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static Path modelRoot() {
        final String dir = System.getProperty("tc.modAssetsDir", "src/main/resources/assets");
        return Path.of(dir).resolve(NAMESPACE).resolve("models").resolve("item");
    }

    /** The {@code new_asset} targets the ledger declares (the same set gate 4 of check_asset_paths.py accepts). */
    private static Set<String> declaredAssets() throws IOException {
        final String path = System.getProperty("tc.assetMappingFile", "");
        final Path file = Path.of(path.isEmpty() ? "docs/asset-mapping.csv" : path);
        assertTrue(Files.isRegularFile(file), file
                + " is missing - the path is the tc.assetMappingFile system property, wired by the test "
                + "task in build.gradle");
        final List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        final String[] columns = lines.get(0).split(",", -1);
        final int newAsset = List.of(columns).indexOf("new_asset");
        assertTrue(newAsset >= 0, "asset-mapping has no new_asset column: " + List.of(columns));
        final Set<String> declared = new HashSet<>();
        lines.stream()
                .skip(1)
                .filter(l -> !l.isBlank() && !l.startsWith("#"))
                .map(l -> l.split(",", -1))
                .filter(c -> c.length > newAsset)
                .map(c -> c[newAsset].trim())
                .filter(v -> !v.isEmpty())
                .forEach(declared::add);
        assertFalse(declared.isEmpty(), "the ledger declares no new_asset targets in " + file);
        return declared;
    }
}