package com.jonnyutah12.thaumcraftclassic.tiles;

/**
 * The stone alchemical furnace's rates, pinned as the original's numbers
 * (content-mapping.csv {@code thaumcraft:tilealchemyfurnace}).
 *
 * <p>Reference: {@code reference/decompiled/thaumcraft/thaumcraft/common/tiles/TileAlchemyFurnace.java}
 * — {@code maxVis = 50} ({@code :29}), the {@code smeltTime} base of 100
 * ({@code :30}), and the per-input cook duration
 * {@code (int)(vs * 10 * (1.0F - 0.125F * bellows))} set inside
 * {@code canSmelt()} ({@code :302-323}). {@link TileAlchemyFurnace} applies
 * them; AlchemyFurnaceLogicTest pins them.</p>
 */
public final class AlchemyFurnaceLogic {

    /** Original {@code maxVis}: the tank holds fifty vis before it refuses more. */
    public static final int MAX_VIS = 50;

    /**
     * The original's initial {@code smeltTime} field value ({@code :30}); it is
     * overwritten by {@link #smeltTimeFor} before the first cook ever runs, and
     * exists so a cold furnace has a sane divisor.
     */
    public static final int BASE_SMELT_TICKS = 100;

    /**
     * The original's {@code canSmelt} formula: ten ticks per vis of the
     * input's essentia, each bellows facing the furnace cutting 12.5&nbsp;% off.
     *
     * @param vis     the input's {@code AspectList.visSize()}
     * @param bellows the facing-bellows count from {@link TileBellows#getBellows}
     */
    public static int smeltTimeFor(final int vis, final int bellows) {
        return (int) (vis * 10 * (1.0F - 0.125F * bellows));
    }

    private AlchemyFurnaceLogic() {
    }
}
