package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockCustomPlant;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockMagicalLeaves;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockMagicalLog;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogMagicalWood;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTaint;
import com.jonnyutah12.thaumcraftclassic.worldgen.WorldGenCustomFlowers;
import com.jonnyutah12.thaumcraftclassic.worldgen.WorldGenGreatwoodTrees;
import com.jonnyutah12.thaumcraftclassic.worldgen.WorldGenSilverwoodTrees;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Magical wood trees and the thaumic flower scatter (TC-M5-05c): pins the
 * composition of the ported {@code WorldGenSilverwoodTrees} /
 * {@code WorldGenGreatwoodTrees} / {@code WorldGenCustomFlowers} and the
 * {@code BlockCustomPlant} sapling-growth seam against a prepared field.
 *
 * <p>The generators are called directly with a fixed seed (docs/testing.md:
 * seeded tests for random processes) on a cleared grass field, so trunk and
 * canopy composition is deterministic. Biome gates belong to
 * {@code VegetationChunkGen} and are not exercised here — the probes pin the
 * generators, the floor rules, and the growth seam.</p>
 *
 * <p>Region discipline: the harness runs probes in parallel batches and a
 * world write on a cell whose CHUNK is not loaded is dropped SILENTLY — and
 * the {@code empty} template is 1x1x1, so it force-loads only the pad corner's
 * chunk and every cell beyond it rides whatever a neighbouring pad happened
 * to force (docs/testing.md#pad-write-lands-only-in-a-loaded-chunk; the
 * observed fingerprint was one sub-region passing and its neighbour failing,
 * a draw of the batch). Each probe therefore runs on its own
 * {@code gametest_pad_32} template (32x32 all-air footprint, places nothing,
 * CrucibleGameTest's precedent) and anchors EVERY write to
 * {@code helper.absolutePos(BlockPos.ZERO)} — its own template corner.
 * Absolute world-origin coordinates are NOT safe: the origin is spawn-loaded
 * but carries uncontrolled generated terrain, so a field written there is
 * buried and the generators refuse it (measured fingerprint: "refused a
 * clear grass field", mana-pod cells full of origin stone). The 16x16 field
 * sits at corner x0..15 z0..15 of each probe's own pad; no probe reads or
 * counts outside its field, so concurrent probes cannot interfere.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MagicalWoodGameTest {

    /** Sub-region side and the grass floor top row. */
    private static final int SIDE = 16;
    private static final int FLOOR_Y = 4;

    @GameTest(template = "gametest_pad_32", timeoutTicks = 6000)
    public static void silverwoodTreeComposition(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        // +64 on y: the ported generator keeps the original's y<1 refusal and
        // the pad grid sits at the world floor (y=-60), so the field must sit
        // above y=1; every helper below is corner-relative, so the whole
        // fixture rides the shift.
        final BlockPos corner = helper.absolutePos(new BlockPos(0, 64, 0));
        fillGrassFloor(level, corner);
        final BlockPos base = corner.offset(8, FLOOR_Y + 1, 8);
        final boolean grown = new WorldGenSilverwoodTrees(false, 7, 4)
                .generate(level, new Random(0x517EEDL), base);
        helper.assertTrue(grown, "silverwood generator refused a clear grass field");

        final int trunk = countVariant(level, corner, CatalogMagicalWood.BLOCK_MAGICAL_LOG.get(),
                BlockMagicalLog.VARIANT, BlockMagicalLog.VARIANT_SILVERWOOD);
        final int leaves = countVariant(level, corner, CatalogMagicalWood.BLOCK_MAGICAL_LEAVES.get(),
                BlockMagicalLeaves.VARIANT, BlockMagicalLeaves.VARIANT_SILVERWOOD);
        // height 7..10 with a 5-wide cross trunk: 5 cells per row + top +
        // two diagonal base cells, minus one silverwood per knot row (the
        // knot centre is VARIANT_KNOT). Measured at seed 0x517EEDL: 31.
        helper.assertTrue(trunk >= 31, "silverwood trunk cells " + trunk + " below 31");
        helper.assertTrue(leaves > 20, "silverwood crown leaves " + leaves + " below 20");

        // worldgen=true: the shimmerleaf (meta 2) scatter around the base.
        final int shimmer = countPlantVariant(level, corner, 2);
        helper.assertTrue(shimmer >= 1, "no shimmerleaf scatter at the silverwood base");

        // The original's onPlantGrow twin: grass under the tree became dirt.
        helper.assertTrue(level.getBlockState(base.below()).is(Blocks.DIRT),
                "grass under the tree base did not turn to dirt");
        helper.succeed();
    }

    @GameTest(template = "gametest_pad_32", timeoutTicks = 6000)
    public static void greatwoodTreeCompositionAndSpiderVariant(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final BlockPos corner = helper.absolutePos(BlockPos.ZERO);
        fillGrassFloor(level, corner);
        final BlockPos base = corner.offset(8, FLOOR_Y + 1, 8);
        final boolean grown = new WorldGenGreatwoodTrees(0)
                .generate(level, new Random(0x6BEA77L), base, true);
        helper.assertTrue(grown, "greatwood generator refused a clear grass field");

        final int trunk = countVariant(level, corner, CatalogMagicalWood.BLOCK_MAGICAL_LOG.get(),
                BlockMagicalLog.VARIANT, 0);
        final int leaves = countVariant(level, corner, CatalogMagicalWood.BLOCK_MAGICAL_LEAVES.get(),
                BlockMagicalLeaves.VARIANT, 0);
        helper.assertTrue(trunk >= 20, "greatwood trunk cells " + trunk + " below 20");
        helper.assertTrue(leaves > 20, "greatwood canopy leaves " + leaves + " below 20");

        // Spider variant (spiders=true): CaveSpider spawner one below the base,
        // chest two below (the original's par4-1 / par4-2 cells).
        helper.assertTrue(level.getBlockState(base.below()).is(Blocks.SPAWNER),
                "no mob spawner below the spider-variant base");
        final SpawnerBlockEntity spawner = level.getBlockEntity(base.below(),
                net.minecraft.world.level.block.entity.BlockEntityType.MOB_SPAWNER).orElse(null);
        helper.assertTrue(spawner != null, "spawner block entity missing");
        // The armed entity id lives in the spawner's saved SpawnData (1.21.1
        // exposes no direct getter); the serialized form carries the id.
        final net.minecraft.nbt.CompoundTag spawnerTag = new net.minecraft.nbt.CompoundTag();
        spawner.getSpawner().save(spawnerTag);
        final boolean caveSpider = spawnerTag.toString().contains("cave_spider");
        helper.assertTrue(caveSpider, "spawner is not armed with CaveSpider: " + spawnerTag);
        helper.assertTrue(level.getBlockState(base.below(2)).is(Blocks.CHEST),
                "no dungeon chest two below the spider-variant base");
        helper.succeed();
    }

    @GameTest(template = "gametest_pad_32", timeoutTicks = 3000)
    public static void customFlowersFloorRule(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final BlockPos corner = helper.absolutePos(BlockPos.ZERO);
        fillGrassFloor(level, corner);
        // Stone island inside the grass field: plants may not land on it.
        for (int x = 4; x < 12; x++) {
            for (int z = 4; z < 12; z++) {
                level.setBlock(corner.offset(x, FLOOR_Y, z), Blocks.STONE.defaultBlockState(), 0);
            }
        }
        new WorldGenCustomFlowers(2).generate(level, new Random(0xF10E5L),
                corner.offset(8, FLOOR_Y + 1, 8));

        int onGrass = 0;
        int onStone = 0;
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 5; y++) {
                    final BlockPos pos = corner.offset(x, y, z);
                    if (level.getBlockState(pos).getBlock() == CatalogTaint.BLOCK_CUSTOM_PLANT.get()) {
                        if (level.getBlockState(pos.below()).is(Blocks.STONE)) {
                            onStone++;
                        } else {
                            onGrass++;
                        }
                    }
                }
            }
        }
        helper.assertTrue(onStone == 0, "flowers landed on stone (" + onStone + ")");
        // 18 attempts around the centre with the stone island eating some —
        // at least a few must have found grass.
        helper.assertTrue(onGrass >= 1, "no flowers landed on grass of 18 attempts");
        helper.succeed();
    }

    @GameTest(template = "gametest_pad_32", timeoutTicks = 6000)
    public static void saplingGrowthAndRestoreOnFailure(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final BlockPos corner = helper.absolutePos(BlockPos.ZERO);
        fillGrassFloor(level, corner);
        final var plant = CatalogTaint.BLOCK_CUSTOM_PLANT.get();

        // Greatwood sapling (meta 0) on a clear field grows a greatwood tree.
        final BlockPos saplingPos = corner.offset(12, FLOOR_Y + 1, 12);
        final BlockState greatSapling = plant.defaultBlockState().setValue(BlockCustomPlant.VARIANT, 0);
        level.setBlock(saplingPos, greatSapling, 0);
        ((com.jonnyutah12.thaumcraftclassic.blocks.BlockCustomPlant) plant)
                .growGreatTree(level, saplingPos, greatSapling, new Random(0x9A2E5L));
        final int trunk = countVariant(level, corner, CatalogMagicalWood.BLOCK_MAGICAL_LOG.get(),
                BlockMagicalLog.VARIANT, 0);
        helper.assertTrue(trunk >= 20, "greatwood sapling grew no trunk (logs=" + trunk + ")");

        // Silverwood sapling (meta 1) walled in by stone fails and is restored
        // (the original's growSilverTree restore-on-failure).
        final BlockPos walledPos = corner.offset(2, FLOOR_Y + 1, 2);
        final BlockState silverSapling = plant.defaultBlockState().setValue(BlockCustomPlant.VARIANT, 1);
        level.setBlock(walledPos, silverSapling, 0);
        for (int dy = 0; dy <= 12; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dz == 0 && dy == 0) {
                        continue;
                    }
                    level.setBlock(walledPos.offset(dx, dy, dz), Blocks.STONE.defaultBlockState(), 0);
                }
            }
        }
        ((com.jonnyutah12.thaumcraftclassic.blocks.BlockCustomPlant) plant)
                .growSilverTree(level, walledPos, silverSapling, new Random(0xB00CAL));
        helper.assertTrue(level.getBlockState(walledPos).getBlock() == plant
                        && level.getBlockState(walledPos).getValue(BlockCustomPlant.VARIANT) == 1,
                "blocked silverwood sapling was not restored");
        helper.succeed();
    }

    // ---- helpers -----------------------------------------------------------

    private static void fillGrassFloor(final ServerLevel level, final BlockPos corner) {
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                for (int y = 0; y < FLOOR_Y; y++) {
                    level.setBlock(corner.offset(x, y, z), Blocks.DIRT.defaultBlockState(), 0);
                }
                level.setBlock(corner.offset(x, FLOOR_Y, z), Blocks.GRASS_BLOCK.defaultBlockState(), 0);
            }
        }
    }

    private static int countVariant(final ServerLevel level, final BlockPos corner,
                                    final net.minecraft.world.level.block.Block block,
                                    final net.minecraft.world.level.block.state.properties.IntegerProperty variant,
                                    final int value) {
        int total = 0;
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 40; y++) {
                    final BlockState state = level.getBlockState(corner.offset(x, y, z));
                    if (state.getBlock() == block && state.getValue(variant) == value) {
                        total++;
                    }
                }
            }
        }
        return total;
    }

    private static int countPlantVariant(final ServerLevel level, final BlockPos corner, final int meta) {
        int total = 0;
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                for (int y = FLOOR_Y - 4; y <= FLOOR_Y + 5; y++) {
                    final BlockState state = level.getBlockState(corner.offset(x, y, z));
                    if (state.getBlock() == CatalogTaint.BLOCK_CUSTOM_PLANT.get()
                            && state.getValue(BlockCustomPlant.VARIANT) == meta) {
                        total++;
                    }
                }
            }
        }
        return total;
    }

    private MagicalWoodGameTest() {
    }
}
