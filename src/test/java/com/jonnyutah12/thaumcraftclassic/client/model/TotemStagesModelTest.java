package com.jonnyutah12.thaumcraftclassic.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * TC-M7-01-r8 (t_c30969c2): source probes pinning the obsidian-totem stage
 * loader wiring — the loader registration, the two loader model JSONs naming
 * the six stage sprites, the untouched blockstate pairing, the block item's
 * self-contained static cube (loader geometry is not inherited through JSON
 * parents), and the baked model reading its rules from the pure plan.
 */
class TotemStagesModelTest {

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

    private static JsonObject resourceJson(final String relative) throws Exception {
        return JsonParser.parseString(Files.readString(
                repoRoot().resolve("src/main/resources/assets/thaumcraft").resolve(relative))).getAsJsonObject();
    }

    @Test
    void theTotemLoaderIsRegisteredUnderTheNameTheModelsUse() throws Exception {
        final String reg = source("client/model/CosmeticVarietyModelRegistration.java");
        assertTrue(reg.contains("bus = EventBusSubscriber.Bus.MOD"), "RegisterGeometryLoaders is an IModBusEvent");
        assertTrue(reg.contains("value = Dist.CLIENT"), "geometry loaders are client classes");
        assertTrue(reg.contains("ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, \"totem_stages\")"),
                "the loader must register under the name the model JSONs use");
    }

    @Test
    void bothTotemModelsAreLoaderModelsNamingTheSixSprites() throws Exception {
        for (final String model : new String[] {"blockcosmeticsolid_v0", "blockcosmeticsolid_v8"}) {
            final JsonObject json = resourceJson("models/block/" + model + ".json");
            assertEquals("thaumcraft:totem_stages", json.get("loader").getAsString(), model);
            final JsonObject tex = json.getAsJsonObject("textures");
            assertEquals("thaumcraft:block/obsidiantile", tex.get("tile").getAsString(), model);
            assertEquals("thaumcraft:block/obsidiantotembase", tex.get("base").getAsString(), model);
            assertEquals("thaumcraft:block/obsidiantotembaseshaded", tex.get("shaded").getAsString(), model);
            for (int i = 1; i <= 4; i++) {
                assertEquals("thaumcraft:block/obsidiantotem" + i, tex.get("stage" + i).getAsString(),
                        model + " stage" + i);
            }
        }
    }

    @Test
    void theBlockstatePairingIsUntouchedAndTheItemIsSelfContained() throws Exception {
        final String blockstate = Files.readString(repoRoot()
                .resolve("src/main/resources/assets/thaumcraft/blockstates/blockcosmeticsolid.json"));
        assertTrue(blockstate.contains("\"thaumcraft:block/blockcosmeticsolid_v0\""), "variant 0 keeps v0");
        assertTrue(blockstate.contains("\"thaumcraft:block/blockcosmeticsolid_v8\""), "variant 8 keeps v8");
        // The item must NOT parent the loader model — loader geometry is not inherited
        // through JSON parents, so the item carries the static cube inline.
        final JsonObject item = resourceJson("models/item/blockcosmeticsolid.json");
        assertEquals("minecraft:block/cube", item.get("parent").getAsString());
        final String itemSource = Files.readString(repoRoot()
                .resolve("src/main/resources/assets/thaumcraft/models/item/blockcosmeticsolid.json"));
        assertFalse(itemSource.contains("blockcosmeticsolid_v0"), "no loader parent on the item");
        final JsonObject tex = item.getAsJsonObject("textures");
        assertEquals("thaumcraft:block/obsidiantile", tex.get("down").getAsString());
        assertEquals("thaumcraft:block/obsidiantotembase", tex.get("north").getAsString());
    }

    @Test
    void theBakedModelReadsItsRulesFromThePlan() throws Exception {
        final String model = source("client/model/TotemStagesModel.java");
        assertTrue(model.contains("TotemStagesWorldArt.sideSprite"),
                "the shaded/stage/base pick must come from the transcribed law");
        assertTrue(model.contains("VARIANT_CHARGED_OBSIDIAN_TOTEM")
                        && model.contains("VARIANT_OBSIDIAN_TOTEM"),
                "the neighbour test is meta 0 or 8, the original's md 0/8 branch");
        assertTrue(model.contains("isSolidRender"),
                "the opaque block keeps vanilla cube culling — solid neighbours hide the face");
        assertTrue(model.contains("ModelProperty<Context> CONTEXT"),
                "the world and cell arrive through the section compiler's getModelData channel");
    }
}
