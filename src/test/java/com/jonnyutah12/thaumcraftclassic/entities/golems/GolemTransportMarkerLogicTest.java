package com.jonnyutah12.thaumcraftclassic.entities.golems;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectDefinitions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TC-M4-07-g: the two essentia-transport marker gates of the original
 * {@code GolemHelper.findJarWithRoom} ({@code GolemHelper.java:297-316}),
 * pinned Level-free on {@link GolemTransportMarkerLogic}. The world-side
 * wiring (which tile the marker resolves to, the merge into the candidate
 * set, the preference passes) is pinned by {@code GolemTransportAiGameTest};
 * this class pins the gate table the two arms apply.
 *
 * <p>Aspects are built from {@link AspectDefinitions} (the
 * {@code ReservoirLogicTest} pattern).</p>
 */
class GolemTransportMarkerLogicTest {

    private static final Aspect POTENTIA = aspect("potentia");
    private static final Aspect IGNIS = aspect("ignis");

    /** The wood golem's squared range: {@code getRange() = 16}, squared 256. */
    private static final double RANGE_SQ = 256.0;

    private static Aspect aspect(final String tag) {
        return new Aspect(AspectDefinitions.all().stream()
                .filter(def -> def.tag().equals(tag))
                .findFirst()
                .orElseThrow());
    }

    // --- the reservoir arm (GolemHelper.java:297-303) -----------------------

    @Test
    void reservoirArmNeedsSuctionOnItsFacingFace() {
        assertTrue(GolemTransportMarkerLogic.reservoirMarkerQualifies(
                        24, null, POTENTIA, 1.0, RANGE_SQ),
                "an empty reservoir advertises 24 untyped suction and qualifies (164-167)");
        assertFalse(GolemTransportMarkerLogic.reservoirMarkerQualifies(
                        0, null, POTENTIA, 1.0, RANGE_SQ),
                "suction 0 (a full reservoir) refuses (:299)");
    }

    @Test
    void reservoirArmSuctionTypeGate() {
        assertTrue(GolemTransportMarkerLogic.reservoirMarkerQualifies(
                        24, POTENTIA, POTENTIA, 1.0, RANGE_SQ),
                "a suction type equal to the payload accepts (:300)");
        assertFalse(GolemTransportMarkerLogic.reservoirMarkerQualifies(
                        24, IGNIS, POTENTIA, 1.0, RANGE_SQ),
                "a suction type that is neither null nor the payload refuses (:300)");
        assertTrue(GolemTransportMarkerLogic.reservoirMarkerQualifies(
                        24, null, null, 1.0, RANGE_SQ),
                "the null-type disjunct passes whatever the golem carries (:300)");
    }

    @Test
    void reservoirArmRangeBoundIsInclusive() {
        assertTrue(GolemTransportMarkerLogic.reservoirMarkerQualifies(
                        24, null, POTENTIA, RANGE_SQ, RANGE_SQ),
                "the original compares <= dmod (:301)");
        assertFalse(GolemTransportMarkerLogic.reservoirMarkerQualifies(
                        24, null, POTENTIA, RANGE_SQ + 0.001, RANGE_SQ),
                "one unit of squared distance past the range refuses (:301)");
    }

    @Test
    void reservoirArmDoesNotRequireAPayload() {
        // The original's reservoir arm has NO `essentia != null &&
        // essentiaAmount > 0` clause (contrast :306-307) — the empty payload is
        // the emptying goal's own gate, not the marker walk's. Kept verbatim.
        assertTrue(GolemTransportMarkerLogic.reservoirMarkerQualifies(
                        24, null, null, 1.0, RANGE_SQ),
                "a payload-less golem still gets the reservoir marker (:299-301)");
    }

    // --- the generic transport arm (GolemHelper.java:304-316) ---------------

    @Test
    void transportArmNeedsAPayload() {
        assertFalse(GolemTransportMarkerLogic.transportMarkerQualifies(
                        true, 12, null, null, 4, 1.0, RANGE_SQ),
                "no aspect carried refuses (:306)");
        assertFalse(GolemTransportMarkerLogic.transportMarkerQualifies(
                        true, 12, null, POTENTIA, 0, 1.0, RANGE_SQ),
                "a zero amount refuses (:307)");
    }

    @Test
    void transportArmNeedsTheMarkedFaceToInput() {
        assertFalse(GolemTransportMarkerLogic.transportMarkerQualifies(
                        false, 12, null, POTENTIA, 4, 1.0, RANGE_SQ),
                "canInputFrom false on the MARKED face refuses (:308)");
    }

    @Test
    void transportArmSuctionGate() {
        assertFalse(GolemTransportMarkerLogic.transportMarkerQualifies(
                        true, 0, null, POTENTIA, 4, 1.0, RANGE_SQ),
                "suction 0 refuses (:309)");
        assertFalse(GolemTransportMarkerLogic.transportMarkerQualifies(
                        true, 12, IGNIS, POTENTIA, 4, 1.0, RANGE_SQ),
                "a typed suction that wants another aspect refuses (:310-313)");
        assertTrue(GolemTransportMarkerLogic.transportMarkerQualifies(
                        true, 12, POTENTIA, POTENTIA, 4, 1.0, RANGE_SQ),
                "a typed suction that wants exactly the payload accepts (:310-313)");
        assertTrue(GolemTransportMarkerLogic.transportMarkerQualifies(
                        true, 12, null, POTENTIA, 4, 1.0, RANGE_SQ),
                "untyped suction accepts (:311)");
    }

    @Test
    void transportArmRangeBoundIsInclusive() {
        assertTrue(GolemTransportMarkerLogic.transportMarkerQualifies(
                        true, 12, null, POTENTIA, 4, RANGE_SQ, RANGE_SQ),
                "the original compares <= dmod (:314)");
        assertFalse(GolemTransportMarkerLogic.transportMarkerQualifies(
                        true, 12, null, POTENTIA, 4, RANGE_SQ + 0.001, RANGE_SQ),
                "past the squared getRange() bound refuses (:314)");
    }

    @Test
    void transportArmFullAccept() {
        assertTrue(GolemTransportMarkerLogic.transportMarkerQualifies(
                        true, 12, null, POTENTIA, 4, 1.0, RANGE_SQ),
                "every clause satisfied accepts");
    }
}
