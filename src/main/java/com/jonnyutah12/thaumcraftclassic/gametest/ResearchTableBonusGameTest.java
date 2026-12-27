package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockCrystal;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDecorativeBlocks;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogFurniture;
import com.jonnyutah12.thaumcraftclassic.tiles.TileResearchTable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * TC-M3-fu acceptance: the research table's passive bonus-aspect generation —
 * the original's {@code TileResearchTable.recalculateBonus()}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/common/tiles/TileResearchTable.java:188-303}),
 * which the port's tile carried as an empty stub until this card.
 *
 * <p>Two probes. {@link #aFireCrystalClusterFeedsFireIntoTheBonusPool} places a
 * research table with a fire crystal cluster (blockCrystal meta 1) one cell away
 * — inside the ±8 scan cube — and iterates {@code recalculateBonus} until the
 * original's 1/10 crystal branch (its :226-230) has fed FIRE into the pool; the
 * per-roll odds are the original's, unchanged. {@link #theBonusRecalculationRunsOnTheOriginalsCadence}
 * pins the {@code func_145845_h} cadence: the {@code nextRecalc} post-increment
 * counter fires {@code recalculateBonus} and resets once it passes 600.</p>
 *
 * <p>FIRE is the probed aspect deliberately: the crystal branch's only other
 * FIRE source is the fire/lava-Material branch (its :288), and a pad holds no
 * fire or lava, so a fill can only come from the crystal — the probe reddens if
 * that branch is deleted. The altitude and dark-sky ENTROPY ambient branches
 * merge without returning, so they cannot mask the scan either.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ResearchTableBonusGameTest {

    private ResearchTableBonusGameTest() {
    }

    /** A cell on the pad's surface, clear of the pack grid's origin. */
    private static final BlockPos TABLE_POS = new BlockPos(1, 4, 1);

    // --- helpers (mirrors ResearchTableGameTest) -------------------------------

    private static TileResearchTable tableAt(final GameTestHelper helper, final BlockPos cell) {
        helper.setBlock(cell, tableState(2));
        final BlockEntity entity = helper.getBlockEntity(cell);
        helper.assertTrue(entity instanceof TileResearchTable,
                "blockTable variant 2 must create the TileResearchTable, got "
                        + (entity == null ? "null" : entity.getClass()));
        return (TileResearchTable) entity;
    }

    private static BlockState tableState(final int variant) {
        final IntegerProperty property = (IntegerProperty) CatalogFurniture.BLOCK_TABLE.get()
                .getStateDefinition().getProperty("variant");
        if (property == null) {
            throw new IllegalStateException("blockTable carries no variant property");
        }
        return CatalogFurniture.BLOCK_TABLE.get().defaultBlockState().setValue(property, variant);
    }

    // --- probes ----------------------------------------------------------------

    /**
     * The original's scan branch at its :226-230: a {@code blockCrystal} of
     * meta 1 (fire) within the ±8 cube rolls {@code getAmount(FIRE) < 1 &&
     * rand.nextInt(10) == 0} and merges FIRE. The pool is iterated until that
     * 1/10 roll lands (bounded at 300 rolls; P(never) = 0.9^300 ≈ 2e-14).
     */
    @GameTest(template = "gametest_pad_32", timeoutTicks = 600)
    public static void aFireCrystalClusterFeedsFireIntoTheBonusPool(final GameTestHelper helper) {
        final TileResearchTable table = tableAt(helper, TABLE_POS);
        final Aspect fire = Aspect.getAspect("ignis");
        helper.assertTrue(fire != null, "the fire aspect must resolve");
        helper.assertTrue(table.getBonus(fire) == 0,
                "a freshly placed table's bonus pool must start empty, got FIRE=" + table.getBonus(fire));

        // The fire crystal cluster, one cell from the table — inside the ±8 scan cube.
        // The cluster's TileCrystal orientation defaults to UP (TileCrystal:33), so
        // BlockCrystal.neighborChanged (:113-124) drops the cluster unless the block
        // BELOW it presents a sturdy top face — seat a stone support under the cell.
        final BlockPos crystalPos = TABLE_POS.offset(1, 0, 0);
        helper.setBlock(crystalPos.below(), Blocks.STONE.defaultBlockState());
        helper.setBlock(crystalPos, CatalogDecorativeBlocks.BLOCK_CRYSTAL.get().defaultBlockState()
                .setValue(BlockCrystal.VARIANT, BlockCrystal.VARIANT_FIRE));
        final BlockState placed = helper.getBlockState(crystalPos);
        helper.assertTrue(placed.is(CatalogDecorativeBlocks.BLOCK_CRYSTAL.get()),
                "the fire crystal cluster must place at " + crystalPos + ", found " + placed.getBlock());
        helper.assertTrue(placed.getValue(BlockCrystal.VARIANT) == BlockCrystal.VARIANT_FIRE,
                "the cluster must carry meta 1 (fire), the original's FIRE branch");

        boolean filled = false;
        for (int roll = 0; roll < 300 && !filled; roll++) {
            table.recalculateBonus();
            filled = table.hasBonusAspect(fire);
        }
        helper.assertTrue(filled,
                "the fire crystal cluster (blockCrystal md 1) never fed FIRE into the bonus pool "
                        + "after 300 recalculateBonus rolls — the original's 1/10 branch at :226-230 "
                        + "either never saw the cluster or is broken");
        helper.assertTrue(table.getBonus(fire) >= 1,
                "FIRE bonus amount must be >= 1 once fed, got " + table.getBonus(fire));
        helper.succeed();
    }

    /**
     * The original's {@code func_145845_h} cadence (:98-105): {@code nextRecalc}
     * post-increments every server tick and, once it passes 600, resets to 0 and
     * runs {@code recalculateBonus}. Six hundred one ticks leave the counter at
     * 601; the 602nd fires and resets it.
     */
    @GameTest(template = "gametest_pad_32", timeoutTicks = 600)
    public static void theBonusRecalculationRunsOnTheOriginalsCadence(final GameTestHelper helper) {
        final TileResearchTable table = tableAt(helper, TABLE_POS);
        helper.assertTrue(table.getNextRecalc() == 0,
                "a freshly placed table's nextRecalc must start at 0, got " + table.getNextRecalc());
        for (int tick = 0; tick < 601; tick++) {
            table.serverTick();
        }
        helper.assertTrue(table.getNextRecalc() == 601,
                "after 601 server ticks the counter must sit at 601 (the original fires past 600), got "
                        + table.getNextRecalc());
        table.serverTick();
        helper.assertTrue(table.getNextRecalc() == 0,
                "the 602nd server tick must fire recalculateBonus and reset the counter, got "
                        + table.getNextRecalc());
        helper.succeed();
    }
}