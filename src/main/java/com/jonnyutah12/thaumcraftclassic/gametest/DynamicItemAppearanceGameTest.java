package com.jonnyutah12.thaumcraftclassic.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.EssentiaContainer;
import com.jonnyutah12.thaumcraftclassic.items.ItemJarFilled;
import com.jonnyutah12.thaumcraftclassic.items.ItemJarFilledAppearance;
import com.jonnyutah12.thaumcraftclassic.items.ItemThaumometerAppearance;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTrinketsLoot;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * The two items whose original appearance was drawn from live data prove the
 * port's state-driven realization (t_acdb5314, BD-17's renderer clause).
 *
 * <h2>What is proven</h2>
 * The rendered variant is derived from the stack state: each arm builds
 * stacks in distinct states, mirrors the variant key the way the item's
 * creation/refill path does, and resolves the model selection the same way
 * the 1.21.1 client does — {@code ItemOverrides} scans the {@code overrides}
 * array in reverse and takes the first whose predicate value satisfies
 * {@code stackValue >= predicateValue} ({@code ItemOverrides.BakedOverride.test}:
 * {@code if (f < value) return false}), with a missing
 * {@code minecraft:custom_model_data} matching nothing. The arm asserts on
 * the resolved selection (model path + sprite set) and on the tint resolver,
 * never on pixels.
 *
 * <h2>The jar</h2>
 * Five states across the original's two jar metas (warded 0 / void 3,
 * {@code BlockJar.getIcon} + {@code ItemJarFilledRenderer.java:38-41}) and
 * the fill level ({@code TileJarRenderer.renderLiquid:110}: level =
 * {@code amount / 64 * 0.625}): every state must mirror its expected variant
 * key and resolve to a selection distinct from every other state's, and the
 * liquid tint resolver must answer the original's aspect colors.
 *
 * <h2>The thaumometer</h2>
 * Idle vs reading: the idle stack resolves the base scanner model, the
 * reading stack resolves the reading variant (screen on tintindex 1), the
 * two selections differ, and the reading tint answers the original's aspect
 * colors ({@code ItemThaumometerRenderer}'s first-person reading branch).
 *
 * <h2>Expected values</h2>
 * The aspect colors are the original's literals —
 * {@code Aspect.java:19-20} in the 4.2.3.5 decompile:
 * {@code FIRE = new Aspect("ignis", 16734721, ...)},
 * {@code WATER = new Aspect("aqua", 3986684, ...)} — pinned here, not read
 * back from the port's registry, so a drift in the port's aspect definitions
 * reddens this probe instead of moving the expectation with it.
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DynamicItemAppearanceGameTest {

    private static final String ASSET_ROOT = "/assets/" + ThaumcraftClassic.MOD_ID + "/";

    /** The original's ignis color (decompiled {@code Aspect.java:19}: 16734721). */
    private static final int ORIGINAL_IGNIS_COLOR = 16734721;
    /** The original's aqua color (decompiled {@code Aspect.java:20}: 3986684). */
    private static final int ORIGINAL_AQUA_COLOR = 3986684;

    private DynamicItemAppearanceGameTest() {
    }

    // ------------------------------------------------------------------ the jar

    /**
     * The filled-jar item resolves a distinct appearance per stack state:
     * warded/void (the original's metas) x fill bucket (the original's
     * continuous level quantized), each mirroring its variant key and
     * resolving to a selection the other states do not share.
     */
    @GameTest(template = "empty")
    public static void theJarItemResolvesItsAppearanceFromTheStack(final GameTestHelper helper) {
        // state label, meta, aspect tag (null = empty), amount, expected variant key
        final Object[][] states = {
                {"warded-empty", ItemJarFilled.META_WARDED, null, 0, 0},
                {"warded-aqua-8", ItemJarFilled.META_WARDED, "aqua", 8, 1},
                {"warded-ignis-40", ItemJarFilled.META_WARDED, "ignis", 40, 3},
                {"void-empty", ItemJarFilled.META_VOID, null, 0, 8},
                {"void-aqua-64", ItemJarFilled.META_VOID, "aqua", 64, 12},
        };

        final List<String> selections = new ArrayList<>();
        for (final Object[] state : states) {
            final String label = (String) state[0];
            final ItemStack stack = jarState((Integer) state[1], (String) state[2], (Integer) state[3]);

            // The mirror the creation/refill path wrote must be the expected variant key.
            final CustomModelData mirror = stack.get(DataComponents.CUSTOM_MODEL_DATA);
            helper.assertTrue(mirror != null && mirror.value() == (Integer) state[4],
                    "the " + label + " jar mirrors the wrong variant key: "
                            + (mirror == null ? "no mirror at all" : mirror.value()) + ", expected " + state[4]);
            if (mirror == null) {
                continue;
            }

            // The selection the client would resolve from that key.
            final String selection = resolveJarSelection(helper, mirror.value());
            helper.assertTrue(selection != null,
                    "the " + label + " jar's variant key " + mirror.value()
                            + " resolves to no model — the override target is missing or unparsable");
            selections.add(label + " -> " + selection);
        }

        // Every state resolves to a selection no other state shares.
        final Set<String> distinct = new LinkedHashSet<>(selections);
        helper.assertTrue(distinct.size() == states.length,
                "jar states do not resolve to distinct appearances — selections: " + selections);

        // The liquid tint resolver answers the original's aspect colors.
        final ItemStack aquaJar = jarState(ItemJarFilled.META_WARDED, "aqua", 8);
        final Aspect aqua = ItemJarFilledAppearance.liquidAspect(aquaJar);
        helper.assertTrue(aqua != null && "aqua".equals(aqua.getTag()),
                "the aqua jar's liquid aspect is " + (aqua == null ? "null" : aqua.getTag()) + ", expected aqua");
        helper.assertTrue(aqua != null && aqua.getColor() == ORIGINAL_AQUA_COLOR,
                "the aqua liquid tint is " + (aqua == null ? "null" : aqua.getColor())
                        + ", the original's aqua is " + ORIGINAL_AQUA_COLOR + " (Aspect.java:20)");
        final ItemStack ignisJar = jarState(ItemJarFilled.META_WARDED, "ignis", 40);
        final Aspect ignis = ItemJarFilledAppearance.liquidAspect(ignisJar);
        helper.assertTrue(ignis != null && ignis.getColor() == ORIGINAL_IGNIS_COLOR,
                "the ignis liquid tint is " + (ignis == null ? "null" : ignis.getColor())
                        + ", the original's ignis is " + ORIGINAL_IGNIS_COLOR + " (Aspect.java:19)");
        final ItemStack emptyJar = jarState(ItemJarFilled.META_WARDED, null, 0);
        helper.assertTrue(ItemJarFilledAppearance.liquidAspect(emptyJar) == null,
                "an empty jar must carry no liquid aspect (the original drew no visible liquid at level 0)");

        ThaumcraftClassic.LOGGER.info("[t_acdb5314] jar appearances: {}", selections);
        helper.succeed();
    }

    /** A jar stack in the given state, mirrored exactly the way the item's paths mirror it. */
    private static ItemStack jarState(final int meta, @Nullable final String aspectTag, final int amount) {
        final ItemStack stack = ItemJarFilled.stack(meta);
        if (aspectTag != null) {
            stack.set(com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents.ESSENTIA_CONTAINER.get(),
                    EssentiaContainer.of(Aspect.getAspect(aspectTag), amount));
            ItemJarFilledAppearance.mirror(stack);
        }
        return stack;
    }

    /**
     * The selection the 1.21.1 client resolves for a variant key: the
     * overrides array scanned in reverse, first {@code stackValue >= value}
     * wins (ItemOverrides.BakedOverride.test), a miss resolving the base
     * model. Returns the model path + its sprite set, or null when the chain
     * does not resolve.
     */
    @Nullable
    private static String resolveJarSelection(final GameTestHelper helper, final int variantKey) {
        final JsonObject base = parseModel(helper, "item/blockjarfilleditem");
        if (base == null) {
            return null;
        }
        String resolved = "item/blockjarfilleditem";
        if (base.has("overrides") && base.get("overrides").isJsonArray()) {
            final List<JsonObject> overrides = new ArrayList<>();
            for (final JsonElement entry : base.getAsJsonArray("overrides")) {
                overrides.add(entry.getAsJsonObject());
            }
            // Reverse scan, first match wins — the client's own order.
            for (int i = overrides.size() - 1; i >= 0; i--) {
                final JsonObject override = overrides.get(i);
                final Integer predicateValue = customModelDataPredicate(override);
                if (predicateValue != null && variantKey >= predicateValue) {
                    resolved = override.get("model").getAsString()
                            .substring(ThaumcraftClassic.MOD_ID.length() + 1);
                    break;
                }
            }
        }
        return selectionKey(helper, resolved);
    }

    // ---------------------------------------------------------- the thaumometer

    /**
     * The thaumometer's dial resolves from the stack state: the idle stack
     * draws the base scanner, the reading stack draws the reading variant
     * (screen on tintindex 1), the selections differ, and the reading tint
     * answers the original's aspect colors.
     */
    @GameTest(template = "empty")
    public static void theThaumometerItemResolvesItsDialStateFromTheStack(final GameTestHelper helper) {
        // Idle: never mirrored (no custom_model_data) and mirrored-idle (key 0)
        // both resolve the base scanner — the override's value 1 never matches.
        final ItemStack neverMirrored = new ItemStack(CatalogTrinketsLoot.ITEM_THAUMOMETER.get());
        final ItemStack mirroredIdle = ItemThaumometerAppearance.mirror(
                new ItemStack(CatalogTrinketsLoot.ITEM_THAUMOMETER.get()));
        final String idleSelection = resolveThaumometerSelection(helper, neverMirrored);
        final String mirroredIdleSelection = resolveThaumometerSelection(helper, mirroredIdle);
        helper.assertTrue(idleSelection != null && idleSelection.equals(mirroredIdleSelection),
                "the idle thaumometer must resolve the base scanner whether or not it was mirrored: "
                        + idleSelection + " vs " + mirroredIdleSelection);

        // Reading: the scan loop's write selects the reading variant.
        final ItemStack readingAqua = ItemThaumometerAppearance.setReading(
                new ItemStack(CatalogTrinketsLoot.ITEM_THAUMOMETER.get()), "aqua");
        final ItemStack readingIgnis = ItemThaumometerAppearance.setReading(
                new ItemStack(CatalogTrinketsLoot.ITEM_THAUMOMETER.get()), "ignis");
        final String readingSelection = resolveThaumometerSelection(helper, readingAqua);
        helper.assertTrue(readingSelection != null,
                "the reading thaumometer resolves to no model — the override target is missing");
        helper.assertTrue(!readingSelection.equals(idleSelection),
                "the reading dial must resolve a different selection than idle: "
                        + readingSelection + " == " + idleSelection);
        helper.assertTrue(readingIgnis.get(DataComponents.CUSTOM_MODEL_DATA) != null
                        && readingIgnis.get(DataComponents.CUSTOM_MODEL_DATA).value()
                        == ItemThaumometerAppearance.VARIANT_READING,
                "the reading thaumometer must mirror the reading variant key");

        // The screen carries the tint layer on the reading model, and not on idle.
        helper.assertTrue(screenCarriesTintLayer("itemmeta/itemthaumometer_reading",
                ItemThaumometerAppearance.TINT_LAYER),
                "the reading model's screen faces must carry tintindex "
                        + ItemThaumometerAppearance.TINT_LAYER);
        helper.assertTrue(!screenCarriesTintLayer("item/itemthaumometer",
                ItemThaumometerAppearance.TINT_LAYER),
                "the idle model's screen must NOT carry a tintindex (it draws the published screen)");

        // The reading tint answers the original's aspect colors; idle is untinted.
        helper.assertTrue(ItemThaumometerAppearance.readingTint(readingAqua) == ORIGINAL_AQUA_COLOR,
                "the aqua reading tint is " + ItemThaumometerAppearance.readingTint(readingAqua)
                        + ", the original's aqua is " + ORIGINAL_AQUA_COLOR + " (Aspect.java:20)");
        helper.assertTrue(ItemThaumometerAppearance.readingTint(readingIgnis) == ORIGINAL_IGNIS_COLOR,
                "the ignis reading tint is " + ItemThaumometerAppearance.readingTint(readingIgnis)
                        + ", the original's ignis is " + ORIGINAL_IGNIS_COLOR + " (Aspect.java:19)");
        helper.assertTrue(ItemThaumometerAppearance.readingTint(neverMirrored)
                        == ItemThaumometerAppearance.NO_TINT,
                "the idle thaumometer must be untinted (the published screen)");
        // An unresolvable tag must not crash the resolver — it draws the published screen.
        final ItemStack unknownReading = ItemThaumometerAppearance.setReading(
                new ItemStack(CatalogTrinketsLoot.ITEM_THAUMOMETER.get()), "not_an_aspect");
        helper.assertTrue(ItemThaumometerAppearance.readingTint(unknownReading)
                        == ItemThaumometerAppearance.NO_TINT,
                "an unresolvable reading tag must fall back to the published screen");

        ThaumcraftClassic.LOGGER.info("[t_acdb5314] thaumometer dial: idle={}, reading={}",
                idleSelection, readingSelection);
        helper.succeed();
    }

    /**
     * The selection the client resolves for a thaumometer stack: the stack's
     * own mirror (missing = no override matches) through the same reverse
     * scan the client uses.
     */
    @Nullable
    private static String resolveThaumometerSelection(final GameTestHelper helper, final ItemStack stack) {
        final JsonObject base = parseModel(helper, "item/itemthaumometer");
        if (base == null) {
            return null;
        }
        final CustomModelData mirror = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        final int variantKey = mirror == null ? Integer.MIN_VALUE : mirror.value();
        String resolved = "item/itemthaumometer";
        if (base.has("overrides") && base.get("overrides").isJsonArray()) {
            final List<JsonObject> overrides = new ArrayList<>();
            for (final JsonElement entry : base.getAsJsonArray("overrides")) {
                overrides.add(entry.getAsJsonObject());
            }
            for (int i = overrides.size() - 1; i >= 0; i--) {
                final JsonObject override = overrides.get(i);
                final Integer predicateValue = customModelDataPredicate(override);
                if (predicateValue != null && variantKey >= predicateValue) {
                    resolved = override.get("model").getAsString()
                            .substring(ThaumcraftClassic.MOD_ID.length() + 1);
                    break;
                }
            }
        }
        return selectionKey(helper, resolved);
    }

    // ------------------------------------------------------------------ helpers

    /**
     * The override's {@code custom_model_data} predicate value, or null when
     * the predicate is not the object form the 1.21.1 loader requires
     * ({@code ItemOverride.Deserializer}: {@code GsonHelper.getAsJsonObject}).
     */
    @Nullable
    private static Integer customModelDataPredicate(final JsonObject override) {
        if (!override.has("predicate") || !override.get("predicate").isJsonObject()) {
            return null;
        }
        final JsonElement value = override.getAsJsonObject("predicate").get("custom_model_data");
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()
                ? value.getAsInt() : null;
    }

    /** The model path + its sprite set (the chain's non-alias texture refs). */
    @Nullable
    private static String selectionKey(final GameTestHelper helper, final String modelPath) {
        final JsonObject model = parseModel(helper, modelPath);
        if (model == null) {
            return null;
        }
        final Set<String> sprites = new TreeSet<>();
        collectSprites(helper, modelPath, sprites, new LinkedHashSet<>());
        return modelPath + sprites;
    }

    private static void collectSprites(final GameTestHelper helper, final String modelPath,
                                       final Set<String> sprites, final Set<String> seen) {
        if (!seen.add(modelPath)) {
            return;
        }
        final JsonObject model = parseModel(helper, modelPath);
        if (model == null) {
            helper.assertTrue(false, "model " + modelPath + " is missing or unparsable — the selection chain breaks");
            return;
        }
        if (model.has("textures")) {
            for (final JsonElement value : model.getAsJsonObject("textures").asMap().values()) {
                if (value.isJsonPrimitive() && !value.getAsString().startsWith("#")) {
                    sprites.add(value.getAsString());
                }
            }
        }
        if (model.has("parent") && model.get("parent").isJsonPrimitive()) {
            final String parent = model.get("parent").getAsString();
            if (parent.startsWith(ThaumcraftClassic.MOD_ID + ":")) {
                collectSprites(helper, parent.substring(ThaumcraftClassic.MOD_ID.length() + 1), sprites, seen);
            }
        }
    }

    /** True when the model's screen faces all carry the given tintindex. */
    private static boolean screenCarriesTintLayer(final String modelPath, final int tintLayer) {
        final JsonObject model = parseModelQuietly(modelPath);
        if (model == null || !model.has("elements")) {
            return false;
        }
        // The screen is the element whose faces reference the #screen texture.
        for (final JsonElement element : model.getAsJsonArray("elements")) {
            final JsonObject faces = element.getAsJsonObject().has("faces")
                    ? element.getAsJsonObject().getAsJsonObject("faces") : null;
            if (faces == null) {
                continue;
            }
            boolean isScreen = false;
            boolean allTinted = true;
            for (final JsonElement face : faces.asMap().values()) {
                final JsonObject faceObj = face.getAsJsonObject();
                final String texture = faceObj.has("texture") ? faceObj.get("texture").getAsString() : "";
                if ("#screen".equals(texture)) {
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

    @Nullable
    private static JsonObject parseModel(final GameTestHelper helper, final String modelPath) {
        final JsonObject model = parseModelQuietly(modelPath);
        if (model == null) {
            helper.assertTrue(false, "model models/" + modelPath + ".json is missing or unparsable");
        }
        return model;
    }

    @Nullable
    private static JsonObject parseModelQuietly(final String modelPath) {
        try (InputStream in = DynamicItemAppearanceGameTest.class
                .getResourceAsStream(ASSET_ROOT + "models/" + modelPath + ".json")) {
            if (in == null) {
                return null;
            }
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}