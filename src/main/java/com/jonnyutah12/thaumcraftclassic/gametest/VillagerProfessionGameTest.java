package com.jonnyutah12.thaumcraftclassic.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogVillagerProfessions;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Villager profession registration (TC-M5-05c-fu3, t_9aff3edb): the wizard and
 * banker are live entries of the built-in profession registry, they carry no
 * workstation (the original had no job-site block), and their display labels
 * ship.
 *
 * <p>The original registered both through the numeric Forge
 * {@code VillagerRegistry} ({@code Thaumcraft.java:156-163}, ids 190/191 at
 * {@code ConfigEntities.java:70-71}); 1.21.1 professions are named registry
 * entries, so the ids retire and the names ship
 * ({@code CatalogVillagerProfessions}). The 15/12 trade lists and the village
 * pieces ride other cards (the trade cards and the fu1 placement ruling).</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VillagerProfessionGameTest {

    /** (contract id, holder, ledger display name) — the two minted rows. */
    private static final List<Map.Entry<String, VillagerProfession>> SHIPPED = List.of(
            Map.entry("wizard", CatalogVillagerProfessions.WIZARD.get()),
            Map.entry("banker", CatalogVillagerProfessions.BANKER.get()));

    private VillagerProfessionGameTest() {
    }

    /**
     * Both ids resolve in the live {@code BuiltInRegistries.VILLAGER_PROFESSION}
     * to the very objects the catalog holds, and each record carries its plain
     * name (vanilla convention: the name matches the registry path).
     */
    @GameTest(template = "empty")
    public static void wizardAndBankerAreRegisteredBuiltInProfessions(final GameTestHelper helper) {
        for (final Map.Entry<String, VillagerProfession> entry : SHIPPED) {
            final ResourceLocation id =
                    ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, entry.getKey());
            helper.assertTrue(BuiltInRegistries.VILLAGER_PROFESSION.containsKey(id),
                    "profession " + id + " is not registered in BuiltInRegistries.VILLAGER_PROFESSION");
            helper.assertTrue(BuiltInRegistries.VILLAGER_PROFESSION.get(id) == entry.getValue(),
                    "profession " + id + " resolves to a different object than the catalog holder");
            helper.assertTrue(entry.getKey().equals(entry.getValue().name()),
                    "profession " + id + " carries record name '" + entry.getValue().name()
                            + "' — vanilla convention is the plain path name");
        }
        helper.succeed();
    }

    /**
     * Workstation-less: every registered PoiType is refused by both job-site
     * predicates — the predicates behave exactly like vanilla NITWIT's
     * {@code PoiType.NONE} (always false) — and the professions request no
     * items, claim no secondary POI and play no work sound. This is the
     * faithful shape: the 1.7.10 wizard/banker had no workstation block
     * (the measurement card t_e4e13a1e found none in the registration block).
     */
    @GameTest(template = "empty")
    public static void professionsCarryNoWorkstationLikeNitwit(final GameTestHelper helper) {
        int poiTypesSeen = 0;
        for (final PoiType poiType : BuiltInRegistries.POINT_OF_INTEREST_TYPE) {
            poiTypesSeen++;
            final Holder<PoiType> holder =
                    BuiltInRegistries.POINT_OF_INTEREST_TYPE.wrapAsHolder(poiType);
            for (final Map.Entry<String, VillagerProfession> entry : SHIPPED) {
                final VillagerProfession profession = entry.getValue();
                helper.assertTrue(!profession.heldJobSite().test(holder),
                        entry.getKey() + " holds a job site at POI type "
                                + BuiltInRegistries.POINT_OF_INTEREST_TYPE.getKey(poiType)
                                + " — the original had no workstation block");
                helper.assertTrue(!profession.acquirableJobSite().test(holder),
                        entry.getKey() + " acquires a job site at POI type "
                                + BuiltInRegistries.POINT_OF_INTEREST_TYPE.getKey(poiType)
                                + " — the original had no workstation block");
                // Same verdict as vanilla's workstation-less NITWIT, per POI type.
                helper.assertTrue(
                        profession.heldJobSite().test(holder)
                                == VillagerProfession.NITWIT.heldJobSite().test(holder),
                        entry.getKey() + " diverges from NITWIT on heldJobSite at "
                                + BuiltInRegistries.POINT_OF_INTEREST_TYPE.getKey(poiType));
                helper.assertTrue(
                        profession.acquirableJobSite().test(holder)
                                == VillagerProfession.NITWIT.acquirableJobSite().test(holder),
                        entry.getKey() + " diverges from NITWIT on acquirableJobSite at "
                                + BuiltInRegistries.POINT_OF_INTEREST_TYPE.getKey(poiType));
            }
        }
        helper.assertTrue(poiTypesSeen > 0,
                "the PoiType registry enumerated no types — the workstation census above is vacuous");
        for (final Map.Entry<String, VillagerProfession> entry : SHIPPED) {
            final VillagerProfession profession = entry.getValue();
            helper.assertTrue(profession.requestedItems().isEmpty(),
                    entry.getKey() + " requests items — the original trade handler picked up nothing");
            helper.assertTrue(profession.secondaryPoi().isEmpty(),
                    entry.getKey() + " claims a secondary POI block");
            helper.assertTrue(profession.workSound() == null,
                    entry.getKey() + " carries a work sound — the original registered none");
        }
        helper.succeed();
    }

    /**
     * The labels vanilla's {@code Villager.getTypeName()} composes
     * ({@code entity.minecraft.villager.thaumcraft.<path>},
     * {@code Villager.java:758-763}) ship in {@code en_us.json}, so a wizard/
     * banker villager renders "Wizard"/"Banker" instead of a raw key. The
     * original lang file names neither profession (measured: no wizard/banker
     * villager key in en_US.lang), so the values are port-authored labels —
     * the same posture as the CAP_iron/ROD_wood research keys.
     */
    @GameTest(template = "empty")
    public static void professionDisplayLabelsShip(final GameTestHelper helper) {
        final JsonObject lang;
        try (InputStream in = VillagerProfessionGameTest.class
                .getResourceAsStream("/assets/thaumcraft/lang/en_us.json")) {
            helper.assertTrue(in != null, "en_us.json is not on the classpath");
            lang = JsonParser.parseString(
                    new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        for (final Map.Entry<String, VillagerProfession> entry : SHIPPED) {
            final String key = CatalogVillagerProfessions.displayNameKey(
                    ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, entry.getKey()));
            helper.assertTrue(lang.has(key) && lang.get(key).getAsString().length() > 0,
                    "profession label " + key + " is missing from en_us.json — the trade title "
                            + "would render the raw key");
        }
        helper.succeed();
    }

    /**
     * The clothing path the game derives for each profession resolves at the
     * path the asset lane publishes (TC-M5-05c-fu3 asset lane, t_9325fdb4).
     * Vanilla's {@code VillagerProfessionLayer} composes
     * {@code BuiltInRegistries.VILLAGER_PROFESSION.getKey(profession)}
     * {@code .withPath("textures/entity/villager/profession/" + path + ".png")}
     * — withPath keeps the namespace, so the skins ride the thaumcraft
     * namespace and the file name is the registry path (the banker's original
     * moneychanger.png therefore rides as banker.png; docs/asset-mapping.csv
     * + build.gradle villagerSkinRenames carry the move). Pinning the live
     * registry key against the published literals means a profession rename
     * cannot silently orphan its skin.
     */
    @GameTest(template = "empty")
    public static void professionSkinsResolveAtThePublishedProfessionLayerPaths(
            final GameTestHelper helper) {
        final Map<String, String> published = Map.of(
                "wizard", "thaumcraft:textures/entity/villager/profession/wizard.png",
                "banker", "thaumcraft:textures/entity/villager/profession/banker.png");
        for (final Map.Entry<String, VillagerProfession> entry : SHIPPED) {
            final ResourceLocation key =
                    BuiltInRegistries.VILLAGER_PROFESSION.getKey(entry.getValue());
            helper.assertTrue(key != null,
                    "profession " + entry.getKey() + " is not in BuiltInRegistries.VILLAGER_PROFESSION");
            final ResourceLocation skin = CatalogVillagerProfessions.professionSkinPath(key);
            helper.assertTrue(published.get(entry.getKey()).equals(skin.toString()),
                    entry.getKey() + " resolves its skin at " + skin
                            + " but the asset lane publishes " + published.get(entry.getKey())
                            + " (docs/asset-mapping.csv)");
        }
        helper.succeed();
    }
}
