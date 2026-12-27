package com.jonnyutah12.thaumcraftclassic.world;

import com.jonnyutah12.thaumcraftclassic.world.VillageWizardTrades.WizardTradeRow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The offline half of the wizard trade port (t_3ad13d50): the 15-row
 * transcription of {@code VillageWizardManager.java:21-41} row-for-row, the
 * measured 2-arg {@code MerchantRecipe} defaults, and the random draw
 * order/bounds under a scripted stream. Registry resolution and the live
 * event wiring belong to {@code VillageWizardTradesGameTest} — unit tests
 * here never touch {@code BuiltInRegistries} (the same split
 * {@code PechTradeRollTest} draws).
 */
class VillageWizardTradesTest {

    /** A stream answering from a list and recording every bounded draw. */
    private static final class Scripted implements RandomSource {
        private final List<Integer> ints;
        final List<String> log = new ArrayList<>();
        private int at;

        Scripted(final List<Integer> ints) {
            this.ints = ints;
        }

        @Override
        public int nextInt(final int bound) {
            log.add("nextInt(" + bound + ")");
            return ints.get(at++);
        }

        @Override
        public int nextInt() {
            throw new UnsupportedOperationException("the trade rows draw bounded ints");
        }

        @Override
        public long nextLong() {
            throw new UnsupportedOperationException("the trade rows draw bounded ints");
        }

        @Override
        public boolean nextBoolean() {
            throw new UnsupportedOperationException("the trade rows draw bounded ints");
        }

        @Override
        public float nextFloat() {
            throw new UnsupportedOperationException("the trade rows draw bounded ints");
        }

        @Override
        public double nextDouble() {
            throw new UnsupportedOperationException("the trade rows draw bounded ints");
        }

        @Override
        public double nextGaussian() {
            throw new UnsupportedOperationException("the trade rows draw bounded ints");
        }

        @Override
        public void setSeed(final long seed) {
            // the scripted stream answers from its list; seeds are inert
        }

        @Override
        public RandomSource fork() {
            return this;
        }

        @Override
        public net.minecraft.world.level.levelgen.PositionalRandomFactory forkPositional() {
            return null;
        }
    }

    private static ResourceLocation tc(final String path) {
        return ResourceLocation.fromNamespaceAndPath("thaumcraft", path);
    }

    private static ResourceLocation mc(final String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    private static WizardTradeRow row(final int line, final ResourceLocation buy,
                                      final int buyCount, final int buyCountRand, final int buyMeta,
                                      final ResourceLocation sell,
                                      final int sellCount, final int sellCountRand,
                                      final int sellMeta, final int sellMetaRand) {
        return new WizardTradeRow(line, buy, buyCount, buyCountRand, buyMeta,
                sell, sellCount, sellCountRand, sellMeta, sellMetaRand);
    }

    @Test
    void theTableCarriesExactlyTheFifteenOriginalRowsInOrder() {
        final List<WizardTradeRow> expected = List.of(
                row(21, tc("itemresource"), 20, 3, 18, mc("emerald"), 1, 0, 0, 0),
                row(22, mc("emerald"), 1, 0, 0, tc("itemresource"), 1, 0, 9, 0),
                row(23, tc("itemresource"), 4, 3, 3, mc("emerald"), 1, 0, 0, 0),
                row(24, mc("emerald"), 1, 0, 0, tc("itemresource"), 1, 0, 0, 0),
                row(25, tc("itemresource"), 4, 3, 6, mc("emerald"), 1, 0, 0, 0),
                row(26, mc("emerald"), 1, 0, 0, tc("itemresource"), 1, 0, 1, 0),
                row(27, tc("itemnuggetchicken"), 24, 8, 0, mc("emerald"), 1, 0, 0, 0),
                row(28, mc("book"), 4, 3, 0, tc("itemresource"), 1, 0, 9, 0),
                row(29, tc("itemnuggetbeef"), 24, 8, 0, mc("emerald"), 1, 0, 0, 0),
                row(30, mc("emerald"), 1, 0, 0, tc("itemshard"), 2, 2, 0, 6),
                row(33, mc("emerald"), 1, 0, 0, tc("itemmanabean"), 1, 2, 0, 0),
                row(34, mc("emerald"), 5, 3, 0, tc("itembathsalts"), 1, 0, 0, 0),
                row(35, mc("emerald"), 5, 3, 0, tc("itemringrunic"), 1, 0, 0, 0),
                row(36, mc("emerald"), 5, 3, 0, tc("itemamuletvis"), 1, 0, 0, 0),
                row(37, mc("emerald"), 5, 3, 0, tc("itembaubleblanks"), 1, 0, 3, 6));
        assertEquals(expected, VillageWizardTrades.TRADES);
    }

    @Test
    void theMeasuredTwoArgDefaultsRideEveryOffer() {
        // t_e4e13a1e §5: the 1.7.10 2-arg MerchantRecipe sets maxUses=7 and
        // has no xp / priceMultiplier fields at all.
        assertEquals(7, VillageWizardTrades.MAX_USES);
        assertEquals(0, VillageWizardTrades.XP);
        assertEquals(0.0F, VillageWizardTrades.PRICE_MULTIPLIER);
    }

    @Test
    void randomBoundsCollapseToTheirBasesUnderZeroDraws() {
        final Scripted zero = new Scripted(List.of(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0));
        for (final WizardTradeRow row : VillageWizardTrades.TRADES) {
            assertEquals(row.buyCount(), VillageWizardTrades.buyCount(row, zero));
            assertEquals(row.sellCount(), VillageWizardTrades.sellCount(row, zero));
            assertEquals(row.sellMeta(), VillageWizardTrades.sellMeta(row, zero));
        }
        // exactly the rows with random bounds drew: :21 :23 :25 :27 :28 :29
        // :30(count) :30(meta) :33 :34 :35 :36 :37(buy) :37(meta)
        assertEquals(List.of(
                "nextInt(3)", "nextInt(3)", "nextInt(3)", "nextInt(8)", "nextInt(3)", "nextInt(8)",
                "nextInt(2)", "nextInt(6)", "nextInt(2)",
                "nextInt(3)", "nextInt(3)", "nextInt(3)", "nextInt(3)", "nextInt(6)"), zero.log);
    }

    @Test
    void randomBoundsReachTheirOriginalTops() {
        // every draw answers bound-1: counts hit base+rand-1, metas their top.
        final Scripted top = new Scripted(List.of(
                2, 2, 2, 7, 2, 7, 1, 5, 1, 2, 2, 2, 2, 5));
        final List<WizardTradeRow> rows = VillageWizardTrades.TRADES;
        assertEquals(22, VillageWizardTrades.buyCount(rows.get(0), top));   // :21 20+rand(3)
        assertEquals(6, VillageWizardTrades.buyCount(rows.get(2), top));    // :23 4+rand(3)
        assertEquals(6, VillageWizardTrades.buyCount(rows.get(4), top));    // :25 4+rand(3)
        assertEquals(31, VillageWizardTrades.buyCount(rows.get(6), top));   // :27 24+rand(8)
        assertEquals(6, VillageWizardTrades.buyCount(rows.get(7), top));    // :28 4+rand(3)
        assertEquals(31, VillageWizardTrades.buyCount(rows.get(8), top));   // :29 24+rand(8)
        assertEquals(3, VillageWizardTrades.sellCount(rows.get(9), top));   // :30 2+rand(2)
        assertEquals(5, VillageWizardTrades.sellMeta(rows.get(9), top));    // :30 rand(6)
        assertEquals(2, VillageWizardTrades.sellCount(rows.get(10), top));  // :33 1+rand(2)
        assertEquals(7, VillageWizardTrades.buyCount(rows.get(11), top));   // :34 5+rand(3)
        assertEquals(7, VillageWizardTrades.buyCount(rows.get(12), top));   // :35 5+rand(3)
        assertEquals(7, VillageWizardTrades.buyCount(rows.get(13), top));   // :36 5+rand(3)
        assertEquals(7, VillageWizardTrades.buyCount(rows.get(14), top));   // :37 5+rand(3)
        assertEquals(8, VillageWizardTrades.sellMeta(rows.get(14), top));   // :37 3+rand(6)
        assertTrue(top.log.size() == 14, "every random bound drawn exactly once");
    }

    @Test
    void theShardMetaRollCoversExactlyTheSixShardMetas() {
        // :30 sell = itemShard 2+rand(2) meta rand(6) — metas 0..5, never the
        // balanced shard (meta 6).
        final WizardTradeRow shard = VillageWizardTrades.TRADES.get(9);
        for (int roll = 0; roll < 6; roll++) {
            final int meta = VillageWizardTrades.sellMeta(shard, new Scripted(List.of(roll)));
            assertEquals(roll, meta);
        }
    }

    @Test
    void theBaubleBlankRollCoversExactlyTheApprenticeRingMetas() {
        // :37 sell = itemBaubleBlanks 1 meta 3+rand(6) — the six apprentice
        // rings (metas 3..8), never the mundane amulet/ring/belt (0..2).
        final WizardTradeRow bauble = VillageWizardTrades.TRADES.get(14);
        for (int roll = 0; roll < 6; roll++) {
            assertEquals(3 + roll, VillageWizardTrades.sellMeta(bauble, new Scripted(List.of(roll))));
        }
    }

    @Test
    void fixedRowsDrawNothing() {
        // rows without random bounds (:22 :24 :26) must not consume the stream.
        final Scripted empty = new Scripted(List.of());
        for (final int index : new int[]{1, 3, 5}) {
            final WizardTradeRow row = VillageWizardTrades.TRADES.get(index);
            assertEquals(row.buyCount(), VillageWizardTrades.buyCount(row, empty));
            assertEquals(row.sellCount(), VillageWizardTrades.sellCount(row, empty));
            assertEquals(row.sellMeta(), VillageWizardTrades.sellMeta(row, empty));
        }
        assertTrue(empty.log.isEmpty(), "fixed rows must draw nothing");
    }
}
