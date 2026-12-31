package com.jonnyutah12.thaumcraftclassic.recipes;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TC-fu (t_6d7f6f5e, alpha.10 playtest repair): the two plain-crafting-table
 * wand rows the port had never shipped — the original's {@code WandCapIron}
 * and {@code WandBasic}. The playtest report ("I can't craft a wand with caps
 * and a stick") is exactly this pair: the original registers both on the
 * vanilla CraftingManager, so the crafting table is the only acquisition path
 * for the iron cap and the basic wand.
 *
 * <p>Source of truth: {@code reference/decompiled/thaumcraft/thaumcraft/common/
 * config/ConfigRecipes.java:3857-3858}:</p>
 *
 * <pre>
 * ConfigResearch.recipes.put("WandBasic", oreDictRecipe(basicWand,
 *     new Object[]{"  I", " S ", "I  ", 'I', new ItemStack(ConfigItems.itemWandCap, 1, 0), 'S', "stickWood"}));
 * ConfigResearch.recipes.put("WandCapIron", oreDictRecipe(new ItemStack(ConfigItems.itemWandCap, 1, 0),
 *     new Object[]{"NNN", "N N", 'N', "nuggetIron"}));
 * </pre>
 *
 * <p>The in-game behaviour (the grids matching on the live RecipeManager, the
 * crafted cap/wand metas, the mirrored diagonal, the gold-cap refusal) is
 * proven on the game-test server by {@code WandGameTest}. This class pins the
 * DATA: the shipped rows are the original's rows, in a form the 1.21.1
 * {@code RecipeManager} can decode, gated so they can never take the
 * {@code runServer} smoke job down.</p>
 */
class BasicWandRecipeDataTest {

    private static final String CAP_FILE = "recipe.wandcapiron.crafting_shaped.json";
    private static final String WAND_FILE = "recipe.wandbasic.crafting_shaped.json";

    @Test
    void theIronCapRowIsTheOriginalsWandCapIronRegistration() throws IOException {
        final JsonObject json = row(CAP_FILE);
        assertEquals("minecraft:crafting_shaped", json.get("type").getAsString(),
                "the original's oreDictRecipe adds a plain ShapedOreRecipe to CraftingManager "
                        + "(ConfigRecipes.java:4085-4089) — a crafting-table row, not an arcane one");
        assertGrid(json, new String[] {"NNN", "N N"});
        final JsonObject key = json.getAsJsonObject("key");
        assertEquals("thaumcraft:oredict.nuggetiron",
                key.getAsJsonObject("N").get("tag").getAsString(),
                "the original's 'N' is the nuggetIron ore dict (ConfigItems.java:261 registers "
                        + "itemNugget meta 0 into it); the port's registered tag is the same form "
                        + "recipe.116/140/141 use");
        final JsonObject result = json.getAsJsonObject("result");
        assertEquals("thaumcraft:wandcap", result.get("id").getAsString());
        assertEquals(1, result.get("count").getAsInt());
        assertFalse(result.has("components"),
                "the iron cap is the meta-0 variant — D-001: meta 0 carries no thaumcraft:item_meta");
        assertTrue(json.get("_source").getAsString().contains("recipes.put(\"WandCapIron\""),
                "the row must cite the ConfigResearch.recipes.put(\"WandCapIron\", ...) registration");
        assertGatedOn(json, "thaumcraft:wandcap");
    }

    @Test
    void theBasicWandRowIsTheOriginalsWandBasicRegistration() throws IOException {
        final JsonObject json = row(WAND_FILE);
        assertEquals("minecraft:crafting_shaped", json.get("type").getAsString(),
                "the original's WandBasic is a plain crafting-table row — the workbench's "
                        + "ArcaneWandRecipe refuses iron+wood (ArcaneWandRecipe.java:54)");
        assertGrid(json, new String[] {"  I", " S ", "I  "});
        final JsonObject key = json.getAsJsonObject("key");

        final JsonObject cap = key.getAsJsonObject("I");
        assertEquals("thaumcraft:wand_component", cap.get("type").getAsString(),
                "the meta-precise cap ingredient (the original's checkItemEquals demands damage 0; "
                        + "a plain item ingredient would let a gold cap craft the basic wand)");
        assertEquals("thaumcraft:wandcap", cap.get("item").getAsString());
        assertEquals(0, cap.get("meta").getAsInt(), "the original's 'I' is itemWandCap meta 0 — the iron cap");

        assertEquals("thaumcraft:oredict.stickwood", key.getAsJsonObject("S").get("tag").getAsString(),
                "the original's 'S' is the stickWood ore dict — WAND_ROD_WOOD is literally "
                        + "new ItemStack(Items.stick) (ConfigItems.java:291), no rod item exists");

        final JsonObject result = json.getAsJsonObject("result");
        assertEquals("thaumcraft:wandcasting", result.get("id").getAsString());
        assertEquals(1, result.get("count").getAsInt());
        final JsonObject components = result.getAsJsonObject("components");
        assertEquals("iron", components.get("thaumcraft:wand_cap").getAsString(),
                "basicWand setCap(WAND_CAP_IRON) (ConfigRecipes.java:39)");
        assertEquals("wood", components.get("thaumcraft:wand_rod").getAsString(),
                "basicWand setRod(WAND_ROD_WOOD) (ConfigRecipes.java:40)");
        assertFalse(components.has("thaumcraft:item_meta"),
                "the original's basicWand output stack is meta 0 (ConfigRecipes.java:36) — the "
                        + "cc*cr damage formula belongs to the refused workbench pair");
        assertTrue(json.get("_source").getAsString().contains("recipes.put(\"WandBasic\""),
                "the row must cite the ConfigResearch.recipes.put(\"WandBasic\", ...) registration");
        assertGatedOn(json, "thaumcraft:wandcap", "thaumcraft:wandcasting");
    }

    // ------------------------------------------------------------------ helpers

    private static void assertGrid(final JsonObject json, final String[] rows) {
        final JsonArray pattern = json.getAsJsonArray("pattern");
        assertEquals(rows.length, pattern.size(), "the original's grid has " + rows.length + " rows");
        for (int i = 0; i < rows.length; i++) {
            assertEquals(rows[i], pattern.get(i).getAsString(), "grid row " + i);
        }
    }

    private static void assertGatedOn(final JsonObject json, final String... items) {
        final var conditions = json.getAsJsonArray("neoforge:conditions");
        assertNotNull(conditions, "every shipped row gates its items so an unported id cannot "
                + "fail the whole data pack (the runServer smoke gate)");
        for (final String item : items) {
            boolean found = false;
            for (final var element : conditions) {
                final JsonObject guard = element.getAsJsonObject();
                if ("neoforge:item_exists".equals(guard.get("type").getAsString())
                        && item.equals(guard.get("item").getAsString())) {
                    found = true;
                }
            }
            assertTrue(found, "missing neoforge:item_exists gate for " + item);
        }
    }

    private static JsonObject row(final String fileName) throws IOException {
        final String path = System.getProperty("tc.modDataDir");
        assertNotNull(path, "system property 'tc.modDataDir' is not set — run tests through ./gradlew test");
        final Path file = Path.of(path).resolve("thaumcraft").resolve("recipe").resolve(fileName);
        assertTrue(Files.isRegularFile(file), "the row is missing: " + file);
        try (var reader = Files.newBufferedReader(file)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
