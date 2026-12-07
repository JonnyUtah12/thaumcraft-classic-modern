package com.jonnyutah12.thaumcraftclassic.items;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The unit half of the dynamic-appearance contract (t_acdb5314). The
 * stack-derived behavior — the variant mirror per state, the resolved model
 * selection, the tint resolvers against the original's literals — is proven on
 * the game-test server by {@code DynamicItemAppearanceGameTest}, where the
 * mod's registries and data components resolve; this JVM has neither (the
 * lane's rule, spelled out in {@code RuneSpriteCellParityTest}: a MOD
 * registry object "cannot run in this JVM — Bootstrap.registerBootstraps()
 * alone is not enough"). What is unit-testable is pinned here:
 *
 * <ul>
 *   <li>the fill-bucket math — the original's continuous
 *       {@code amount / maxAmount} level ({@code TileJarRenderer.renderLiquid:110})
 *       quantized to quarters, at every bucket boundary;</li>
 *   <li>the model contract — the jar base's overrides use the object-form
 *       predicate the 1.21.1 loader requires ({@code ItemOverride.Deserializer}:
 *       {@code GsonHelper.getAsJsonObject(json, "predicate")}; a flat
 *       {@code "predicate": "custom_model_data", "value": N} throws at load),
 *       cover exactly the variant keys the mirror writes, and point at models
 *       that exist;</li>
 *   <li>tintindex placement — the liquid faces of every filled jar variant and
 *       the reading thaumometer's screen faces carry the tint layer, the idle
 *       thaumometer's screen does not;</li>
 *   <li>publication — every {@code thaumcraft:} sprite these models name is a
 *       published row of {@code docs/asset-mapping.csv} (D-004/D-005: no new
 *       PNGs, overlay-only textures).</li>
 * </ul>
 */
class DynamicItemAppearanceTest {

    private static final String ASSET_ROOT = "/assets/thaumcraft/";

    // ------------------------------------------------------- the fill buckets

    /**
     * The original's level is continuous ({@code amount / 64 * 0.625}); the
     * port quantizes it to quarters of capacity. Every boundary of the
     * quarter-of-16 grid, plus the clamp and the empty case.
     */
    @Test
    void theFillBucketQuantizesTheOriginalsContinuousLevelAtEveryBoundary() {
        assertEquals(0, ItemJarFilledAppearance.bucketOf(0), "empty carries no liquid (the original's level-0 box)");
        assertEquals(0, ItemJarFilledAppearance.bucketOf(-5), "a negative amount is empty, not bucket 4");
        assertEquals(1, ItemJarFilledAppearance.bucketOf(1), "the first drop of essentia is bucket 1");
        assertEquals(1, ItemJarFilledAppearance.bucketOf(16), "16 is exactly one quarter — bucket 1");
        assertEquals(2, ItemJarFilledAppearance.bucketOf(17), "17 spills into the second quarter");
        assertEquals(2, ItemJarFilledAppearance.bucketOf(32), "32 is exactly two quarters — bucket 2");
        assertEquals(3, ItemJarFilledAppearance.bucketOf(33), "33 spills into the third quarter");
        assertEquals(3, ItemJarFilledAppearance.bucketOf(48), "48 is exactly three quarters — bucket 3");
        assertEquals(4, ItemJarFilledAppearance.bucketOf(49), "49 spills into the last quarter");
        assertEquals(4, ItemJarFilledAppearance.bucketOf(64), "a full jar is bucket 4 — the original's 0.625-block top");
        assertEquals(4, ItemJarFilledAppearance.bucketOf(65), "over-capacity clamps to the last bucket");
        assertEquals(ItemJarFilledAppearance.FILL_BUCKETS, ItemJarFilledAppearance.bucketOf(ItemJarFilledAppearance.MAX_AMOUNT),
                "the capacity constant and the bucket span agree");
    }

    // ------------------------------------------------------- the model contract

    /**
     * The jar base carries one override per variant key the mirror writes —
     * warded 0..4 and void 8..12 — each with the object-form predicate the
     * 1.21.1 loader requires, each pointing at a model that exists. A flat
     * predicate (the prior art's form) is rejected here because it throws in
     * the real client's deserializer.
     */
    @Test
    void theJarBaseOverridesUseTheObjectFormPredicateAndCoverEveryVariantKey() {
        final JsonObject base = model("models/item/blockjarfilleditem.json");
        assertTrue(base.has("overrides") && base.get("overrides").isJsonArray(),
                "the jar base must carry an overrides array");
        final Set<Integer> keys = new TreeSet<>();
        for (final JsonElement entry : base.getAsJsonArray("overrides")) {
            final JsonObject override = entry.getAsJsonObject();
            final JsonElement predicate = override.get("predicate");
            assertTrue(predicate != null && predicate.isJsonObject(),
                    "override predicate must be a JSON object (ItemOverride.Deserializer reads it with "
                            + "GsonHelper.getAsJsonObject); a flat predicate throws at load: " + override);
            final JsonElement cmd = predicate.getAsJsonObject().get("custom_model_data");
            assertTrue(cmd != null && cmd.isJsonPrimitive() && cmd.getAsJsonPrimitive().isNumber(),
                    "override predicate must carry an integer custom_model_data: " + override);
            final int key = cmd.getAsInt();
            assertTrue(keys.add(key), "duplicate override for variant key " + key);
            final JsonElement target = override.get("model");
            assertNotNull(target, "override without a model target: " + override);
            assertTrue(target.getAsString().startsWith("thaumcraft:itemmeta/blockjarfilleditem_"),
                    "override target must be one of the jar's variant models: " + target.getAsString());
            assertTrue(modelExists("models/" + target.getAsString().substring("thaumcraft:".length()) + ".json"),
                    "override target model is missing from the tree: " + target.getAsString());
        }
        final Set<Integer> expected = new TreeSet<>();
        for (int cmd = 0; cmd <= 4; cmd++) {
            expected.add(cmd);
        }
        for (int cmd = 8; cmd <= 12; cmd++) {
            expected.add(cmd);
        }
        assertEquals(expected, keys,
                "the jar base must override exactly the variant keys the mirror writes (warded 0..4, void 8..12)");
    }

    /**
     * Every filled jar variant carries its liquid on the tint layer, and the
     * empty variants carry no liquid element at all (the original's level-0
     * box draws nothing). The void variants use the void glass, the warded the
     * warded glass — the original's metadata split.
     */
    @Test
    void everyJarVariantCarriesItsLiquidOnTheTintLayerAndTheRightGlass() {
        for (int cmd = 0; cmd <= 12; cmd++) {
            if (cmd >= 5 && cmd <= 7) {
                continue; // the mirror never writes 5..7
            }
            final boolean voidJar = cmd >= 8;
            final int bucket = voidJar ? cmd - 8 : cmd;
            final JsonObject variant = model("models/itemmeta/blockjarfilleditem_" + cmd + ".json");
            final JsonObject textures = variant.getAsJsonObject("textures");
            assertEquals(voidJar ? "thaumcraft:block/jar_top_void" : "thaumcraft:block/jar_top",
                    textures.get("top").getAsString(), "variant " + cmd + " glass");
            assertEquals(voidJar ? "thaumcraft:block/jar_side_void" : "thaumcraft:block/jar_side",
                    textures.get("side").getAsString(), "variant " + cmd + " glass");

            final List<JsonObject> liquidElements = liquidElements(variant);
            if (bucket == 0) {
                assertTrue(liquidElements.isEmpty(),
                        "the empty variant " + cmd + " must carry no liquid element (the original's level-0 box)");
            } else {
                assertEquals(1, liquidElements.size(), "variant " + cmd + " must carry exactly one liquid element");
                final JsonObject liquid = liquidElements.get(0);
                for (final JsonElement face : liquid.getAsJsonObject("faces").asMap().values()) {
                    final JsonObject faceObj = face.getAsJsonObject();
                    assertEquals("#liquid", faceObj.get("texture").getAsString(),
                            "variant " + cmd + " liquid face must reference #liquid");
                    assertTrue(faceObj.has("tintindex")
                                    && faceObj.get("tintindex").getAsInt() == ItemJarFilledAppearance.TINT_LAYER,
                            "variant " + cmd + " liquid face must carry tintindex "
                                    + ItemJarFilledAppearance.TINT_LAYER + " so the aspect tint lands on it");
                }
                // The bucket's height: the original's full-jar top is 11px at amount 64.
                final double expectedTop = 1.0 + 2.5 * bucket;
                final double toY = liquid.getAsJsonArray("to").get(1).getAsDouble();
                assertEquals(expectedTop, toY, 0.001,
                        "variant " + cmd + " liquid top must be the bucket's height (the original's level formula)");
            }
        }
    }

    /**
     * The thaumometer base overrides the reading variant on key 1, the idle
     * model's screen carries no tintindex (it draws the published screen), and
     * the reading variant's screen carries the tint layer.
     */
    @Test
    void theThaumometerOverridesSelectTheReadingVariantAndTintOnlyItsScreen() {
        final JsonObject base = model("models/item/itemthaumometer.json");
        assertTrue(base.has("overrides") && base.get("overrides").isJsonArray(),
                "the thaumometer base must carry an overrides array");
        boolean foundReadingOverride = false;
        for (final JsonElement entry : base.getAsJsonArray("overrides")) {
            final JsonObject override = entry.getAsJsonObject();
            final JsonElement predicate = override.get("predicate");
            assertTrue(predicate != null && predicate.isJsonObject(),
                    "override predicate must be the object form: " + override);
            final JsonElement cmd = predicate.getAsJsonObject().get("custom_model_data");
            assertNotNull(cmd, "override must key on custom_model_data: " + override);
            if (cmd.getAsInt() == ItemThaumometerAppearance.VARIANT_READING) {
                foundReadingOverride = true;
                assertEquals("thaumcraft:itemmeta/itemthaumometer_reading", override.get("model").getAsString(),
                        "the reading variant key must select the reading model");
            }
        }
        assertTrue(foundReadingOverride, "the thaumometer base must override the reading variant key");

        assertFalse(screenCarriesTint(base, ItemThaumometerAppearance.TINT_LAYER),
                "the idle thaumometer's screen must NOT carry a tintindex — it draws the published screen");
        final JsonObject reading = model("models/itemmeta/itemthaumometer_reading.json");
        assertTrue(screenCarriesTint(reading, ItemThaumometerAppearance.TINT_LAYER),
                "the reading thaumometer's screen must carry tintindex "
                        + ItemThaumometerAppearance.TINT_LAYER + " so the reading tint lands on the display");
    }

    // ------------------------------------------------------------- publication

    /**
     * Every {@code thaumcraft:} sprite these models name is a published row of
     * {@code docs/asset-mapping.csv} — D-004/D-005: no new PNGs in the
     * committed tree, every sprite an overlay-published path. The expected set
     * is read from the CSV (wired via {@code tc.repoRootDir}), never hardcoded.
     */
    @Test
    void everySpriteTheDynamicModelsNameIsAPublishedRow() throws IOException {
        final Set<String> published = publishedTextureTargets();
        assertFalse(published.isEmpty(), "the asset-mapping CSV published no textures — the check can never pass");

        final List<String> referenced = new ArrayList<>();
        for (final String path : List.of(
                "models/item/blockjarfilleditem.json",
                "models/item/itemthaumometer.json",
                "models/itemmeta/blockjarfilleditem_0.json", "models/itemmeta/blockjarfilleditem_1.json",
                "models/itemmeta/blockjarfilleditem_2.json", "models/itemmeta/blockjarfilleditem_3.json",
                "models/itemmeta/blockjarfilleditem_4.json", "models/itemmeta/blockjarfilleditem_8.json",
                "models/itemmeta/blockjarfilleditem_9.json", "models/itemmeta/blockjarfilleditem_10.json",
                "models/itemmeta/blockjarfilleditem_11.json", "models/itemmeta/blockjarfilleditem_12.json",
                "models/itemmeta/itemthaumometer_reading.json")) {
            collectThaumcraftSprites(model(path), referenced);
        }
        assertFalse(referenced.isEmpty(), "the dynamic models reference no thaumcraft sprites — the check is hollow");

        final List<String> unpublished = new ArrayList<>();
        for (final String sprite : referenced) {
            // "thaumcraft:block/jar_side" -> "textures/block/jar_side.png"
            final String texturePath = "textures/" + sprite.substring("thaumcraft:".length()) + ".png";
            if (!published.contains(texturePath)) {
                unpublished.add(sprite + " (-> " + texturePath + ")");
            }
        }
        assertTrue(unpublished.isEmpty(),
                "these sprites are not published rows of docs/asset-mapping.csv (D-004: no new PNGs): " + unpublished);
    }

    // ------------------------------------------------------------------ helpers

    private static List<JsonObject> liquidElements(final JsonObject model) {
        final List<JsonObject> out = new ArrayList<>();
        if (!model.has("elements")) {
            return out;
        }
        for (final JsonElement element : model.getAsJsonArray("elements")) {
            final JsonObject obj = element.getAsJsonObject();
            if (obj.has("faces")) {
                for (final JsonElement face : obj.getAsJsonObject("faces").asMap().values()) {
                    final JsonObject faceObj = face.getAsJsonObject();
                    if (faceObj.has("texture") && "#liquid".equals(faceObj.get("texture").getAsString())) {
                        out.add(obj);
                        break;
                    }
                }
            }
        }
        return out;
    }

    private static boolean screenCarriesTint(final JsonObject model, final int tintLayer) {
        if (!model.has("elements")) {
            return false;
        }
        for (final JsonElement element : model.getAsJsonArray("elements")) {
            final JsonObject obj = element.getAsJsonObject();
            if (!obj.has("faces")) {
                continue;
            }
            boolean isScreen = false;
            boolean allTinted = true;
            for (final JsonElement face : obj.getAsJsonObject("faces").asMap().values()) {
                final JsonObject faceObj = face.getAsJsonObject();
                if (faceObj.has("texture") && "#screen".equals(faceObj.get("texture").getAsString())) {
                    isScreen = true;
                    if (!faceObj.has("tintindex") || faceObj.get("tintindex").getAsInt() != tintLayer) {
                        allTinted = false;
                    }
                }
            }
            if (isScreen) {
                return allTinted;
            }
        }
        return false;
    }

    private static void collectThaumcraftSprites(final JsonObject model, final List<String> out) {
        if (model.has("textures")) {
            for (final JsonElement value : model.getAsJsonObject("textures").asMap().values()) {
                if (value.isJsonPrimitive()) {
                    final String ref = value.getAsString();
                    if (!ref.startsWith("#") && ref.startsWith("thaumcraft:")) {
                        out.add(ref);
                    }
                }
            }
        }
    }

    private static Set<String> publishedTextureTargets() throws IOException {
        final String root = System.getProperty("tc.repoRootDir", "");
        assertFalse(root.isEmpty(), "tc.repoRootDir is not set — the test task must wire it");
        final Path csv = Path.of(root, "docs", "asset-mapping.csv");
        assertTrue(Files.isRegularFile(csv), "docs/asset-mapping.csv is missing at " + csv);
        final Set<String> published = new LinkedHashSet<>();
        try (BufferedReader reader = Files.newBufferedReader(csv, StandardCharsets.UTF_8)) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (first) {
                    first = false; // header: original_asset,new_asset,used_by,redistribution,notes
                    continue;
                }
                final String[] cells = splitCsv(line);
                if (cells.length >= 2) {
                    final String target = cells[1].trim();
                    if (target.startsWith("textures/")) {
                        published.add(target);
                    }
                }
            }
        }
        return published;
    }

    /** Minimal CSV split honouring quoted cells (the notes column carries commas). */
    private static String[] splitCsv(final String line) {
        final List<String> cells = new ArrayList<>();
        final StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            final char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                cells.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        cells.add(current.toString());
        return cells.toArray(new String[0]);
    }

    private static JsonObject model(final String path) {
        try (InputStream in = DynamicItemAppearanceTest.class.getResourceAsStream(ASSET_ROOT + path)) {
            assertNotNull(in, path + " is not on the test classpath");
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean modelExists(final String path) {
        return DynamicItemAppearanceTest.class.getResourceAsStream(ASSET_ROOT + path) != null;
    }
}