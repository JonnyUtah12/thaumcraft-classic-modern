package com.jonnyutah12.thaumcraftclassic.entities.golems;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;

import javax.annotation.Nullable;

/**
 * The two essentia-transport marker gates of the original
 * {@code GolemHelper.findJarWithRoom} ({@code GolemHelper.java:283-458}),
 * factored Level-free so the gate table is unit-testable (the
 * {@code TubeTransportLogic} / {@code ReservoirLogic} pattern): the tile side
 * queries the transport, this class answers whether the marker qualifies.
 *
 * <h2>What the original's two arms are</h2>
 * <ul>
 *   <li><b>the reservoir arm</b> ({@code :297-303}): a marker on a
 *       {@code TileEssentiaReservoir} qualifies when the reservoir's OWN
 *       {@code facing} face advertises suction ({@code getSuctionAmount > 0}),
 *       that suction is either untyped or exactly the carried aspect, and the
 *       tile is within the squared {@code getRange()} of the golem's home.
 *       Note the original does NOT require the golem to carry anything on this
 *       arm — the suction-type clause passes on a null suction regardless of
 *       the payload, and the empty payload is what the emptying goal's own
 *       gate refuses later. Kept verbatim.</li>
 *   <li><b>the generic transport arm</b> ({@code :304-316}): a marker on any
 *       other {@code IEssentiaTransport} qualifies when the golem actually
 *       carries an aspect with a non-zero amount, the MARKED face can input,
 *       advertises suction, that suction is untyped or exactly the carried
 *       aspect, and the tile is within the squared range.</li>
 * </ul>
 *
 * <p>The original compared suction types with {@code ==}; 1.21.1 aspects are
 * registry singletons (see {@code TubeTransportLogic}'s "Aspect comparison"
 * note), and the shipped golem-side arms already compare with
 * {@code equals} — this class matches them.</p>
 */
public final class GolemTransportMarkerLogic {

    private GolemTransportMarkerLogic() {
    }

    /**
     * The reservoir arm, {@code GolemHelper.java:299-301}.
     *
     * @param suctionAmount the reservoir's suction on its OWN facing face
     * @param suctionType   that face's suction type (the shipped reservoir
     *                      always answers null — the typed clause is pinned
     *                      here for the original's shape)
     * @param carried       the aspect the golem carries, possibly null
     * @param distSqr       squared distance from the golem's home centre to the tile
     * @param rangeSq       the squared {@code getRange()} bound
     */
    public static boolean reservoirMarkerQualifies(final int suctionAmount,
                                                   @Nullable final Aspect suctionType,
                                                   @Nullable final Aspect carried,
                                                   final double distSqr, final double rangeSq) {
        return suctionAmount > 0
                && (suctionType == null || suctionType.equals(carried))
                && distSqr <= rangeSq;
    }

    /**
     * The generic transport arm, {@code GolemHelper.java:306-314}.
     *
     * @param canInputFrom  whether the marked face can take essentia in
     * @param suctionAmount the marked face's advertised suction
     * @param suctionType   the marked face's suction type, possibly null
     * @param carried       the aspect the golem carries, possibly null
     * @param carriedAmount how much the golem carries
     * @param distSqr       squared distance from the golem's home centre to the tile
     * @param rangeSq       the squared {@code getRange()} bound
     */
    public static boolean transportMarkerQualifies(final boolean canInputFrom,
                                                   final int suctionAmount,
                                                   @Nullable final Aspect suctionType,
                                                   @Nullable final Aspect carried,
                                                   final int carriedAmount,
                                                   final double distSqr, final double rangeSq) {
        return carried != null
                && carriedAmount > 0
                && canInputFrom
                && suctionAmount > 0
                && (suctionType == null || suctionType.equals(carried))
                && distSqr <= rangeSq;
    }
}
