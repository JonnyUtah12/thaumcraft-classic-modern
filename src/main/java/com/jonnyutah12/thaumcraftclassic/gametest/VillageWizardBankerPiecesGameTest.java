package com.jonnyutah12.thaumcraftclassic.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * The ROUTE A village pieces in the live server (TC-M5-05c-fu1-impl,
 * t_eba4ae68; fu1 ruling comment 842). Proves the three load-bearing facts
 * a static review cannot show:
 *
 * <ol><li>the ten same-id {@code village/<type>[/zombie]/houses} pool forks
 * actually REPLACE the vanilla pools (top-pack-wins,
 * {@code RegistryDataLoader#loadContentsFromManager}) and each fork is
 * COMPLETE — every vanilla weight-sum preserved plus the wizard element at
 * literal weight 15 and the banker element at literal weight 25
 * ({@code VillageWizardManager.java:45-46} / {@code VillageBankerManager.java:38-39});</li>
 * <li>the two {@code .nbt} templates load through the game's own
 * {@link StructureTemplateManager} and match the replayed procedural spec
 * (dimensions, material census, loot chest, entrance jigsaw);</li>
 * <li>the embedded profession villagers and the {@code towerChestContents}
 * loot table ship with the literals the reference carries.</li></ol>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VillageWizardBankerPiecesGameTest {

    private VillageWizardBankerPiecesGameTest() {
    }

    private static final ResourceLocation WIZARD =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "village/wizard_tower");
    private static final ResourceLocation BANKER =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "village/banker_home");

    /** pool path -> {vanilla element weight-sum, vanilla element count} — the
     * fu1 analysis §2 table, re-measured from the shipped 1.21.1 datapack by
     * scripts/fork_village_house_pools.py (which refuses to emit on drift). */
    private static final Map<String, int[]> VANILLA_POOLS = Map.of(
            "village/plains/houses", new int[] {87, 37},
            "village/desert/houses", new int[] {72, 29},
            "village/savanna/houses", new int[] {81, 32},
            "village/snowy/houses", new int[] {68, 31},
            "village/taiga/houses", new int[] {76, 28},
            "village/plains/zombie/houses", new int[] {83, 36},
            "village/desert/zombie/houses", new int[] {68, 29},
            "village/savanna/zombie/houses", new int[] {72, 32},
            "village/snowy/zombie/houses", new int[] {65, 31},
            "village/taiga/zombie/houses", new int[] {74, 27});

    /** The ten {@code WeightedRandomChestContent} rows of
     * {@code ComponentWizardTower.java:19-30} verbatim:
     * {name, weight, minItems, maxItems, item_meta or -1}. */
    private static final Object[][] TOWER_LOOT = {
            {"minecraft:glowstone_dust", 3, 1, 3, -1},
            {"minecraft:glass_bottle", 10, 1, 5, -1},
            {"minecraft:gold_nugget", 5, 1, 3, -1},
            {"minecraft:fire_charge", 5, 1, 1, -1},
            {"minecraft:skeleton_skull", 3, 1, 1, -1},
            {"thaumcraft:itemresource", 20, 1, 3, 9},
            {"thaumcraft:itemresource", 5, 1, 1, 0},
            {"thaumcraft:itemresource", 5, 1, 1, 1},
            {"thaumcraft:itemresource", 5, 1, 2, 2},
            {"thaumcraft:itemthaumonomicon", 20, 1, 1, -1},
    };

    private static StructureTemplatePool pool(GameTestHelper helper, String path) {
        Registry<StructureTemplatePool> pools =
                helper.getLevel().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        return pools.get(ResourceKey.create(Registries.TEMPLATE_POOL, ResourceLocation.parse(path)));
    }

    /**
     * Every forked pool: present in the live registry, its expanded draw list
     * (weights expand into copies — {@code StructureTemplatePool} ctor) sums
     * to the vanilla weight-sum + 15 + 25, and the two thaumcraft elements
     * occur exactly 15 / 25 times. A partial fork (vanilla entries lost to
     * the wholesale same-id replacement) fails the vanilla-sum assertion.
     */
    @GameTest(template = "empty")
    public static void housesPoolsForkComplete(final GameTestHelper helper) {
        final StructureTemplateManager mgr = helper.getLevel().getServer().getStructureManager();
        final StructureTemplate wizard = mgr.getOrCreate(WIZARD);
        final StructureTemplate banker = mgr.getOrCreate(BANKER);
        helper.assertTrue(wizard.getSize().getX() > 0, "wizard_tower template did not load");
        helper.assertTrue(banker.getSize().getX() > 0, "banker_home template did not load");
        for (final Map.Entry<String, int[]> entry : VANILLA_POOLS.entrySet()) {
            final String path = entry.getKey();
            final int vanillaWeight = entry.getValue()[0];
            final StructureTemplatePool pool = pool(helper, path);
            helper.assertTrue(pool != null, "pool " + path + " missing from the live registry");
            final List<StructurePoolElement> expanded = pool.getShuffledTemplates(RandomSource.create(42L));
            helper.assertTrue(expanded.size() == vanillaWeight + 15 + 25,
                    "pool " + path + " expanded size " + expanded.size()
                            + " != vanilla " + vanillaWeight + " + 15 + 25");
            int wizardCount = 0;
            int bankerCount = 0;
            for (final StructurePoolElement element : expanded) {
                if (elementIs(element, mgr, wizard)) {
                    wizardCount++;
                } else if (elementIs(element, mgr, banker)) {
                    bankerCount++;
                }
            }
            helper.assertTrue(wizardCount == 15, "pool " + path + " wizard weight " + wizardCount + " != 15");
            helper.assertTrue(bankerCount == 25, "pool " + path + " banker weight " + bankerCount + " != 25");
        }
    
        helper.succeed();}

    /**
     * Identity of a pool element without touching the private location field:
     * the element's template size plus its jigsaw signature (positions and
     * name/pool pairs). No vanilla village house is 6x13x6 or 5x7x7 with a
     * lone {@code building_entrance} pointing at {@code minecraft:empty}.
     */
    private static boolean elementIs(final StructurePoolElement element,
                                     final StructureTemplateManager mgr,
                                     final StructureTemplate template) {
        if (!(element instanceof SinglePoolElement)) {
            return false;
        }
        final Vec3i size = element.getSize(mgr, Rotation.NONE);
        final Vec3i want = template.getSize();
        if (size.getX() != want.getX() || size.getY() != want.getY() || size.getZ() != want.getZ()) {
            return false;
        }
        return jigsawSignature(element.getShuffledJigsawBlocks(mgr, BlockPos.ZERO,
                        Rotation.NONE, RandomSource.create(0L)))
                .equals(jigsawSignature(template.filterBlocks(BlockPos.ZERO,
                        new StructurePlaceSettings(), Blocks.JIGSAW)));
    }

    private static String jigsawSignature(final List<StructureTemplate.StructureBlockInfo> jigsaws) {
        final List<String> parts = jigsaws.stream()
                .map(info -> info.pos() + "|" + (info.nbt() == null ? "-"
                        : info.nbt().getString("name") + "," + info.nbt().getString("pool")))
                .sorted().toList();
        return String.join(";", parts);
    }

    private static int count(final StructureTemplate template, final Block block) {
        return template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), block).size();
    }

    private static void assertCount(final GameTestHelper helper, final StructureTemplate template,
                                    final Block block, final int expected) {
        final int got = count(template, block);
        helper.assertTrue(got == expected,
                block.getDescriptionId() + " count " + got + " != " + expected);
    }

    /**
     * The tower template matches the replayed {@code ComponentWizardTower}
     * spec: 6x13x6 bb (the original's inclusive 0..5 / 0..12 / 0..5), the
     * material census of the parsed+hand-ported build, the loot chest with
     * its {@code towerChestContents} successor table, and the
     * {@code building_entrance} jigsaw on the door cell.
     */
    @GameTest(template = "empty")
    public static void wizardTowerTemplateMatchesProceduralSpec(final GameTestHelper helper) {
        final StructureTemplate template = helper.getLevel().getServer().getStructureManager()
                .get(WIZARD).orElseThrow();
        helper.assertTrue(template.getSize().getX() == 6 && template.getSize().getY() == 13
                && template.getSize().getZ() == 6, "tower size " + template.getSize() + " != 6,13,6");
        assertCount(helper, template, Blocks.COBBLESTONE, 136);
        assertCount(helper, template, Blocks.MOSSY_COBBLESTONE, 12);
        assertCount(helper, template, Blocks.OAK_PLANKS, 24);
        assertCount(helper, template, Blocks.GLASS_PANE, 6);
        assertCount(helper, template, Blocks.LADDER, 9);
        assertCount(helper, template, Blocks.OAK_TRAPDOOR, 1);
        assertCount(helper, template, Blocks.GLOWSTONE, 1);
        assertCount(helper, template, Blocks.OAK_DOOR, 1);
        assertCount(helper, template, Blocks.CHEST, 1);
        assertCount(helper, template, Blocks.JIGSAW, 1);
        final StructureTemplate.StructureBlockInfo chest =
                template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.CHEST).get(0);
        helper.assertTrue(chest.pos().equals(new BlockPos(2, 6, 2)), "chest not at (2,6,2)");
        helper.assertTrue(chest.nbt() != null
                        && "thaumcraft:chests/wizard_tower".equals(chest.nbt().getString("LootTable")),
                "chest has no towerChestContents LootTable tag");
        final StructureTemplate.StructureBlockInfo jigsaw =
                template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.JIGSAW).get(0);
        helper.assertTrue(jigsaw.pos().equals(new BlockPos(3, 0, 0)), "entrance jigsaw not at (3,0,0)");
        helper.assertTrue(jigsaw.nbt() != null
                        && "minecraft:building_entrance".equals(jigsaw.nbt().getString("name")),
                "jigsaw is not a building_entrance");
    
        helper.succeed();}

    /** The banker home counterpart (5x7x7 — bb widened 1 in z for the
     * entrance cell; no chest per the reference). */
    @GameTest(template = "empty")
    public static void bankerHomeTemplateMatchesProceduralSpec(final GameTestHelper helper) {
        final StructureTemplate template = helper.getLevel().getServer().getStructureManager()
                .get(BANKER).orElseThrow();
        helper.assertTrue(template.getSize().getX() == 5 && template.getSize().getY() == 7
                && template.getSize().getZ() == 7, "banker size " + template.getSize() + " != 5,7,7");
        assertCount(helper, template, Blocks.COBBLESTONE, 14);
        assertCount(helper, template, Blocks.DIRT, 6);
        assertCount(helper, template, Blocks.OAK_LOG, 28);
        assertCount(helper, template, Blocks.OAK_PLANKS, 26);
        assertCount(helper, template, Blocks.IRON_BARS, 2);
        assertCount(helper, template, Blocks.OAK_DOOR, 1);
        assertCount(helper, template, Blocks.COBBLESTONE_WALL, 1);
        assertCount(helper, template, Blocks.STONE_PRESSURE_PLATE, 1);
        assertCount(helper, template, Blocks.CHEST, 0);
        assertCount(helper, template, Blocks.JIGSAW, 1);
        final StructureTemplate.StructureBlockInfo jigsaw =
                template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.JIGSAW).get(0);
        helper.assertTrue(jigsaw.pos().equals(new BlockPos(1, 0, 0)), "entrance jigsaw not at (1,0,0)");
        helper.assertTrue("minecraft:building_entrance".equals(jigsaw.nbt().getString("name")),
                "jigsaw is not a building_entrance");
    
        helper.succeed();}

    private static CompoundTag readShippedTemplate(final GameTestHelper helper, final ResourceLocation loc)
            throws Exception {
        try (InputStream in = helper.getLevel().getServer().getResourceManager().open(
                ResourceLocation.fromNamespaceAndPath(loc.getNamespace(),
                        "structure/" + loc.getPath() + ".nbt"))) {
            return NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
        }
    }

    /**
     * The modern successor of the original's {@code func_74888_b} villager-type
     * hook ({@code ComponentWizardTower.java:113} -> {@code entWizardId},
     * {@code ComponentBankerHome.java:114} -> {@code entBankerId}): each
     * template embeds one villager carrying the live profession registered by
     * the fu3 lane.
     */
    @GameTest(template = "empty")
    public static void houseTemplatesEmbedProfessionVillagers(final GameTestHelper helper) throws Exception {
        assertEmbeddedVillager(helper, WIZARD, "thaumcraft:wizard");
        assertEmbeddedVillager(helper, BANKER, "thaumcraft:banker");
        // the professions must actually be the live registry entries
        final var professions = helper.getLevel().registryAccess()
                .registryOrThrow(Registries.VILLAGER_PROFESSION);
        helper.assertTrue(professions.containsKey(ResourceLocation.parse("thaumcraft:wizard")),
                "thaumcraft:wizard profession not registered");
        helper.assertTrue(professions.containsKey(ResourceLocation.parse("thaumcraft:banker")),
                "thaumcraft:banker profession not registered");
    
        helper.succeed();}

    private static void assertEmbeddedVillager(final GameTestHelper helper, final ResourceLocation template,
                                               final String profession) throws Exception {
        final ListTag entities = readShippedTemplate(helper, template).getList("entities", 10);
        helper.assertTrue(entities.size() == 1, template + " embeds " + entities.size() + " entities, want 1");
        final CompoundTag nbt = entities.getCompound(0).getCompound("nbt");
        helper.assertTrue("minecraft:villager".equals(nbt.getString("id")),
                template + " entity is not a villager");
        helper.assertTrue(profession.equals(nbt.getCompound("VillagerData").getString("profession")),
                template + " villager profession "
                        + nbt.getCompound("VillagerData").getString("profession") + " != " + profession);
    }

    /**
     * {@code towerChestContents} ({@code ComponentWizardTower.java:19-30} +
     * the {@code ChestGenHooks("towerChestContents", ..., 4, 9)} at :105) as
     * a live loot table: it resolves through the datapack registry and the
     * shipped JSON carries every literal — rolls uniform 4..9 and the ten
     * entries with their exact weights, count ranges and item metas.
     */
    @GameTest(template = "empty")
    public static void towerChestLootTableShipsLiteralsVerbatim(final GameTestHelper helper) throws Exception {
        final LootTable table = helper.getLevel().getServer().reloadableRegistries()
                .getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "chests/wizard_tower")));
        helper.assertTrue(table != null, "thaumcraft:chests/wizard_tower did not resolve");
        final JsonObject root;
        try (InputStream in = helper.getLevel().getServer().getResourceManager().open(
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "loot_table/chests/wizard_tower.json"))) {
            root = JsonParser.parseReader(new java.io.InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
        final JsonObject pool = root.getAsJsonArray("pools").get(0).getAsJsonObject();
        final JsonObject rolls = pool.getAsJsonObject("rolls");
        helper.assertTrue(rolls.get("min").getAsInt() == 4 && rolls.get("max").getAsInt() == 9,
                "rolls not uniform 4..9");
        final JsonArray entries = pool.getAsJsonArray("entries");
        helper.assertTrue(entries.size() == TOWER_LOOT.length,
                "entry count " + entries.size() + " != " + TOWER_LOOT.length);
        for (int i = 0; i < TOWER_LOOT.length; i++) {
            final JsonObject entry = entries.get(i).getAsJsonObject();
            final String name = (String) TOWER_LOOT[i][0];
            helper.assertTrue(name.equals(entry.get("name").getAsString()),
                    "entry " + i + " name " + entry.get("name").getAsString() + " != " + name);
            helper.assertTrue(((Number) TOWER_LOOT[i][1]).intValue() == entry.get("weight").getAsInt(),
                    "entry " + i + " weight wrong for " + name);
            final int min = ((Number) TOWER_LOOT[i][2]).intValue();
            final int max = ((Number) TOWER_LOOT[i][3]).intValue();
            final int meta = ((Number) TOWER_LOOT[i][4]).intValue();
            boolean sawCount = min == 1 && max == 1;
            boolean sawMeta = meta < 0;
            final JsonArray functions = entry.has("functions") ? entry.getAsJsonArray("functions") : new JsonArray();
            for (final var fnEl : functions) {
                final JsonObject fn = fnEl.getAsJsonObject();
                if ("minecraft:set_count".equals(fn.get("function").getAsString())) {
                    final JsonObject count = fn.getAsJsonObject("count");
                    helper.assertTrue(count.get("min").getAsInt() == min && count.get("max").getAsInt() == max,
                            "entry " + i + " count not uniform " + min + ".." + max);
                    sawCount = true;
                }
                if ("minecraft:set_components".equals(fn.get("function").getAsString())) {
                    helper.assertTrue(fn.getAsJsonObject("components").get("thaumcraft:item_meta").getAsInt() == meta,
                            "entry " + i + " item_meta != " + meta);
                    sawMeta = true;
                }
            }
            helper.assertTrue(sawCount, "entry " + i + " missing set_count " + min + ".." + max);
            helper.assertTrue(sawMeta, "entry " + i + " missing set_components meta " + meta);
        }
    
        helper.succeed();}
}
