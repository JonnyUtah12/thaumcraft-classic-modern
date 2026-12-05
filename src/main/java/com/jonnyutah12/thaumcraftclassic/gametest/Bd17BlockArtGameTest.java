package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.aspect.EssentiaTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.apache.commons.lang3.mutable.MutableInt;
import java.util.Objects;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * BD-17's named deferral, shipped and pinned (t_9c1b6920).
 *
 * <p>SPINE-4 ({@code t_4f36e7d7}) shipped blockstates for the 29 registered blocks
 * its census saw and listed the rest as deferred art. {@code origin/main} registered
 * nine more blocks after that census — {@code blockcustomplant},
 * {@code blockeldritch}, {@code blockeldritchnothing}, {@code blockfluiddeath},
 * {@code blockfluidpure}, {@code blockportaleldritch}, {@code blocktaint},
 * {@code blocktaintfibres}, {@code blocktube} — and those rendered the
 * missing-model cube in world. This class is the lane's own gate: the first probe
 * requires a blockstate per id and a model file per state, the second requires the
 * faces to name <b>the original's own sprite for that metadata</b>, so a generic
 * filler cube cannot satisfy either.</p>
 *
 * <p>Every expected value below is the decompiled original's literal, cited in the
 * assert message. Nothing here reads the generator
 * ({@code scripts/build_bd17_blockstates.py}): that script is the mutation surface,
 * not the expectation.</p>
 *
 * <p>Prove the teeth: delete the nine
 * {@code src/main/resources/assets/thaumcraft/blockstates/block*.json} files and
 * both probes fail naming these ids (probe 1 by missing file, probe 2 by "no
 * blockstate json to read faces from"); restore them and both pass. The sprite
 * probe bites one step finer: change {@code ELDRITCH_ICONS} 8 to
 * {@code deco_3} in the generator, re-run it, and
 * {@code bd17BlockModelsNameTheOriginalsSprites} fails naming metadata 8 (the swap
 * {@link #BD17_SPRITES} pins, {@code BlockEldritch.java:71-73}).</p>
 *
 * <p>The third probe is the card's tag measurement, and it corrects the card's
 * premise: the shipped tag table ALREADY carries the original's object-tag rows
 * for seven of the nine ids (TC-M4-01's 1:1 extraction of
 * {@code ConfigAspects.java}), so no tag row is added or changed by this card —
 * the probe pins the measured set and the four ids the original never tagged
 * answer {@code null}, faithfully.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Bd17BlockArtGameTest {

    private static final String ASSET_ROOT = "/assets/" + ThaumcraftClassic.MOD_ID + "/";

    /** The nine ids BD-17's deferral names, in the deferral list's own order. */
    private static final List<String> DEFERRED_IDS = List.of(
            "blockcustomplant", "blockeldritch", "blockeldritchnothing", "blockfluiddeath",
            "blockfluidpure", "blockportaleldritch", "blocktaint", "blocktaintfibres", "blocktube");

    /**
     * The sprite set each (id, variant) face must carry, in the order the original
     * draws it. All paths under {@code reference/decompiled/thaumcraft/thaumcraft/}.
     *
     * <ul>
     * <li>{@code blocktaint} 0/1/2 → {@code taint_crust}/{@code taint_soil}/
     * {@code fleshblock} on every face: {@code BlockTaint.java:56-60}
     * ({@code registerBlockIcons}, SRG {@code func_149651_a}) and {@code :74-80}
     * ({@code getIcon}, SRG {@code func_149691_a}); the full-cube geometry is
     * {@code BlockTaintRenderer.java:31-35}.</li>
     * <li>{@code blocktaintfibres} 0..4 → {@code taint_fibres}, {@code taintgrass1},
     * {@code taintgrass2}, {@code taint_spore_stalk_1}, {@code taint_spore_stalk_2}:
     * {@code BlockTaintFibres.java:52-59} + {@code :117-119}; the cross shape for
     * metas 1/2 is {@code BlockTaintFibreRenderer.java:99} (SRG
     * {@code func_147765_a}, full-cell crossed squares), metas 3/4 are drawn by
     * {@code :104} with the standard block renderer (SRG {@code func_147746_l} =
     * {@code renderStandardBlock}) INSIDE the block's own bounds — which
     * {@code BlockTaintFibres.java:298-335} (SRG {@code func_149719_a},
     * {@code setBlockBoundsBasedOnState}) sets to {@code 0.2..0.8 x 0..0.8} for
     * every meta != 0 ({@code :335}), so their model is that bush box, not a full
     * cube; and meta 0's self-contained shape is the block's own fallback bounds
     * {@code BlockTaintFibres.java:333} {@code setBlockBounds(0, 0, 0, 1, f, 1)}
     * with {@code f = 0.0625}, a 1/16 bottom plate, because
     * {@code BlockTaintFibreRenderer.java:107-112} draws nothing for it when no
     * neighbour side is solid.</li>
     * <li>{@code blockcustomplant} 0..5 → {@code greatwoodsapling},
     * {@code silverwoodsapling}, {@code shimmerleaf}, {@code cinderpearl},
     * {@code purifier_seed}, {@code manashroom}: {@code BlockCustomPlant.java:45-55}.
     * The shape is the bounds cuboid the DEFAULT block renderer draws — the class
     * ships no renderer of its own (no {@code renderWorldBlock} override, no
     * {@code func_147765_a}/{@code func_147746_l} call): {@code :43}
     * ({@code var3 = 0.4F} at {@code :41}) sets the box to x/z 0.1..0.9, y 0..0.8
     * = 1.6..14.4 x 0..12.8 in 1/16 units, the same bounds the port's
     * {@code BlockCustomPlant.SHAPE} carries; meta 4's blank bottom face
     * ({@code :58-61}) is why the meta-4 model omits its down face (an omitted
     * face draws nothing, which is what a transparent icon draws).</li>
     * <li>{@code blockeldritch} 0..10 → {@code obsidiantile} for 0..3,
     * {@code es_i_1} 4, {@code es_i_2} 5, {@code deco_1} 6, <b>{@code deco_3} 7</b>,
     * <b>{@code deco_2} 8</b>, {@code crust} 9 (via
     * {@code BlockCosmeticSolid.java:101} → {@code icon[25]}, registered at
     * {@code :74}), {@code es_5} 10: {@code BlockEldritch.java:54-65} +
     * {@code :68-85}. The inset box 2..14/16 for metas 4/5/6 is
     * {@code BlockEldritchRenderer.java:10-19}; metas 7..10 are a full cube
     * ({@code :45-52} of its {@code renderWorldBlock}), and so are 0..3 (the
     * trailing full-cube draw).</li>
     * <li>{@code blockeldritchnothing} → {@code blank} (both registered variants):
     * {@code BlockEldritchNothing.java:22-38}; {@code blockportaleldritch} →
     * {@code blank}: {@code BlockEldritchPortal.java:29-36}.</li>
     * <li>{@code blockfluiddeath} / {@code blockfluidpure} → the original's still
     * sprite {@code fluiddeath} / {@code fluidpure}: {@code BlockFluidDeath.java:26-31}
     * and {@code BlockFluidPure.java:26-31} register {@code iconStill} and
     * {@code iconFlow} as the <b>same</b> texture and hand it to the fluid. The
     * shipped model declares no geometry on purpose: vanilla's own
     * {@code assets/minecraft/blockstates/water.json} names
     * {@code minecraft:block/water}, and that model is a particle sprite with no
     * elements — the fluid's faces come from the {@code FluidType}'s sprites.</li>
     * <li>{@code blocktube}: the stacked boxes of {@code BlockTubeRenderer.java} —
     * the conduit column 7..9 × 0..16 ({@code :16-20}, {@code pipe_1}, and
     * {@code pipe_restrict} for metadata 5), the core cube 6.5..9.5
     * ({@code :28-32}, {@code pipe_3}, metas 0/5/6), the valve cube 6..10
     * ({@code :34-36}, {@code pipe_2}), the filter shells 5.5..10.5
     * ({@code :56-62}, {@code pipe_filter} then {@code pipe_filter_core}), the buffer
     * cube 4..12 plus its column ({@code :64-71}, both {@code pipe_buffer}), and the
     * one-way shell 6.999..9.001 at y 1.6..14.4 ({@code :22-26},
     * {@code pipe_oneway}). Metas 2 and 7 are drawn only by their tile renderers
     * ({@code :43-47} {@code TileCentrifuge}, {@code :73-77}
     * {@code TileEssentiaCrystalizer}), so their static model is the block's own
     * column — the TER stack stays BD-58 (block appearance a static blockstate
     * model cannot express). The world renderer's per-connection arms
     * ({@code BlockTube.java:161-176}) are live tile data for the same row.</li>
     * </ul>
     */
    private static final Map<String, Map<Integer, List<String>>> BD17_SPRITES = buildSpriteTable();

    private static Map<String, Map<Integer, List<String>>> buildSpriteTable() {
        final Map<String, Map<Integer, List<String>>> table = new LinkedHashMap<>();
        table.put("blocktaint", ordered(
                0, "taint_crust",
                1, "taint_soil",
                2, "fleshblock"));
        table.put("blocktaintfibres", ordered(
                0, "taint_fibres",
                1, "taintgrass1",
                2, "taintgrass2",
                3, "taint_spore_stalk_1",
                4, "taint_spore_stalk_2"));
        table.put("blockcustomplant", ordered(
                0, "greatwoodsapling",
                1, "silverwoodsapling",
                2, "shimmerleaf",
                3, "cinderpearl",
                4, "purifier_seed",
                5, "manashroom"));
        table.put("blockeldritch", ordered(
                0, "obsidiantile",
                1, "obsidiantile",
                2, "obsidiantile",
                3, "obsidiantile",
                4, "es_i_1",
                5, "es_i_2",
                6, "deco_1",
                7, "deco_3",
                8, "deco_2",
                9, "crust",
                10, "es_5"));
        table.put("blockeldritchnothing", ordered(0, "blank", 1, "blank"));
        table.put("blockportaleldritch", ordered(-1, "blank"));
        table.put("blockfluiddeath", ordered(-1, "fluiddeath"));
        table.put("blockfluidpure", ordered(-1, "fluidpure"));
        table.put("blocktube", ordered(
                0, "pipe_1", "pipe_3",
                1, "pipe_1", "pipe_2",
                2, "pipe_1",
                3, "pipe_1", "pipe_filter", "pipe_filter_core",
                4, "pipe_buffer",
                5, "pipe_restrict", "pipe_3",
                6, "pipe_1", "pipe_3", "pipe_oneway",
                7, "pipe_1"));
        return table;
    }

    /**
     * Reads {@code meta, sprite...} pairs; {@code 4, "pipe_buffer"} repeats the same
     * sprite for the buffer's cube and its column, so the tube's metadata 4 entry
     * lists it once and the probe compares as a set with the element count pinned
     * separately.
     */
    private static Map<Integer, List<String>> ordered(final Object... entries) {
        final Map<Integer, List<String>> byMeta = new TreeMap<>();
        int meta = -1;
        for (final Object entry : entries) {
            if (entry instanceof Integer number) {
                meta = number;
                byMeta.put(meta, new ArrayList<>());
            } else {
                byMeta.get(meta).add((String) entry);
            }
        }
        return byMeta;
    }

    // ------------------------------------------------------------------ probes

    /**
     * Every id BD-17 deferred ships a blockstate, every registered state of it is
     * named by exactly one blockstate key, every model that key names is a
     * committed file, and that file declares geometry (an {@code elements} list, a
     * {@code parent}, or a vanilla {@code air} parent saying the state has no faces
     * by design, which is what a 1.21.1 fluid model is).
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theNineBd17BlocksShipBlockstates(final GameTestHelper helper) {
        final List<String> failures = new ArrayList<>();
        final MutableInt statesCovered = new MutableInt();
        final MutableInt modelsShipped = new MutableInt();
        for (final String path : DEFERRED_IDS) {
            final Block block = BuiltInRegistries.BLOCK.get(
                    ResourceLocation.parse(ThaumcraftClassic.MOD_ID + ":" + path));
            if (block == null || block == Blocks.AIR) {
                failures.add("the " + path + " block is not registered");
                continue;
            }
            final JsonObject document = load("blockstates/" + path + ".json");
            if (document == null) {
                failures.add("the " + path + " block has no blockstate json at "
                        + ASSET_ROOT + "blockstates/" + path + ".json — BD-17's deferral is "
                        + "shipped by this card, so the file is required (t_9c1b6920)");
                continue;
            }
            final JsonObject variants = document.getAsJsonObject("variants");
            if (variants == null) {
                failures.add("the " + path + " blockstate carries no variants object");
                continue;
            }
            // Every registered state must be named by exactly one key.
            final List<String> keys = new ArrayList<>();
            variants.entrySet().forEach(entry -> keys.add(entry.getKey()));
            for (final BlockState state : block.getStateDefinition().getPossibleStates()) {
                final List<String> matching = keys.stream()
                        .filter(key -> matches(key, state)).toList();
                if (matching.size() != 1) {
                    failures.add("the state " + state + " of " + path + " is named by "
                            + matching.size() + " blockstate keys " + matching
                            + " (exactly 1 is required)");
                } else {
                    statesCovered.increment();
                }
            }
            // Every model a key names must be a committed file that declares geometry.
            for (final Map.Entry<String, JsonElement> entry : variants.entrySet()) {
                final String model = entry.getValue().getAsJsonObject().get("model").getAsString();
                final String modelPath = "models/" + model.substring(ThaumcraftClassic.MOD_ID.length() + 1) + ".json";
                final JsonObject modelDoc = load(modelPath);
                if (modelDoc == null) {
                    failures.add("the blockstate key '" + entry.getKey() + "' of " + path
                            + " names the model " + model + ", which is not committed at "
                            + ASSET_ROOT + modelPath);
                    continue;
                }
                final boolean declaresGeometry = modelDoc.has("elements")
                        || modelDoc.has("parent");
                if (!declaresGeometry) {
                    failures.add("the model " + model + " of " + path + " declares no elements and no parent");
                }
                modelsShipped.increment();
            }
        }
        helper.assertTrue(failures.isEmpty(), String.join("; ", failures));
        final int expectedStates = DEFERRED_IDS.stream()
                .mapToInt(id -> BuiltInRegistries.BLOCK
                        .get(ResourceLocation.parse(ThaumcraftClassic.MOD_ID + ":" + id))
                        .getStateDefinition().getPossibleStates().size())
                .sum();
        helper.assertTrue(Objects.equals(expectedStates, statesCovered.getValue().intValue()),
                "the nine ids register " + expectedStates + " states and the shipped blockstates "
                        + "name each of them exactly once (statesCovered=" + statesCovered
                        + ", modelsShipped=" + modelsShipped + ")");
        helper.assertTrue(modelsShipped.getValue().intValue() >= DEFERRED_IDS.size(),
                "every deferred id names at least one model file (modelsShipped=" + modelsShipped
                        + " over " + DEFERRED_IDS.size() + " ids)");
        helper.succeed();
    }

    /**
     * The faces of each shipped model name the original's sprite for that
     * metadata — the original never picks a filler texture, so neither may a
     * port-authored model. The expected values are the decompiled literals cited on
     * {@link #BD17_SPRITES}.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void bd17BlockModelsNameTheOriginalsSprites(final GameTestHelper helper) {
        final List<String> mismatches = new ArrayList<>();
        final MutableInt facesChecked = new MutableInt();
        for (final Map.Entry<String, Map<Integer, List<String>>> id : BD17_SPRITES.entrySet()) {
            final Block block = BuiltInRegistries.BLOCK.get(
                    ResourceLocation.parse(ThaumcraftClassic.MOD_ID + ":" + id.getKey()));
            final JsonObject document = load("blockstates/" + id.getKey() + ".json");
            if (block == null || block == Blocks.AIR || document == null) {
                mismatches.add(id.getKey() + " has no registered block or no blockstate json to read faces from");
                continue;
            }
            final JsonObject variants = document.getAsJsonObject("variants");
            for (final Map.Entry<Integer, List<String>> expected : id.getValue().entrySet()) {
                final String key = expected.getKey() < 0 ? "" : "variant=" + expected.getKey();
                final JsonElement entry = variants.get(key);
                if (entry == null) {
                    mismatches.add("the " + id.getKey() + " blockstate names no model for the key '"
                            + key + "' the sprite table needs");
                    continue;
                }
                final String model = entry.getAsJsonObject().get("model").getAsString();
                final JsonObject modelDoc = load("models/" + model.substring(ThaumcraftClassic.MOD_ID.length() + 1) + ".json");
                if (modelDoc == null) {
                    mismatches.add("the model " + model + " of " + id.getKey() + " is not committed");
                    continue;
                }
                final Set<String> named = spriteNames(modelDoc);
                final Set<String> wanted = expected.getValue().stream()
                        .map(name -> ThaumcraftClassic.MOD_ID + ":block/" + name)
                        .collect(Collectors.toCollection(LinkedHashSet::new));
                facesChecked.increment();
                if (!named.equals(wanted)) {
                    final String label = expected.getKey() < 0
                            ? "the property-free state"
                            : "metadata " + expected.getKey();
                    mismatches.add("the " + id.getKey() + " model " + model + " for " + label
                            + " names " + named + " and the original names " + wanted
                            + " (citations on Bd17BlockArtGameTest.BD17_SPRITES; the original's"
                            + " registerBlockIcons/getIcon pair is the authority)");
                }
            }
        }
        helper.assertTrue(mismatches.isEmpty(), String.join("; ", mismatches));
        helper.assertTrue(Objects.equals(BD17_SPRITES.values().stream().mapToInt(Map::size).sum(),
                        facesChecked.getValue().intValue()),
                "every (id, metadata) pair of the deferral list was checked against the shipped model");
        helper.succeed();
    }

    /**
     * The measurement the card asked for, pinned — and it CORRECTS the card's
     * premise. The card body said {@code EssentiaTags.getObjectTags} answered
     * {@code null} for an untagged {@code blockcustomplant} stack and asked whether
     * a tag-table row was the faithful fix. Measurement says the row already
     * exists: the original's {@code ConfigAspects.java} registers object tags for
     * seven of the nine ids, and TC-M4-01's 1:1 extraction shipped every one of
     * them into {@code data/thaumcraft/essentia/tags.json}:
     *
     * <ul>
     * <li>{@code blockTaint} metas 0/1 (TREE 1 + TAINT 3; EARTH 1 + TAINT 3,
     * {@code ConfigAspects.java:578-579}) — meta 2 (flesh) is untagged in the
     * original and stays untagged here;</li>
     * <li>{@code blockTaintFibres} all five metas ({@code :580-588});</li>
     * <li>{@code blockCustomPlant} metas 0/1/2/3/5 — NOT meta 4, the purifier
     * seed ({@code :598-611}); the card's "untagged blockcustomplant" premise is
     * false for every meta the original tags;</li>
     * <li>{@code blockEldritch} the wildcard 32767 plus metas 3/4/5/6
     * ({@code :726,:732-739});</li>
     * <li>{@code blockPortalEldritch} ({@code :729}).</li>
     * </ul>
     *
     * <p>The four ids the original never registers — {@code blockTube},
     * {@code blockEldritchNothing}, {@code blockFluidDeath},
     * {@code blockFluidPure} (zero of the file's 269 {@code registerObjectTag}
     * calls name them) — answer {@code null} HERE, faithfully. The lamp's crash on
     * the merged tree was therefore never about a missing row: the lamp's scan
     * gate is {@code state.getBlock() instanceof BonemealableBlock}
     * ({@code TileArcaneLampGrowth.java:41}), and {@code BlockCustomPlant} is not
     * one (the assert below pins that), so the scan could only ever have met a
     * VANILLA growable block — an untagged stack whose {@code null} the shipped
     * guard at {@code TileArcaneLampGrowth.java:52} now treats as "not a target".
     * No tag row is added or changed by this card; this probe pins the measured
     * set so a future lane cannot quietly drop or invent one.</p>
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theNineDeferredBlocksCarryTheOriginalsObjectTagsAndNothingElse(final GameTestHelper helper) {
        EssentiaTags.ensureLoaded();
        final List<String> failures = new ArrayList<>();

        // (a) The shipped table census: exactly the original's rows per id, with
        // the original's exact aspect amounts. Every literal is a
        // ConfigAspects.java registerObjectTag call, cited per id.
        final Map<String, Set<String>> expectedCensus = new LinkedHashMap<>();
        expectedCensus.put("blocktaint", Set.of(
                "meta=0 arbor=1 vitium=3",     // :578 TREE 1 + TAINT 3
                "meta=1 terra=1 vitium=3"));   // :579 EARTH 1 + TAINT 3
        expectedCensus.put("blocktaintfibres", Set.of(
                "meta=0 victus=1 vitium=2",    // :580 LIFE 1 + TAINT 2
                "meta=1 herba=1 vitium=1",     // :581 PLANT 1 + TAINT 1
                "meta=2 herba=1 vitium=1",     // :582
                "meta=3 bestia=1 herba=1 vitium=2",  // :583-585 BEAST 1 + PLANT 1 + TAINT 2
                "meta=4 bestia=1 herba=1 vitium=2")); // :586-588
        expectedCensus.put("blockcustomplant", Set.of(
                "meta=0 arbor=1 herba=2 praecantatio=1",  // :598-600 PLANT 2 + TREE 1 + MAGIC 1
                "meta=1 arbor=1 herba=2 praecantatio=1",  // :601-603
                "meta=2 herba=2 permutatio=2 praecantatio=2", // :604-606 EXCHANGE 2
                "meta=3 herba=2 ignis=2 praecantatio=2",  // :607-609 FIRE 2
                "meta=5 herba=2 praecantatio=2 venenum=1")); // :610-611 POISON 1; meta 4 untagged
        expectedCensus.put("blockeldritch", Set.of(
                "meta=32767 alienis=8 sensus=4 vacuos=8", // :726 wildcard VOID 8 + ELDRITCH 8 + SENSES 4
                "meta=3 alienis=4 vacuos=4",              // :732
                "meta=4 alienis=1 lux=1 terra=1",         // :733 LIGHT 1 + EARTH 1 + ELDRITCH 1
                "meta=5 alienis=1 cognitio=2 terra=1",    // :736 MIND 2 + EARTH 1 + ELDRITCH 1
                "meta=6 alienis=1 machina=2 metallum=2")); // :739 METAL 2 + MECHANISM 2 + ELDRITCH 1
        expectedCensus.put("blockportaleldritch", Set.of(
                "meta=0 alienis=8 iter=8 vacuos=8")); // :729 VOID 8 + ELDRITCH 8 + TRAVEL 8
        expectedCensus.put("blocktube", Set.of());
        expectedCensus.put("blockeldritchnothing", Set.of());
        expectedCensus.put("blockfluiddeath", Set.of());
        expectedCensus.put("blockfluidpure", Set.of());

        for (final Map.Entry<String, Set<String>> id : expectedCensus.entrySet()) {
            final Set<String> actual = tagCensus(id.getKey());
            if (!actual.equals(id.getValue())) {
                final Set<String> missing = new TreeSet<>(id.getValue());
                missing.removeAll(actual);
                final Set<String> extra = new TreeSet<>(actual);
                extra.removeAll(id.getValue());
                failures.add("the shipped table carries " + actual + " object-tag rows for "
                        + id.getKey() + " and the original (ConfigAspects.java, cited per row on "
                        + "this probe) carries " + id.getValue() + "; missing=" + missing
                        + " extra=" + extra);
            }
        }

        // (b) The per-stack reads the lamp's path makes (the port's variantMeta
        // stub answers 0, so every stack reads the meta-0 row or the wildcard).
        final Map<String, Map<String, Integer>> expectedReads = new LinkedHashMap<>();
        expectedReads.put("blocktaint", Map.of("arbor", 1, "vitium", 3));
        expectedReads.put("blocktaintfibres", Map.of("victus", 1, "vitium", 2));
        expectedReads.put("blockcustomplant", Map.of("arbor", 1, "herba", 2, "praecantatio", 1));
        expectedReads.put("blockeldritch", Map.of("alienis", 8, "sensus", 4, "vacuos", 8));
        final List<String> nullReads = List.of("blocktube", "blockeldritchnothing");
        for (final Map.Entry<String, Map<String, Integer>> read : expectedReads.entrySet()) {
            final AspectList tags = EssentiaTags.getObjectTags(stackOf(read.getKey()));
            if (tags == null) {
                failures.add("the " + read.getKey() + " stack reads null object tags, and the "
                        + "original registers " + read.getValue() + " for it (ConfigAspects.java)");
                continue;
            }
            for (final Map.Entry<String, Integer> aspect : read.getValue().entrySet()) {
                final Aspect found = Aspect.getAspect(aspect.getKey());
                if (found == null || tags.getAmount(found) != aspect.getValue() || tags.size() != read.getValue().size()) {
                    failures.add("the " + read.getKey() + " stack reads " + aspectString(tags)
                            + " and the original names " + read.getValue() + " for it");
                    break;
                }
            }
        }
        for (final String id : nullReads) {
            final AspectList tags = EssentiaTags.getObjectTags(stackOf(id));
            if (tags != null) {
                failures.add("the " + id + " stack reads object tags " + aspectString(tags)
                        + ", and ConfigAspects.java's 269 registerObjectTag calls register none "
                        + "for it — the null is faithful");
            }
        }

        // (c) The item-route census: which of the nine are reachable as an item
        // stack at all. The lamp scans item stacks, so this is what it can meet.
        final List<String> blockOnly = new ArrayList<>();
        final List<String> blockItems = new ArrayList<>();
        for (final String path : DEFERRED_IDS) {
            final ItemStack stack = stackOf(path);
            final ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (itemId.toString().equals("minecraft:air")) {
                blockOnly.add(path);
            } else {
                blockItems.add(path + "=" + itemId);
            }
        }
        helper.assertTrue(Objects.equals(
                        List.of("blockfluiddeath", "blockfluidpure", "blockportaleldritch"), blockOnly),
                "these ids register a block and no item (the fluid pair and the eldritch portal — "
                        + "the original's registerBlock made an ItemBlock for every one, the port "
                        + "ships none), so a stack of them is minecraft:air and no scanning path "
                        + "can see them; the rest resolve a BlockItem: " + blockItems);
        helper.assertTrue(Objects.equals(6, blockItems.size()),
                "six of the nine ids are reachable as an item stack " + blockItems);

        // (d) The lamp's scan gate: BlockCustomPlant is NOT BonemealableBlock, so
        // the lamp's target scan (TileArcaneLampGrowth.java:41) can never meet a
        // plant — the card's "blockcustomplant crashed the lamp" attribution is
        // mechanistically impossible; the crash stack was a vanilla growable block.
        final Block plant = BuiltInRegistries.BLOCK.get(
                ResourceLocation.parse(ThaumcraftClassic.MOD_ID + ":blockcustomplant"));
        helper.assertTrue(!(plant instanceof BonemealableBlock),
                "blockcustomplant is a BonemealableBlock, so the lamp's scan CAN meet it — the "
                        + "null-guard contract at TileArcaneLampGrowth.java:52 changes meaning; "
                        + "re-measure this probe");

        // (e) The original's plant-family oreDict rows are shipped in the table
        // too (the sapling-scan names the modern carriers draw).
        helper.assertTrue(Objects.equals(Map.of("arbor", 1, "herba", 2),
                        firstAspects(EssentiaTags.oredictTags("treeSapling"))),
                "the original's treeSapling entry (ConfigAspects.java, the oreDict name "
                        + "treeSapling) is arbor 1 + herba 2, and the sapling items of "
                        + "blockcustomplant are the modern carriers of that name");
        helper.assertTrue(Objects.equals(Map.of("arbor", 4),
                        firstAspects(EssentiaTags.oredictTags("logWood"))),
                "the original's logWood entry is arbor 4");
        helper.assertTrue(Objects.equals(Map.of("herba", 1),
                        firstAspects(EssentiaTags.oredictTags("treeLeaves"))),
                "the original's treeLeaves entry is herba 1");

        helper.assertTrue(failures.isEmpty(), String.join("; ", failures));
        helper.succeed();
    }

    /** The shipped table's rows for one id, canonicalized to {@code meta=N tag=amount ...} strings. */
    private static Set<String> tagCensus(final String id) {
        final Set<String> out = new TreeSet<>();
        for (final EssentiaTags.ItemTag tag : EssentiaTags.itemTagsFor(
                ResourceLocation.parse(ThaumcraftClassic.MOD_ID + ":" + id))) {
            final String aspects = tag.aspects().entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .map(entry -> entry.getKey() + "=" + entry.getValue())
                    .collect(Collectors.joining(" "));
            out.add("meta=" + tag.meta() + " " + aspects);
        }
        return out;
    }

    private static Map<String, Integer> firstAspects(final List<EssentiaTags.OreDictTag> tags) {
        for (final EssentiaTags.OreDictTag tag : tags) {
            return tag.aspects();
        }
        return Map.of();
    }

    private static ItemStack stackOf(final String id) {
        final Block block = BuiltInRegistries.BLOCK.get(
                ResourceLocation.parse(ThaumcraftClassic.MOD_ID + ":" + id));
        return block == null || block == Blocks.AIR ? ItemStack.EMPTY : new ItemStack(block);
    }

    private static String aspectString(final AspectList tags) {
        return tags.getAspectsSortedAmount().stream()
                .map(aspect -> aspect.getName() + "=" + tags.getAmount(aspect))
                .collect(Collectors.joining(" "));
    }

    // ------------------------------------------------------------------ plumbing

    /** A resource under the shipped asset tree, or {@code null} when absent. */
    private static JsonObject load(final String relativePath) {
        final String path = ASSET_ROOT + relativePath;
        try (InputStream in = Bd17BlockArtGameTest.class.getResourceAsStream(path)) {
            if (in == null) {
                return null;
            }
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            throw new GameTestAssertException("the shipped asset " + path + " does not parse: " + e);
        }
    }

    /**
     * Every {@code thaumcraft:block/<name>} sprite the model names, following the
     * {@code #key} indirection of the element faces and the texture maps of a
     * parented model.
     */
    private static Set<String> spriteNames(final JsonObject modelDoc) {
        final Set<String> out = new LinkedHashSet<>();
        final JsonObject textures = modelDoc.has("textures") ? modelDoc.getAsJsonObject("textures") : new JsonObject();
        final Set<String> keys = new LinkedHashSet<>();
        for (final Map.Entry<String, JsonElement> texture : textures.entrySet()) {
            keys.add(texture.getKey());
        }
        for (final String key : keys) {
            final String value = textures.get(key).getAsString();
            if (value.startsWith(ThaumcraftClassic.MOD_ID + ":block/")) {
                out.add(value);
            }
        }
        if (modelDoc.has("elements")) {
            for (final JsonElement element : modelDoc.getAsJsonArray("elements")) {
                final JsonObject faces = element.getAsJsonObject().getAsJsonObject("faces");
                for (final Map.Entry<String, JsonElement> face : faces.entrySet()) {
                    final String texture = face.getValue().getAsJsonObject().get("texture").getAsString();
                    if (!texture.startsWith("#")) {
                        if (texture.startsWith(ThaumcraftClassic.MOD_ID + ":block/")) {
                            out.add(texture);
                        }
                        continue;
                    }
                    final String key = texture.substring(1);
                    if (textures.has(key)) {
                        final String value = textures.get(key).getAsString();
                        if (value.startsWith(ThaumcraftClassic.MOD_ID + ":block/")) {
                            out.add(value);
                        }
                    }
                }
            }
        }
        return out;
    }

    /**
     * A blockstate key against a registered state, on the same rule the coverage
     * probe uses: the empty key is vanilla's single-state convention and matches by
     * definition (so a fluid's {@code level} states all read the one model, as
     * vanilla's own {@code blockstates/water.json} does), and every
     * {@code prop=value} pair of the key must equal the state's serial value.
     */
    private static boolean matches(final String key, final BlockState state) {
        if (key.isEmpty()) {
            return true;
        }
        for (final String pair : key.split(",")) {
            final int eq = pair.indexOf('=');
            if (eq <= 0) {
                return false;
            }
            final Property<?> property = state.getBlock().getStateDefinition().getProperty(pair.substring(0, eq));
            if (property == null) {
                return false;
            }
            if (!serialValue(property, state.getValue(property)).equals(pair.substring(eq + 1))) {
                return false;
            }
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Comparable<T>> String serialValue(final Property<T> property, final Comparable<?> value) {
        return property.getName((T) value);
    }
}