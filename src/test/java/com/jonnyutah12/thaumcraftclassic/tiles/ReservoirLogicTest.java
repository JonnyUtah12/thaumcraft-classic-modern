package com.jonnyutah12.thaumcraftclassic.tiles;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectDefinitions;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.aspect.IEssentiaTransport;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import javax.annotation.Nullable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TC-M4-07-r evidence: the essentia reservoir's rules, pinned as the original's
 * numbers, without a {@code Level}.
 *
 * <p>Reference: {@code reference/decompiled/thaumcraft/thaumcraft/common/tiles/TileEssentiaReservoir.java}
 * — the capacity (20), the suction pair (155-167), the container arithmetic
 * (64-128), the wipe-on-read (39-46), the fill cadence and gate (189-194), the
 * fill suction comparison (235-254), the client display cadence (212-213) and
 * the creak gate (199) — plus the block's comparator read
 * ({@code BlockEssentiaReservoir.java:75-83}) and break spill (85-113). The
 * rules live in {@link ReservoirLogic}; the tile's face gates, the NBT
 * round-trip and the world behaviour are pinned in
 * {@code EssentiaReservoirGameTest}.</p>
 *
 * <p>Aspects are built from {@link AspectDefinitions} (the
 * {@code VisCostRulesTest} pattern).</p>
 */
class ReservoirLogicTest {

    private static final Aspect IGNIS = aspect("ignis");
    private static final Aspect AER = aspect("aer");
    private static final Aspect POTENTIA = aspect("potentia");

    private static Aspect aspect(final String tag) {
        return new Aspect(AspectDefinitions.all().stream()
                .filter(def -> def.tag().equals(tag))
                .findFirst()
                .orElseThrow());
    }

    // --- capacity + suction (TileEssentiaReservoir.java:20, 155-167) --------

    @Test
    void capacityIsTwoFiftySix() {
        assertEquals(256, ReservoirLogic.MAX_AMOUNT, "maxAmount (20)");
        assertEquals(24, ReservoirLogic.MINIMUM_SUCTION, "getMinimumSuction (156)");
    }

    @Test
    void suctionIsTwentyFourUntilFull() {
        assertEquals(24, ReservoirLogic.suctionAmount(0, 256), "empty (166)");
        assertEquals(24, ReservoirLogic.suctionAmount(255, 256), "one slot left (166)");
        assertEquals(0, ReservoirLogic.suctionAmount(256, 256), "full (166)");
        assertEquals(0, ReservoirLogic.suctionAmount(300, 256), "over-full reads 0 (166)");
    }

    // --- the container (TileEssentiaReservoir.java:64-128) ------------------

    @Test
    void addToContainerFillsToTheCapAndHandsBackTheRest() {
        final AspectList essentia = new AspectList();
        assertEquals(0, ReservoirLogic.addToContainer(essentia, 256, IGNIS, 0), "am == 0 no-op (66)");
        assertEquals(0, ReservoirLogic.addToContainer(essentia, 256, IGNIS, 200), "room for all (70-72)");
        assertEquals(200, essentia.visSize());
        assertEquals(100, ReservoirLogic.addToContainer(essentia, 256, AER, 100),
                "only 56 fit, 44 back (73-76)");
        assertEquals(56, essentia.getAmount(AER), "the room was filled exactly (74)");
        assertEquals(256, essentia.visSize(), "at the cap");
        assertEquals(10, ReservoirLogic.addToContainer(essentia, 256, POTENTIA, 10),
                "full: everything back (73-76)");
        assertEquals(0, essentia.getAmount(POTENTIA), "nothing entered a full reservoir");
    }

    @Test
    void addMarksDirtyOnlyWhenThereWasRoom() {
        assertTrue(ReservoirLogic.addMarksDirty(256, 0), "space > 0 (78)");
        assertTrue(ReservoirLogic.addMarksDirty(256, 255), "one slot is still space (78)");
        assertFalse(ReservoirLogic.addMarksDirty(256, 256), "full: the original stays silent (78)");
    }

    @Test
    void takeIsAllOrNothing() {
        final AspectList essentia = new AspectList();
        essentia.add(IGNIS, 10);
        assertFalse(ReservoirLogic.takeFromContainer(essentia, IGNIS, 11), "short (89)");
        assertEquals(10, essentia.getAmount(IGNIS), "the refused take left it alone");
        assertTrue(ReservoirLogic.takeFromContainer(essentia, IGNIS, 10), "exact (89)");
        assertEquals(0, essentia.getAmount(IGNIS), "removed at zero (90)");
        assertFalse(ReservoirLogic.takeFromContainer(essentia, AER, 1), "absent aspect (89)");
    }

    @Test
    void doesContainerContainReadsEveryEntry() {
        final AspectList essentia = new AspectList();
        essentia.add(IGNIS, 5).add(AER, 2);
        final AspectList want = new AspectList();
        want.add(IGNIS, 5);
        assertTrue(ReservoirLogic.doesContainerContain(essentia, want), "exact (110-118)");
        want.add(AER, 3);
        assertFalse(ReservoirLogic.doesContainerContain(essentia, want), "one short entry fails (112)");
        assertTrue(ReservoirLogic.doesContainerContain(essentia, new AspectList()), "empty asks nothing (110)");
    }

    @Test
    void essentiaTypeAnswersOnlyTheFacelessQuery() {
        final AspectList essentia = new AspectList();
        assertNull(ReservoirLogic.essentiaType(essentia, TubeTransportLogic.ANY), "empty (171)");
        essentia.add(IGNIS, 3).add(AER, 1);
        assertSame(IGNIS, ReservoirLogic.essentiaType(essentia, TubeTransportLogic.ANY),
                "the first stored aspect on the UNKNOWN stand-in (171)");
        for (final Direction face : Direction.values()) {
            if (face != TubeTransportLogic.ANY) {
                assertNull(ReservoirLogic.essentiaType(essentia, face),
                        "a real face answers null, as the original's real faces did (171)");
            }
        }
    }

    // --- persistence (TileEssentiaReservoir.java:38-46) ---------------------

    @Test
    void wipeOnReadTriggersOnlyPastTheCap() {
        assertFalse(ReservoirLogic.wipeOnRead(256, 256), "exactly full survives (41)");
        assertTrue(ReservoirLogic.wipeOnRead(257, 256), "one past the cap wipes (41-43)");
        assertFalse(ReservoirLogic.wipeOnRead(0, 256), "empty survives");
    }

    // --- the fill pass (TileEssentiaReservoir.java:189-254) -----------------

    @Test
    void fillRunsEveryFifthTickWhileThereIsRoom() {
        assertTrue(ReservoirLogic.fillTick(5, 0, 256), "tick 5 (192)");
        assertFalse(ReservoirLogic.fillTick(6, 0, 256), "not the fifth (192)");
        assertFalse(ReservoirLogic.fillTick(10, 256, 256), "full: no fill (192)");
        assertTrue(ReservoirLogic.fillTick(10, 255, 256), "one slot left still fills (192)");
    }

    @Test
    void planFillFollowsTheSuctionComparison() {
        // The reservoir's own 24 against the neighbour's offer (244-251).
        assertSame(IGNIS, ReservoirLogic.planFill(Direction.DOWN, 24,
                new TubeTransportLogic.Neighbour(Direction.DOWN, neighbour(IGNIS, 1, 0, true, 0))),
                "a full tube (suction 0) feeds the reservoir (244-247)");
        assertNull(ReservoirLogic.planFill(Direction.DOWN, 24,
                        new TubeTransportLogic.Neighbour(Direction.DOWN, neighbour(IGNIS, 1, 24, true, 0))),
                "equal suction does not transfer: 24 !< 24 (245)");
        assertNull(ReservoirLogic.planFill(Direction.DOWN, 24,
                        new TubeTransportLogic.Neighbour(Direction.DOWN, neighbour(IGNIS, 1, 32, true, 0))),
                "the neighbour out-sucks (245)");
        assertNull(ReservoirLogic.planFill(Direction.DOWN, 24,
                        new TubeTransportLogic.Neighbour(Direction.DOWN, neighbour(IGNIS, 1, 0, true, 25))),
                "minimumSuction 25 beats the reservoir's 24 (246)");
        assertNull(ReservoirLogic.planFill(Direction.DOWN, 24,
                        new TubeTransportLogic.Neighbour(Direction.DOWN, neighbour(IGNIS, 1, 0, false, 0))),
                "canOutputTo gate (239-241)");
        assertNull(ReservoirLogic.planFill(Direction.DOWN, 24,
                        new TubeTransportLogic.Neighbour(Direction.DOWN, neighbour(null, 0, 0, true, 0))),
                "nothing on offer (244)");
        assertNull(ReservoirLogic.planFill(Direction.DOWN, 0,
                        new TubeTransportLogic.Neighbour(Direction.DOWN, neighbour(IGNIS, 1, 0, true, 0))),
                "a full reservoir (suction 0) draws nothing (245, 166)");
        assertNull(ReservoirLogic.planFill(Direction.DOWN, 24,
                        new TubeTransportLogic.Neighbour(Direction.DOWN, null)), "no neighbour (237)");
    }

    // --- the client display (TileEssentiaReservoir.java:196-232) ------------

    @Test
    void displayWalksTheAspectsEveryTwentiethTick() {
        assertEquals(-1, ReservoirLogic.displayIndex(19, 2), "not a 20-boundary (212)");
        assertEquals(-1, ReservoirLogic.displayIndex(20, 0), "empty: the display stands still (212)");
        assertEquals(1, ReservoirLogic.displayIndex(20, 2), "count/20 % size (213)");
        assertEquals(0, ReservoirLogic.displayIndex(40, 2), "wraps (213)");
        assertEquals(0, ReservoirLogic.displayIndex(20, 1), "single aspect always index 0 (213)");
    }

    @Test
    void creakRollsAgainstTheStoredAmount() {
        assertFalse(ReservoirLogic.creakDue(0, bound -> 0), "empty never creaks (198-199)");
        assertTrue(ReservoirLogic.creakDue(10, bound -> 0), "the winning roll (199)");
        assertFalse(ReservoirLogic.creakDue(10, bound -> 1), "a losing roll (199)");
        final int[] seenBound = new int[1];
        ReservoirLogic.creakDue(100, bound -> {
            seenBound[0] = bound;
            return 1;
        });
        assertEquals(400, seenBound[0], "the bound is 500 - visSize (199)");
    }

    // --- the block's comparator read (BlockEssentiaReservoir.java:75-83) ----

    @Test
    void comparatorReadsTheOriginalFormula() {
        assertEquals(0, ReservoirLogic.comparatorSignal(0, 256), "empty (79-81)");
        assertEquals(1, ReservoirLogic.comparatorSignal(1, 256), "any essentia reads at least 1 (81)");
        assertEquals(1, ReservoirLogic.comparatorSignal(16, 256), "floor(0.875) + 1 (81)");
        assertEquals(8, ReservoirLogic.comparatorSignal(128, 256), "half: floor(7) + 1 (81)");
        assertEquals(15, ReservoirLogic.comparatorSignal(256, 256), "full: floor(14) + 1 (81)");
    }

    // --- the block's break spill (BlockEssentiaReservoir.java:85-113) -------

    @Test
    void spillScalesWithTheStoredAmount() {
        assertEquals(0, ReservoirLogic.spillPlacements(15), "under 16: nothing (88-90)");
        assertEquals(2, ReservoirLogic.spillPlacements(16), "sz 1 -> sz+1 placements (93-106)");
        assertEquals(3, ReservoirLogic.spillPlacements(32), "sz 2 -> 3");
        assertEquals(17, ReservoirLogic.spillPlacements(256), "sz 16 -> 17 (the q++ >= sz break)");
        assertTrue(ReservoirLogic.SPILL_ATTEMPTS >= 17, "the attempt cap can reach every placement (93)");
    }

    @Test
    void spillMediumFollowsTheHeightRule() {
        assertTrue(ReservoirLogic.spillIsGoo(4, 5), "below the broken cell: goo (98)");
        assertFalse(ReservoirLogic.spillIsGoo(5, 5), "at the cell: gas (100)");
        assertFalse(ReservoirLogic.spillIsGoo(6, 5), "above: gas (100)");
    }

    // --- helper --------------------------------------------------------------

    /** A stand-in neighbour: the transport contract's observable state. */
    private static IEssentiaTransport neighbour(@Nullable final Aspect essentiaType,
                                                final int essentiaAmount, final int suctionAmount,
                                                final boolean canOutput, final int minimumSuction) {
        return new IEssentiaTransport() {
            @Override
            public boolean isConnectable(final Direction face) {
                return true;
            }

            @Override
            public boolean canInputFrom(final Direction face) {
                return true;
            }

            @Override
            public boolean canOutputTo(final Direction face) {
                return canOutput;
            }

            @Override
            public void setSuction(final Aspect aspect, final int amount) {
            }

            @Override
            @Nullable
            public Aspect getSuctionType(final Direction face) {
                return null;
            }

            @Override
            public int getSuctionAmount(final Direction face) {
                return suctionAmount;
            }

            @Override
            public int getMinimumSuction() {
                return minimumSuction;
            }

            @Override
            @Nullable
            public Aspect getEssentiaType(final Direction face) {
                return essentiaType;
            }

            @Override
            public int getEssentiaAmount(final Direction face) {
                return essentiaAmount;
            }

            @Override
            public int takeEssentia(final Aspect aspect, final int amount, final Direction face) {
                return canOutputTo(face) ? amount : 0;
            }

            @Override
            public int addEssentia(final Aspect aspect, final int amount, final Direction face) {
                return canInputFrom(face) ? amount : 0;
            }

            @Override
            public boolean renderExtendedTube() {
                return false;
            }
        };
    }
}
