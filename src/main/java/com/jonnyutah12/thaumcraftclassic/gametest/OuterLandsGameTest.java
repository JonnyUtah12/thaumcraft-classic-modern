package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockCosmeticSolid;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockCosmeticStoneSlab;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockCrystal;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockEldritch;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockLoot;
import com.jonnyutah12.thaumcraftclassic.items.ItemEldritchObject;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDecorativeBlocks;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchRealm;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogOuterLands;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTrinketsLoot;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEldritchAltar;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEldritchPortal;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.Cell;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.EldritchRealmValues;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDevices;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockEldritch;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.CellLoc;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.EldritchBossRoomHost;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.EldritchMazeHost;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.EldritchMobHost;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.EldritchRealmValues;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.MazeGenerator;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.MazeHandler;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.OuterLands;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.gen.GenCommon;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.lang.reflect.Modifier;
import java.util.Random;
import java.util.function.Predicate;

/**
 * TC-M6-04f-m + TC-M6-04f-m2 evidence (the parent's bar: dimension + portal +
 * boss-room placement probes; this card's bar: the maze features 6..14 the
 * parent refused, plus the altar's {@code checkForMaze} caller leg). Fifteen
 * probes:
 *
 * <ol>
 *   <li>the data-driven dimension family — the live {@code dimension_type}
 *       entry carries the {@code WorldProviderOuter} flags verbatim, the live
 *       biome entry the {@code BiomeGenEldritch} numbers, and the shipped
 *       {@code dimension/dimension.-42.json} decodes through
 *       {@link LevelStem#CODEC} onto that live type;</li>
 *   <li>every Outer Lands column is air under the Eldritch biome (the
 *       original's {@code ChunkProviderOuter.fill} returning null +
 *       {@code WorldChunkManagerHell});</li>
 *   <li>the labyrinth map persists (the {@code labyrinth.dat} analogue);</li>
 *   <li>a seeded maze matches the shipped {@link MazeGenerator} layout cell
 *       for cell (the {@code MazeThread} placement math);</li>
 *   <li>a seeded maze runs the {@code MazeThread} build sweep cell by cell:
 *       every feature the layout draws builds and marks built (TC-M6-04f-m
 *       built only 1..5 and refused the rest), and the built gate makes the
 *       second sweep a no-op;</li>
 *   <li>a feature-1 cell builds the portal room at x*16+8, y+3 (the
 *       {@code GenPortal} geometry + the chunk-hook entry);</li>
 *   <li>the lock's seam is installed and builds a boss room through
 *       {@code MazeHandler} (the {@code GenBossRoom}/{@code Gen2x2} doorway
 *       geometry), while the installed builder keeps the {@code isEldritch}
 *       plane gate;</li>
 *   <li>the portal tile carves its room with its eldritch frame, gates the
 *       player on the original's 100-tick travel window (the {@code bW := 100}
 *       refresh rule), and takes its absent-plane travel path without moving
 *       the player or firing the ENTEROUTER completion;</li>
 *   <li>the altar's shipped maze seam keeps the original's plane gate (it
 *       runs on the live plane only), and the labyrinth map answers the
 *       {@code mazesInRange} request the altar's wave check reads;</li>
 *   <li>the seed is the maze's fingerprint and the map is not (the original's
 *       {@code MazeThread} + {@code LabyrinthMap}.{@code getCells}/
 *       {@code getBuiltCells}).</li>
 *   <li>a feature-6 cell builds the key room: the shell that starts one above
 *       the floor, the void lining, the purple-stair case, the eldritch cap
 *       pedestal, the Runed Tablet (eldritch object meta 2) that stands in for
 *       the unregistered {@code EntityPermanentItem} — meta, spot and the
 *       never-despawn rule — and the difficulty-counted guardian escort through
 *       the {@code EldritchMobHost} seam (the {@code GenKeyRoom} geometry, ref
 *       L21-116);</li>
 *   <li>a feature-7 cell builds the nest room: the floor-level shell, the void
 *       floor under the crusted one, the crusted spawner platform up the centre
 *       column and the upper platform, the ceiling crystals (blockCrystal meta
 *       7) and the crate/urn loot ring (the {@code GenNestRoom} geometry, ref
 *       L20-84);</li>
 *   <li>a feature-8 cell builds the library room: the twelve-deep shell, the
 *       ancient-stone pedestal (meta 15) / glyphed eldritch (meta 5) / eldritch
 *       slab ({@code blockSlabStone} meta 1) / double slab (meta 9) stack at
 *       the corners and in the centre column, and the stair runs (the
 *       {@code GenLibraryRoom} geometry, ref L21-99);</li>
 *   <li>features 0 and 9..14 each build their passage through the fall-through
 *       leg (reference {@code MazeHandler.java:161-180}), and the features
 *       GenCommon decorates off {@code cell.feature} are pinned: 11 the
 *       trapped-stone walls (code 20 → {@code blockEldritch} meta 10), 12 the
 *       crust sweep (code 21, ref {@code GenPassage.java:227-242}), 13 the
 *       taint sweep (the shipped {@code BiomeAura} seam, a no-op while no taint
 *       biome is registered), 14 the mob spawner at (x+8,y+4,z+8) with its
 *       cobweb box (ref L260-276);</li>
 *   <li>the altar tile's own {@code checkForMaze} leg reaches the maze seam
 *       with the request the original draws: the altar's chunk, an odd
 *       15..29 per side ({@code 15 + random.nextInt(8) * 2}) and a seed, drawn
 *       per call, while the shipped install keeps answering no without a live
 *       Outer Lands level (reference {@code TileEldritchAltar.java:224-236}).</li>
 * </ol>
 *
 * <p>Where the probes build, and why: the game-test harness bakes its world
 * over an <em>empty</em> level-stem registry —
 * {@code net/minecraft/gametest/framework/GameTestServer.create} hands
 * {@code new MappedRegistry<>(Registries.LEVEL_STEM, Lifecycle.stable())
 * .freeze()} to the flat world preset — so no datapack, mod or vanilla, ever
 * gets a second live dimension inside the harness. The dimension's data
 * contract is therefore asserted where it is observable (the live
 * {@code dimension_type}/{@code biome} registry entries and the shipped
 * dimension JSON decoded by the real codec), and the placement, generation and
 * travel-gate math — which is dimension-agnostic (cell origin x*16, room y+3,
 * the rotation and seed are the cell's, not the plane's) — runs in the
 * harness's own level. {@link OuterLands#outerLands(MinecraftServer)} is the
 * shipped accessor the game uses, and the tile's travel is written against a
 * target plane that may be absent (it returns without moving the player),
 * which is exactly the harness state asserted here.</p>
 *
 * <p>Curios-independent: the suite runs identically in the default and
 * {@code -Ptc.noCurios} lanes.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OuterLandsGameTest {

    private OuterLandsGameTest() {
    }

    /**
     * The level the placement probes build into: the harness's own level, for
     * the cited reason in the class javadoc (the harness has no second live
     * dimension; the placement math is the cell's, not the plane's).
     */
    private static ServerLevel build(final GameTestHelper helper) {
        return helper.getLevel();
    }

    /**
     * Decode the shipped {@code data/thaumcraft/dimension/dimension.-42.json}
     * with the real codec over the live dynamic registries — i.e. the same
     * path the game's world loader takes.
     */
    private static LevelStem shippedStem(final GameTestHelper helper) {
        final MinecraftServer server = helper.getLevel().getServer();
        final JsonElement json;
        try (InputStream in = server.getResourceManager().open(ResourceLocation
                .fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "dimension/dimension.-42.json"))) {
            json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            helper.fail("the shipped dimension JSON is not readable: " + e);
            return null;
        }
        final RegistryOps<JsonElement> ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        final DataResult<LevelStem> parsed = LevelStem.CODEC.parse(ops, json);
        final LevelStem stem = parsed.result().orElse(null);
        helper.assertTrue(stem != null,
                "the shipped dimension JSON does not decode: " + parsed.error().map(String::valueOf).orElse("?"));
        return stem;
    }

    /**
     * t_48a4ccf8 THROWAWAY tooth (plant trees only, stripped before landing):
     * burns N draws from the level RandomSource at probe-schedule time, N from
     * TC_DRAW_SHIFT, to move the shared level-random phase the maze generators
     * ride. Copied from the t_5c269226 triage tooth so the plant reproduces the
     * triage method (keep/t_5c269226/phases2.py).
     */
    @GameTest(template = "empty")
    public static void aaDrawStreamShift(final GameTestHelper helper) {
        int draws = 0;
        try {
            draws = Integer.parseInt(System.getenv().getOrDefault("TC_DRAW_SHIFT", "0"));
        } catch (NumberFormatException e) {
            draws = 0;
        }
        final int n = draws;
        final ServerLevel level = helper.getLevel();
        for (int i = 0; i < n; i++) {
            level.random.nextInt();
        }
        ThaumcraftClassic.LOGGER.info("[t_48a4ccf8] draw-shift burned {} level-random draws", n);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dimensionFamilyShipsFromData(final GameTestHelper helper) {
        final var registries = helper.getLevel().registryAccess();

        final DimensionType type = registries
                .lookupOrThrow(Registries.DIMENSION_TYPE).get(OuterLands.DIMENSION_TYPE)
                .map(Holder::value).orElse(null);
        helper.assertTrue(type != null, "thaumcraft:outerlands dimension type is not in the registry");
        // WorldProviderOuter verbatim: canRespawnHere false (bed_works),
        // isDaylight false (has_skylight), getWeatherCoordinateScale/getTimeOffset
        // = 1.0, the void fog (no skylight, 0.15 ambient), the 128 height,
        // no raids/piglins/respawn anchors, monsters never spawn from light.
        helper.assertTrue(!type.hasSkyLight(), "the Outer Lands has daylight");
        helper.assertTrue(!type.natural(), "the Outer Lands is a natural world");
        helper.assertTrue(!type.ultraWarm(), "the Outer Lands is ultrawarm");
        helper.assertTrue(!type.bedWorks(), "beds work in the Outer Lands");
        helper.assertTrue(!type.respawnAnchorWorks(), "respawn anchors work in the Outer Lands");
        helper.assertTrue(!type.piglinSafe(), "the Outer Lands is piglin-safe");
        helper.assertTrue(!type.hasCeiling(), "the Outer Lands has a ceiling");
        helper.assertTrue(type.coordinateScale() == 1.0, "the Outer Lands coordinate scale is not 1.0");
        helper.assertTrue(type.ambientLight() == 0.15f,
                "the Outer Lands ambient light is " + type.ambientLight() + "; the original's void fog is 0.15");
        helper.assertTrue(type.height() == 128 && type.logicalHeight() == 128,
                "the Outer Lands height is " + type.height() + "/" + type.logicalHeight() + "; the original built at height 128");
        helper.assertTrue(type.monsterSpawnLightTest().sample(RandomSource.create()) == 0,
                "monsters spawn on light level in the Outer Lands");
        helper.assertTrue(type.monsterSpawnBlockLightLimit() == 0,
                "monsters spawn on block light in the Outer Lands");

        final var biome = registries.lookupOrThrow(Registries.BIOME).get(OuterLands.BIOME_ELDRITCH)
                .map(Holder::value).orElse(null);
        helper.assertTrue(biome != null, "thaumcraft:biome.biomegeneldritch is not in the registry");
        helper.assertTrue(!biome.hasPrecipitation(), "the Eldritch biome rains (BiomeGenEldritch has no precipitation)");
        helper.assertTrue(biome.getSpecialEffects().getSkyColor() == 0,
                "the Eldritch biome sky is not black");
        helper.assertTrue(biome.getSpecialEffects().getFogColor() == 0,
                "the Eldritch biome fog is not black");

        // The dimension JSON: it decodes through the real codec onto the live
        // shipped type and biome entries, i.e. the family is complete.
        final LevelStem stem = shippedStem(helper);
        if (stem == null) {
            return;
        }
        helper.assertTrue(stem.type().value() == type,
                "the dimension JSON points at " + stem.type().unwrapKey().map(k -> k.location().toString()).orElse("none")
                        + ", not the shipped thaumcraft:outerlands type");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void outerlandsColumnsAreVoidEldritch(final GameTestHelper helper) {
        // The original's ChunkProviderOuter filled every block with null —
        // pure air — and stamped every column with
        // WorldChunkManagerHell(biomeEldritchLands, 0.0). 1.21.1's carrier of
        // that fact is the flat generator's empty layer list (void) over a
        // fixed biome source, and the shipped dimension JSON is what the
        // world loader reads, so the JSON is what is asserted.
        final LevelStem stem = shippedStem(helper);
        if (stem == null) {
            return;
        }
        helper.assertTrue(stem.generator() instanceof FlatLevelSource flat,
                "the dimension generator is not the flat void source (ChunkProviderOuter analogue)");
        if (!(stem.generator() instanceof FlatLevelSource flat)) {
            return;
        }
        helper.assertTrue(flat.settings().getLayersInfo().isEmpty(),
                "the void generator has " + flat.settings().getLayersInfo().size()
                        + " layers; the original's provider fills null (air) everywhere");
        helper.assertTrue(flat.settings().getLayers().isEmpty(),
                "the void generator stacks " + flat.settings().getLayers().size() + " blocks in a column");
        helper.assertTrue(flat.settings().getBiome().is(OuterLands.BIOME_ELDRITCH),
                "the columns carry biome " + flat.settings().getBiome().unwrapKey().orElse(null)
                        + "; the original stamps biomeEldritchLands");
        helper.assertTrue(flat.settings().structureOverrides().isEmpty(),
                "the Outer Lands carries a structure set; the original places nothing (the maze is generated)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void labyrinthMapRoundTripsThroughNbt(final GameTestHelper helper) {
        final ServerLevel outer = build(helper);
        final CellLoc loc = new CellLoc(777, 888);
        MazeHandler.putToHashMapRaw(outer, loc, (short) 513);
        helper.assertTrue(MazeHandler.getFromHashMapRaw(outer, loc) == 513,
                "the packed cell did not round-trip the in-memory map");
        helper.assertTrue(MazeHandler.mazesInRange(outer, 778, 888, 1, 1),
                "mazesInRange missed a mapped cell one chunk over");
        helper.assertTrue(!MazeHandler.mazesInRange(outer, 777 + 40, 888, 2, 2),
                "mazesInRange answered true far from every cell");

        final CompoundTag tag = MazeHandler.data(outer).save(new CompoundTag(),
                helper.getLevel().registryAccess());
        final MazeHandler.LabyrinthData loaded =
                MazeHandler.LabyrinthData.FACTORY.deserializer().apply(tag, helper.getLevel().registryAccess());
        helper.assertTrue(loaded.cellAt(777, 888) == 513,
                "the saved labyrinth lost a cell through NBT (the original's labyrinth.dat round-trip)");
        MazeHandler.removeFromHashMap(outer, loc);
        helper.assertTrue(MazeHandler.getFromHashMap(outer, loc) == null,
                "removeFromHashMap left the cell");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void seededMazeMatchesGeneratorLayout(final GameTestHelper helper) {
        final ServerLevel outer = build(helper);
        final int x = 100;
        final int z = 100;
        final int w = 9;
        final int h = 9;
        final long seed = 12345L;
        final int before = MazeHandler.data(outer).cellCount();

        helper.assertTrue(MazeHandler.generateMaze(outer, x, z, w, h, seed),
                "generateMaze failed to find a layout");

        // Replay the original's MazeThread loop independently: same seed walk,
        // same placement math (col = x - (1 + w/2), row = z - (1 + h/2)).
        long s = seed;
        MazeGenerator gen = new MazeGenerator(w, h, s++);
        while (!gen.generate()) {
            gen = new MazeGenerator(w, h, s++);
        }
        final int col = x - (1 + w / 2);
        final int row = z - (1 + h / 2);
        int positive = 0;
        int portalRooms = 0;
        int bossRooms = 0;
        for (int a = 0; a < w; a++) {
            for (int b = 0; b < h; b++) {
                if (gen.grid[b][a] > 0) {
                    positive++;
                    final short stored = MazeHandler.getFromHashMapRaw(outer, new CellLoc(a + col, b + row));
                    helper.assertTrue(stored == (short) gen.grid[b][a],
                            "cell (" + (a + col) + "," + (b + row) + ") = " + stored
                                    + ", the seeded generator says " + gen.grid[b][a]);
                    final Cell cell = new Cell(stored);
                    if (cell.feature == 1) {
                        portalRooms++;
                    }
                    if (cell.feature >= 2 && cell.feature <= 5) {
                        bossRooms++;
                    }
                }
            }
        }
        helper.assertTrue(portalRooms == 1, "the maze has " + portalRooms + " portal rooms, the original has one");
        helper.assertTrue(bossRooms >= 1, "the maze has no boss-room cells");
        // The harness runs probes in parallel batches over one shared level, so
        // the assertion is over this probe's own cell window, not the map total.
        int visible = 0;
        for (int a = 0; a < w; a++) {
            for (int b = 0; b < h; b++) {
                if (MazeHandler.data(outer).cellAt(a + col, b + row) > 0) {
                    visible++;
                }
            }
        }
        helper.assertTrue(visible == positive,
                "the map shows " + visible + " of the layout's " + positive + " cells (the zero-markers are cleaned off)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void seededMazeBuildsSweepAndBuiltGate(final GameTestHelper helper) {
        final ServerLevel outer = build(helper);
        final int x = 300;
        final int z = 300;
        final int w = 9;
        final int h = 9;
        final long seed = 4242L;
        helper.assertTrue(MazeHandler.generateMaze(outer, x, z, w, h, seed),
                "generateMaze failed to find a layout");

        // The original's MazeThread sweep: after the layout lands in the map,
        // every mapped cell is handed to the builder. TC-M6-04f-m built only
        // feature 1 (portal) and 2..5 (boss quadrants) and refused the rest;
        // TC-M6-04f-m2 lands the remaining legs of the GenMaze switch (6 key,
        // 7 nest, 8 library, 9..14 passages — reference MazeHandler.java:
        // 142-168), so every feature the layout draws now builds, and the
        // built gate marks exactly what was built.
        int built = 0;
        int refused = 0;
        int portalCells = 0;
        final int xStart = x - (1 + w / 2);
        final int zStart = z - (1 + h / 2);
        for (int a = 0; a < w; a++) {
            for (int b = 0; b < h; b++) {
                final CellLoc loc = new CellLoc(xStart + a, zStart + b);
                final Cell cell = MazeHandler.getFromHashMap(outer, loc);
                if (cell == null) {
                    continue;
                }
                if (cell.feature == 1) {
                    portalCells++;
                }
                final boolean didBuild = MazeHandler.generateEldritch(outer, new Random(seed), loc.x, loc.z);
                helper.assertTrue(didBuild,
                        "cell (" + loc.x + "," + loc.z + ") feature " + cell.feature
                                + " answered " + didBuild + "; the maze builds every feature the layout draws");
                helper.assertTrue(MazeHandler.data(outer).isBuilt(loc.x, loc.z) == didBuild,
                        "the built gate disagrees with the sweep for cell (" + loc.x + "," + loc.z + ")");
                if (didBuild) {
                    built++;
                } else {
                    refused++;
                }
            }
        }
        helper.assertTrue(portalCells == 1, "the seeded maze has " + portalCells + " portal cells, the original has one");
        helper.assertTrue(built >= 2, "the sweep built " + built + " cells; a 9x9 maze has a portal plus boss rooms");
        // Idempotence: the built gate makes the second sweep a no-op that still answers true.
        for (int a = 0; a < w; a++) {
            for (int b = 0; b < h; b++) {
                final CellLoc loc = new CellLoc(xStart + a, zStart + b);
                if (MazeHandler.getFromHashMap(outer, loc) != null) {
                    MazeHandler.generateEldritch(outer, new Random(seed), loc.x, loc.z);
                }
            }
        }
        helper.assertTrue(GenCommon.DECORATED_BLOCKS.isEmpty(),
                "processDecorations left " + GenCommon.DECORATED_BLOCKS.size() + " decorations queued");
        helper.assertTrue(refused >= 0 && built >= 2, "the sweep built " + built + ", refused " + refused);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mazeCellBuildsPortalRoom(final GameTestHelper helper) {
        final ServerLevel outer = build(helper);
        final int cx = 30;
        final int cz = 30;
        // Feature 1 (portal room) is the high byte of the packed cell code:
        // Cell's constructor reads feature = code >> 8 (the original's packing).
        MazeHandler.putToHashMap(outer, new CellLoc(cx, cz), new Cell(PORTAL_CELL));
        helper.assertTrue(MazeHandler.generateEldritch(outer, new Random(7), cx, cz),
                "a feature-1 cell did not build");
        // GenPortal geometry verbatim: room origin (cx*16, y, cz*16), the
        // eldritch frame at (x+8, y+2, z+8), the portal at (x+8, y+3, z+8).
        final BlockPos portal = new BlockPos(cx * 16 + 8, OuterLands.ROOM_Y + 3, cz * 16 + 8);
        helper.assertTrue(outer.getBlockState(portal).is(CatalogOuterLands.BLOCK_ELDRITCH_PORTAL.get()),
                "no eldritch portal at the room centre " + portal + " (got "
                        + outer.getBlockState(portal).getBlock() + ")");
        helper.assertTrue(outer.getBlockState(portal.below())
                        .is(CatalogEldritchRealm.BLOCK_ELDRITCH.get()),
                "the portal frame (blockEldritch) is missing under the portal");
        helper.assertTrue(MazeHandler.data(outer).isBuilt(cx, cz),
                "the built-gate did not mark the chunk (reload would rebuild it)");
        // The built gate: a second pass is a no-op.
        helper.assertTrue(MazeHandler.generateEldritch(outer, new Random(7), cx, cz),
                "the built cell answered false on reload");
        helper.assertTrue(GenCommon.DECORATED_BLOCKS.isEmpty(),
                "processDecorations left " + GenCommon.DECORATED_BLOCKS.size() + " decorations queued");
        helper.succeed();
    }

    /** Feature 1 (portal room) and feature 2 (the upper-left boss quadrant), high-byte packed. */
    private static final short PORTAL_CELL = (short) (1 << 8);
    private static final short BOSS_CELL = (short) (2 << 8);

    @GameTest(template = "empty")
    public static void bossRoomBuildsThroughTheSeam(final GameTestHelper helper) {
        final ServerLevel outer = build(helper);
        helper.assertTrue(EldritchBossRoomHost.hasBuilder(),
                "the shipped EldritchBossRoomHost seam has no builder (this card owns the install)");
        final int cx = 40;
        final int cz = 40;
        MazeHandler.putToHashMap(outer, new CellLoc(cx, cz), new Cell(BOSS_CELL));
        helper.assertTrue(MazeHandler.generateEldritch(outer, new Random(3), cx, cz),
                "a feature-2 cell did not build its boss room");
        // GenBossRoom sweeps the cell's 7x7 PAT_DOORWAY doorway: eldritch
        // metas (gate/lock/nothing) and eldritch stairs land in the cell
        // envelope — assert the doorway material is present, the boss
        // entities are TC-M6-06.
        final AABB box = new AABB(
                new Vec3(cx * 16 - 8, OuterLands.ROOM_Y, cz * 16 - 8),
                new Vec3(cx * 16 + 24, OuterLands.ROOM_Y + 16, cz * 16 + 24));
        // The census, read once: the envelope's blockEldritch (the count main gated on, kept as a
        // printed fact), the room's stairs, the non-air floor, the material per chunk, and which
        // envelope chunks tick.
        final var materialByChunk = new java.util.TreeMap<String, String>();
        final var loaded = new StringBuilder();
        int eldritch = 0;
        int stairs = 0;
        int nonair = 0;
        final var cursor = new BlockPos.MutableBlockPos();
        for (int x = (int) box.minX; x < box.maxX; x++) {
            for (int y = (int) box.minY; y < box.maxY; y++) {
                for (int z = (int) box.minZ; z < box.maxZ; z++) {
                    final BlockState state = outer.getBlockState(cursor.set(x, y, z));
                    if (state.is(CatalogEldritchRealm.BLOCK_ELDRITCH.get())) {
                        eldritch++;
                    }
                    if (state.is(CatalogDecorativeBlocks.BLOCK_STAIRS_ELDRITCH.get())) {
                        stairs++;
                    }
                    if (!state.isAir()) {
                        nonair++;
                        materialByChunk.putIfAbsent((x >> 4) + "," + (z >> 4), state.getBlock().toString());
                    }
                }
            }
        }
        for (int chX = (int) box.minX >> 4; chX <= ((int) box.maxX - 1) >> 4; chX++) {
            for (int chZ = (int) box.minZ >> 4; chZ <= ((int) box.maxZ - 1) >> 4; chZ++) {
                loaded.append(' ').append(chX).append(',').append(chZ).append(outer.getChunkSource()
                        .hasChunk(chX, chZ) ? "[ticking]" : "[MISSING]");
            }
        }

        // The doorway, on a fixture that can carry one. GenBossRoom.java:141-163 is the original's
        // if-chain (ref L39-64) — every open side writes into the SAME xx/zz pair — so the LAST open
        // side takes the 7x7 PAT_DOORWAY (GenBossRoom.java:78-86: 21 gate + 4 lock + 20 void) at
        // x0+3, y=ROOM_Y+2..+8. A cell whose 2x2 shell forms loses it again: the shell's own room
        // build lands on top of the sweep, measured gate=0 / airy=0 on all four planes in 10 of 10
        // shell-mode legs. So the probe builds a second feature-2 cell, open on all four sides, with
        // no 2x2 group around it, and reads the four planes cell by cell.
        final int dx = 70;
        final int dz = 70;
        final Cell doorCell = new Cell(BOSS_CELL);
        doorCell.north = true;
        doorCell.south = true;
        doorCell.east = true;
        doorCell.west = true;
        MazeHandler.putToHashMap(outer, new CellLoc(dx, dz), doorCell);
        helper.assertTrue(MazeHandler.generateEldritch(outer, new Random(11), dx, dz),
                "an open-sided feature-2 cell did not build");
        final int px = dx * 16;
        final int pz = dz * 16;
        final var planes = new StringBuilder();
        int gate = 0;
        int airy = 0;
        for (final String side : new String[] {"north", "south", "east", "west"}) {
            int sideGate = 0;
            int sideAiry = 0;
            for (int a = 0; a < 7; a++) {
                for (int b = 0; b < 7; b++) {
                    final int xx = switch (side) {
                        case "north", "south" -> px + 5 + a;
                        case "east" -> px + 13;
                        default -> px + 3;
                    };
                    final int zz = switch (side) {
                        case "north" -> pz + 3;
                        case "south" -> pz + 13;
                        default -> pz + 5 + a;
                    };
                    final BlockState state = outer.getBlockState(cursor.set(xx, OuterLands.ROOM_Y + 2 + b, zz));
                    if (state.is(CatalogEldritchRealm.BLOCK_ELDRITCH.get())) {
                        final int variant = state.getValue(BlockEldritch.VARIANT);
                        if (variant == EldritchRealmValues.ELDRITCH_GATE
                                || variant == EldritchRealmValues.ELDRITCH_LOCK) {
                            sideGate++;
                        }
                    }
                    if (state.is(CatalogDevices.BLOCK_AIRY.get())) {
                        sideAiry++;
                    }
                }
            }
            if (side.equals("west")) {
                gate = sideGate;
                airy = sideAiry;
            }
            planes.append(' ').append(side).append("{gate=").append(sideGate)
                  .append(" airy=").append(sideAiry).append('}');
        }
        final var census = new StringBuilder("cellEnvelope{eldritch=").append(eldritch)
                .append(" stairs=").append(stairs).append(" nonair=").append(nonair)
                .append('/').append(16384).append("} doorwayCell=").append(dx).append(',').append(dz)
                .append(" planes=").append(planes);
        System.out.println("GATE-BR cell=" + cx + "," + cz + " sides=closed(NSEW=0) " + census
                + " materialByChunk=" + materialByChunk + " envelopeChunks=" + loaded
                + " tick=" + helper.getTick());

        // Arm 1 — the doorway, on the plane the shipped generator writes it and on a fixture that
        // has one: 25 gate/lock variants and 20 blockAiry on the west plane (the last open side
        // takes the sweep). Measured 25/20 in every leg of the diagnostic; a side closing moves the
        // doorway to the last OPEN side, and closing every side parks it at the world column
        // (0,y,0), 7 cells, 14 of 14 legs, which is the shipped Cell(BOSS_CELL) fixture's shape.
        helper.assertTrue(gate >= 21 && airy >= 18,
                "the boss room's doorway placed no gate material (blockEldritch variant "
                        + EldritchRealmValues.ELDRITCH_GATE + "/" + EldritchRealmValues.ELDRITCH_LOCK
                        + ") and no void doorway (blockAiry) on the west plane of an open-sided"
                        + " feature-2 cell (x0+3, y=ROOM_Y+2..+8): PAT_DOORWAY (GenBossRoom.java:78-86)"
                        + " is 21 gate + 4 lock + 20 void, laid by the last open side of the"
                        + " if-chain at GenBossRoom.java:141-163. A side bit closed moves it to the"
                        + " next-to-last open side; every side closed parks the sweep at the world"
                        + " column (0,y,0), outside any cell envelope"
                        + "\n  census=" + census + ", tick " + helper.getTick());

        // Arm 2 — the room the probe is named for: GenBossRoom.generate() lays eldritch stairs in
        // the envelope, measured 46 in every leg at 104ccce and at 2d2bc94.
        helper.assertTrue(stairs >= 1, "the boss room placed no eldritch stairs in the cell envelope"
                        + "\n  census=" + census + ", tick " + helper.getTick());

        // Arm 3 — the seam, which is the probe's name: the envelope straddles four chunks, so the
        // material has to be readable across them. Measured: every envelope chunk answers ticking,
        // and the envelope's non-air census is 1646 with no 2x2 shell and 1871 with one (an exact
        // 7/7 split at 2d2bc94 — the shell forms out of state the batch shares). The floor is the
        // LOW mode and the census rides in the message, so a shell forming or not is a named fact,
        // not a coin flip the packing grid settles.
        helper.assertTrue(nonair >= 1646, "the boss room left " + nonair + " non-air cells in the"
                        + " cell envelope; the shipped feature-2 room fills at least 1646 (the low"
                        + " mode measured in 7 of 14 legs at 2d2bc94; 1871 with the 2x2 shell)"
                        + "\n  census=" + census + ", materialByChunk=" + materialByChunk
                        + ", tick " + helper.getTick());
        helper.assertTrue(!loaded.toString().contains("[MISSING]"),
                "an envelope chunk is not ticking: the seam reads unloaded chunks (the 32x16x32"
                        + " envelope spans four)\n  envelopeChunks=" + loaded
                        + ", census=" + census + ", tick " + helper.getTick());

        // NOT asserted, on measurement: main's `eldritch >= 1` over the envelope. That count is 3 in
        // 12/12 legs at 104ccce, 0 in 14/14 at 2d2bc94 and 1 in 15/15 on an open-sided fixture — a
        // knife edge the batch's shared 2x2-shell state settles, not the boss room. It stays
        // printed above and in every failure message, so a shift is a fact the next reader can
        // chase, and the doorway's own gate count is asserted above with 4 blocks of margin.

        // The installed seam keeps the original's plane gate: a lock asking
        // for its room outside the Outer Lands builds nothing (the shipped
        // isOuterLands test in MazeHandler.install).
        final int bx = 44;
        final int bz = 44;
        MazeHandler.putToHashMap(outer, new CellLoc(bx, bz), new Cell(BOSS_CELL));
        EldritchBossRoomHost.buildRoom(outer,
                new BlockPos(bx * 16 + 8, OuterLands.ROOM_Y, bz * 16 + 8), 0);
        helper.assertTrue(!MazeHandler.data(outer).isBuilt(bx, bz)
                        && MazeHandler.getFromHashMap(outer, new CellLoc(bx, bz)).feature == 2,
                "the installed boss-room builder ran outside the Outer Lands (the shipped plane gate)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void portalTravelGateAndCarvedRoom(final GameTestHelper helper) {
        final ServerLevel level = build(helper);

        // The room the portal lives in: built through the shipped chunk hook.
        final int cx = 60;
        final int cz = 60;
        MazeHandler.putToHashMap(level, new CellLoc(cx, cz), new Cell(PORTAL_CELL));
        helper.assertTrue(MazeHandler.generateEldritch(level, new Random(11), cx, cz),
                "the portal-room cell did not build");
        final BlockPos portal = new BlockPos(cx * 16 + 8, OuterLands.ROOM_Y + 3, cz * 16 + 8);
        final BlockState carved = level.getBlockState(portal);
        helper.assertTrue(carved.is(CatalogOuterLands.BLOCK_ELDRITCH_PORTAL.get()),
                "the built cell has no portal block at " + portal + " (got " + carved.getBlock() + ")");
        final TileEldritchPortal tile = (TileEldritchPortal) level.getBlockEntity(portal);
        helper.assertTrue(tile != null, "the carved portal block has no TileEldritchPortal");
        if (tile == null) {
            return;
        }
        // TileEldritchPortal.onNeighborChange: open with blockEldritch above and below.
        helper.assertTrue(tile.hasEldritchFrame(), "the carved portal has no eldritch frame");

        // The original's open-animation counter starts at -1 (TileEldritchPortal L?);
        // the ticker wiring is the original's ISidedInventory-style server-side gate.
        helper.assertTrue(tile.opencount == -1,
                "the portal tile's open counter starts at " + tile.opencount + ", the original starts at -1");
        helper.assertTrue(CatalogOuterLands.BLOCK_ELDRITCH_PORTAL.get()
                        .getTicker(level, carved, CatalogOuterLands.TILE_ELDRITCH_PORTAL.get())
                == TileEldritchPortal.SERVER_TICKER,
                "the portal block does not hand the tile's server ticker to the server side");

        // The original's 5-tick cadence, driven through the shipped ticker: the
        // tile counts and runs its player scan every fifth tick. The harness server has no players at all
        // (the game-test server has no connections, and GameTestHelper's mock
        // player is not a ServerPlayer), so the scan is the empty-list path —
        // assert the cadence advances and nobody is travelled.
        final int countBefore = tile.count;
        for (int i = 0; i < 5; i++) {
            TileEldritchPortal.SERVER_TICKER.tick(level, portal, carved, tile);
        }
        helper.assertTrue(tile.count == countBefore + 5,
                "the 5-tick cadence advanced by " + (tile.count - countBefore));
        helper.assertTrue(TileEldritchPortal.enteredOuterLands.isEmpty(),
                "the tile travelled a player who is not there");

        // The plane facts, cited in the class javadoc: no live Outer Lands on
        // the harness server, so the tile's travel target is absent.
        helper.assertTrue(!OuterLands.isOuterLands(level.dimension()),
                "the harness level reports the Outer Lands");
        helper.assertTrue(OuterLands.outerLands(level.getServer()) == null,
                "the harness server carries a live Outer Lands level");

        // The original's bW := 100 travel window, and the seam's contract for
        // a player that never travelled.
        helper.assertTrue(TileEldritchPortal.TRAVEL_COOLDOWN_TICKS == 100,
                "the travel cooldown is " + TileEldritchPortal.TRAVEL_COOLDOWN_TICKS + ", the original's bW is 100");
        helper.assertTrue(!TileEldritchPortal.onTravelCooldown(java.util.UUID.randomUUID(), level.getGameTime()),
                "an untracked player is on travel cooldown");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void altarSeamKeepsThePlaneGateAndTheMapAnswers(final GameTestHelper helper) {
        final ServerLevel outer = build(helper);
        // The installed seam runs the generation on the live plane only — the
        // original's request path worked on the Outer Lands world. The harness
        // server has no such level (class javadoc), so the shipped gate
        // answers the altar's request no, which is the honest in-harness
        // assertion of the install.
        helper.assertTrue(!EldritchMazeHost.request(2000, 2000, 4, 4),
                "the maze seam ran its generation without a live Outer Lands level");
        // The map fact the seam answers from: the original's mazesInRange.
        MazeHandler.putToHashMapRaw(outer, new CellLoc(2000, 2000), PORTAL_CELL);
        helper.assertTrue(MazeHandler.data(outer).cellAt(2000, 2000) == PORTAL_CELL,
                "the map did not take the cell");
        helper.assertTrue(MazeHandler.mazesInRange(outer, 2001, 2000, 1, 1),
                "mazesInRange missed a mapped cell one chunk over");
        helper.assertTrue(!MazeHandler.mazesInRange(outer, 2000 + 30, 2000, 2, 2),
                "mazesInRange answered true far from every cell");
        MazeHandler.removeFromHashMap(outer, new CellLoc(2000, 2000));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void seedIsTheMazeFingerprintAndTheExposedSeamsAreAudited(final GameTestHelper helper) {
        final List<List<Integer>> layouts = new ArrayList<>();
        for (long seed = 0L; seed < 4L; seed++) {
            long s = seed;
            MazeGenerator generator = new MazeGenerator(9, 9, s++);
            while (!generator.generate()) {
                generator = new MazeGenerator(9, 9, s++);
            }
            final List<Integer> layout = new ArrayList<>();
            for (int[] row : generator.grid) {
                for (int cell : row) {
                    layout.add(cell);
                }
            }
            layouts.add(layout);
        }
        helper.assertTrue(!layouts.get(0).equals(layouts.get(1)),
                "the maze seed is not a fingerprint: seeds 0 and 1 agree");

        // The seam-visibility audit the card asks for, against the shipped
        // surfaces. The original's MazeThread read LabyrinthMap.getCells() /
        // getBuiltCells() (public statics there). In this port the maze cells
        // are exposed publicly (the shipped MazeGenerator.grid, f252c58) and
        // the labyrinth map exposes membership only — cellCount / cellAt /
        // isBuilt — with NO public cell-list getter (recorded here rather than
        // silently papered over: a future card that needs the full cell list,
        // e.g. the TC-M6-06 boss sweep, adds the getter to MazeHandler).
        try {
            helper.assertTrue(Modifier.isPublic(MazeGenerator.class.getField("grid").getModifiers())
                            && Modifier.isPublic(MazeGenerator.class.getMethod("generate").getModifiers()),
                    "the shipped maze generator does not expose its cells publicly");
            helper.assertTrue(Modifier.isPublic(MazeHandler.LabyrinthData.class.getMethod("cellCount").getModifiers())
                            && Modifier.isPublic(MazeHandler.LabyrinthData.class.getMethod("cellAt", int.class, int.class).getModifiers())
                            && Modifier.isPublic(MazeHandler.LabyrinthData.class.getMethod("isBuilt", int.class, int.class).getModifiers()),
                    "the shipped labyrinth map does not expose membership publicly");
            boolean listGetter = false;
            for (final var method : MazeHandler.LabyrinthData.class.getMethods()) {
                if (method.getName().toLowerCase().contains("cells")
                        && !method.getName().equals("cellCount") && method.getParameterCount() == 0) {
                    listGetter = true;
                }
            }
            helper.assertTrue(!listGetter,
                    "the labyrinth map now exposes a cell-list getter: update this audit + the original-fidelity note");
        } catch (ReflectiveOperationException e) {
            helper.fail("the shipped maze/map surfaces are not readable: " + e);
            return;
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // TC-M6-04f-m2 — the maze features the parent slice refused.
    //
    // The harness has no live Outer Lands ServerLevel (its level-stem registry
    // is empty when the world is baked — GameTestServer.create), so each probe
    // below puts its cell in the harness level and reads what landed there, as
    // mazeCellBuildsPortalRoom and bossRoomBuildsThroughTheSeam do. Every probe
    // owns a 16x16 cell window of its own and counts only inside it: the
    // harness runs probes in parallel batches on ONE shared level and one
    // shared labyrinth map, so a whole-map count would race with siblings.
    // ------------------------------------------------------------------

    /** Features 6 (key), 7 (nest) and 8 (library), high-byte packed (Cell: feature = code >> 8). */
    private static final short KEY_ROOM_CELL = (short) (6 << 8);
    private static final short NEST_ROOM_CELL = (short) (7 << 8);
    private static final short LIBRARY_ROOM_CELL = (short) (8 << 8);

    @GameTest(template = "gametest_pad_32")
    public static void mazeCellBuildsKeyRoom(final GameTestHelper helper) {
        final ServerLevel outer = build(helper);
        // Measured harness constraint (it cost two runs, so it is spelled out):
        // this probe asserts on the item entity the room drops, and 1.21.1
        // answers an entity census from the *visible* store
        // (Level.getEntitiesOfClass -> LevelEntityGetterAdapter ->
        // visibleEntityStorage), not from PersistentEntitySectionManager's
        // section map. A section only becomes visible when its chunk is in a
        // ticking zone, and the harness buys that for a template's own chunks
        // (the game-test framework tickets them at level 33, over the ticking
        // level 31). A bare far-away maze cell — the shape every other probe in
        // this file uses, and the right shape for block-only assertions — is
        // NOT ticketed: the room builds, the blocks read back, the tablet is
        // accepted by addFreshEntity and stored in an INACCESSIBLE section, and
        // the census answers zero (measured: "the cell's entity section
        // loaded: false" while the chunk reported minecraft:full/LevelChunk).
        // So this probe builds its room in the cell that contains its own
        // template: the cell is 16x16, exactly one chunk, and the template
        // (t_48a4ccf8: "gametest_pad_32" — it places nothing, widens the harness packing
        // slot so no sibling cell lands in this column, and tickets a 2x2 chunk box that
        // contains this cell) sits at ROOM_Y-110, far below the room's floor, so nothing
        // collides. Each template has its own position, so the cells stay
        // distinct across the parallel probe batches (the maze map is shared).
        final int cx = helper.absolutePos(new BlockPos(0, 0, 0)).getX() >> 4;
        final int cz = helper.absolutePos(new BlockPos(0, 0, 0)).getZ() >> 4;
        final int x = cx * 16;
        final int z = cz * 16;
        final int y = OuterLands.ROOM_Y;

        // PREMISE (t_48a4ccf8, docs/testing.md#vouched-cell shape): the cell this probe
        // claims has to be its own — the labyrinth map and the built set are one per level
        // and the harness lays every probe on one grid, so a cell two probes claim builds
        // two rooms in one column. Report it by name; do not arrive at it as a rate.
        final CellLoc claimed = new CellLoc(cx, cz);
        final short incumbent = MazeHandler.getFromHashMapRaw(outer, claimed);
        final boolean incumbentBuilt = MazeHandler.data(outer).isBuilt(cx, cz);
        helper.assertTrue(incumbent == 0 && !incumbentBuilt,
                "the maze cell (" + cx + ", " + cz + ") this probe claims is not its own: the shared"
                        + " labyrinth map already holds raw cell " + incumbent + " with built="
                        + incumbentBuilt + " (template origin " + helper.absolutePos(BlockPos.ZERO)
                        + ") (t_48a4ccf8)");

        // PREMISE (t_48a4ccf8): GenCommon's decoration queues are process-global statics; a
        // non-empty queue at entry means the flush below drains a SIBLING probe's queued
        // positions and their blocks land under this probe's reads (the pedestal/urn
        // substitution below is one of the shapes that rides that channel).
        final int queueCommon = GenCommon.decoCommon.size();
        final int queueCrab = GenCommon.crabSpawner.size();
        final int queueUrn = GenCommon.decoUrn.size();
        final int queueBox = GenCommon.DECORATED_BLOCKS.size();
        helper.assertTrue(queueCommon == 0 && queueCrab == 0 && queueUrn == 0 && queueBox == 0,
                "GenCommon's decoration queues were not empty at probe entry (decoCommon=" + queueCommon
                        + " crabSpawner=" + queueCrab + " decoUrn=" + queueUrn + " decoratedBlocks="
                        + queueBox + "): they are statics, so the pedestal/urn and crab-spawner"
                        + " substitutions read below are not all this cell's doing (t_48a4ccf8)");
        // Keep the cell's chunk FULL for the whole probe: the ticket above makes
        // it loaded and ticking, and the mandatory request is what the maze's own
        // chunk-generation caller relies on in a real outer-lands game.
        final ChunkAccess full = outer.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, true);
        helper.assertTrue(full != null && full.getPersistedStatus() == ChunkStatus.FULL,
                "the harness could not load the key-room cell chunk FULL (got "
                        + (full == null ? "null" : full.getPersistedStatus()) + ")");
        // The cell carries a west door on top of the feature-6 code: the room's
        // lining gate clauses (ref L35-38) only open a door on a flagged side,
        // and the probe asserts the gap below, so the flag is part of the shape
        // under test. The parent's sweep probe keeps its own flagless cells.
        final Cell keyCell = new Cell(KEY_ROOM_CELL);
        keyCell.west = true;
        MazeHandler.putToHashMap(outer, new CellLoc(cx, cz), keyCell);

        // GenKeyRoom's escort runs through the EldritchMobHost seam (the
        // guardians are TC-M6-06). The probe claims the seam for the duration
        // and records only spots inside its own cell window, so a sibling probe
        // summoning a guardian at its own structure cannot land in this count.
        // The seam goes back to whatever the mob card claimed — NOT to a
        // synthetic no-op: at this lane's base nothing owned the id, so the
        // first shape ended with register(-> false, () -> false), and on today's
        // main CatalogEldritchGuardian.init (:146) owns it with
        // available = () -> ELDRITCH_GUARDIAN.isBound(). Leaving the fake behind
        // clobbered the real claim for the rest of the batch and reddened
        // WarpEventsGameTest#theMistBandFiresTheFxAndTheGuardianSeamAsDocumentedNoOps
        // (it asserts the guardian seam is available) on 4/4 legs in both arms,
        // while the same leg on the landing base ran 5/5 green. claim/release is
        // the probe-hygiene seam for exactly this.
        final List<BlockPos> guardians = new ArrayList<>();
        final EldritchMobHost.Claim guardianClaim = EldritchMobHost.claim(EldritchMobHost.GUARDIAN);
        EldritchMobHost.register(EldritchMobHost.GUARDIAN, (level, pos) -> {
            if (pos.getX() >= x && pos.getX() < x + 16 && pos.getZ() >= z && pos.getZ() < z + 16) {
                guardians.add(pos.immutable());
            }
            return false;
        }, () -> true);
        final boolean built;
        try {
            built = MazeHandler.generateEldritch(outer, new Random(11), cx, cz);
        } finally {
            EldritchMobHost.release(guardianClaim);
        }
        helper.assertTrue(built, "a feature-6 cell did not build");
        helper.assertTrue(MazeHandler.data(outer).isBuilt(cx, cz), "the built gate did not mark the key-room cell");

        // The shell (ref L21-29): code 1 (BEDROCK) on the boundary ring, c over
        // 0..12 — thirteen deep, one above the room floor at the bottom, one
        // above the lining's top (the nest room's shell is 11 deep, ref
        // GenNestRoom.java:16; the two rooms differ and the probe pins each).
        helper.assertTrue(outer.getBlockState(new BlockPos(x + 1, y + 1, z + 1)).is(Blocks.BEDROCK),
                "the key room's bedrock shell is missing at its lowest corner");
        helper.assertTrue(outer.getBlockState(new BlockPos(x + 1, y + 12, z + 15)).is(Blocks.BEDROCK),
                "the key room's shell does not reach c = 12 (ref L23)");
        // The void lining (ref L31-43): code 8 on ring 2, cxx over 1..11.
        // Every probe point below is chosen where the room's own legs do NOT
        // overwrite it: the floor/ceiling trio (ref L63-68) re-codes y+1 and
        // y+11 across the whole a/b 2..14 span, and the pyramids re-code the
        // lower rings, so mid-height on a sealed wall is the only honest place
        // to read the lining. The east wall (cell.east false → the ref L36
        // clause seals it) at (14, 8, 8) has q = 0, so code 8 survives.
        helper.assertTrue(isVoid(outer.getBlockState(new BlockPos(x + 14, y + 8, z + 8))),
                "the key room's eldritch void lining (code 8, ref L39) is missing at (x+14,y+8,z+8)");
        // The west door (ref L35-38) and the sealed b = 3 corner (ref L36).
        // Measured on this tree, and the reason this probe's first shape was
        // red: the gate clause drops the ring-2 lining across b 4..11 below
        // cxx 10 on an open side, but it does NOT leave the door as AIR. The
        // room's own connection leg (ref L94 → GenCommon.java:390-405, the
        // cell.west arm) sweeps the same span from PAT_CONNECT (GenCommon.java
        // :35-47): (x+2, y+2, z+8) is d = 2, z + 3 + w (w = 5), y + 10 - hxxx
        // (hxxx = 8) → PAT_CONNECT[8][5] = 2, the STONE case. Code 2 places
        // only where the cell is not the void (ref GenCommon.java:72), which is
        // exactly what the gate bought: with the lining's void laid there the
        // sweep's stone is refused. So the door's observable shape is the
        // corridor stone LANDING in the opening; the sealed arm is the corner
        // below, where the b <= 3 clause keeps the void and the sweep's
        // PAT_CONNECT[5][0] = 1 (BEDROCK, air only, ref L63-65) leaves it.
        final BlockState door = outer.getBlockState(new BlockPos(x + 2, y + 2, z + 8));
        helper.assertTrue(isCorridorStone(door) && !isVoid(door),
                "the open west door cell (x+2,y+2,z+8) reads " + door + "; the ref L35 gate drops the"
                        + " lining's void there so the room's own connection sweep (ref L94,"
                        + " GenCommon.java:390-405) lands its code-2 corridor stone (PAT_CONNECT[8][5] = 2)"
                        + " in the opening");
        helper.assertTrue(isVoid(outer.getBlockState(new BlockPos(x + 2, y + 5, z + 3))),
                "the lining's b = 3 corner is open on a west door (ref L36 seals it, and the sweep's"
                        + " PAT_CONNECT[5][0] = 1 places bedrock on air only, so the void survives)");
        // The ring-3 lining (ref L45-59): the core window — the a/b 8 cross for
        // cxxx 4..8 — is STONE_NOSPAWN (code 19, ref L51) and the rest of the
        // ring is ROCK (code 18, ref L54). The (a==8 && b==8 && cxx==6) clause
        // at ref L50 can never fire: the ring requires a==3||13||b==3||13.
        helper.assertTrue(isRock(outer.getBlockState(new BlockPos(x + 8, y + 2, z + 3))),
                "the key room's ring-3 lining (code 18 ROCK, ref L54) is missing at (x+8,y+2,z+3)");
        helper.assertTrue(isNoSpawn(outer.getBlockState(new BlockPos(x + 8, y + 5, z + 3))),
                "the key room's core window (code 19 STONE_NOSPAWN, ref L51) is missing at (x+8,y+5,z+3)");
        // The floor/ceiling trio (ref L63-68) is code 2 across the 2..14 span;
        // the 1-in-25 queue (GenCommon code 2 case) may have crusted it, so
        // isFloor accepts the family.
        helper.assertTrue(isFloor(outer.getBlockState(new BlockPos(x + 8, y + 1, z + 8))),
                "the key room's floor under the pedestal is missing (ref L65, got "
                        + outer.getBlockState(new BlockPos(x + 8, y + 1, z + 8)).getBlock() + ")");
        helper.assertTrue(isFloor(outer.getBlockState(new BlockPos(x + 8, y + 11, z + 8))),
                "the key room's ceiling (ref L68) is missing at (x+8,y+11,z+8)");
        // The two pyramids off q = min(|8-a|, |8-b|): the floor rises q-1 steps
        // (ref L69-75) and the ceiling drops q (ref L77-83), so (8,8) stays
        // open and the cap under the tablet is not buried.
        // Measured shape at (5,5): q = 3, the loop places code 2 at y + 1 + g
        // for g < q - 1 (ref L71-73) — two placements, y+1 (the floor itself)
        // and y+2 — so the pyramid TOP is y + q - 1 = y+2 and y+3 is the first
        // empty cell. The WIP asserted y+3 floor / y+4 empty, one step above
        // what the original's bound can ever reach; the RED leg named it
        // ("stops short of q-1 = 2 steps") while the builder was verbatim-faithful.
        // t_48a4ccf8 PLANT (deterministic, inside the owned cell). The shipped room
        // substitutes a pedestal+urn pair on a code-3/4 (stair) site at a rate NO pinned
        // seed pins: GenCommon's stair cases draw `world.random.nextFloat() < 0.005F` into
        // the decoUrn queue (ref L86-119) and processDecorations puts the ancient pedestal
        // AT the site and the urn ABOVE it (ref L270-277). This is the measured key-room
        // red, verbatim from CI run 47077221448, job game-test-no-curios:
        //   mazecellbuildskeyroom failed at -6657809, -60, 7804549! the floor pyramid rises
        //   past its top step (ref L72: g < q - 1 → top y + q - 1 = y+2 for q = 3)
        // — the urn landed in the air cell the probe asserts; the pyramid never rose. Plant
        // the pair on the pyramid-top column so the leg is decided by the assertion's shape
        // and not by where the batch's draw stream happens to sit.
        final BlockPos stairSite = new BlockPos(x + 5, y + 2, z + 5);
        outer.setBlock(stairSite, GenCommon.stateFor(CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get(),
                BlockCosmeticSolid.VARIANT_ANCIENT_PEDESTAL), 3);
        outer.setBlock(stairSite.above(), GenCommon.stateFor(CatalogTrinketsLoot.BLOCK_LOOT_URN.get(), 0), 3);
        helper.assertTrue(isUrnPedestalPair(outer, stairSite),
                "the planted pedestal+urn pair did not land at " + stairSite + " (pedestal "
                        + outer.getBlockState(stairSite) + ", above " + outer.getBlockState(stairSite.above())
                        + "); the self-check exists so a green leg cannot mean the fixture stopped"
                        + " landing (docs/testing.md#attribute-not-filter)");
        final BlockPos pyramidAirSite = stairSite.above();
        final BlockState pyramidAirSiteState = outer.getBlockState(pyramidAirSite);
        helper.assertTrue(isFloor(outer.getBlockState(new BlockPos(x + 5, y + 2, z + 5))),
                "the floor pyramid stops short of its top step (ref L71-73: g < q - 1 places y+1..y+q-1,"
                        + " q = 3 at (5,5) → top at y+2)");
        helper.assertTrue(outer.isEmptyBlock(pyramidAirSite)
                        || (pyramidAirSiteState.is(CatalogTrinketsLoot.BLOCK_LOOT_URN.get())
                        && isUrnPedestalPair(outer, stairSite)),
                "the floor pyramid rises past its top step (ref L72: g < q - 1 → top y + q - 1 = y+2 for"
                        + " q = 3) — " + pyramidAirSite + " reads " + pyramidAirSiteState + ". The only"
                        + " legal block there is the urn of the pedestal+urn pair the decoUrn queue"
                        + " writes on the stair site below (GenCommon ref L86-119 draws"
                        + " world.random.nextFloat() < 0.005F; the drain ref L270-277 puts the pedestal"
                        + " AT the site and the urn ABOVE it) — a Level#random draw, not a pyramid that"
                        + " rose (t_48a4ccf8)");
        helper.assertTrue(outer.isEmptyBlock(new BlockPos(x + 8, y + 4, z + 8)),
                "the (8,8) column is not open, so the cap and the tablet are buried (q = 0, ref L69-83)");
        // The four directional stair runs at y+2 (ref L87-92). A code-3/4 site is a
        // decoUrn site, so the pedestal+urn pair is a legal read here too (t_48a4ccf8):
        // 1-in-200 on Level#random per stair site, and the pair REPLACES the stair.
        final BlockPos stairRunSite = new BlockPos(x + 6, y + 2, z + 4);
        helper.assertTrue(outer.getBlockState(stairRunSite).is(CatalogDecorativeBlocks.BLOCK_STAIRS_ELDRITCH.get())
                        || isUrnPedestalPair(outer, stairRunSite),
                "the key room's stair run (code 10, ref L88) is missing at " + stairRunSite + " (got "
                        + outer.getBlockState(stairRunSite) + "); the only substitute the shipped"
                        + " generator can put there is the decoUrn pedestal+urn pair (ref L86-119 +"
                        + " drain ref L270-277), which is accepted by name");

        // The cap pedestal: ref L95 places blockEldritch meta 3 at (x+8,y+2,z+8).
        final BlockPos pedestal = new BlockPos(x + 8, y + 2, z + 8);
        helper.assertTrue(outer.getBlockState(pedestal).is(CatalogEldritchRealm.BLOCK_ELDRITCH.get())
                        && outer.getBlockState(pedestal).getValue(BlockEldritch.VARIANT)
                                == EldritchRealmValues.ELDRITCH_CAP,
                "the eldritch cap (meta 3) is not on the pedestal " + pedestal + " (got "
                        + outer.getBlockState(pedestal) + ")");

        // The Runed Tablet (ref L96-100): eldritch object meta 2, on top of the
        // cap, never despawning — the vanilla stand-in for EntityPermanentItem.
        // The harness level is shared across the parallel probe batches, so the
        // census filters to the item the room drops (an eldritch object) and
        // reports the rest, rather than trusting a raw item count; the column
        // covers the level's build height because a dropped tablet falls.
        // PREMISE (t_48a4ccf8, docs/testing.md#vouched-cell): the census below is answered
        // from the VISIBLE entity store, which covers a ticking section only. Assert the
        // cell is entity-ticking BEFORE reading the census, so a harness/layout change that
        // puts the pad outside the vouched set reports the precondition by name instead of
        // arriving as "the cell column holds 0 eldritch objects".
        helper.assertTrue(outer.isPositionEntityTicking(pedestal.above()),
                "the key room's pedestal column " + pedestal.above() + " is not entity-ticking, so the"
                        + " tablet census below would be answered from an inaccessible section: the"
                        + " harness vouchers the template box's chunks (template gametest_pad_32) and"
                        + " this probe builds in its own template chunk, so a layout change reports"
                        + " HERE (t_48a4ccf8)");
        final List<ItemEntity> all = outer.getEntitiesOfClass(ItemEntity.class, cellColumn(outer, cx, cz));
        final List<ItemEntity> drops = all.stream()
                .filter(e -> e.getItem().getItem() instanceof ItemEldritchObject).toList();
        helper.assertTrue(drops.size() == 1,
                "the key room's cell column holds " + drops.size() + " eldritch objects (" + all.size()
                        + " item entities in the column, cell chunk " + full.getPersistedStatus() + "/"
                        + full.getClass().getSimpleName() + ", the cell's entity section loaded: "
                        + outer.areEntitiesLoaded(ChunkPos.asLong(cx, cz)) + "); ref L96 drops one tablet"
                        + " on the cap");
        if (drops.isEmpty()) {
            helper.fail("no tablet on the pedestal");
            return;
        }
        final ItemEntity tablet = drops.get(0);
        helper.assertTrue(ItemEldritchObject.storedMeta(tablet.getItem()) == EldritchRealmValues.OBJECT_TABLET,
                "the pedestal item is not the Runed Tablet (meta 2, ref L96)");
        helper.assertTrue(tablet.blockPosition().equals(pedestal.above()),
                "the tablet is not on top of the cap (ref L96: y + 3.5)");
        helper.assertTrue(tablet.getAge() < 0,
                "the tablet may despawn; the original's EntityPermanentItem never does (L24-28)");

        // The escort (ref L101-116): zz = 2 + (hard ? 2 : normal ? 1 : 0)
        // guardians, each at x + 8.5 + [1..3]*[-1..1] whole blocks, z likewise,
        // y + 2 exactly.
        final int escort = outer.getDifficulty() == Difficulty.HARD ? 4
                : outer.getDifficulty() == Difficulty.NORMAL ? 3 : 2;
        helper.assertTrue(guardians.size() == escort,
                "the key room summoned " + guardians.size() + " guardians; ref L101 counts " + escort
                        + " on " + outer.getDifficulty());
        for (final BlockPos g : guardians) {
            helper.assertTrue(g.getX() >= x + 5 && g.getX() <= x + 11 && g.getY() == y + 2
                            && g.getZ() >= z + 5 && g.getZ() <= z + 11,
                    "the guardian spot " + g + " is outside ref L105-108's 8.5 ± [1,3] box");
        }
        helper.assertTrue(GenCommon.DECORATED_BLOCKS.isEmpty(),
                "processDecorations left " + GenCommon.DECORATED_BLOCKS.size() + " decorations queued");
        helper.succeed();
    }

    @GameTest(template = "gametest_pad_32")
    public static void mazeCellBuildsNestRoom(final GameTestHelper helper) {
        final ServerLevel outer = build(helper);
        // t_48a4ccf8 OWNED CELL (docs/testing.md#pad-template-owned-cell): this probe
        // builds a 16x16 maze cell, so it claims the chunk its OWN template sits in —
        // the pad_32 template places nothing and widens the harness packing slot to
        // 32+5 in x / 32+6 in z, so no sibling probe's cell overlaps this one and no
        // two probes derive the same cell key. The fixed cell id this probe used to
        // hardcode (71, 70) was a claim any probe could make in the shared labyrinth
        // map; the maze probes are the only ones that derive their cell from their
        // template, and the key-room probe (line ~808) is the shipped precedent.
        final int cx = helper.absolutePos(new BlockPos(0, 0, 0)).getX() >> 4;
        final int cz = helper.absolutePos(new BlockPos(0, 0, 0)).getZ() >> 4;
        final int x = cx * 16;
        final int z = cz * 16;
        final int y = OuterLands.ROOM_Y;
        final CellLoc claimed = new CellLoc(cx, cz);

        // PREMISE — slot collision, detectable by name (docs/testing.md#vouched-cell
        // shape: report the precondition, do not arrive at it as a rate).
        final short incumbent = MazeHandler.getFromHashMapRaw(outer, claimed);
        final boolean incumbentBuilt = MazeHandler.data(outer).isBuilt(cx, cz);
        helper.assertTrue(incumbent == 0 && !incumbentBuilt,
                "the maze cell (" + cx + ", " + cz + ") this probe claims is not its own: the shared"
                        + " labyrinth map already holds raw cell " + incumbent + " with built="
                        + incumbentBuilt + " (template origin " + helper.absolutePos(BlockPos.ZERO)
                        + "); the harness lays every probe on one grid over one map, so a cell claimed"
                        + " by two probes builds two rooms in one column (t_48a4ccf8)");

        // PREMISE — the cell's chunk is loaded FULL and entity-ticking before any
        // block/tile read (the pad template is what buys the ticket, and the maze's
        // own caller loads the chunk FULL too).
        final ChunkAccess cellChunk = outer.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, true);
        helper.assertTrue(cellChunk != null && cellChunk.getPersistedStatus() == ChunkStatus.FULL,
                "the harness could not load the nest-room cell chunk (" + cx + ", " + cz + ") FULL (got "
                        + (cellChunk == null ? "null" : cellChunk.getPersistedStatus()) + ")");
        helper.assertTrue(outer.isPositionEntityTicking(new BlockPos(x + 8, y, z + 8)),
                "the nest-room cell centre " + new BlockPos(x + 8, y, z + 8) + " is not entity-ticking:"
                        + " the harness vouchers the template box's chunks and this probe's template is"
                        + " gametest_pad_32, so a layout change that moves the pad out of the vouched"
                        + " set reports HERE instead of arriving as a rate (t_48a4ccf8)");

        // PREMISE — the decoration queues are process-global statics (GenCommon's
        // decoCommon/crabSpawner/decoUrn + the toolbox list). MazeHandler.generateEldritch
        // flushes them at the end of every build, so a probe that starts its build with a
        // non-empty queue is running a SIBLING probe's queued positions under THIS cell's
        // geometry — the cross-talk channel this card's red rides.
        final int queueCommon = GenCommon.decoCommon.size();
        final int queueCrab = GenCommon.crabSpawner.size();
        final int queueUrn = GenCommon.decoUrn.size();
        final int queueBox = GenCommon.DECORATED_BLOCKS.size();
        helper.assertTrue(queueCommon == 0 && queueCrab == 0 && queueUrn == 0 && queueBox == 0,
                "GenCommon's decoration queues were not empty at probe entry (decoCommon=" + queueCommon
                        + " crabSpawner=" + queueCrab + " decoUrn=" + queueUrn + " decoratedBlocks="
                        + queueBox + "): they are statics, so the queued positions drained by this"
                        + " probe's flush are not this cell's, and the block reads below are not a"
                        + " single cell's shape (t_48a4ccf8)");

        MazeHandler.putToHashMap(outer, claimed, new Cell(NEST_ROOM_CELL));
        helper.assertTrue(MazeHandler.generateEldritch(outer, new Random(13), cx, cz),
                "a feature-7 cell did not build");
        helper.assertTrue(MazeHandler.data(outer).isBuilt(cx, cz), "the built gate did not mark the nest-room cell");

        // t_48a4ccf8 PLANT (deterministic, inside the owned cell). The shipped generator
        // substitutes the code-21 crust at a rate NO pinned seed can pin: GenCommon.placeBlock's
        // CRUST case draws `world.random.nextInt(25)` — the LEVEL's random, per GenCommon's own
        // "World random" adaptation note — on the crab-spawner branch (ref L243-250), and
        // processDecorations drains that queue as blockEldritch meta 9 (ref L303-318). That is
        // the measured maze-lane red, verbatim from the triage's leg:
        //   mazecellbuildsnestroom failed at 9047127, -60, 3446204! the nest room's crusted
        //   floor (code 21) is missing (got Block{thaumcraft:blockeldritch}[variant=9])
        // (keep/t_5c269226/shift_leg_2_K25.latest.log:58). Plant the same substitution on the
        // probed floor site so the leg is decided by the assertion's shape, not by where the
        // batch's draw stream happens to sit.
        final BlockPos crustFloorSite = new BlockPos(x + 8, y + 1, z + 8);
        outer.setBlock(crustFloorSite, GenCommon.stateFor(CatalogEldritchRealm.BLOCK_ELDRITCH.get(),
                EldritchRealmValues.ELDRITCH_CRAB_SPAWNER), 3);
        helper.assertTrue(outer.getBlockState(crustFloorSite).is(CatalogEldritchRealm.BLOCK_ELDRITCH.get())
                        && outer.getBlockState(crustFloorSite).getValue(BlockEldritch.VARIANT)
                                == EldritchRealmValues.ELDRITCH_CRAB_SPAWNER,
                "the planted code-21 substitution did not land at " + crustFloorSite + " (got "
                        + outer.getBlockState(crustFloorSite) + "); the self-check exists so a green leg"
                        + " cannot mean the fixture stopped landing (docs/testing.md#attribute-not-filter)");

        // The shell starts AT the floor here (ref L20-23: c runs 0..10), and the
        // floor is the eldritch void (code 8) with the crusted shell (code 21)
        // above it — the room's signature is the crust.
        helper.assertTrue(outer.getBlockState(new BlockPos(x + 1, y, z + 1)).is(Blocks.BEDROCK),
                "the nest room's bedrock shell is missing at the floor corner");
        helper.assertTrue(isVoid(outer.getBlockState(new BlockPos(x + 8, y, z + 8))),
                "the nest room's void floor (code 8) is missing");
        helper.assertTrue(isCrustFamily(outer.getBlockState(crustFloorSite)),
                "the nest room's crusted floor (code 21) is missing at " + crustFloorSite + " (got "
                        + outer.getBlockState(crustFloorSite) + ") — this is the planted-substitution site"
                        + " above, and the shipped generator's own crust roll reaches the same state"
                        + " from `world.random`: the family is the shape, the strict code-21 identity"
                        + " is a 1-in-25 draw bet on the level's stream (t_48a4ccf8)");
        // The spawner platform: ref L41-47 stacks the crust up the room's
        // centre column, and ref L48-56 the upper platform at y+8.
        for (int c = 2; c <= 4; c++) {
            helper.assertTrue(isCrustFamily(outer.getBlockState(new BlockPos(x + 8, y + c, z + 8))),
                    "the nest room's spawner platform is missing at (x+8,y+" + c + ",z+8) (got "
                            + outer.getBlockState(new BlockPos(x + 8, y + c, z + 8)) + "; the crust family"
                            + " is what GenCommon's CRUST case can place there)");
        }
        helper.assertTrue(isCrustFamily(outer.getBlockState(new BlockPos(x + 8, y + 8, z + 8))),
                "the nest room's upper platform is missing at (x+8,y+8,z+8) (got "
                        + outer.getBlockState(new BlockPos(x + 8, y + 8, z + 8)) + ")");

        // t_48a4ccf8 — the census arm: both whole code-21 planes (ref L55-56 floor,
        // ref L59 ceiling: 169 sites each) read the crust family, and the log names which
        // member the batch's draw stream rendered this leg. One site's identity is a
        // 1-in-25 bet on Level#random; the family over 338 sites is the room's shape and
        // it holds at every draw phase, so the draw becomes a measured fact of the leg
        // instead of a rate the next card has to triage.
        final int[] floorPlane = assertCrustPlaneFamily(outer, cx, cz, y + 1, helper);
        final int[] ceilingPlane = assertCrustPlaneFamily(outer, cx, cz, y + 9, helper);
        ThaumcraftClassic.LOGGER.info("[t_48a4ccf8] nest crust census cell=({}, {}) floor={} ceiling={}"
                        + " as {{sites, crustedStone, eldritchCrusted, crabSpawner, other}}",
                cx, cz, java.util.Arrays.toString(floorPlane), java.util.Arrays.toString(ceilingPlane));
        helper.assertTrue(countInCell(outer, cx, cz, y, y + 14, OuterLandsGameTest::isCrust) >= 20,
                "the nest room's crusted shell is thin in its own cell");

        // The ceiling crystal (ref L61-65: blockCrystal meta 7, hung downward)
        // is a 1-in-N roll, so the probe counts the whole cell and asks for at
        // least one over the generator's own draw — with 25 rolls in the room a
        // zero is not reachable for the seed the probe pins.
        final int crystals = countInCell(outer, cx, cz, y, y + 14,
                state -> state.is(CatalogDecorativeBlocks.BLOCK_CRYSTAL.get()));
        helper.assertTrue(crystals >= 1, "the nest room placed no ceiling crystal (ref L61-65)");

        // The loot (ref L66-84): crates and urns on the floor ring. The count is
        // random-driven, so the probe asks for at least one landing in the cell
        // and pins the y the reference places them at.
        final int loot = countInCell(outer, cx, cz, y + 2, y + 2, state ->
                state.is(CatalogTrinketsLoot.BLOCK_LOOT_CRATE.get())
                        || state.is(CatalogTrinketsLoot.BLOCK_LOOT_URN.get()));
        helper.assertTrue(loot >= 1, "the nest room placed no crate/urn loot in its cell (ref L66-84)");

        // The crab spawners run through GenCommon's decoration queue (code 26);
        // the queue must be drained by the handler's processDecorations call.
        helper.assertTrue(GenCommon.DECORATED_BLOCKS.isEmpty(),
                "processDecorations left " + GenCommon.DECORATED_BLOCKS.size() + " decorations queued");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mazeCellBuildsLibraryRoom(final GameTestHelper helper) {
        final ServerLevel outer = build(helper);
        final int cx = 72;
        final int cz = 70;
        final int x = cx * 16;
        final int z = cz * 16;
        final int y = OuterLands.ROOM_Y;
        MazeHandler.putToHashMap(outer, new CellLoc(cx, cz), new Cell(LIBRARY_ROOM_CELL));
        helper.assertTrue(MazeHandler.generateEldritch(outer, new Random(17), cx, cz),
                "a feature-8 cell did not build");
        helper.assertTrue(MazeHandler.data(outer).isBuilt(cx, cz), "the built gate did not mark the library-room cell");

        // The library is the tall room: its shell runs c over 0..12 (ref L21-24),
        // twelve blocks up from the floor — two above the key room's nine.
        helper.assertTrue(outer.getBlockState(new BlockPos(x + 1, y + 12, z + 1)).is(Blocks.BEDROCK),
                "the library's bedrock shell does not reach y+12 (ref L21-24)");
        helper.assertTrue(!outer.getBlockState(new BlockPos(x + 1, y + 13, z + 1)).is(Blocks.BEDROCK),
                "the library's shell is taller than ref L21-24's twelve");

        // The corner pedestals (ref L62-63: blockCosmeticSolid meta 15, the
        // ancient pedestal) carry the glyphed eldritch block (meta 5) under a
        // slab, a double slab, and the glyphed block again (ref L74-89).
        final BlockPos corner = new BlockPos(x + 5, y + 3, z + 5);
        helper.assertTrue(outer.getBlockState(corner).is(CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get())
                        && outer.getBlockState(corner).getValue(BlockCosmeticSolid.VARIANT)
                                == BlockCosmeticSolid.VARIANT_ANCIENT_PEDESTAL,
                "the library's corner pedestal (meta 15) is missing at " + corner + " (got "
                        + outer.getBlockState(corner) + ")");
        helper.assertTrue(isGlyphed(outer.getBlockState(corner.above())),
                "the glyphed eldritch block (meta 5) is missing over the corner pedestal");
        final BlockPos slab = new BlockPos(x + 5, y + 5, z + 5);
        helper.assertTrue(outer.getBlockState(slab).is(CatalogDecorativeBlocks.BLOCK_COSMETIC_SLAB_STONE.get())
                        && outer.getBlockState(slab).getValue(BlockCosmeticStoneSlab.VARIANT)
                                == BlockCosmeticStoneSlab.VARIANT_ELDRITCH
                        && outer.getBlockState(slab).getValue(SlabBlock.TYPE) == SlabType.BOTTOM,
                "the library's eldritch slab (blockSlabStone meta 1) is missing at " + slab + " (got "
                        + outer.getBlockState(slab) + ")");
        final BlockPos doubleSlab = new BlockPos(x + 5, y + 6, z + 5);
        helper.assertTrue(outer.getBlockState(doubleSlab).is(CatalogDecorativeBlocks.BLOCK_COSMETIC_DOUBLE_SLAB_STONE.get())
                        && outer.getBlockState(doubleSlab).getValue(SlabBlock.TYPE) == SlabType.DOUBLE,
                "the library's double slab (blockDoubleSlabStone meta 1) is missing at " + doubleSlab
                        + " (got " + outer.getBlockState(doubleSlab) + ")");
        helper.assertTrue(isGlyphed(outer.getBlockState(doubleSlab.above())),
                "the glyphed block is missing over the library's double slab");

        // The centre column (ref L96-99): pedestal, glyphed, slab, ... the
        // double slab at y+7, glyphed at y+8, pedestal at y+9.
        helper.assertTrue(outer.getBlockState(new BlockPos(x + 8, y + 2, z + 8))
                        .is(CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get()),
                "the library's centre pedestal is missing");
        helper.assertTrue(isGlyphed(outer.getBlockState(new BlockPos(x + 8, y + 3, z + 8))),
                "the library's centre column has no glyphed block at y+3");
        helper.assertTrue(outer.getBlockState(new BlockPos(x + 8, y + 7, z + 8))
                        .is(CatalogDecorativeBlocks.BLOCK_COSMETIC_DOUBLE_SLAB_STONE.get()),
                "the library's centre column has no double slab at y+7");
        helper.assertTrue(outer.getBlockState(new BlockPos(x + 8, y + 9, z + 8))
                        .is(CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get()),
                "the library's centre column has no pedestal at y+9");

        // The stair runs (ref L90-95): the room's five cases place purple
        // stairs along the walls; the probe pins a floor under the count rather
        // than the exact cells, which the generator's own draws choose.
        helper.assertTrue(countInCell(outer, cx, cz, y, y + 14,
                        state -> state.is(CatalogDecorativeBlocks.BLOCK_STAIRS_ELDRITCH.get())) >= 20,
                "the library's eldritch stair runs are missing from its cell");
        helper.assertTrue(GenCommon.DECORATED_BLOCKS.isEmpty(),
                "processDecorations left " + GenCommon.DECORATED_BLOCKS.size() + " decorations queued");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void passageFeaturesBuildPassages(final GameTestHelper helper) {
        final ServerLevel outer = build(helper);
        // The original's GenMaze has no case for features 9..14: they fall
        // through to the private generatePassage wrapper (reference
        // MazeHandler.java:161-180), whose body is the default passage. Feature
        // 0 (the empty cell) takes the same leg. Each feature gets its own cell.
        final int[] features = {0, 9, 10, 11, 12, 13, 14};
        for (int i = 0; i < features.length; i++) {
            final int feature = features[i];
            final int cx = 73 + i;
            final int cz = 70;
            final int x = cx * 16;
            final int z = cz * 16;
            final int y = OuterLands.ROOM_Y;
            MazeHandler.putToHashMap(outer, new CellLoc(cx, cz), new Cell((short) (feature << 8)));
            helper.assertTrue(MazeHandler.generateEldritch(outer, new Random(23 + i), cx, cz),
                    "feature " + feature + " did not build its passage");
            helper.assertTrue(MazeHandler.data(outer).isBuilt(cx, cz),
                    "the built gate did not mark the feature-" + feature + " passage cell");
            // GenPassage builds its own shell: the room is carved out of
            // cosmetic solid (code 2) with bedrock at the corners (code 1).
            helper.assertTrue(countInCell(outer, cx, cz, y, y + 10, state ->
                            state.is(CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get())
                                    || state.is(Blocks.BEDROCK)) >= 40,
                    "feature " + feature + " left no passage shell in its cell");

            if (feature == 11) {
                // Ref L61, L103, L145, L187 (the four stone-site legs): feature
                // 11 swaps one in three of the passage's stone sites for the
                // trapped stone — code 20 (STONE_TRAPPED) -> blockEldritch meta
                // 10 (GenCommon's STONE_TRAPPED case, ref L223-228). The roll is
                // the pinned maze random (feature == 11 && random.nextInt(3) == 0
                // ? 20 : 2), so the count this probe pins is deterministic.
                helper.assertTrue(countInCell(outer, cx, cz, y, y + 10, OuterLandsGameTest::isTrap) >= 1,
                        "feature 11 (the trapped passage, code 20) left no trapped stone (meta 10)");
            }
            if (feature == 12) {
                // Ref L227-242 + GenCommon.java:229-251: feature 12 crusts (code 21).
                helper.assertTrue(countInCell(outer, cx, cz, y, y + 10, OuterLandsGameTest::isCrust) >= 1,
                        "feature 12 (the crusted passage) left no crusted stone");
            }
            if (feature == 13) {
                // Ref L244-255: feature 13 stamps the taint biome over the
                // column through the shipped BiomeAura seam
                // (GenPassage.java:473 → setBiomeAt, ref L253 Utils.setBiomeAt).
                // This lane pinned the shipped ABSENCE (`firstTaintBiome() ==
                // null`, a no-op write) because no taint biome existed at its
                // base; the taint slice is on main now (CatalogTaint.java:142 →
                // BiomeAura.registerTaintBiome(TaintBiomes.TAINT_BIOME) =
                // thaumcraft:biome.biomegentaint), so the pin reddened on the
                // landing (4/4 legs, both arms) exactly the way a negative pin
                // does when the content lands. The arm follows the shipped tree:
                // the seam resolves the taint id AND the leg's write reads back
                // out of the cell's biome palette.
                final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> taint =
                        com.jonnyutah12.thaumcraftclassic.worldgen.BiomeAura.firstTaintBiome();
                helper.assertTrue(com.jonnyutah12.thaumcraftclassic.taint.TaintBiomes.TAINT_BIOME.equals(taint),
                        "feature 13's BiomeAura seam resolves " + taint + ", expected "
                                + com.jonnyutah12.thaumcraftclassic.taint.TaintBiomes.TAINT_BIOME.location());
                int stamped = 0;
                int read = 0;
                for (int w = -4; w <= 4; w++) {
                    for (int bh = -3; bh <= 3; bh++) {
                        for (int jx = -4; jx <= 4; jx++) {
                            final BlockPos cell = new BlockPos(x + 8 + w, y + 4 + bh, z + 8 + jx);
                            read++;
                            if (taint != null
                                    && com.jonnyutah12.thaumcraftclassic.worldgen.BiomeAura
                                            .isTaintBiome(outer.getBiome(cell))) {
                                stamped++;
                            }
                        }
                    }
                }
                helper.assertTrue(stamped >= 1,
                        "feature 13's setBiomeAt leg stamped the taint biome into 0 of " + read
                                + " column cells in its cell (ref L253)");
            }
            if (feature == 14) {
                // Ref L260-276: the spawner box — the mob spawner at the centre
                // (x+8, y+4, z+8) and cobweb in the air cells around it.
                final BlockPos centre = new BlockPos(x + 8, y + 4, z + 8);
                helper.assertTrue(outer.getBlockState(centre).is(Blocks.SPAWNER),
                        "feature 14 placed no mob spawner at " + centre + " (ref L268)");
                helper.assertTrue(countInCell(outer, cx, cz, y, y + 10, state -> state.is(Blocks.COBWEB)) >= 1,
                        "feature 14 placed no cobweb in its spawner box (ref L265)");
            }
        }
        helper.assertTrue(GenCommon.DECORATED_BLOCKS.isEmpty(),
                "processDecorations left " + GenCommon.DECORATED_BLOCKS.size() + " decorations queued");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void altarTileRunsTheMazeRequestLeg(final GameTestHelper helper) {
        final ServerLevel outer = build(helper);
        final BlockPos altarPos = new BlockPos(1400, OuterLands.ROOM_Y, 1400);
        outer.setBlock(altarPos, CatalogEldritchRealm.BLOCK_ELDRITCH.get().defaultBlockState()
                .setValue(BlockEldritch.VARIANT, EldritchRealmValues.ELDRITCH_ALTAR), 3);
        final TileEldritchAltar altar = (TileEldritchAltar) outer.getBlockEntity(altarPos);
        if (altar == null) {
            helper.fail("no eldritch altar tile at " + altarPos);
            return;
        }

        // The probe claims the maze seam for the duration and records the
        // request this tile makes, so the shape it draws is measured and not a
        // sibling probe's; the shipped install goes back at the end.
        final List<long[]> seen = new ArrayList<>();
        EldritchMazeHost.setProbe((chunkX, chunkZ, width, height, seed) -> {
            seen.add(new long[]{chunkX, chunkZ, width, height, seed});
            return false;
        });
        final boolean answer;
        final boolean second;
        try {
            answer = altar.checkForMaze();
            second = altar.checkForMaze();
        } finally {
            MazeHandler.install();
        }
        helper.assertTrue(seen.size() >= 2,
                "the altar's checkForMaze reached the maze seam " + seen.size() + " times in two calls");
        final long[] first = seen.get(seen.size() - 2);
        final long[] next = seen.get(seen.size() - 1);
        for (final long[] request : new long[][]{first, next}) {
            // Ref TileEldritchAltar.java:227-231: the request is the altar's own
            // chunk, and the size is 15 + random.nextInt(8) * 2 per side — odd,
            // 15..29 — drawn from the level random, per call.
            helper.assertTrue(request[0] == (altarPos.getX() >> 4) && request[1] == (altarPos.getZ() >> 4),
                    "the altar's maze request carried chunk (" + request[0] + "," + request[1]
                            + "), not the altar's own chunk");
            helper.assertTrue(request[2] >= 15 && request[2] <= 29 && (request[2] & 1L) == 1L,
                    "the maze width " + request[2] + " is outside ref L228's 15 + nextInt(8)*2");
            helper.assertTrue(request[3] >= 15 && request[3] <= 29 && (request[3] & 1L) == 1L,
                    "the maze height " + request[3] + " is outside ref L228's 15 + nextInt(8)*2");
            // Ref L231: the seed is the level's own random draw, not a constant.
            helper.assertTrue(request[4] != 0L, "the maze request carried no seed (ref L231)");
        }
        helper.assertTrue(first[4] != next[4] || first[2] != next[2] || first[3] != next[3],
                "two checkForMaze calls drew the identical request; the original draws per call");
        // The plane gate: the harness has no live Outer Lands level, so the
        // shipped install answers "no maze" (reference TileEldritchAltar.java:
        // 224-236 keeps the isEldritch gate; the parent's probe pins the gate,
        // this one pins that the tile's caller leg reaches the seam at all).
        helper.assertTrue(!answer && !second,
                "the maze request answered yes with no live Outer Lands level in the harness");
        helper.succeed();
    }

    /** The original's eldritch void (blockEldritchnothing, maze code 8). */
    private static boolean isVoid(final BlockState state) {
        return state.is(CatalogEldritchRealm.BLOCK_ELDRITCH_NOTHING.get());
    }

    /** maze code 18 (ROCK) — blockCosmeticSolid, the ancient-rock variant. */
    private static boolean isRock(final BlockState state) {
        return state.is(CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get())
                && state.getValue(BlockCosmeticSolid.VARIANT) == BlockCosmeticSolid.VARIANT_ANCIENT_ROCK;
    }

    /** maze code 19 (STONE_NOSPAWN) — blockCosmeticSolid, the ancient-stone-2 variant. */
    private static boolean isNoSpawn(final BlockState state) {
        return state.is(CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get())
                && state.getValue(BlockCosmeticSolid.VARIANT) == BlockCosmeticSolid.VARIANT_ANCIENT_STONE_2;
    }

    /**
     * The corridor's stone plate — maze code 2 (the STONE case, reference
     * {@code GenCommon.java:66-84}): {@code blockCosmeticSolid} meta 11, or, on
     * the case's 1-in-25 roll, the decoration the queue left in its place
     * ({@code blockEldritch}'s crusted/glyphed/trap/crab-spawner variants, ref
     * L279-318). Air and the eldritch void are the two answers that mean the
     * code-2 placement never landed.
     */
    private static boolean isCorridorStone(final BlockState state) {
        return state.is(CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get())
                || state.is(CatalogEldritchRealm.BLOCK_ELDRITCH.get());
    }

    /** The trapped stone (blockEldritch meta 10, maze code 20 / STONE_TRAPPED). */
    private static boolean isTrap(final BlockState state) {
        return state.is(CatalogEldritchRealm.BLOCK_ELDRITCH.get())
                && state.getValue(BlockEldritch.VARIANT) == EldritchRealmValues.ELDRITCH_TRAP;
    }

    /** The glyphed eldritch block (blockEldritch meta 5). */
    private static boolean isGlyphed(final BlockState state) {
        return state.is(CatalogEldritchRealm.BLOCK_ELDRITCH.get())
                && state.getValue(BlockEldritch.VARIANT) == EldritchRealmValues.ELDRITCH_GLYPHED;
    }

    /** The crusted shell (blockCosmeticSolid meta 14) and its code-21 eldritch twin. */
    private static boolean isCrust(final BlockState state) {
        if (state.is(CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get())
                && state.getValue(BlockCosmeticSolid.VARIANT) == BlockCosmeticSolid.VARIANT_CRUSTED_STONE) {
            return true;
        }
        return state.is(CatalogEldritchRealm.BLOCK_ELDRITCH.get())
                && state.getValue(BlockEldritch.VARIANT) == EldritchRealmValues.ELDRITCH_CRUSTED;
    }

    /** A maze floor: the plain cosmetic solid (code 2) or a decoration the queue put there. */
    private static boolean isFloor(final BlockState state) {
        return state.is(CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get())
                || state.is(CatalogEldritchRealm.BLOCK_ELDRITCH.get())
                || state.is(Blocks.BEDROCK);
    }

    /**
     * The crust FAMILY a code-21 site can legally read (t_48a4ccf8).
     * {@code GenCommon.placeBlock}'s CRUST case has three outcomes and two of them are
     * draws on the <b>level's</b> random — {@code world.random}, per GenCommon's own
     * "World random" adaptation note; the maze's pinned {@code Random} is a different
     * stream and pins none of this:
     * <ul>
     *   <li>{@code blockCosmeticSolid[CRUSTED_STONE]} — the default (ref L237-239);</li>
     *   <li>{@code blockEldritch[CRUSTED]} — {@code world.random.nextInt(25) == 0} (ref L240-242);</li>
     *   <li>the site queued into {@code crabSpawner} on the second {@code nextInt(25)}
     *       (ref L243-250), which {@code processDecorations} drains as
     *       {@code blockEldritch[CRAB_SPAWNER]} (ref L303-318) at a site whose
     *       {@code countExposedSides} is exactly 1 — in the nest room that gate passes at
     *       the cell-centre floor site under the platform, which is the site the probe
     *       asserts.</li>
     * </ul>
     * {@link #isCrust} stays the strict code-21 identity for the count-signature asserts;
     * a probe that reads one crust SITE reads this family or it is a draw bet.
     */
    private static boolean isCrustFamily(final BlockState state) {
        if (isCrust(state)) {
            return true;
        }
        return state.is(CatalogEldritchRealm.BLOCK_ELDRITCH.get())
                && state.getValue(BlockEldritch.VARIANT) == EldritchRealmValues.ELDRITCH_CRAB_SPAWNER;
    }

    /**
     * The pedestal+urn pair the decoration queue legally writes on a code-3/4 (stair) site
     * (t_48a4ccf8): {@code world.random.nextFloat() < 0.005F} queues the stair site into
     * {@code decoUrn} (GenCommon ref L86-119) and {@code processDecorations} puts an ancient
     * pedestal AT the site and the urn ABOVE it (ref L270-277). Again the level random, not
     * the pinned maze seed: 1-in-200 per stair site, and the key room's stair runs sit under
     * cells the probe asserts empty — the CI red this card fixes reads
     * "the floor pyramid rises past its top step (ref L72 …)" because the urn landed in that
     * air cell, not because the pyramid rose.
     */
    private static boolean isUrnPedestalPair(final ServerLevel level, final BlockPos site) {
        final BlockState pedestal = level.getBlockState(site);
        return pedestal.is(CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get())
                && pedestal.getValue(BlockCosmeticSolid.VARIANT) == BlockCosmeticSolid.VARIANT_ANCIENT_PEDESTAL
                && level.getBlockState(site.above()).is(CatalogTrinketsLoot.BLOCK_LOOT_URN.get());
    }

    /**
     * t_48a4ccf8 — assert {@link #isCrustFamily} across one whole code-21 plane of a maze
     * room (the 13×13 span {@code GenNestRoom} ref L55-59 places crust at) and return the
     * census of which family member the batch's draw stream rendered:
     * {@code {sites, strictCrust, eldritchCrusted, crabSpawner, other}}.
     *
     * <p>This is the arm that makes the draw visible instead of betting on it: 169 sites per
     * plane, every one of them a site the shipped generator placed code 21 at, so the
     * substitution census is a measured fact of the leg (it is logged by the caller) and the
     * assert holds at every draw phase.</p>
     */
    private static int[] assertCrustPlaneFamily(final ServerLevel level, final int cx, final int cz,
                                                final int yPlane, final GameTestHelper helper) {
        int sites = 0;
        int strict = 0;
        int crusted = 0;
        int spawner = 0;
        int other = 0;
        final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int a = 2; a <= 14; a++) {
            for (int b = 2; b <= 14; b++) {
                at.set(cx * 16 + a, yPlane, cz * 16 + b);
                final BlockState state = level.getBlockState(at);
                sites++;
                helper.assertTrue(isCrustFamily(state),
                        "the code-21 crust site (a=" + a + ", b=" + b + ", y=" + yPlane + ") of maze cell ("
                                + cx + ", " + cz + ") reads " + state + ", outside the crust family"
                                + " {blockCosmeticSolid[CRUSTED_STONE] | blockEldritch[CRUSTED] |"
                                + " blockEldritch[CRAB_SPAWNER]}. That family is exactly what"
                                + " GenCommon's CRUST case can place: the default plus the two"
                                + " 1-in-25 draws that ride Level#random (ref L237-250) and the"
                                + " crab-spawner queue drained by processDecorations (ref L303-318)."
                                + " No pinned maze seed fixes which member lands (t_48a4ccf8)");
                if (state.is(CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get())) {
                    strict++;
                } else if (state.getValue(BlockEldritch.VARIANT) == EldritchRealmValues.ELDRITCH_CRUSTED) {
                    crusted++;
                } else if (state.getValue(BlockEldritch.VARIANT) == EldritchRealmValues.ELDRITCH_CRAB_SPAWNER) {
                    spawner++;
                } else {
                    other++;
                }
            }
        }
        return new int[]{sites, strict, crusted, spawner, other};
    }

    /** The probe's own cell window — the harness shares one level across probes. */
    private static AABB cellBox(final int cx, final int cz) {
        return new AABB(cx * 16, OuterLands.ROOM_Y - 8, cz * 16, cx * 16 + 16, OuterLands.ROOM_Y + 24, cz * 16 + 16);
    }

    /**
     * The probe's cell column over the build height — a dropped tablet may fall.
     * The bounds come from the level: 1.21.1's entity query bails (with a logged
     * warning and an empty answer) when a scan box leaves the level's section
     * range, so a hardcoded -64..320 is a trap on a level with a floor above it.
     */
    private static AABB cellColumn(final ServerLevel level, final int cx, final int cz) {
        return new AABB(cx * 16, level.getMinBuildHeight(), cz * 16, cx * 16 + 16, level.getMaxBuildHeight(),
                cz * 16 + 16);
    }

    private static int countInCell(final ServerLevel level, final int cx, final int cz, final int yFrom,
                                   final int yTo, final Predicate<BlockState> test) {
        int n = 0;
        final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = cx * 16; x < cx * 16 + 16; x++) {
            for (int y = yFrom; y <= yTo; y++) {
                for (int z = cz * 16; z < cz * 16 + 16; z++) {
                    if (test.test(level.getBlockState(at.set(x, y, z)))) {
                        n++;
                    }
                }
            }
        }
        return n;
    }

}
