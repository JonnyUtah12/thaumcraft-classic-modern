package com.jonnyutah12.thaumcraftclassic.registration;

import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogVillagerProfessions;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The display-key composition for villager professions (TC-M5-05c-fu3,
 * t_9aff3edb). Vanilla's {@code Villager.getTypeName()} (reference
 * {@code Villager.java:758-763}) builds
 * {@code entity.minecraft.villager[.<ns>].<path>} — the namespace segment is
 * inserted only for non-minecraft professions — and this is the exact shape
 * the shipped labels must carry or the trade title renders a raw key.
 * {@code CatalogVillagerProfessions.displayNameKey} is the single home of
 * that composition (the localization audit walks through it); this test pins
 * it against the vanilla composition rule and pins that both labels ship.
 */
class VillagerProfessionDisplayKeyTest {

    @Test
    void moddedProfessionKeyCarriesTheNamespaceSegment() {
        assertEquals("entity.minecraft.villager.thaumcraft.wizard",
                CatalogVillagerProfessions.displayNameKey(
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "wizard")));
        assertEquals("entity.minecraft.villager.thaumcraft.banker",
                CatalogVillagerProfessions.displayNameKey(
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "banker")));
    }

    @Test
    void vanillaProfessionKeyOmitsTheNamespaceSegment() {
        // Villager.java:760: the namespace is inserted only when it is not
        // "minecraft" — pinning the vanilla branch keeps the composition a
        // faithful mirror, not a thaumcraft-only guess.
        assertEquals("entity.minecraft.villager.armorer",
                CatalogVillagerProfessions.displayNameKey(
                        ResourceLocation.withDefaultNamespace("armorer")));
    }

    @Test
    void professionSkinPathKeepsTheNamespaceAndNamesTheRegistryPath() {
        // VillagerProfessionLayer.getResourceLocation applies location.withPath(
        // "textures/entity/villager/profession/" + path + ".png") to the
        // registry key — withPath keeps the namespace, so a modded profession's
        // clothing rides the mod's own namespace and the file name is the
        // registry path (the banker's original moneychanger.png therefore
        // rides as banker.png; asset-mapping.csv records the move,
        // t_9325fdb4).
        assertEquals("thaumcraft:textures/entity/villager/profession/wizard.png",
                CatalogVillagerProfessions.professionSkinPath(
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "wizard")).toString());
        assertEquals("thaumcraft:textures/entity/villager/profession/banker.png",
                CatalogVillagerProfessions.professionSkinPath(
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "banker")).toString());
        // The vanilla branch keeps the minecraft namespace.
        assertEquals("minecraft:textures/entity/villager/profession/farmer.png",
                CatalogVillagerProfessions.professionSkinPath(
                        ResourceLocation.withDefaultNamespace("farmer")).toString());
    }

    @Test
    void bothLabelsShipInEnUs() {
        final JsonObject lang;
        try (InputStream in = VillagerProfessionDisplayKeyTest.class
                .getResourceAsStream("/assets/thaumcraft/lang/en_us.json")) {
            assertTrue(in != null, "en_us.json is not on the test classpath");
            lang = JsonParser.parseString(
                    new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        for (final String path : new String[] {"wizard", "banker"}) {
            final String key = CatalogVillagerProfessions.displayNameKey(
                    ResourceLocation.fromNamespaceAndPath("thaumcraft", path));
            assertTrue(lang.has(key) && lang.get(key).getAsString().length() > 0,
                    "missing label " + key);
        }
    }
}
