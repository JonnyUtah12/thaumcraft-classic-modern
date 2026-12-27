package com.jonnyutah12.thaumcraftclassic.render.art;

/**
 * Pure plan for the ethereal bloom's growth art (TC-M7-01-r7d, t_8e43612a).
 *
 * <p>The original drew this art from {@code TileEtherealBloomRenderer}
 * (reference {@code thaumcraft/client/renderers/tile/TileEtherealBloomRenderer.java:25-124}),
 * a TER keyed to the bloom tile (meta 4 of {@code blockcustomplant}). The art
 * is one growth animation over the tile's {@code growthCounter}: a camera-facing
 * wisp strip from the {@code nodes.png} sheet, a scaled crystal-capacitor cube,
 * two rings of four leaf quads and a four-quad stalk, each stage entering as
 * the counter crosses 0/33/66 ({@code :26-57}).</p>
 *
 * <p>The block-side stand-in r3 shipped (the {@code purifier_seed} cross) stays
 * — the original's block-side {@code getIcon} answers {@code blank} for meta 4
 * precisely because this TER is the in-world art.</p>
 */
public final class EtherealBloomWorldArt {

    /**
     * The growth scales for one frame: {@code {scale1, scale2, scale3, scale4}}
     * from {@code rc1 = min(growthCounter + partialTick, 100)},
     * {@code rc2 = min(rc1, 50)}, {@code rc3 = clamp(rc1 - 33, 0, 33)},
     * {@code rc4 = clamp(rc1 - 66, 0, 33)} (original {@code :26-52}):
     * {@code scale1 = rc1/100} (stalk/leaf height), {@code scale2 = rc2/60 +
     * 1/6} (stalk width), {@code scale3 = rc3/33} (first leaf ring),
     * {@code scale4 = rc4/33 * 0.7} (second ring + capacitor).
     */
    public static float[] scales(final int growthCounter, final float partialTick) {
        float rc1 = growthCounter + partialTick;
        float rc2 = rc1;
        float rc3 = rc1 - 33.0F;
        float rc4 = rc1 - 66.0F;
        if (rc1 > 100.0F) {
            rc1 = 100.0F;
        }
        if (rc2 > 50.0F) {
            rc2 = 50.0F;
        }
        if (rc3 < 0.0F) {
            rc3 = 0.0F;
        }
        if (rc3 > 33.0F) {
            rc3 = 33.0F;
        }
        if (rc4 < 0.0F) {
            rc4 = 0.0F;
        }
        if (rc4 > 33.0F) {
            rc4 = 33.0F;
        }
        return new float[] {rc1 / 100.0F, rc2 / 60.0F + 0.1666666F, rc3 / 33.0F, rc4 / 33.0F * 0.7F};
    }

    /** The wisp strip's frame count and row in {@code nodes.png} ({@code :66-70}). */
    public static final int STRIP_FRAMES = 32;
    public static final int STRIP_ROW = 6;

    /** The strip's colour: {@code 11197951 = 0xAAAAFF} ({@code :69}). */
    public static final int STRIP_COLOR = 0xAAAAFF;

    /**
     * Brightness the strip (and, inherited through the tessellator, the
     * capacitor) renders at: 220 ({@code UtilsFX.renderFacingStrip} sets it).
     */
    public static final int STRIP_BRIGHTNESS = 220;

    /** Brightness the leaf/stalk quads force: 200 ({@code :88, :102, :116}). */
    public static final int FOLIAGE_BRIGHTNESS = 200;

    /** The strip's UV window in {@code nodes.png}: column {@code frame/32}, row 6. */
    public static float stripU0(final int frame) {
        return (float) frame / STRIP_FRAMES;
    }

    public static float stripU1(final int frame) {
        return (float) (frame + 1) / STRIP_FRAMES;
    }

    public static float stripV0() {
        return (float) STRIP_ROW / STRIP_FRAMES;
    }

    public static float stripV1() {
        return (float) (STRIP_ROW + 1) / STRIP_FRAMES;
    }

    /**
     * The capacitor's box: {@code ModelCube} is one 16x16x16 box at
     * {@code (-8,-8,-8)} on a 64x32 texture (reference
     * {@code client/renderers/models/ModelCube.java}), i.e. a centred unit cube
     * with the legacy UV transcription.
     */
    public static final int CAPACITOR_TEX_W = 64;
    public static final int CAPACITOR_TEX_H = 32;

    /**
     * Packs a 1.7.10 brightness (0..255) into the modern lightmap int, one
     * 0..15 nibble per channel — the lane's mapping (200 lands as 11/11, r7c).
     */
    public static int packedLight(final int brightness) {
        final int nibble = brightness * 15 / 255;
        return (nibble << 20) | (nibble << 4);
    }

    /** The strip/capacitor light: brightness 220 packed (12/12). */
    public static int stripLight() {
        return packedLight(STRIP_BRIGHTNESS);
    }

    /** The leaf/stalk light: brightness 200 packed (11/11). */
    public static int foliageLight() {
        return packedLight(FOLIAGE_BRIGHTNESS);
    }

    private EtherealBloomWorldArt() {
    }
}
