package com.jonnyutah12.thaumcraftclassic.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.blocks.VariantStateItems;
import com.jonnyutah12.thaumcraftclassic.gametest.PerMetaAppearanceExpectations.TextFamily;
import com.jonnyutah12.thaumcraftclassic.registration.ModCreativeTabs;
import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.IntStream;

/**
 * BD-17 (t_d9ff8c69): the per-meta TEXT gate — the display name and the
 * creative-tab entry of a meta family must be a function of the stack's
 * {@code thaumcraft:item_meta} / {@code minecraft:block_state} component, so
 * two metas of a family are distinguishable by text, not just by icon.
 *
 * <p><b>The expected set is the artifact, never a hardcoded list.</b> Every
 * family id, meta set and tab set the two arms below read comes from
 * {@link PerMetaAppearanceExpectations#TEXT_FAMILIES} — the same generated
 * expected set {@link PerMetaAppearanceGameTest} reads for the appearance
 * half, extended with {@code tabMetas} (the metas the original's
 * {@code getSubItems} lists in its tab, derived by
 * {@code scripts/derive_per_meta_expectations.py} from the 4.2.3.5 tree).
 * The original's mechanisms: {@code ItemResource.func_77667_c} (name =
 * unlocalizedName + "." + meta, ItemResource.java:106-108) with its
 * {@code func_150895_a} tab listing every meta but 5 (ItemResource.java:98-104);
 * {@code ItemJarFilled.func_77667_c}'s ".void" suffix on meta 3
 * (ItemJarFilled.java:72-74); {@code BlockJarItem.func_77667_c}
 * (BlockJarItem.java:18-20) with the four {@code tile.blockJar.<meta>.name}
 * keys (en_US.lang:219-222); the single-key families (ItemArcaneDoor,
 * ItemCompassStone) whose tab keeps the 1.7.10 default one meta-0 stack.</p>
 *
 * <h2>Arm 1 — distinct display names</h2>
 * For every meta of every text family the probe drives the real
 * {@code Item.getName(ItemStack)} path in both carriers (the same path
 * tooltips, {@code /give} feedback and the creative inventory use) and
 * requires: a translatable key, pairwise-distinct keys, a shipped non-empty
 * en_us.json entry per key, and pairwise-distinct values — a distinct
 * DISPLAY name, not merely a distinct key. The port's own meta domain
 * ({@code META_COUNT}/{@code VALID_METAS} or the variant block item's
 * property range, the reflection the localization harness uses) must be
 * EXACTLY the artifact's meta set, so a domain change without a re-derivation
 * reddens here by name.</p>
 *
 * <h2>Arm 2 — the expected tab</h2>
 * The thaumcraft tab's built contents (the public
 * {@link CreativeModeTab#buildContents} drive, exactly as
 * {@link CreativeTabGameTest} does it) must carry, per family, exactly the
 * artifact's {@code tabMetas}: a stack is "in the tab" when a display stack
 * of the same item resolves the same meta through the family's carrier
 * (a component-less stack resolves the item's default meta 0 — BlockJar's
 * default state is variant 0). Meta 5 of itemresource (the defunct zombie
 * brain) must NOT be in the tab, and the jar variants 1-3 must not be either:
 * the original enumerated one Warded Jar entry and every resource but the
 * brain.</p>
 *
 * <p>Lang-key resolution in the large is {@link LocalizationGameTest}'s
 * contract (every registered name has an entry; no dead entries); this probe
 * adds the per-meta distinctness and the tab placement on top.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PerMetaTextGameTest {

    private static final String LANG_PATH = "/assets/" + ThaumcraftClassic.MOD_ID + "/lang/en_us.json";

    private PerMetaTextGameTest() {
    }

    // ------------------------------------------------------------------ probes

    /**
     * Arm 1 — every meta of every artifact text family resolves its own
     * distinct display name. RED until the port ships the mechanism: today
     * blockjar's four variants all resolve the base block key (one name for
     * four metas), and the itemresource keys only resolve because
     * {@code ItemResource.getName} already emits them.
     */
    @GameTest(template = "empty")
    public static void everyExpectedMetaResolvesADistinctDisplayName(final GameTestHelper helper) {
        final JsonObject lang = loadLang();
        final List<String> failures = new ArrayList<>();
        int metasChecked = 0;

        for (final TextFamily family : PerMetaAppearanceExpectations.TEXT_FAMILIES) {
            final Item item = shippedItem(family.id(), failures);
            if (item == null) {
                continue;
            }
            // The exact-set rule: the port's own meta domain must BE the artifact's.
            final Set<Integer> portMetas = new TreeSet<>();
            for (final int meta : metasOf(item)) {
                portMetas.add(meta);
            }
            if (!portMetas.equals(family.metas())) {
                final Set<Integer> missing = new TreeSet<>(family.metas());
                missing.removeAll(portMetas);
                final Set<Integer> extra = new TreeSet<>(portMetas);
                extra.removeAll(family.metas());
                failures.add(family.id() + ": the port's meta domain " + portMetas
                        + " != the artifact's " + family.metas() + " (missing=" + missing + ", extra=" + extra
                        + ") — re-derive the artifact (scripts/derive_per_meta_expectations.py) or fix the domain");
                continue;
            }

            final Map<Integer, String> keys = new TreeMap<>();
            final Map<Integer, String> values = new TreeMap<>();
            for (final int meta : family.metas()) {
                final ItemStack stack = metaStack(item, meta);
                final String key = translatableKeyOf(item.getName(stack));
                if (key == null) {
                    failures.add(family.id() + " meta " + meta + ": getName does not resolve a translation key ("
                            + item.getName(stack).getString() + ") — the original's per-meta name mechanism is "
                            + "missing (" + family.cite() + ")");
                    continue;
                }
                keys.put(meta, key);
                if (!lang.has(key) || !lang.get(key).isJsonPrimitive() || lang.get(key).getAsString().isEmpty()) {
                    failures.add(family.id() + " meta " + meta + ": name key " + key
                            + " is not shipped in en_us.json with a non-empty value");
                    continue;
                }
                values.put(meta, lang.get(key).getAsString());
                metasChecked++;
            }
            if (keys.size() != family.metas().size()) {
                continue; // failures already recorded per meta
            }
            final Map<String, List<Integer>> byKey = new TreeMap<>();
            for (final Map.Entry<Integer, String> entry : keys.entrySet()) {
                byKey.computeIfAbsent(entry.getValue(), k -> new ArrayList<>()).add(entry.getKey());
            }
            for (final Map.Entry<String, List<Integer>> entry : byKey.entrySet()) {
                if (entry.getValue().size() > 1) {
                    failures.add(family.id() + ": metas " + entry.getValue() + " all resolve the name key "
                            + entry.getKey() + " — the original gives each meta its own (" + family.cite() + ")");
                }
            }
            final Map<String, List<Integer>> byValue = new TreeMap<>();
            for (final Map.Entry<Integer, String> entry : values.entrySet()) {
                byValue.computeIfAbsent(entry.getValue(), k -> new ArrayList<>()).add(entry.getKey());
            }
            for (final Map.Entry<String, List<Integer>> entry : byValue.entrySet()) {
                if (entry.getValue().size() > 1) {
                    failures.add(family.id() + ": metas " + entry.getValue() + " share the display name \""
                            + entry.getKey() + "\" — distinct keys must resolve distinct strings");
                }
            }
            ThaumcraftClassic.LOGGER.info("[BD-17-text] {}: {} metas, {} distinct name keys, first={}",
                    family.id(), family.metas().size(), byKey.size(),
                    keys.isEmpty() ? "-" : keys.values().iterator().next());
        }
        ThaumcraftClassic.LOGGER.info("[BD-17-text] display names: {} metas checked, {} problems",
                metasChecked, failures.size());
        helper.assertTrue(failures.isEmpty(),
                failures.size() + " per-meta display-name problems: " + preview(failures));
        helper.succeed();
    }

    /**
     * Arm 2 — the thaumcraft tab carries exactly the artifact's {@code tabMetas}
     * per family. RED until {@code ModCreativeTabs} expands the per-meta tab
     * items: today itemresource contributes one component-less entry (meta 0),
     * so metas 1-4 and 6-18 are missing from the tab the original listed.
     */
    @GameTest(template = "empty")
    public static void everyExpectedMetaResolvesTheExpectedCreativeTab(final GameTestHelper helper) {
        final List<CreativeModeTab> ours = new ArrayList<>();
        for (final CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            final ResourceLocation id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
            if (ThaumcraftClassic.MOD_ID.equals(id.getNamespace())
                    && tab.getType() != CreativeModeTab.Type.SEARCH) {
                ours.add(tab);
            }
        }
        helper.assertTrue(ours.size() == 1,
                "the original exposed exactly one tab (reference Thaumcraft.java:95 tabTC); "
                        + ours.size() + " non-search thaumcraft tabs are registered");

        final CreativeModeTab tab = ours.get(0);
        // The production drive, exactly as CreativeTabGameTest does it: the
        // game-test server never reaches the production build sites, so the
        // probe runs the shipped displayItems generator itself.
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(
                FeatureFlags.VANILLA_SET, true, helper.getLevel().registryAccess()));
        final Map<Item, Set<Integer>> tabMetasByItem = new HashMap<>();
        for (final ItemStack stack : tab.getDisplayItems()) {
            tabMetasByItem.computeIfAbsent(stack.getItem(), k -> new TreeSet<>())
                    .add(carrierValue(stack));
        }

        final List<String> failures = new ArrayList<>();
        for (final TextFamily family : PerMetaAppearanceExpectations.TEXT_FAMILIES) {
            final Item item = BuiltInRegistries.ITEM.get(
                    ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, family.id()));
            if (!ModCreativeTabs.isShippedCatalogItem(item)) {
                failures.add(family.id() + ": not a shipped catalog item — arm 1 already names it");
                continue;
            }
            final Set<Integer> expected = family.tabMetas();
            final Set<Integer> actual = tabMetasByItem.getOrDefault(item, Set.of());
            final Set<Integer> missing = new TreeSet<>(expected);
            missing.removeAll(actual);
            final Set<Integer> unexpected = new TreeSet<>(actual);
            unexpected.removeAll(expected);
            if (!missing.isEmpty() || !unexpected.isEmpty()) {
                failures.add(family.id() + ": the tab carries metas " + actual + " but the original's "
                        + "getSubItems lists " + expected + " (missing=" + missing + ", unexpected=" + unexpected
                        + "; " + family.cite() + ")");
            }
            ThaumcraftClassic.LOGGER.info("[BD-17-text] {} tab: expected {}, actual {}",
                    family.id(), expected, actual);
        }
        helper.assertTrue(failures.isEmpty(),
                failures.size() + " families' creative-tab metas disagree with the artifact: "
                        + preview(failures));
        helper.succeed();
    }

    // ------------------------------------------------------------------ helpers

    /**
     * A representative stack for one meta, in the carriers the family's name
     * resolution reads: a variant block item gets BOTH the vanilla
     * {@code block_state} component and the ported {@code item_meta}
     * (the two carriers {@code VariantStateItems.variantOf} reads, in that
     * order); every other item carries {@code item_meta} (D-018).
     */
    private static ItemStack metaStack(final Item item, final int meta) {
        final ItemStack stack = new ItemStack(item);
        if (carrierIsBlockState(item)) {
            stack.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(
                    Map.of(VariantStateItems.VARIANT_PROPERTY, Integer.toString(meta))));
        }
        stack.set(ModDataComponents.ITEM_META.get(), meta);
        return stack;
    }

    /** True when the item's block carries the {@code variant} property. */
    private static boolean carrierIsBlockState(final Item item) {
        return variantPropertyOf(item) != null;
    }

    private static Property<?> variantPropertyOf(final Item item) {
        if (item instanceof BlockItem blockItem) {
            final Property<?> variant = blockItem.getBlock().getStateDefinition()
                    .getProperty(VariantStateItems.VARIANT_PROPERTY);
            return variant instanceof IntegerProperty ? variant : null;
        }
        return null;
    }

    /**
     * The original-metadata value a display stack resolves: the block item's
     * variant (block_state first, item_meta second — the
     * {@code VariantStateItems.variantOf} order), else the item's meta,
     * defaulting to 0 when the stack carries no component (the item's default
     * state: BlockJar's default state is variant 0, and a component-less tab
     * entry IS the meta-0 stack).
     */
    private static int carrierValue(final ItemStack stack) {
        if (variantPropertyOf(stack.getItem()) != null) {
            final Integer variant = VariantStateItems.variantOf(stack);
            return variant == null ? 0 : variant;
        }
        return stack.getOrDefault(ModDataComponents.ITEM_META.get(), 0);
    }

    /** The shipped registered item for an artifact id, or null (problem recorded). */
    private static Item shippedItem(final String id, final List<String> problems) {
        final ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, id);
        if (!BuiltInRegistries.ITEM.containsKey(rl)) {
            problems.add(id + ": not registered (no registry key " + rl + ")");
            return null;
        }
        final Item item = BuiltInRegistries.ITEM.get(rl);
        if (!ModCreativeTabs.isShippedCatalogItem(item)) {
            problems.add(id + ": registered but not shipped catalog content");
            return null;
        }
        return item;
    }

    /**
     * The original-metadata domain of a shipped item — the same reflection
     * {@link PerMetaAppearanceGameTest} and the localization harness use
     * ({@code META_COUNT} contiguous, {@code VALID_METAS} sparse, a variant
     * block item's property range).
     */
    private static int[] metasOf(final Item item) {
        if (item instanceof BlockItem blockItem) {
            final Property<?> variant = blockItem.getBlock().getStateDefinition()
                    .getProperty(VariantStateItems.VARIANT_PROPERTY);
            if (variant instanceof IntegerProperty range) {
                return range.getPossibleValues().stream().mapToInt(Integer::intValue).sorted().toArray();
            }
        }
        for (Class<?> c = item.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            final Integer count = staticInt(c, "META_COUNT");
            if (count != null) {
                return IntStream.range(0, count).toArray();
            }
            final Set<?> valid = staticSet(c, "VALID_METAS");
            if (valid != null) {
                return valid.stream().mapToInt(v -> (Integer) v).sorted().toArray();
            }
        }
        return new int[] {0};
    }

    private static Integer staticInt(final Class<?> type, final String name) {
        try {
            final Field field = type.getDeclaredField(name);
            return Modifier.isStatic(field.getModifiers()) ? field.getInt(null) : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static Set<?> staticSet(final Class<?> type, final String name) {
        try {
            final Field field = type.getDeclaredField(name);
            return Modifier.isStatic(field.getModifiers()) && field.get(null) instanceof Set<?> set ? set : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** The key of a pure translatable component, or null when the name is not a lang key. */
    private static String translatableKeyOf(final Component component) {
        return component.getContents() instanceof TranslatableContents contents ? contents.getKey() : null;
    }

    private static String preview(final List<String> problems) {
        final int shown = Math.min(problems.size(), 12);
        return problems.subList(0, shown) + (problems.size() > shown ? " …(+" + (problems.size() - shown) + " more)" : "");
    }

    private static JsonObject loadLang() {
        try (InputStream in = PerMetaTextGameTest.class.getResourceAsStream(LANG_PATH)) {
            if (in == null) {
                throw new IllegalStateException(LANG_PATH + " is not on the classpath");
            }
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}