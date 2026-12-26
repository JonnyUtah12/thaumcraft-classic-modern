package com.jonnyutah12.thaumcraftclassic.world;

import com.jonnyutah12.thaumcraftclassic.world.VillageBankerTrades.BankerTradeRow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The offline half of the banker trade port (t_cea78bf6): the 12-row
 * transcription of {@code VillageBankerManager.java:23-34} row-for-row, the
 * measured 2-arg {@code MerchantRecipe} defaults, and the random draw
 * order/bounds under a scripted stream. Registry resolution and the live
 * event wiring belong to {@code VillageBankerTradesGameTest} — unit tests
 * here never touch {@code BuiltInRegistries} (the same split
 * {@code VillageWizardTradesTest} draws).
 */
class VillageBankerTradesTest {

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

    private static BankerTradeRow row(final int line, final ResourceLocation buy,
                                      final int buyCount, final int buyCountRand, final int buyMeta,
                                      final ResourceLocation sell,
                                      final int sellCount, final int sellCountRand,
                                      final int sellMeta, final int sellMetaRand) {
        return new BankerTradeRow(line, buy, buyCount, buyCountRand, buyMeta,
                sell, sellCount, sellCountRand, sellMeta, sellMetaRand);
    }

    @Test
    void theTableCarriesExactlyTheTwelveOriginalRowsInOrder() {
        final List<BankerTradeRow> expected = List.of(
                row(23, tc("itemresource"), 20, 3, 18, mc("emerald"), 1, 0, 0, 0),
                row(24, tc("itemresource"), 2, 2, 18, mc("arrow"), 1, 0, 0, 0),
                row(25, tc("itemresource"), 6, 3, 18, mc("white_wool"), 1, 0, 0, 0),
                row(26, tc("itemresource"), 3, 2, 18, mc("paper"), 1, 0, 0, 0),
                row(27, tc("itemresource"), 7, 3, 18, mc("book"), 1, 0, 0, 0),
                row(28, tc("itemresource"), 16, 5, 18, mc("experience_bottle"), 1, 0, 0, 0),
                row(29, tc("itemresource"), 9, 4, 18, mc("glowstone"), 1, 0, 0, 0),
                row(30, tc("itemresource"), 2, 2, 18, mc("coal"), 1, 0, 0, 0),
                row(31, tc("itemresource"), 22, 3, 18, mc("diamond"), 1, 0, 0, 0),
                row(32, tc("itemresource"), 6, 3, 18, mc("iron_ingot"), 1, 0, 0, 0),
                row(33, tc("itemresource"), 10, 3, 18, tc("itemresource"), 1, 0, 2, 0),
                row(34, tc("itemresource"), 25, 8, 18, mc("saddle"), 1, 0, 0, 0));
        assertEquals(expected, VillageBankerTrades.TRADES);
    }

    @Test
    void theMeasuredTwoArgDefaultsRideEveryOffer() {
        // t_e4e13a1e §5: the 1.7.10 2-arg MerchantRecipe sets maxUses=7 and
        // has no xp / priceMultiplier fields at all. Same measured constants
        // the wizard card (t_3ad13d50) ships.
        assertEquals(7, VillageBankerTrades.MAX_USES);
        assertEquals(0, VillageBankerTrades.XP);
        assertEquals(0.0F, VillageBankerTrades.PRICE_MULTIPLIER);
    }

    @Test
    void randomBoundsCollapseToTheirBasesUnderZeroDraws() {
        final Scripted zero = new Scripted(List.of(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0));
        for (final BankerTradeRow row : VillageBankerTrades.TRADES) {
            assertEquals(row.buyCount(), VillageBankerTrades.buyCount(row, zero));
            assertEquals(row.sellCount(), VillageBankerTrades.sellCount(row, zero));
            assertEquals(row.sellMeta(), VillageBankerTrades.sellMeta(row, zero));
        }
        // exactly the twelve buy bounds drew, in row order: :23 :24 :25 :26
        // :27 :28 :29 :30 :31 :32 :33 :34 — the sell sides never draw.
        assertEquals(List.of(
                "nextInt(3)", "nextInt(2)", "nextInt(3)", "nextInt(2)", "nextInt(3)", "nextInt(5)",
                "nextInt(4)", "nextInt(2)", "nextInt(3)", "nextInt(3)", "nextInt(3)", "nextInt(8)"),
                zero.log);
    }

    @Test
    void randomBoundsReachTheirOriginalTops() {
        // every draw answers bound-1: buy counts hit base+rand-1.
        final Scripted top = new Scripted(List.of(2, 1, 2, 1, 2, 4, 3, 1, 2, 2, 2, 7));
        final List<BankerTradeRow> rows = VillageBankerTrades.TRADES;
        assertEquals(22, VillageBankerTrades.buyCount(rows.get(0), top));   // :23 20+rand(3)
        assertEquals(3, VillageBankerTrades.buyCount(rows.get(1), top));    // :24 2+rand(2)
        assertEquals(8, VillageBankerTrades.buyCount(rows.get(2), top));    // :25 6+rand(3)
        assertEquals(4, VillageBankerTrades.buyCount(rows.get(3), top));    // :26 3+rand(2)
        assertEquals(9, VillageBankerTrades.buyCount(rows.get(4), top));    // :27 7+rand(3)
        assertEquals(20, VillageBankerTrades.buyCount(rows.get(5), top));   // :28 16+rand(5)
        assertEquals(12, VillageBankerTrades.buyCount(rows.get(6), top));   // :29 9+rand(4)
        assertEquals(3, VillageBankerTrades.buyCount(rows.get(7), top));    // :30 2+rand(2)
        assertEquals(24, VillageBankerTrades.buyCount(rows.get(8), top));   // :31 22+rand(3)
        assertEquals(8, VillageBankerTrades.buyCount(rows.get(9), top));    // :32 6+rand(3)
        assertEquals(12, VillageBankerTrades.buyCount(rows.get(10), top));  // :33 10+rand(3)
        assertEquals(32, VillageBankerTrades.buyCount(rows.get(11), top));  // :34 25+rand(8)
        assertTrue(top.log.size() == 12, "every buy bound drawn exactly once");
    }

    @Test
    void everyBuySideIsTheGoldCoinRow() {
        // the banker's signature: all twelve rows are paid in gold coins —
        // itemResource meta 18 (lang item.thaumcraft.itemresource.18).
        for (final BankerTradeRow row : VillageBankerTrades.TRADES) {
            assertEquals(tc("itemresource"), row.buy(),
                    "row :" + row.line() + " must be bought with itemresource");
            assertEquals(18, row.buyMeta(),
                    "row :" + row.line() + " must demand the gold-coin meta 18");
        }
    }

    @Test
    void everySellSideIsASingleFixedStack() {
        // every sell is exactly one stack with no roll; the only meta anywhere
        // on the sell side is :33's thaumium ingot (meta 2).
        for (final BankerTradeRow row : VillageBankerTrades.TRADES) {
            assertEquals(1, row.sellCount(), "row :" + row.line() + " sells exactly one");
            assertEquals(0, row.sellCountRand(), "row :" + row.line() + " sell count never rolls");
            assertEquals(0, row.sellMetaRand(), "row :" + row.line() + " sell meta never rolls");
            final int expectedMeta = row.line() == 33 ? 2 : 0;
            assertEquals(expectedMeta, row.sellMeta(),
                    "row :" + row.line() + " sell meta must be " + expectedMeta);
        }
    }

    @Test
    void sellSidesDrawNothing() {
        // the original's random calls sit entirely in the buy-side counts;
        // sell count and sell meta must never consume the stream.
        final Scripted empty = new Scripted(List.of());
        for (final BankerTradeRow row : VillageBankerTrades.TRADES) {
            assertEquals(row.sellCount(), VillageBankerTrades.sellCount(row, empty));
            assertEquals(row.sellMeta(), VillageBankerTrades.sellMeta(row, empty));
        }
        assertTrue(empty.log.isEmpty(), "sell sides must draw nothing");
    }
}
