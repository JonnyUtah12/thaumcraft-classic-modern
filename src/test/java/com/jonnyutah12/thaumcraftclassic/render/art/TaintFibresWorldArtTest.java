package com.jonnyutah12.thaumcraftclassic.render.art;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * TC-M7-01-r7d (t_8e43612a): the taint-fibres plan pins the original
 * {@code BlockTaintFibreRenderer} arithmetic — the per-face overlay draw of
 * {@code BlockTaintFibres.getOverlayBlockTexture} (95 % blank, else one of
 * {@code taint_over_1..3}), the grass billboard's position hash
 * ({@code BlockTaintFibreRenderer.java:94-99}) and the brightness packing.
 */
class TaintFibresWorldArtTest {

    @Test
    void insetsMatchTheOriginalOffsets() {
        // renderFaceEast(x - 0.995) etc. -> 0.005 into the cell; the glowy pass
        // uses 0.02 (:62-67).
        assertEquals(0.005F, TaintFibresWorldArt.PLATE_INSET, 0.0F);
        assertEquals(0.02F, TaintFibresWorldArt.OVERLAY_INSET, 0.0F);
        // drawCrossedSquares uses r = 0.45 around the cell centre.
        assertEquals(0.45F, TaintFibresWorldArt.CROSS_RADIUS, 0.0F);
    }

    @Test
    void overlayDrawIsDeterministicAndInDomain() {
        for (int side = 0; side < 6; side++) {
            for (int x = -20; x <= 20; x++) {
                for (int z = -20; z <= 20; z++) {
                    final int first = TaintFibresWorldArt.overlayIconIndex(side, x, 64, z);
                    assertTrue(first >= 0 && first <= 3, "icon index out of domain: " + first);
                    assertEquals(first, TaintFibresWorldArt.overlayIconIndex(side, x, 64, z),
                            "draw must be a pure function of (side, x, y, z)");
                }
            }
        }
    }

    @Test
    void overlayDrawIsBlankNinetyFivePercentOfTheTime() {
        // nextInt(100) < 95 -> blank: the blank share over a wide grid sits at
        // ~95 % (measured 94.4 % over the 61206-cell grid below).
        int total = 0;
        int blank = 0;
        for (int x = -50; x <= 50; x++) {
            for (int z = -50; z <= 50; z++) {
                for (int side = 0; side < 6; side++) {
                    total++;
                    if (TaintFibresWorldArt.overlayIconIndex(side, x, 64, z) == 0) {
                        blank++;
                    }
                }
            }
        }
        assertEquals(61206, total);
        final double rate = (double) blank / total;
        assertTrue(rate > 0.93 && rate < 0.96, "blank rate drifted: " + rate);
    }

    @Test
    void overlayDrawPinsTheOriginalRandomSequence() {
        // Pinned draws from the exact seed expression new Random(side + y + x*z)
        // with INT arithmetic — a drift in the seed formula, the 95 % threshold
        // or the nextInt(3)+1 pick changes one of these.
        assertEquals(3, TaintFibresWorldArt.overlayIconIndex(0, -50, 64, -49));
        assertEquals(2, TaintFibresWorldArt.overlayIconIndex(2, -50, 64, -45));
        assertEquals(2, TaintFibresWorldArt.overlayIconIndex(4, -50, 64, -44));
        assertEquals(1, TaintFibresWorldArt.overlayIconIndex(3, -50, 64, -41));
        assertEquals(3, TaintFibresWorldArt.overlayIconIndex(3, -50, 64, -40));
        assertEquals(3, TaintFibresWorldArt.overlayIconIndex(4, -50, 64, -39));
        assertEquals(0, TaintFibresWorldArt.overlayIconIndex(0, -50, 64, -50));
        assertEquals(0, TaintFibresWorldArt.overlayIconIndex(1, -50, 64, -49));
        assertEquals(0, TaintFibresWorldArt.overlayIconIndex(0, -50, 64, -48));
    }

    @Test
    void grassOffsetPinsTheOriginalHash() {
        // long i1 = x*3129871 ^ z*116129781L ^ y; i1 = i1*i1*42317861L + i1*11L;
        // each axis takes five hash bits scaled into ±0.25. Literals computed
        // with the exact INT-overflow semantics of the original expression.
        float[] off = TaintFibresWorldArt.grassOffset(10, 64, -30);
        assertEquals(-0.18333334F, off[0], 1.0E-6F);
        assertEquals(-0.25F, off[1], 1.0E-6F);
        off = TaintFibresWorldArt.grassOffset(0, 0, 0);
        assertEquals(-0.25F, off[0], 1.0E-6F);
        assertEquals(-0.25F, off[1], 1.0E-6F);
        off = TaintFibresWorldArt.grassOffset(-5, 70, 12);
        assertEquals(-0.18333334F, off[0], 1.0E-6F);
        assertEquals(-0.18333334F, off[1], 1.0E-6F);
        off = TaintFibresWorldArt.grassOffset(100, -3, -200);
        assertEquals(0.11666667F, off[0], 1.0E-6F);
        assertEquals(0.01666668F, off[1], 1.0E-6F);
        off = TaintFibresWorldArt.grassOffset(7, 61, 3);
        assertEquals(-0.25F, off[0], 1.0E-6F);
        assertEquals(0.18333334F, off[1], 1.0E-6F);
        // Every axis stays inside ±0.25 by construction.
        for (int x = -40; x <= 40; x += 7) {
            for (int z = -40; z <= 40; z += 11) {
                final float[] o = TaintFibresWorldArt.grassOffset(x, 64, z);
                assertTrue(Math.abs(o[0]) <= 0.25F && Math.abs(o[1]) <= 0.25F,
                        "offset escaped ±0.25 at " + x + "," + z);
            }
        }
    }

    @Test
    void overlayLightIsBrightnessTwoHundredPacked() {
        // 200 * 15 / 255 = 11 per channel — the lane's packing (r7c fill used
        // the same 200 -> 11/11 mapping).
        assertEquals(11, 200 * 15 / 255);
        assertEquals((11 << 20) | (11 << 4), TaintFibresWorldArt.overlayLight());
        assertEquals(TaintFibresWorldArt.packedLight(200), TaintFibresWorldArt.overlayLight());
        assertEquals(0, TaintFibresWorldArt.packedLight(0));
    }
}
