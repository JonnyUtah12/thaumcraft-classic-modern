package com.jonnyutah12.thaumcraftclassic.tiles;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.aspect.IEssentiaTransport;
import net.minecraft.core.Direction;

import javax.annotation.Nullable;

/**
 * The essentia reservoir's rules as data (TC-M4-07-r). No {@code Level}, no
 * {@code BlockEntity} — the {@code CrystalizerLogic} pattern, so every figure
 * is unit-pinned without a world.
 *
 * <p>Reference: {@code reference/decompiled/thaumcraft/thaumcraft/common/tiles/TileEssentiaReservoir.java}
 * (282 L) plus the block's comparator read and break spill
 * ({@code common/blocks/BlockEssentiaReservoir.java:75-113}). Every constant
 * and branch cites the original line.</p>
 */
public final class ReservoirLogic {

    private ReservoirLogic() {
    }

    /** Original {@code maxAmount = 256} (TileEssentiaReservoir.java:20). */
    public static final int MAX_AMOUNT = 256;

    /** Original {@code getMinimumSuction()} returns 24 (TileEssentiaReservoir.java:155-157). */
    public static final int MINIMUM_SUCTION = 24;

    /** Original {@code getSuctionAmount}: 24 while there is room, else 0 (TileEssentiaReservoir.java:164-167). */
    public static final int SUCTION_WHEN_NOT_FULL = 24;

    /** Original fill cadence: every fifth tick (TileEssentiaReservoir.java:192). */
    public static final int FILL_INTERVAL_TICKS = 5;

    /** Original one-unit transfer per fill pass (TileEssentiaReservoir.java:251). */
    public static final int FILL_PER_PASS = 1;

    /** Original client display cadence: the displayAspect turns every 20 ticks (TileEssentiaReservoir.java:212-213). */
    public static final int DISPLAY_INTERVAL_TICKS = 20;

    /** Original creak gate bound: {@code random.nextInt(500 - visSize)} (TileEssentiaReservoir.java:199). */
    public static final int CREAK_BOUND = 500;

    /** Original break-spill attempt cap (BlockEssentiaReservoir.java:93). */
    public static final int SPILL_ATTEMPTS = 50;

    /** Original break-spill scatter radius: {@code nextInt(5) - nextInt(5)} per axis (BlockEssentiaReservoir.java:94-96). */
    public static final int SPILL_RADIUS = 5;

    /** Original break-spill divisor: one flux block per 16 stored vis (BlockEssentiaReservoir.java:88). */
    public static final int SPILL_VIS_PER_BLOCK = 16;

    // --- suction (TileEssentiaReservoir.java:159-167) -----------------------

    /**
     * Original {@code getSuctionType} is null (160-162) and
     * {@code getSuctionAmount} is {@code visSize < maxAmount ? 24 : 0} (164-167)
     * — the face argument is ignored, and the reservoir never types its suction.
     */
    public static int suctionAmount(final int visSize, final int maxAmount) {
        return visSize < maxAmount ? SUCTION_WHEN_NOT_FULL : 0;
    }

    // --- the container (TileEssentiaReservoir.java:64-128) ------------------

    /**
     * Original {@code addToContainer(tt, am)} (65-85): {@code am == 0} is a
     * no-op; the container takes up to the room left ({@code maxAmount -
     * visSize}) and hands back the leftover. Mutates {@code essentia}.
     *
     * @return the units that did not fit
     */
    public static int addToContainer(final AspectList essentia, final int maxAmount,
                                     @Nullable final Aspect tt, final int am) {
        if (am == 0) {
            return am;
        }
        final int space = maxAmount - essentia.visSize();
        if (space >= am) {
            essentia.add(tt, am);
            return 0;
        }
        essentia.add(tt, space);
        return am - space;
    }

    /**
     * The original's dirty gate (78-81): the tile marks the world only when
     * there was room ({@code space > 0}) — a pass against a full reservoir is
     * silent.
     */
    public static boolean addMarksDirty(final int maxAmount, final int visSizeBefore) {
        return maxAmount - visSizeBefore > 0;
    }

    /**
     * Original {@code takeFromContainer(tt, am)} (88-97): succeeds only when the
     * stored amount of {@code tt} covers {@code am} in full, then removes it.
     * Mutates {@code essentia}.
     */
    public static boolean takeFromContainer(final AspectList essentia, @Nullable final Aspect tt, final int am) {
        if (essentia.getAmount(tt) >= am) {
            essentia.remove(tt, am);
            return true;
        }
        return false;
    }

    /**
     * Original {@code doesContainerContain(ot)} (110-118): every aspect of the
     * argument must be present in at least the argument's amount.
     */
    public static boolean doesContainerContain(final AspectList essentia, final AspectList ot) {
        for (final Aspect tt : ot.getAspects()) {
            if (essentia.getAmount(tt) < ot.getAmount(tt)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Original {@code getEssentiaType(loc)} (170-172): the first stored aspect,
     * and only for the face-less query — {@code loc == ForgeDirection.UNKNOWN}.
     * The port's stand-in for that argument is {@link TubeTransportLogic#ANY}
     * (the shipped seam; see {@code TubeTransportLogic} lines 35-46), so the
     * face-less read answers here and every real face answers null, exactly as
     * the original's real faces did.
     */
    @Nullable
    public static Aspect essentiaType(final AspectList essentia, final Direction loc) {
        return essentia.visSize() > 0 && loc == TubeTransportLogic.ANY
                ? essentia.getAspects().get(0) : null;
    }

    // --- persistence (TileEssentiaReservoir.java:38-52) ---------------------

    /**
     * Original {@code readCustomNBT} (39-46): the list is read first and then
     * <em>wiped whole</em> when its {@code visSize()} exceeds {@code maxAmount}
     * — a corrupt or over-full save empties the reservoir rather than clipping.
     */
    public static boolean wipeOnRead(final int visSize, final int maxAmount) {
        return visSize > maxAmount;
    }

    // --- the fill pass (TileEssentiaReservoir.java:189-254) -----------------

    /** Original server gate (192): every fifth tick, and only while there is room. */
    public static boolean fillTick(final int count, final int visSize, final int maxAmount) {
        return count % FILL_INTERVAL_TICKS == 0 && visSize < maxAmount;
    }

    /**
     * Original {@code fillReservoir()} (235-254): ask the tile across
     * {@code facing}; take one unit of whatever it offers when it can output
     * back, holds essentia, advertises less suction than the reservoir, and the
     * reservoir's suction clears its minimum. The rule shape is the
     * crystallizer's ({@link CrystalizerLogic#planFill}) — the reservoir just
     * runs it at its own 24 — reproduced here so this tile cites its own file.
     */
    @Nullable
    public static Aspect planFill(final Direction facing, final int ownSuction,
                                  final TubeTransportLogic.Neighbour neighbour) {
        final IEssentiaTransport ic = neighbour.transport();
        if (ic == null) {
            return null;
        }
        final Direction back = facing.getOpposite();
        if (!ic.canOutputTo(back)) {
            return null;
        }
        Aspect ta = null;
        if (ic.getEssentiaAmount(back) > 0
                && ic.getSuctionAmount(back) < ownSuction
                && ownSuction >= ic.getMinimumSuction()) {
            ta = ic.getEssentiaType(back);
        }
        if (ta == null || ic.getSuctionAmount(back) >= ownSuction) {
            return null;
        }
        return ta;
    }

    // --- the client display (TileEssentiaReservoir.java:196-232) ------------

    /**
     * Original client branch (212-213): every twentieth tick the displayAspect
     * walks the stored aspects — {@code aspects[count / 20 % size]}.
     *
     * @return the display index for tick {@code count}, or -1 when this tick
     *         does not turn the display (not a 20-boundary, or the reservoir is
     *         empty — the original leaves the previous displayAspect standing)
     */
    public static int displayIndex(final int count, final int size) {
        if (count % DISPLAY_INTERVAL_TICKS != 0 || size <= 0) {
            return -1;
        }
        return count / DISPLAY_INTERVAL_TICKS % size;
    }

    /**
     * Original creak gate (199): while the reservoir holds anything, one in
     * {@code 500 - visSize} ticks plays {@code thaumcraft:creak} (the research
     * page's "constant sound of metal under incredible stress").
     */
    public static boolean creakDue(final int visSize, final java.util.function.IntUnaryOperator nextInt) {
        return visSize > 0 && nextInt.applyAsInt(CREAK_BOUND - visSize) == 0;
    }

    // --- the block's comparator read (BlockEssentiaReservoir.java:75-83) ----

    /**
     * Original {@code getComparatorInputOverride}:
     * {@code floor(visSize / maxAmount * 14) + (visSize > 0 ? 1 : 0)} — an
     * empty reservoir reads 0, a full one reads 15.
     */
    public static int comparatorSignal(final int visSize, final int maxAmount) {
        final float r = (float) visSize / (float) maxAmount;
        return (int) (r * 14.0F) + (visSize > 0 ? 1 : 0);
    }

    // --- the block's break spill (BlockEssentiaReservoir.java:85-113) -------

    /**
     * Original {@code breakBlock}: {@code sz = visSize / 16}; when {@code sz > 0}
     * the loop places flux until {@code q++ >= sz} — {@code sz + 1} placements
     * (each a meta-8 column), inside at most 50 attempts.
     *
     * @return the number of flux placements this break performs when every
     *         attempt lands (0 when the reservoir is under 16 vis)
     */
    public static int spillPlacements(final int visSize) {
        final int sz = visSize / SPILL_VIS_PER_BLOCK;
        return sz > 0 ? sz + 1 : 0;
    }

    /** Original medium rule (98-102): below the broken block it is goo, at-or-above it is gas. */
    public static boolean spillIsGoo(final int placementY, final int brokenY) {
        return placementY < brokenY;
    }
}
