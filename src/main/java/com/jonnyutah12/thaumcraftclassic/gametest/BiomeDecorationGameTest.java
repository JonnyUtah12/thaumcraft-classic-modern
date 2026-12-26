package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockManaPod;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogResources;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTaint;
import com.jonnyutah12.thaumcraftclassic.taint.TaintBiomes;
import com.jonnyutah12.thaumcraftclassic.tiles.TileManaPod;
import com.jonnyutah12.thaumcraftclassic.worldgen.MagicalForestDecorationFeature;
import com.jonnyutah12.thaumcraftclassic.worldgen.TaintDecorationFeature;
import com.jonnyutah12.thaumcraftclassic.worldgen.TcBiomes;
import com.jonnyutah12.thaumcraftclassic.worldgen.WorldGenBigMagicTree;
import com.jonnyutah12.thaumcraftclassic.worldgen.WorldGenManaPods;
import java.util.Optional;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Magical-forest / taint biome decoration probes (TC-M5-05c-fu2): the
 * big-magic tree composition, the mana-pod gate, the two decoration-feature
 * replays on a seeded grass field, and the shipped biome JSONs' decoded
 * content (spawners, colours, feature wiring, tag membership).
 *
 * <p>Layout: each probe runs on its own {@code gametest_pad_32} template (a
 * 32x32 all-air footprint) and anchors EVERY write to
 * {@code helper.absolutePos(BlockPos.ZERO)} — its own template corner. The
 * {@code empty} template is 1x1x1, so the harness force-loads only the pad
 * corner's CHUNK and writes outside a loaded chunk are dropped silently
 * (docs/testing.md#pad-write-lands-only-in-a-loaded-chunk); absolute
 * world-origin coordinates are NOT a safe substitute either — the origin is
 * spawn-loaded but carries uncontrolled generated terrain that buries the
 * fixture (measured: generators "refused a clear grass field", mana-pod
 * cells full of origin stone). The 32-wide pad force-loads every chunk the
 * 16x16 field (corner x0..15 z0..15) and the feature scatter around it touch,
 * and keeps neighbouring pads off the cells (CrucibleGameTest's precedent).
 * No probe reads or counts outside its own field, so concurrent probes cannot
 * interfere.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BiomeDecorationGameTest {

    private static final int SIDE = 16;
    private static final int FLOOR_Y = 4;

    @GameTest(template = "gametest_pad_32", timeoutTicks = 6000)
    public static void bigMagicTreeComposition(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final BlockPos corner = helper.absolutePos(BlockPos.ZERO);
        fillGrassFloor(level, corner);
        final BlockPos base = corner.offset(8, FLOOR_Y + 1, 8);
        final boolean grown = new WorldGenBigMagicTree()
                .generate(level, new Random(0xB16ACL), base);
        helper.assertTrue(grown, "big-magic generator refused a clear grass field");

        int trunk = 0;
        int leaves = 0;
        for (final BlockPos pos : region(corner)) {
            final BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.OAK_LOG)) {
                trunk++;
            } else if (state.is(Blocks.OAK_LEAVES)) {
                leaves++;
            }
        }
        // heightLimit 11..22 with the big-oak attenuation: a real crown and
        // trunk, not a stub.
        helper.assertTrue(trunk >= 10, "big-magic trunk cells " + trunk + " below 10");
        helper.assertTrue(leaves >= 40, "big-magic leaf cells " + leaves + " below 40");
        helper.succeed();
    }

    @GameTest(template = "gametest_pad_32", timeoutTicks = 6000)
    public static void manaPodGate(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final BlockPos corner = helper.absolutePos(BlockPos.ZERO);
        // Fixture: solid floor at FLOOR_Y-1, air at FLOOR_Y and FLOOR_Y+1,
        // an oak log at FLOOR_Y+2 — the pod cell (FLOOR_Y+1) has air below
        // and a log directly above, so the FIRST walk step is the attempt.
        final BlockPos cell = corner.offset(8, FLOOR_Y + 1, 8);
        fillPodFixture(level, corner, cell);
        // Paint the whole 16x16 quadrant, not just the cell's column:
        // level.getBiome is BiomeManager's zoom/fiddle lookup — per axis it
        // reads (pos-2)>>2 or that +1, i.e. a quart cell NEIGHBOURING the
        // queried block, and which one it picks is a function of the world
        // seed (BiomeManager#getBiome + getFiddledDistance). A single-column
        // paint leaves that pick free to read an unpainted neighbour — a
        // seed-rate flake (measured at 702b1f1b: CI red on both arms, local
        // green on the same sha). Biomes are regions, not columns; paint the
        // region. Blocks 0..15 cover quart cells 0..3, a superset of every
        // zoom candidate of the cell at 8.
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                paintBiome(level, corner.offset(dx, FLOOR_Y + 1, dz), TcBiomes.MAGICAL_FOREST);
            }
        }
        helper.assertTrue(level.getBiome(cell).is(TcBiomes.MAGICAL_FOREST),
                "the biome paint did not take at the cell: " + level.getBiome(cell).unwrapKey()
                        + " | cell=" + cell);
        new WorldGenManaPods().generate(level, new Random(0x9AD5L), cell);
        final BlockState pod = level.getBlockState(cell);
        helper.assertTrue(pod.is(CatalogResources.BLOCK_MANA_POD.get()),
                "no mana pod under the log in a painted magical biome: " + pod
                        + " | above=" + level.getBlockState(cell.above())
                        + " | biome=" + level.getBiome(cell).unwrapKey()
                        + " | height=" + level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                                cell.getX(), cell.getZ()));
        helper.assertTrue(pod.getValue(BlockManaPod.AGE) >= 2 && pod.getValue(BlockManaPod.AGE) <= 6,
                "mana pod age outside 2..6: " + pod);
        helper.assertTrue(level.getBlockEntity(cell) instanceof TileManaPod,
                "mana pod block entity missing");

        // Negative half: identical fixture, unpainted biome (plains) — the
        // thaumcraft:is_magical gate must refuse. Sits at 26 so its own zoom
        // candidates (quart cells 5..7, blocks 20..31) never touch the
        // painted quadrant: at the old cell 14 the zoom pick could read the
        // positive side's paint and flake this half red.
        final BlockPos neg = corner.offset(26, FLOOR_Y + 1, 26);
        fillPodFixture(level, corner, neg);
        new WorldGenManaPods().generate(level, new Random(0x9AD5L), neg);
        helper.assertTrue(!level.getBlockState(neg).is(CatalogResources.BLOCK_MANA_POD.get()),
                "mana pod placed outside a magical biome");
        helper.succeed();
    }

    @GameTest(template = "gametest_pad_32", timeoutTicks = 6000)
    public static void magicalForestDecorationReplay(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        // The feature scatters over its whole chunk (cx+8..cx+23 from an
        // origin at corner+(8,·,8)), and the pad corner's alignment inside
        // its chunk varies with the batch grid, so the field and the count
        // cover the ENTIRE 32x32 pad: every scatter cell is then on soil
        // regardless of alignment.
        final BlockPos corner = helper.absolutePos(BlockPos.ZERO);
        fillGrassFloor(level, corner, 32);
        for (int dx = 0; dx < 32; dx++) {
            for (int dz = 0; dz < 32; dz++) {
                paintBiome(level, corner.offset(dx, FLOOR_Y + 1, dz), TcBiomes.MAGICAL_FOREST);
            }
        }
        final boolean placed = new MagicalForestDecorationFeature().place(
                featureContext(level, RandomSource.create(0x5EEDL),
                        corner.offset(8, FLOOR_Y + 1, 8)));
        helper.assertTrue(placed, "magical-forest feature refused the field");

        int trees = 0;
        int plants = 0;
        for (final BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(31, 31, 31))) {
            final BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.OAK_LOG) || state.is(Blocks.OAK_LEAVES)) {
                trees++;
            } else if (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN)
                    || state.is(Blocks.POPPY) || state.is(Blocks.AZURE_BLUET)
                    || state.is(Blocks.ALLIUM) || state.is(Blocks.BLUE_ORCHID)
                    || state.is(Blocks.RED_TULIP) || state.is(Blocks.ORANGE_TULIP)
                    || state.is(Blocks.WHITE_TULIP)) {
                plants++;
            }
        }
        // Two tree attempts on a clear grass field (13/14 big-magic each):
        // the replay must leave real vegetation, not an empty pass.
        helper.assertTrue(trees >= 20, "magical-forest tree cells " + trees + " below 20");
        helper.assertTrue(plants >= 3, "magical-forest plant cells " + plants + " below 3");
        helper.succeed();
    }

    @GameTest(template = "gametest_pad_32", timeoutTicks = 6000)
    public static void taintDecorationFibresAndPaint(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final BlockPos corner = helper.absolutePos(BlockPos.ZERO);
        fillGrassFloor(level, corner);
        // A shallow water pool: the fibres pass targets water at surface-1.
        for (int dx = 2; dx <= 6; dx++) {
            for (int dz = 2; dz <= 6; dz++) {
                level.setBlock(corner.offset(dx, FLOOR_Y, dz), Blocks.WATER.defaultBlockState(), 2);
            }
        }
        final boolean placed = new TaintDecorationFeature().place(
                featureContext(level, RandomSource.create(0x7A1EL),
                        corner.offset(8, FLOOR_Y + 1, 8)));
        helper.assertTrue(placed, "taint feature refused the field");

        int fibres = 0;
        int painted = 0;
        for (final BlockPos pos : region(corner)) {
            if (level.getBlockState(pos).is(CatalogTaint.BLOCK_TAINT_FIBRES.get())) {
                fibres++;
            }
            // corner-relative: the pad grid sits at the world floor, so an
            // absolute y==FLOOR_Y+1 comparison never matches.
            if (pos.getY() == corner.getY() + FLOOR_Y + 1
                    && level.getBiome(pos).is(TaintBiomes.TAINT_BIOME)) {
                painted++;
            }
        }
        helper.assertTrue(fibres >= 1, "no taint fibres placed over the water pool");
        helper.assertTrue(painted >= 1, "the spread pass painted no column to taint");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 3000)
    public static void biomeJsonsAndTags(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        final Biome forest = biomes.get(TcBiomes.MAGICAL_FOREST);
        helper.assertTrue(forest != null, "magical-forest biome JSON did not decode");
        if (forest == null) {
            helper.succeed();
            return;
        }
        helper.assertTrue(Math.abs(forest.getBaseTemperature() - 0.7F) < 1.0E-4F,
                "temperature " + forest.getBaseTemperature() + " != 0.7");
        helper.assertTrue(forest.hasPrecipitation(), "has_precipitation false");

        final MobSpawnSettings spawns = forest.getMobSettings();
        // hasEntry compares the ENTITY_TYPE registry key's FULL id, so the
        // vanilla rows carry the minecraft: namespace (the pech/wisp rows below
        // already do).
        helper.assertTrue(hasEntry(spawns, MobCategory.CREATURE, "minecraft:wolf", 2, 1, 3),
                "creature wolf 2 (1-3) missing");
        helper.assertTrue(hasEntry(spawns, MobCategory.CREATURE, "minecraft:horse", 2, 1, 3),
                "creature horse 2 (1-3) missing");
        helper.assertTrue(hasEntry(spawns, MobCategory.MONSTER, "minecraft:witch", 3, 1, 1),
                "monster witch 3 (1-1) missing");
        helper.assertTrue(hasEntry(spawns, MobCategory.MONSTER, "minecraft:enderman", 3, 1, 1),
                "monster enderman 3 (1-1) missing");
        helper.assertTrue(hasEntry(spawns, MobCategory.MONSTER, "thaumcraft:pech", 10, 1, 2),
                "monster pech 10 (1-2) missing");
        helper.assertTrue(hasEntry(spawns, MobCategory.MONSTER, "thaumcraft:wisp", 10, 1, 2),
                "monster wisp 10 (1-2) missing");

        // Decoration wiring: step 4 (SURFACE_STRUCTURES) carries the replay.
        helper.assertTrue(carries(forest.getGenerationSettings(),
                        "thaumcraft:magical_forest_decoration"),
                "magical-forest features[] step 4 lacks the decoration feature");
        final Biome taint = biomes.get(TaintBiomes.TAINT_BIOME);
        helper.assertTrue(taint != null
                        && carries(taint.getGenerationSettings(), "thaumcraft:taint_decoration"),
                "taint features[] step 4 lacks the decoration feature");

        // Tag membership: all three port tags carry the biome.
        for (final String ns : new String[] {"c", "neoforge", "thaumcraft"}) {
            final TagKey<Biome> tag = TagKey.create(Registries.BIOME,
                    ResourceLocation.fromNamespaceAndPath(ns, "is_magical"));
            helper.assertTrue(biomes.getHolderOrThrow(TcBiomes.MAGICAL_FOREST).is(tag),
                    "biome missing from " + ns + ":is_magical");
        }
        helper.succeed();
    }

    // ---- helpers ----------------------------------------------------------

    private static boolean hasEntry(final MobSpawnSettings spawns, final MobCategory category,
                                    final String typeId, final int weight,
                                    final int min, final int max) {
        for (final MobSpawnSettings.SpawnerData data : spawns.getMobs(category).unwrap()) {
            if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                        .getKey(data.type).toString().equals(typeId)
                    && data.getWeight().asInt() == weight
                    && data.minCount == min && data.maxCount == max) {
                return true;
            }
        }
        return false;
    }

    private static boolean carries(final BiomeGenerationSettings settings, final String id) {
        // features() is indexed by GenerationStep.Decoration ordinal;
        // SURFACE_STRUCTURES is step 4 (the vanilla tree step).
        final var steps = settings.features();
        if (steps.size() <= 4) {
            return false;
        }
        for (final var holder : steps.get(4)) {
            final var key = holder.unwrapKey();
            if (key.isPresent() && key.get().location().toString().equals(id)) {
                return true;
            }
        }
        return false;
    }

    private static FeaturePlaceContext<NoneFeatureConfiguration> featureContext(
            final ServerLevel level, final RandomSource random, final BlockPos origin) {
        return new FeaturePlaceContext<>(Optional.empty(), level,
                level.getChunkSource().getGenerator(), random, origin,
                NoneFeatureConfiguration.INSTANCE);
    }

    private static void paintBiome(final ServerLevel level, final BlockPos pos,
                                   final ResourceKey<Biome> key) {
        TaintBiomes.setBiomeAt(level, pos.getX(), pos.getZ(),
                level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key));
    }

    private static void fillGrassFloor(final ServerLevel level, final BlockPos corner) {
        fillGrassFloor(level, corner, SIDE);
    }

    private static void fillGrassFloor(final ServerLevel level, final BlockPos corner,
                                       final int side) {
        for (int dx = 0; dx < side; dx++) {
            for (int dz = 0; dz < side; dz++) {
                level.setBlock(corner.offset(dx, FLOOR_Y - 1, dz), Blocks.STONE.defaultBlockState(), 2);
                level.setBlock(corner.offset(dx, FLOOR_Y, dz), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            }
        }
    }

    private static void fillPodFixture(final ServerLevel level, final BlockPos corner,
                                       final BlockPos cell) {
        // Solid at dy=-2 so the POD cell's own below stays AIR: the original's
        // walk gate is air@pos && air@below, and a solid directly below jitters
        // the walk away before the first attempt ever runs.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                level.setBlock(cell.offset(dx, -2, dz), Blocks.STONE.defaultBlockState(), 2);
            }
        }
        level.setBlock(cell.above(), Blocks.OAK_LOG.defaultBlockState(), 2);
    }

    private static Iterable<BlockPos> region(final BlockPos corner) {
        return BlockPos.betweenClosed(corner, corner.offset(SIDE - 1, 31, SIDE - 1));
    }
}
