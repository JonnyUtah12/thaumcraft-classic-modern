package com.jonnyutah12.thaumcraftclassic.render.art;

import java.util.Random;

/**
 * Pure plan for the taint fibres' dynamic world art (TC-M7-01-r7d, t_8e43612a).
 *
 * <p>The original drew this art from {@code BlockTaintFibreRenderer.renderWorldBlock}
 * (reference {@code thaumcraft/client/renderers/block/BlockTaintFibreRenderer.java:25-116}),
 * a render-type handler the block selected through {@code func_149645_b} returning
 * {@code blockTaintFibreRI} ({@code BlockTaintFibres.java:270-271}). r2 landed the static
 * half of that renderer as plain block models; this class carries the arithmetic of the
 * half a static model cannot express, so the geometry loader in
 * {@code client/model/TaintFibresModel} stays a pure consumer of measured numbers:</p>
 *
 * <ul>
 *   <li>the neighbour-face fibre plates: every side whose neighbour is solid gets a
 *       {@code taint_fibres} quad on the neighbour's face, inset {@value #PLATE_INSET}
 *       into the fibre's own cell (original {@code :25-53} — e.g. a west neighbour draws
 *       {@code renderFaceEast(x - 0.995)}, i.e. the plane {@code x + 0.005} facing east);
 *       a {@code blockTaint} neighbour is excluded ({@code :31});</li>
 *   <li>the glowyTaint overlay pass: meta 0 only, same six neighbour checks, inset
 *       {@value #OVERLAY_INSET}, texture picked per face by {@link #overlayIconIndex}
 *       (original {@code :56-88}, brightness forced to {@link #OVERLAY_BRIGHTNESS});</li>
 *   <li>the grass billboard offset: metas 1/2 with a solid floor draw their cross icon
 *       shifted by the per-position hash of {@link #grassOffset} (original {@code :90-100}).</li>
 * </ul>
 *
 * <p>The neighbour tests themselves ({@code isSideSolid(neighbor, faceTowardUs, true)})
 * live in the model, mapped to {@code BlockState.isFaceSturdy} exactly as
 * {@code BlockTaintFibres.getShape} already maps the same original loop for the
 * selection box.</p>
 */
public final class TaintFibresWorldArt {

    /**
     * Distance the fibre plate sits inside the fibre's own cell. The original rendered
     * {@code renderFaceEast(x - 0.995)} etc. — {@code 1 - 0.995 = 0.005} ({@code :32-37}).
     */
    public static final float PLATE_INSET = 0.005F;

    /**
     * Distance the glowyTaint overlay plate sits inside the cell ({@code :62-67}).
     */
    public static final float OVERLAY_INSET = 0.02F;

    /**
     * Brightness the overlay pass forces on every quad: {@code t.setBrightness(200)}
     * ({@code :60}). The plate and cross passes instead use the fibre cell's own mixed
     * brightness ({@code BlockRenderer.setBrightness}, reference {@code BlockRenderer.java:70-76}),
     * which the modern pipeline computes per section — those quads bake light 0 and win
     * through {@code max(computed, baked)}.
     */
    public static final int OVERLAY_BRIGHTNESS = 200;

    /**
     * Half-extent of the crossed-square planes: {@code func_147750_a()} returns 0.45
     * (RenderBlocks {@code drawCrossedSquares} uses {@code x + 0.5 -/+ r} with this r).
     */
    public static final float CROSS_RADIUS = 0.45F;

    private TaintFibresWorldArt() {
    }

    /**
     * Which overlay sprite the original picked for one face, reproducing
     * {@code BlockTaintFibres.getOverlayBlockTexture} (reference {@code BlockTaintFibres.java}):
     * {@code new Random(side + y + x * z)} with INT arithmetic, then
     * {@code nextInt(100) < 95 ? iconOver[0] : iconOver[nextInt(3) + 1]} — i.e. 95 % of
     * draws are the blank sprite and the remaining 5 % pick one of {@code taint_over_1..3}.
     * The side index is the old {@code ForgeDirection} ordinal
     * ({@code DOWN=0 UP=1 NORTH=2 SOUTH=3 WEST=4 EAST=5}), which is also the modern
     * {@link net.minecraft.core.Direction} ordinal.
     *
     * <p>The draw is re-rolled on every chunk rebuild, so a static model must never bake
     * these sprites in — the whole reason this art rides a dynamic model.</p>
     *
     * @return 0 for the blank sprite, 1..3 for {@code taint_over_1..3}
     */
    public static int overlayIconIndex(final int side, final int x, final int y, final int z) {
        final Random random = new Random(side + y + x * z);
        if (random.nextInt(100) < 95) {
            return 0;
        }
        return random.nextInt(3) + 1;
    }

    /**
     * Per-position jitter the grass crosses receive (original {@code :94-99}):
     * {@code long i1 = x * 3129871 ^ z * 116129781L ^ y; i1 = i1 * i1 * 42317861L + i1 * 11L;}
     * then each axis takes five hash bits scaled into ±0.25 blocks. The expression is
     * copied verbatim — {@code x * 3129871} overflows as an INT before the XOR, which the
     * unit test's pinned literals pin.
     *
     * @return {@code {dX, dZ}} in blocks, each within ±0.25
     */
    public static float[] grassOffset(final int x, final int y, final int z) {
        long i1 = x * 3129871 ^ z * 116129781L ^ y;
        i1 = i1 * i1 * 42317861L + i1 * 11L;
        final float dX = ((float) (i1 >> 16 & 15L) / 15.0F - 0.5F) * 0.5F;
        final float dZ = ((float) (i1 >> 24 & 15L) / 15.0F - 0.5F) * 0.5F;
        return new float[] {dX, dZ};
    }

    /**
     * Packs a 1.7.10 brightness (0..255) into the modern lightmap int, one 0..15 nibble
     * per channel — the lane's established mapping (200 lands as {@code 11 << 20 | 11 << 4},
     * same as the reservoir fill in TC-M7-01-r7c).
     */
    public static int packedLight(final int brightness) {
        final int nibble = brightness * 15 / 255;
        return (nibble << 20) | (nibble << 4);
    }

    /** The glowyTaint overlay light: brightness 200 packed for both channels. */
    public static int overlayLight() {
        return packedLight(OVERLAY_BRIGHTNESS);
    }
}
