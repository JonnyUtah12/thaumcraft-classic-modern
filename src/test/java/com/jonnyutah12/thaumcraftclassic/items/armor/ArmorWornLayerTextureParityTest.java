package com.jonnyutah12.thaumcraftclassic.items.armor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * TC-M7-01-r5 parity evidence (t_6d77aaac): the shipped worn-armour-layer
 * answers of {@link ArmorLayerTextures} compared, value-for-value, against
 * the 1.7.10 sources under {@code ../reference} (skipped, not faked, when
 * that tree is absent — the house rule of {@code ArmorMaterialParityTest}),
 * and against the published-sprite contract of {@code docs/asset-mapping.csv}
 * (which runs everywhere: the file ships).
 *
 * <p>What is pinned, with the original's own lines:</p>
 * <ul>
 *   <li>{@code ItemThaumiumArmor.java:46-55} — helmet/chest/boots answer
 *   {@code thaumium_1.png}, the legs answer {@code thaumium_2.png};</li>
 *   <li>{@code ItemRobeArmor.java:109-117} — chest/boots {@code robes_1.png},
 *   legs {@code robes_2.png}, and the {@code type != null} overlay call the
 *   matching {@code _overlay} sheet;</li>
 *   <li>{@code ItemGoggles.java:55-57} — the single unconditional
 *   {@code goggles.png} answer (and, per the audit census, no original armour
 *   class ever consumes {@code runic_goggles.png});</li>
 *   <li>{@code ItemHoverHarness.java:66-68} — {@code hoverharness.png}, plus
 *   {@code ModelHoverHarness.java:52} binding {@code hoverharness2.png} as
 *   the model's second texture (the port rides it as the material's second
 *   layer until the OBJ geometry lands);</li>
 *   <li>every shipped skin path is a published {@code new_asset} row of
 *   {@code docs/asset-mapping.csv} (the D-004 overlay contract — the hook
 *   may only name published paths).</li>
 * </ul>
 */
class ArmorWornLayerTextureParityTest {

    /** Same walk-up resolver as {@code ArmorMaterialParityTest} — a
     * {@code .worktrees/<task>} checkout sits one level deeper. */
    private static final String[] REFERENCE_CANDIDATES = {
        "../reference", "../../reference", "../../../reference", "../../../../reference" };

    private static Path referenceSource(final String relative) {
        for (final String candidate : REFERENCE_CANDIDATES) {
            final Path root = Path.of(candidate);
            if (Files.isDirectory(root)) {
                return root.resolve("decompiled/thaumcraft/thaumcraft").resolve(relative);
            }
        }
        return Path.of(REFERENCE_CANDIDATES[0]); // absent -> the assumption skips
    }

    private static String readReference(final String relative) throws IOException {
        final Path path = referenceSource(relative);
        Assumptions.assumeTrue(Files.isRegularFile(path),
                "reference source " + relative + " is not present (" + path + ")");
        return Files.readString(path);
    }

    /** The shipped file, resolved off the wired property (the test cwd is not
     * the project dir); falls back to the walk-up candidates, else skips. */
    private static Path assetMappingCsv() {
        final String wired = System.getProperty("tc.assetMappingFile");
        if (wired != null && Files.isRegularFile(Path.of(wired))) {
            return Path.of(wired);
        }
        for (final String candidate : new String[] {
                "docs/asset-mapping.csv", "../docs/asset-mapping.csv",
                "../../docs/asset-mapping.csv", "../../../docs/asset-mapping.csv" }) {
            if (Files.isRegularFile(Path.of(candidate))) {
                return Path.of(candidate);
            }
        }
        return null;
    }

    /** All {@code thaumcraft:textures/models/<file>} literals in a method body. */
    private static Set<String> modelLiterals(final String body) {
        final Set<String> out = new LinkedHashSet<>();
        final Matcher matcher =
                Pattern.compile("\"thaumcraft:textures/models/([A-Za-z0-9_]+\\.png)\"").matcher(body);
        while (matcher.find()) {
            out.add(matcher.group(1));
        }
        return out;
    }

    /** The decompiled {@code public String getArmorTexture(...)} body, by brace scan. */
    private static String armorTextureBody(final String source) {
        final int start = source.indexOf("public String getArmorTexture");
        assertTrue(start >= 0, "no getArmorTexture in the original source");
        final int open = source.indexOf('{', start);
        int depth = 0;
        for (int i = open; i < source.length(); i++) {
            if (source.charAt(i) == '{') {
                depth++;
            } else if (source.charAt(i) == '}' && --depth == 0) {
                return source.substring(start, i + 1);
            }
        }
        throw new AssertionError("unbalanced getArmorTexture body");
    }

    private static String path(final net.minecraft.resources.ResourceLocation location) {
        assertEquals("thaumcraft", location.getNamespace(), "skins are thaumcraft-namespace");
        return location.getPath();
    }

    // ------------------------------------------------------ shipped mapping (always runs)

    @Test
    void shippedSkinPathsAreTheOriginalFileNames() {
        assertEquals("textures/models/thaumium_1.png", path(ArmorLayerTextures.THAUMIUM_1));
        assertEquals("textures/models/thaumium_2.png", path(ArmorLayerTextures.THAUMIUM_2));
        assertEquals("textures/models/robes_1.png", path(ArmorLayerTextures.ROBES_1));
        assertEquals("textures/models/robes_1_overlay.png", path(ArmorLayerTextures.ROBES_1_OVERLAY));
        assertEquals("textures/models/robes_2.png", path(ArmorLayerTextures.ROBES_2));
        assertEquals("textures/models/robes_2_overlay.png", path(ArmorLayerTextures.ROBES_2_OVERLAY));
        assertEquals("textures/models/goggles.png", path(ArmorLayerTextures.GOGGLES));
        assertEquals("textures/models/hoverharness.png", path(ArmorLayerTextures.HOVER_HARNESS));
        assertEquals("textures/models/hoverharness2.png", path(ArmorLayerTextures.HOVER_HARNESS_2));
    }

    @Test
    void shippedMappingsSplitBySlotAndLayer() {
        // thaumium: legs -> _2, everything else -> _1 (ItemThaumiumArmor.java:46-55).
        assertEquals(ArmorLayerTextures.THAUMIUM_2,
                ArmorLayerTextures.thaumiumWornLayer(ArmorItem.Type.LEGGINGS));
        for (final ArmorItem.Type type
                : List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.BOOTS)) {
            assertEquals(ArmorLayerTextures.THAUMIUM_1, ArmorLayerTextures.thaumiumWornLayer(type),
                    type + " must wear thaumium_1.png");
        }
        // robe: chest/boots -> robes_1 pair, legs -> robes_2 pair; overlay pass -> _overlay.
        assertEquals(ArmorLayerTextures.ROBES_1,
                ArmorLayerTextures.robeWornLayer(ArmorItem.Type.CHESTPLATE, false));
        assertEquals(ArmorLayerTextures.ROBES_1_OVERLAY,
                ArmorLayerTextures.robeWornLayer(ArmorItem.Type.CHESTPLATE, true));
        assertEquals(ArmorLayerTextures.ROBES_1,
                ArmorLayerTextures.robeWornLayer(ArmorItem.Type.BOOTS, false));
        assertEquals(ArmorLayerTextures.ROBES_1_OVERLAY,
                ArmorLayerTextures.robeWornLayer(ArmorItem.Type.BOOTS, true));
        assertEquals(ArmorLayerTextures.ROBES_2,
                ArmorLayerTextures.robeWornLayer(ArmorItem.Type.LEGGINGS, false));
        assertEquals(ArmorLayerTextures.ROBES_2_OVERLAY,
                ArmorLayerTextures.robeWornLayer(ArmorItem.Type.LEGGINGS, true));
        // goggles: one answer, every call (ItemGoggles.java:55-57).
        assertEquals(ArmorLayerTextures.GOGGLES, ArmorLayerTextures.gogglesWornLayer());
        // harness: worn sheet first pass, the model's second sheet second pass.
        assertEquals(ArmorLayerTextures.HOVER_HARNESS,
                ArmorLayerTextures.hoverHarnessWornLayer(false));
        assertEquals(ArmorLayerTextures.HOVER_HARNESS_2,
                ArmorLayerTextures.hoverHarnessWornLayer(true));
    }

    @Test
    void everyShippedSkinIsAPublishedOverlayRow() throws IOException {
        final Path csv = assetMappingCsv();
        Assumptions.assumeTrue(csv != null,
                "docs/asset-mapping.csv is not resolvable (tc.assetMappingFile unset and no walk-up hit)");
        final List<String> lines = Files.readAllLines(csv);
        for (final net.minecraft.resources.ResourceLocation skin : List.of(
                ArmorLayerTextures.THAUMIUM_1, ArmorLayerTextures.THAUMIUM_2,
                ArmorLayerTextures.ROBES_1, ArmorLayerTextures.ROBES_1_OVERLAY,
                ArmorLayerTextures.ROBES_2, ArmorLayerTextures.ROBES_2_OVERLAY,
                ArmorLayerTextures.GOGGLES, ArmorLayerTextures.HOVER_HARNESS,
                ArmorLayerTextures.HOVER_HARNESS_2)) {
            final String file = skin.getPath().substring("textures/models/".length());
            boolean published = false;
            for (final String line : lines) {
                // original_asset,new_asset,used_by,redistribution,notes — first two fields.
                final String[] fields = line.split(",", 3);
                if (fields.length >= 2 && fields[0].equals("textures/models/" + file)
                        && !fields[1].isEmpty()) {
                    published = true;
                    break;
                }
            }
            assertTrue(published, skin + " is not a published new_asset row of asset-mapping.csv");
        }
    }

    // ------------------------------------------------ reference parity (skips without the tree)

    @Test
    void thaumiumOriginalAnswersMatchTheShippedSplit() throws IOException {
        final String body = armorTextureBody(
                readReference("common/items/armor/ItemThaumiumArmor.java"));
        assertEquals(Set.of("thaumium_1.png", "thaumium_2.png"), modelLiterals(body),
                "the original's getArmorTexture literals changed shape — re-measure");
        assertTrue(body.indexOf("itemLegsThaumium") < body.indexOf("thaumium_2.png"),
                "the original pairs the LEGS item with thaumium_2.png");
        assertEquals("textures/models/thaumium_2.png",
                path(ArmorLayerTextures.thaumiumWornLayer(ArmorItem.Type.LEGGINGS)));
    }

    @Test
    void robeOriginalAnswersMatchTheShippedPair() throws IOException {
        final String body = armorTextureBody(
                readReference("common/items/armor/ItemRobeArmor.java"));
        assertEquals(Set.of("robes_1.png", "robes_1_overlay.png", "robes_2.png", "robes_2_overlay.png"),
                modelLiterals(body), "the original's getArmorTexture literals changed shape — re-measure");
        assertTrue(body.contains("type == null"),
                "the original answers the base sheet for the type == null call");
        assertTrue(body.indexOf("itemLegsRobe") < body.indexOf("robes_2.png"),
                "the original pairs the LEGS robe with robes_2.png");
    }

    @Test
    void gogglesOriginalAnswersTheSingleSheetAndNeverTheRunicOne() throws IOException {
        final String source = readReference("common/items/armor/ItemGoggles.java");
        assertEquals(Set.of("goggles.png"), modelLiterals(armorTextureBody(source)),
                "the original's goggles answer changed — re-measure");
        assertFalse(source.contains("runic_goggles"),
                "the original never consumed runic_goggles.png — the census row says UNUSED");
    }

    @Test
    void harnessOriginalAnswersTheWornSheetAndTheModelBindsTheSecond() throws IOException {
        final String item = readReference("common/items/armor/ItemHoverHarness.java");
        assertEquals(Set.of("hoverharness.png"), modelLiterals(armorTextureBody(item)),
                "the original's harness answer changed — re-measure");
        final String model =
                readReference("client/renderers/models/gear/ModelHoverHarness.java");
        assertTrue(model.contains("textures/models/hoverharness2.png"),
                "ModelHoverHarness.java:52 binds hoverharness2.png — the second-layer source");
    }
}
