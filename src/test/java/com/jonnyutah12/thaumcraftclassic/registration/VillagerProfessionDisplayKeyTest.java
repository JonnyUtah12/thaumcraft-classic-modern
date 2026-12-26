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
