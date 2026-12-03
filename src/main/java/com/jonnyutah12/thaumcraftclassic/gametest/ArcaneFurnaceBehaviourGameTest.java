package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.blocks.ArcaneFurnaceStructure;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockArcaneFurnace;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockDeviceBase;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEssentiaStorage;
import com.jonnyutah12.thaumcraftclassic.tiles.ArcaneFurnaceLogic;
import com.jonnyutah12.thaumcraftclassic.tiles.TileArcaneFurnace;
import com.jonnyutah12.thaumcraftclassic.tiles.TileArcaneFurnaceNozzle;
import com.jonnyutah12.thaumcraftclassic.tiles.TileJarFillable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * TC-M4-06-m (t_fa981d1a): the alchemical furnace's <b>behaviour</b> half — the
 * burn of a formed machine, the structure check with its {@code restoreBlocks}
 * rollback, and the bound blaze the base plate spawns.
 *
 * <p>Original citations, from
 * {@code reference/decompiled/thaumcraft/thaumcraft/common/blocks/BlockArcaneFurnace.java}:</p>
 * <ul>
 *   <li>{@code :355-362} {@code createTileEntity} — the nozzle tile for
 *       metadata 10, 2, 4, 5, 6, 8. Every one of those tiles runs
 *       {@code drawEssentia} ({@code TileArcaneFurnaceNozzle.java:16-21}), so a
 *       formed 3×3×3 feeds from the plate's faces, and the draw gate is
 *       {@code furnace.speedyTime < }{@value ArcaneFurnaceLogic#NOZZLE_DRAW_LIMIT}
 *       with each draw adding {@value ArcaneFurnaceLogic#NOZZLE_SPEEDY_BONUS}:
 *       the <em>furnace's</em> window, shared by every feed point, so the
 *       extraction rate stays per furnace (TC-M4-06-s) while the feed follows
 *       the plate's faces.</li>
 *   <li>{@code :267-287} the plate's neighbour hook: it walks the 3×3×3, skips
 *       the plate's own cell and the cell above it (the blueprint's air cell,
 *       {@code WandManager.java:428}), and calls {@code restoreBlocks} when a
 *       cell is missing.</li>
 *   <li>{@code :250-264} {@code restoreBlocks}: every cell of the 3×3×3 that is
 *       still the furnace block becomes its {@code getItemDropped}
 *       ({@code :320-328}) answer — air for the plate, iron bars for the
 *       metadata-10 nozzle, nether brick for the odd metas except 5, obsidian
 *       for the rest, which is the blueprint of {@code fitArcaneFurnace}
 *       ({@code :427-429}) cell for cell.</li>
 *   <li>{@code :289-301} the bound blaze: on the metadata-0 plate's placement,
 *       server side, when the cell carries the furnace tile — a Blaze at
 *       {@code (x+0.5, y+1.0, z+0.5)} with 6000 ticks of the first effect at
 *       amplifier 2 and 12000 ticks of the second at amplifier 0 (the port's
 *       reading of {@code Potion.field_76428_l}/{@code field_76429_m} is
 *       invisibility + fire resistance, the same pair {@code TileSpaRod}'s
 *       {@code blazeMeta} summon uses).</li>
 * </ul>
 *
 * <p>Fixtures are built the way the registration card builds them
 * ({@code ArcaneFurnaceFaceMachineGameTest.thebuiltmachineshellpublishesitsgridfacesandtile}):
 * the plate at {@link ArcaneFurnaceFaceTable#centre()}, the nozzle on a
 * middle-layer edge, every other cell of the 3×3×3 — except the blueprint's air
 * cell above the plate — as a shell cell, then
 * {@link ArcaneFurnaceStructure#publishMachine} to settle the grid. Probes drive
 * the tiles through {@code serverTick()} directly; no world tick is requested.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArcaneFurnaceBehaviourGameTest {

    private ArcaneFurnaceBehaviourGameTest() {
    }

    // ------------------------------------------------------------------ probes

    /**
     * The burn of a <b>formed machine</b>: every cell of the built 3×3×3 ticks,
     * and the jar of FIRE on the plate's face loses exactly one unit per
     * {@value ArcaneFurnaceLogic#NOZZLE_SPEEDY_BONUS}-tick window.
     *
     * <p>The built machine carries the nozzle tile on the registered nozzle
     * (metadata 10) <em>and</em> on every shell cell of a nozzle-tile column
     * (metas 2, 4, 5, 6, 8 — thirteen of them here), all of which
     * {@code drawEssentia} at the furnace they sit on. The gate is the
     * <em>furnace's</em> {@code speedyTime}, so thirteen feed points and one
     * feed point draw at the same rate: one unit per window, and the cook the
     * feed buys is the fed figure ({@value ArcaneFurnaceLogic#COOK_TIME_FAST}
     * ticks), not a multiplied one. That is what keeps the multi-side feed
     * (TC-M4-06) inside the extraction rates TC-M4-06-s pinned.</p>
     */
    @GameTest(template = "empty_24", timeoutTicks = 1200)
    public static void thebuiltmachinefeedsoneunitperwindowthroughtheplateface(final GameTestHelper helper) {
        final BlockPos plate = ArcaneFurnaceFaceTable.centre().above();
        final BlockPos feed = plate.below();
        buildMachine(helper, plate, plate.west());

        // The plate's column below the plate is metadata 5 (grid 5), a
        // nozzle-tile meta; the jar two cells under the plate is on the face
        // that tile aims at (the tile aims away from the furnace tile its
        // six-cell scan finds, and a jar is connectable on its top face only).
        final BlockPos jar = fillJar(helper, plate.below(2), Aspect.getAspect("ignis"));
        ArcaneFurnaceStructure.publishMachine(helper.getLevel(), helper.absolutePos(plate));

        final TileArcaneFurnace furnace = furnaceAt(helper, plate);
        final TileArcaneFurnaceNozzle feedTile = nozzleAt(helper, feed);

        for (int tick = 0; tick < ArcaneFurnaceLogic.NOZZLE_DRAW_CADENCE; tick++) {
            tickWindow(helper, plate);
        }
        helper.assertTrue(feedTile.getFacing() == Direction.DOWN,
                "the shell cell under the base plate is metadata 5 and carries the nozzle tile"
                        + " (createTileEntity :355-362); its tick runs the six-cell scan"
                        + " (TileArcaneFurnaceNozzle.java:16-21), it finds the plate above it and aims away from"
                        + " it, so after one window of ticks it must aim DOWN at the jar, got "
                        + feedTile.getFacing());
        helper.assertTrue(drawn(helper, jar) == ArcaneFurnaceLogic.NOZZLE_DRAW_AMOUNT,
                "the built machine feeds one unit per window: the shell cell on the plate's face draws"
                        + " (TileArcaneFurnaceNozzle.java:16-21) and the gate is the furnace's own speedyTime"
                        + " (under " + ArcaneFurnaceLogic.NOZZLE_DRAW_LIMIT + "), got " + drawn(helper, jar)
                        + " from a jar of 40 FIRE with " + nozzleTileCells(helper, plate) + " nozzle-tile cells"
                        + " and a registered nozzle around it");
        helper.assertTrue(furnace.speedyTime == ArcaneFurnaceLogic.NOZZLE_SPEEDY_BONUS,
                "the draw the shell cell made is the furnace's " + ArcaneFurnaceLogic.NOZZLE_SPEEDY_BONUS
                        + "-tick window (updateEntity's speedyTime += 600, the draw gate of drawEssentia), got "
                        + furnace.speedyTime);
        helper.assertTrue(furnace.calcCookTime() == ArcaneFurnaceLogic.COOK_TIME_FAST,
                "a fed furnace cooks at " + ArcaneFurnaceLogic.COOK_TIME_FAST + " (calcCookTime, speedyTime > 0,"
                        + " no bellows) — the multi-side feed must not buy a faster cook than the fed figure, got "
                        + furnace.calcCookTime());

        for (int tick = 0; tick < 20; tick++) {
            tickWindow(helper, plate);
        }
        helper.assertTrue(drawn(helper, jar) == ArcaneFurnaceLogic.NOZZLE_DRAW_AMOUNT,
                "the window blocks every feed point: with speedyTime at " + furnace.speedyTime
                        + " (at or over the " + ArcaneFurnaceLogic.NOZZLE_DRAW_LIMIT + " draw gate) no cell of the"
                        + " built machine may take a second unit, got " + drawn(helper, jar));

        // The window expires — updateEntity decays speedyTime while a cook runs,
        // and the probe drives the same field — and the feed resumes.
        furnace.speedyTime = 0;
        for (int tick = 0; tick < ArcaneFurnaceLogic.NOZZLE_DRAW_CADENCE; tick++) {
            tickWindow(helper, plate);
        }
        helper.assertTrue(drawn(helper, jar) == 2 * ArcaneFurnaceLogic.NOZZLE_DRAW_AMOUNT,
                "with the window expired the same plate face feeds again (the draw gate is speedyTime, not a"
                        + " per-cell latch): expected a second unit, total 2, got " + drawn(helper, jar));
        cleanBlazes(helper, plate);
        helper.succeed();
    }

    /**
     * The structure check and its rollback. The plate's neighbour hook
     * ({@code :267-287}) walks the 3×3×3, skipping its own cell and the cell
     * above it, and calls {@code restoreBlocks} ({@code :250-264}) the moment a
     * cell it requires is missing — every furnace cell of the machine then
     * becomes the {@code getItemDropped} ({@code :320-328}) answer for its
     * metadata, which is the blueprint of {@code fitArcaneFurnace}
     * ({@code :427-429}): nether brick at the corners, obsidian on the edges and
     * in the plate's column, iron bars at the nozzle, air at the plate.
     *
     * <p>The control leg runs first on the same machine: the blueprint's air
     * cell (directly above the plate) is exempt from the check, so filling it
     * and clearing it again leaves every cell alone. Then the cell directly
     * under the plate — one the check requires — is destroyed, and the machine
     * collapses to raw materials.</p>
     */
    @GameTest(template = "empty_24", timeoutTicks = 1200)
    public static void abrokenpiececollapsesthemachinetotherawmaterials(final GameTestHelper helper) {
        final BlockPos plate = ArcaneFurnaceFaceTable.centre().above();
        final BlockPos nozzle = plate.west();
        final Level level = helper.getLevel();
        buildMachine(helper, plate, nozzle);

        // Control: the blueprint's air cell above the plate is the one cell the
        // original's scan skips, so placing and removing a part there is not a
        // missing piece.
        final BlockPos top = plate.above();
        helper.setBlock(top, shellState());
        ArcaneFurnaceStructure.publishMachine(level, helper.absolutePos(plate));
        level.destroyBlock(helper.absolutePos(top), false, null);
        // The blueprint's air cell is exempt from the check (:267-287 skips it),
        // so the 26 furnace cells of a whole machine are the 3x3x3 minus that
        // cell; the control leg asserts exactly those.
        for (final BlockPos cell : ArcaneFurnaceStructure.window(plate)) {
            if (cell.equals(top)) {
                continue;
            }
            if (!level.isLoaded(helper.absolutePos(cell))) {
                continue;   // a cell outside the template's loaded region reads as air
            }
            helper.assertTrue(isFurnaceCell(helper, cell),
                    "the plate's neighbour hook collapsed a machine that is whole: the cell at "
                            + offset(cell, plate) + " is " + stateAt(helper, cell) + " after the blueprint's air"
                            + " cell above the plate was filled and cleared (:267-287 skips that cell)");
        }

        final Map<BlockPos, Integer> snapshot = snapshotMetas(helper, plate);
        final BlockPos broken = plate.below();
        level.destroyBlock(helper.absolutePos(broken), false, null);

        int netherBrick = 0;
        int obsidian = 0;
        int ironBars = 0;
        int air = 0;
        for (final BlockPos cell : ArcaneFurnaceStructure.window(plate)) {
            if (!level.isLoaded(helper.absolutePos(cell))) {
                continue;   // a cell outside the template's loaded region reads as air
            }
            final BlockState after = stateAt(helper, cell);
            final int meta = snapshot.get(cell);
            if (meta < 0) {
                helper.assertTrue(after.isAir(),
                        "the cell at " + offset(cell, plate) + " was not part of the machine, so restoreBlocks"
                                + " (which only rewrites cells that are the furnace block) must leave it alone, got "
                                + after);
                air++;
                continue;
            }
            final Block expected = rawMaterial(meta);
            if (cell.equals(broken)) {
                // The destroyed cell is not a furnace part when restoreBlocks
                // runs, so the rollback leaves it as the air the break made.
                helper.assertTrue(after.isAir(),
                        "the cell the break removed stays air (restoreBlocks :250-264 rewrites only cells that"
                                + " are still the furnace block), got " + after);
                air++;
                continue;
            }
            helper.assertTrue(after.is(expected),
                    "the furnace cell at " + offset(cell, plate) + " carries metadata " + meta
                            + " and restoreBlocks (:250-264) rewrites it with its getItemDropped (:320-328) answer,"
                            + " which is " + registryName(expected) + " — the blueprint of fitArcaneFurnace"
                            + " (:427-429); got " + after);
            if (expected == Blocks.NETHER_BRICKS) {
                netherBrick++;
            } else if (expected == Blocks.OBSIDIAN) {
                obsidian++;
            } else if (expected == Blocks.IRON_BARS) {
                ironBars++;
            } else if (expected == Blocks.AIR) {
                air++;
            }
        }
        helper.assertTrue(netherBrick == 12,
                "the four corner columns are the blueprint's nether bricks — 12 cells at metas 1, 3, 7, 9"
                        + " (getItemDropped: odd metadata except 5), got " + netherBrick);
        helper.assertTrue(obsidian == 11,
                "the edge columns and the plate's column are obsidian — 12 edge cells plus the plate's column"
                        + " minus the plate itself and the nozzle cell, got " + obsidian);
        helper.assertTrue(ironBars == 1,
                "the metadata-10 nozzle cell becomes iron bars (getItemDropped: meta 10 is"
                        + " Blocks.iron_bars, the blueprint's iron fence), got " + ironBars);
        helper.assertTrue(air == 3,
                "three cells leave air: the plate (meta 0 → the air item), the cell the break removed, and the"
                        + " blueprint's air cell above the plate (which restoreBlocks never rewrites), got " + air);
        cleanBlazes(helper, plate);
        helper.succeed();
    }

    /**
     * The bound blaze. {@code :289-301} runs on placement with metadata 0 — the
     * base plate — server side, and only when the cell carries the furnace
     * tile: a Blaze at {@code (x+0.5, y+1.0, z+0.5)} with 6000 ticks of the
     * first potion at amplifier 2 and 12000 ticks of the second at amplifier 0
     * (invisibility + fire resistance in the port's reading of
     * {@code Potion.field_76428_l}/{@code field_76429_m}: the furnace's fire,
     * and a guardian the player sees as flame). The nozzle (metadata 10) and a
     * shell cell are the control: the hook's own metadata gate keeps them from
     * summoning anything.
     */
    @GameTest(template = "empty_24", timeoutTicks = 600)
    public static void thebaseplatespawnstheboundblazeabovetheplate(final GameTestHelper helper) {
        final BlockArcaneFurnace block = CatalogEssentiaStorage.BLOCK_ARCANE_FURNACE.get();
        final BlockPos plate = ArcaneFurnaceFaceTable.centre().above();
        helper.setBlock(plate, block.defaultBlockState()
                .setValue(BlockArcaneFurnace.VARIANT, BlockArcaneFurnace.VARIANT_BASE));
        helper.runAfterDelay(4, () -> {
            final List<Blaze> plateBlazes = blazesIn(helper, plate);
            helper.assertTrue(plateBlazes.size() == 1,
                    "placing the base plate (metadata 0) spawns the bound blaze above it (:289-301: the"
                            + " metadata-0 gate, the TileArcaneFurnace gate, a Blaze at y+1.0), got "
                            + plateBlazes.size() + " blazes in the plate's 3x3x3");
            final Blaze blaze = plateBlazes.get(0);
            final BlockPos box = helper.absolutePos(plate);
            helper.assertTrue(Math.abs(blaze.getX() - (box.getX() + 0.5)) < 0.75
                            && Math.abs(blaze.getY() - (box.getY() + 1.0)) < 1.5
                            && Math.abs(blaze.getZ() - (box.getZ() + 0.5)) < 0.75,
                    "the bound blaze sits at (x+0.5, y+1.0, z+0.5) of the plate's cell"
                            + " (func_70012_b of :294), got " + blaze.getX() + "," + blaze.getY() + "," + blaze.getZ());
            assertEffect(helper, blaze, MobEffects.INVISIBILITY, 6000, 2);
            assertEffect(helper, blaze, MobEffects.FIRE_RESISTANCE, 12000, 0);

            // The control: the hook is gated on metadata 0, so a nozzle and a
            // shell cell summon nothing.
            final BlockPos nozzle = plate.east(6);
            final BlockPos shell = plate.east(9);
            helper.setBlock(nozzle, block.defaultBlockState()
                    .setValue(BlockArcaneFurnace.VARIANT, BlockArcaneFurnace.VARIANT_NOZZLE));
            helper.setBlock(shell, shellState());
            helper.runAfterDelay(4, () -> {
                helper.assertTrue(blazesIn(helper, nozzle).isEmpty(),
                        "the metadata-10 nozzle is not metadata 0, so :289-301 summons no blaze, got "
                                + blazesIn(helper, nozzle).size() + " at the nozzle's cell");
                helper.assertTrue(blazesIn(helper, shell).isEmpty(),
                        "a shell cell is not metadata 0, so :289-301 summons no blaze, got "
                                + blazesIn(helper, shell).size() + " at the shell's cell");
                cleanBlazes(helper, plate);
                helper.succeed();
            });
        });
    }

    // ----------------------------------------------------------------- helpers

    /**
     * Place the formed machine: the base plate, the metadata-10 nozzle on a
     * middle-layer edge, and every other cell of the 3×3×3 as a shell cell —
     * except the cell above the plate, which the blueprint of
     * {@code fitArcaneFurnace} ({@code WandManager.java:428}) leaves air. 25
     * parts around the plate: the number the plate's own scan requires.
     */
    private static void buildMachine(final GameTestHelper helper, final BlockPos plate, final BlockPos nozzle) {
        final BlockArcaneFurnace block = CatalogEssentiaStorage.BLOCK_ARCANE_FURNACE.get();
        helper.setBlock(plate, block.defaultBlockState()
                .setValue(BlockArcaneFurnace.VARIANT, BlockArcaneFurnace.VARIANT_BASE));
        helper.setBlock(nozzle, block.defaultBlockState()
                .setValue(BlockArcaneFurnace.VARIANT, BlockArcaneFurnace.VARIANT_NOZZLE));
        for (final BlockPos cell : ArcaneFurnaceStructure.window(plate)) {
            if (cell.equals(plate) || cell.equals(nozzle) || cell.equals(plate.above())) {
                continue;
            }
            helper.setBlock(cell, shellState(gridMeta(plate, cell)));
        }
        ArcaneFurnaceStructure.publishMachine(helper.getLevel(), helper.absolutePos(plate));
        helper.assertTrue(ArcaneFurnaceStructure.isAnchor(helper.getLevel(), helper.absolutePos(plate)),
                "the built 3x3x3 is an anchor machine for its plate (25 parts of the 26 outer cells), got "
                        + ArcaneFurnaceStructure.isAnchor(helper.getLevel(), helper.absolutePos(plate)));
    }

    private static BlockState shellState() {
        return shellState(1);
    }

    private static BlockState shellState(final int meta) {
        final BlockArcaneFurnace block = CatalogEssentiaStorage.BLOCK_ARCANE_FURNACE.get();
        return block.defaultBlockState().setValue(BlockArcaneFurnace.VARIANT, meta + 1);
    }

    /**
     * The metadata the original's builder writes for a shell cell: the cell's
     * grid index in the plate's 3×3 layer, {@code dx + 3*dz + 5}
     * ({@link ArcaneFurnaceStructure#GRID_PLATE_COLUMN}, the map the face table
     * cites line by line), so the four corner columns carry 1, 3, 7 and 9, the
     * twelve edge cells 2, 4, 6 and 8, and the plate's own column the centre 5 —
     * the shape of {@code fitArcaneFurnace}'s blueprint
     * ({@code WandManager.java:427-429}), and the shape whose drops are 12
     * nether bricks, 11 obsidian, 1 iron bar.
     */
    private static int gridMeta(final BlockPos plate, final BlockPos cell) {
        return cell.getX() - plate.getX() + 3 * (cell.getZ() - plate.getZ())
                + ArcaneFurnaceStructure.GRID_PLATE_COLUMN;
    }

    /** The tile of every cell of the plate's 3×3×3, as the block ticker would drive them. */
    private static void tickWindow(final GameTestHelper helper, final BlockPos plate) {
        for (final BlockPos cell : ArcaneFurnaceStructure.window(plate)) {
            serverTick(helper, cell);
        }
    }

    private static int nozzleTileCells(final GameTestHelper helper, final BlockPos plate) {
        int cells = 0;
        for (final BlockPos cell : ArcaneFurnaceStructure.window(plate)) {
            if (tileAt(helper, cell) instanceof TileArcaneFurnaceNozzle) {
                cells++;
            }
        }
        return cells;
    }

    /** The metadata of every cell of the 3×3×3, or -1 where the cell is not a furnace part. */
    private static Map<BlockPos, Integer> snapshotMetas(final GameTestHelper helper, final BlockPos plate) {
        final Map<BlockPos, Integer> metas = new LinkedHashMap<>();
        for (final BlockPos cell : ArcaneFurnaceStructure.window(plate)) {
            final BlockState state = helper.getLevel().isLoaded(helper.absolutePos(cell))
                    ? stateAt(helper, cell) : Blocks.AIR.defaultBlockState();
            metas.put(cell, BlockArcaneFurnace.isFurnacePart(state)
                    ? BlockArcaneFurnace.originalMetaOf(state) : -1);
        }
        return metas;
    }

    /**
     * {@code getItemDropped} ({@code :320-328}) — the item {@code restoreBlocks}
     * places: the air item for metadata 0, {@code Blocks.iron_bars} for
     * metadata 10, {@code Blocks.nether_brick} for odd metadata other than 5,
     * {@code Blocks.obsidian} for the rest. Written out here from the cited
     * switch so the probe fails when the product's mapping drifts.
     */
    private static Block rawMaterial(final int meta) {
        if (meta == 0) {
            return Blocks.AIR;
        }
        if (meta == 10) {
            return Blocks.IRON_BARS;
        }
        return meta % 2 != 0 && meta != 5 ? Blocks.NETHER_BRICKS : Blocks.OBSIDIAN;
    }

    private static String registryName(final net.minecraft.world.level.block.Block block) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    private static boolean isFurnaceCell(final GameTestHelper helper, final BlockPos pos) {
        return BlockArcaneFurnace.isFurnacePart(stateAt(helper, pos));
    }

    private static BlockState stateAt(final GameTestHelper helper, final BlockPos pos) {
        return helper.getLevel().getBlockState(helper.absolutePos(pos));
    }

    private static TileArcaneFurnace furnaceAt(final GameTestHelper helper, final BlockPos pos) {
        final BlockEntity tile = tileAt(helper, pos);
        if (tile instanceof TileArcaneFurnace furnace) {
            return furnace;
        }
        helper.fail("no furnace tile at " + pos + " (the base plate's tile), got " + tile);
        return null;
    }

    private static TileArcaneFurnaceNozzle nozzleAt(final GameTestHelper helper, final BlockPos pos) {
        final BlockEntity tile = tileAt(helper, pos);
        if (tile instanceof TileArcaneFurnaceNozzle nozzle) {
            return nozzle;
        }
        helper.fail("no nozzle tile at " + pos + " (createTileEntity :355-362 gives metadata 5 the nozzle tile),"
                + " got " + tile);
        return null;
    }

    private static BlockEntity tileAt(final GameTestHelper helper, final BlockPos pos) {
        return helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }

    /** A plain jar of FIRE, filled to {@link #JAR_FILL} — the shape the feed probes use. */
    private static BlockPos fillJar(final GameTestHelper helper, final BlockPos pos, final Aspect aspect) {
        helper.setBlock(pos, CatalogEssentiaStorage.jarState(false));
        final BlockEntity tile = tileAt(helper, pos);
        if (tile instanceof TileJarFillable jar) {
            jar.addToContainer(aspect, JAR_FILL);
        } else {
            helper.fail("no jar tile at " + pos + " (blockjar), got " + tile);
        }
        return pos;
    }

    /** The units of FIRE the jar has lost from the filled amount. */
    private static int drawn(final GameTestHelper helper, final BlockPos pos) {
        final BlockEntity tile = tileAt(helper, pos);
        return tile instanceof TileJarFillable jar ? JAR_FILL - jar.getEssentiaAmount(Direction.UP) : JAR_FILL;
    }

    /** The fill the probes start every jar at. */
    private static final int JAR_FILL = 40;

    private static void serverTick(final GameTestHelper helper, final BlockPos pos) {
        final BlockEntity tile = tileAt(helper, pos);
        if (tile instanceof BlockDeviceBase.TickingDeviceTile ticking) {
            ticking.serverTick();
        }
    }

    private static List<Integer> offset(final BlockPos cell, final BlockPos centre) {
        return List.of(cell.getX() - centre.getX(), cell.getY() - centre.getY(),
                cell.getZ() - centre.getZ());
    }

    /** The blaze box: the 3×3×3 around a probe position, in world coordinates. */
    private static List<Blaze> blazesIn(final GameTestHelper helper, final BlockPos centre) {
        final BlockPos abs = helper.absolutePos(centre);
        final AABB box = new AABB(abs.getX() - 1.5, abs.getY() - 1.5, abs.getZ() - 1.5,
                abs.getX() + 2.5, abs.getY() + 2.5, abs.getZ() + 2.5);
        return helper.getLevel().getEntitiesOfClass(Blaze.class, box);
    }

    private static void cleanBlazes(final GameTestHelper helper, final BlockPos centre) {
        blazesIn(helper, centre).forEach(Entity::discard);
    }

    private static void assertEffect(final GameTestHelper helper, final Blaze blaze,
                                     final net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect,
                                     final int expectedDuration, final int expectedAmplifier) {
        final MobEffectInstance instance = blaze.getEffect(effect);
        helper.assertTrue(instance != null,
                "the bound blaze carries " + net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT
                        .getKey(effect.value()) + " (:295-296 add the two PotionEffects), got none");
        if (instance == null) {
            return;
        }
        helper.assertTrue(instance.getAmplifier() == expectedAmplifier,
                "the bound blaze's " + net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getKey(effect.value())
                        + " is at amplifier " + expectedAmplifier + " (new PotionEffect(..., " + expectedDuration
                        + ", " + expectedAmplifier + ")), got " + instance.getAmplifier());
        // The effects tick down while the blaze lives, so the probe reads the
        // duration as a band below the summoned figure.
        helper.assertTrue(instance.getDuration() <= expectedDuration && instance.getDuration() >= expectedDuration - 40,
                "the bound blaze's " + net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getKey(effect.value())
                        + " is summoned for " + expectedDuration + " ticks (5 minutes, 10 minutes), measured "
                        + instance.getDuration() + " after " + 4 + " ticks of decay");
    }
}
