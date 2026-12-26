package com.jonnyutah12.thaumcraftclassic.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * TC-M7-01-r7d (t_8e43612a): source probes pinning the taint-fibres geometry
 * wiring — the MOD-bus/Dist.CLIENT loader registration, the five loader model
 * JSONs and their blockstate pairing, and the neighbour/overlay rules the
 * baked model must keep reading from the right seams.
 */
class TaintFibresModelTest {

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
        final String reg = source("client/model/TaintFibresModelRegistration.java");
        assertTrue(reg.contains("bus = EventBusSubscriber.Bus.MOD"),
                "RegisterGeometryLoaders is an IModBusEvent — the bus attribute must be explicit");
        assertTrue(reg.contains("value = Dist.CLIENT"), "geometry loaders are client classes");
        assertTrue(reg.contains("ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, \"taint_fibres\")"),
                "the loader must register under the name the model JSONs use");
    }

    @Test
    void theFiveBlockModelsAreLoaderModelsPairedToTheirVariant() throws Exception {
        final String blockstate = resource("blockstates/blocktaintfibres.json");
        final String[][] pairs = {
            {"0", "blocktaintfibres_fibres", "taint_fibres"},
            {"1", "blocktaintfibres_grass1", "taintgrass1"},
            {"2", "blocktaintfibres_grass2", "taintgrass2"},
            {"3", "blocktaintfibres_stalk", "taint_spore_stalk_1"},
            {"4", "blocktaintfibres_stalk_mature", "taint_spore_stalk_2"},
        };
        for (final String[] pair : pairs) {
            final String variant = pair[0];
            final String model = pair[1];
            assertTrue(blockstate.contains("\"variant=" + variant + "\"")
                            && blockstate.contains("block/" + model),
                    "blockstate must keep mapping variant=" + variant + " to " + model);
            final JsonObject json = JsonParser.parseString(resource("models/block/" + model + ".json"))
                    .getAsJsonObject();
            assertEquals("thaumcraft:taint_fibres", json.get("loader").getAsString());
            assertEquals(Integer.parseInt(variant), json.get("variant").getAsInt());
            assertTrue(json.has("ambientocclusion") && !json.get("ambientocclusion").getAsBoolean(),
                    model + " must keep ambientocclusion off (the original tessellated flat)");
            final JsonObject textures = json.getAsJsonObject("textures");
            assertTrue(textures.get("fibres").getAsString().equals("thaumcraft:block/taint_fibres"),
                    model + " needs the fibres sprite for the plate pass");
            if (variant.equals("0")) {
                assertEquals("thaumcraft:block/blank", textures.get("blank").getAsString());
                for (int i = 1; i <= 3; i++) {
                    assertEquals("thaumcraft:block/taint_over_" + i,
                            textures.get("over" + i).getAsString());
                }
            } else {
                assertEquals("thaumcraft:block/" + pair[2], textures.get("cross").getAsString());
            }
        }
    }

    @Test
    void bakedModelReadsTheNeighbourRulesFromTheRightSeams() throws Exception {
        final String model = source("client/model/TaintFibresModel.java");
        // The glowy pass is gated by the published config key (original
        // Config.glowyTaint, default true).
        assertTrue(model.contains("TcConfigCatalog.GLOWING_TAINT"),
                "the overlay pass must follow the glowyTaint config gate");
        // blockTaint neighbours are excluded from the plate pass (:31).
        assertTrue(model.contains("CatalogTaint.BLOCK_TAINT.get()"),
                "the plate pass must skip blockTaint neighbours");
        // isSideSolid(neighbor, faceTowardUs, true) maps to isFaceSturdy.
        assertTrue(model.contains("isFaceSturdy"),
                "the neighbour test must be isFaceSturdy, matching getShape's mapping");
        // The whole block drew in the alpha pass (getRenderBlockPass()==1).
        assertTrue(model.contains("ChunkRenderTypeSet.of(RenderType.translucent())"),
                "the model must render in the translucent layer");
        // World/pos arrive through the section compiler's getModelData channel.
        assertTrue(model.contains("data.derive().with(CONTEXT"),
                "getModelData must hand the cell to getQuads");
        // Overlay quads floor at brightness 200; plate/cross quads bake 0 so the
        // section's computed light wins (max(computed, baked)).
        assertTrue(model.contains("TaintFibresWorldArt.overlayLight()"),
                "overlay quads must bake the 200 light");
        assertTrue(model.contains("faceQuad(fibres, dir, TaintFibresWorldArt.PLATE_INSET, 0)"),
                "plate quads must bake light 0 and keep the computed cell light");
    }

    @Test
    void coverageGameTestAcceptsLoaderModels() throws Exception {
        final String test = source("gametest/BlockStateCoverageGameTest.java");
        assertTrue(test.contains("m.has(\"loader\")"),
                "the model-chain walk needs a loader branch or the fibres models fail it");
        assertTrue(test.contains("geometry = true;"),
                "a loader model declares its geometry through the loader key");
    }

    @Test
    void blockJavadocsRecordTheLandingAndTheDeadRendererCorrection() throws Exception {
        final String fibres = source("blocks/BlockTaintFibres.java");
        assertTrue(fibres.contains("TC-M7-01-r7d") && fibres.contains("TaintFibresModel"),
                "the fibres javadoc must close the deferred dynamic layers");
        final String taint = source("blocks/BlockTaint.java");
        assertTrue(taint.contains("blockTaintRI") && taint.contains("dead code"),
                "the taint javadoc must record the measured dead-renderer correction");
    }
}
