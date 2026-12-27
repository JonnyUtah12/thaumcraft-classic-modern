package com.jonnyutah12.thaumcraftclassic.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * TC-M7-01-r8 (t_c30969c2): source probes pinning the warded-glass glyph loader
 * wiring — the MOD-bus/Dist.CLIENT registration, the loader model JSON naming all
 * 47 published glyph frames, the untouched blockstate pairing, and the baked model
 * reading its rules from the pure plan (not re-deriving them).
 */
class WardedGlassGlyphModelTest {

    private static Path repoRoot() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isDirectory(p.resolve("src/main/java"))) {
            p = p.getParent();
        }
        return p;
    }

    private static String source(final String relative) throws Exception {
        return Files.readString(repoRoot()
                .resolve("src/main/java/com/jonnyutah12/thaumcraftclassic").resolve(relative));
    }

    private static String resource(final String relative) throws Exception {
        return Files.readString(repoRoot().resolve("src/main/resources/assets/thaumcraft").resolve(relative));
    }

    @Test
    void loaderRegistrationIsModBusClientDist() throws Exception {
        final String reg = source("client/model/CosmeticVarietyModelRegistration.java");
        assertTrue(reg.contains("bus = EventBusSubscriber.Bus.MOD"),
                "RegisterGeometryLoaders is an IModBusEvent — the bus attribute must be explicit");
        assertTrue(reg.contains("value = Dist.CLIENT"), "geometry loaders are client classes");
        assertTrue(reg.contains("ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, \"warded_glass\")"),
                "the loader must register under the name the model JSON uses");
    }

    @Test
    void theBlockModelNamesAllFortySevenGlyphFrames() throws Exception {
        final JsonObject model = JsonParser.parseString(
                resource("models/block/blockcosmeticopaque_v2.json")).getAsJsonObject();
        assertEquals("thaumcraft:warded_glass", model.get("loader").getAsString());
        final JsonObject textures = model.getAsJsonObject("textures");
        assertEquals(47, textures.size(), "one texture key per glyph frame");
        for (int i = 1; i <= 47; i++) {
            assertEquals("thaumcraft:block/warded_glass_" + i,
                    textures.get("glyph" + i).getAsString(), "glyph" + i + " names its published sprite");
        }
    }

    @Test
    void theBlockstatePairingIsUntouched() throws Exception {
        assertTrue(resource("blockstates/blockcosmeticopaque.json")
                        .contains("\"thaumcraft:block/blockcosmeticopaque_v2\""),
                "variant 2 keeps naming blockcosmeticopaque_v2 — the loader replaced the file, not the pairing");
    }

    @Test
    void theBakedModelReadsItsRulesFromThePlan() throws Exception {
        final String model = source("client/model/WardedGlassGlyphModel.java");
        assertTrue(model.contains("WardedGlassWorldArt.glyphIndex"),
                "the mask->frame fold must come from the transcribed table");
        assertTrue(model.contains("WardedGlassWorldArt.faceMask"),
                "the mask layout must come from the plan, not a re-derivation");
        assertTrue(model.contains("WardedGlassWorldArt.faceVisible"),
                "the cull rule must come from the plan");
        assertTrue(model.contains("RenderType.translucent()"),
                "the original drew in the alpha pass (getRenderBlockPass 1) — the loader owns its render type");
        assertTrue(model.contains("ModelProperty<Context> CONTEXT"),
                "the world and cell arrive through the section compiler's getModelData channel");
    }
}
