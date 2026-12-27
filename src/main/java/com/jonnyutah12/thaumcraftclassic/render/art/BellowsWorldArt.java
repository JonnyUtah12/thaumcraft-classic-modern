package com.jonnyutah12.thaumcraftclassic.render.art;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/**
 * The arcane bellows' world-art plan (TC-M7-01-r7 — the original
 * {@code TileBellowsRenderer} + {@code ModelBellows}, the inflating-bag draw
 * the machine card deferred here).
 *
 * <p>The original drew five boxes over {@code textures/models/bellows.png}
 * (the planks/nozzle on the 128x64 sheet, the bag on its own 64x32 sheet —
 * {@code setTextureSize} per part, transcribed below): the bag squeezed by the
 * tile's {@code inflation} and the three planks spread by {@code tscale =
 * 0.125 + inflation * 0.875} (TileBellowsRenderer.java:44-77). The renderer
 * replays the original's matrix stack verbatim; the placement constants and
 * the two scale formulas ship here so the unit arms can pin them.</p>
 *
 * <p>The original's item-frame branch ({@code :38-42}: no world → the player's
 * age drives the scale and the orientation snaps to NORTH) has no BER
 * counterpart — a bellows item renders as its block item, like every other
 * TER-only item model in the port.</p>
 */
public final class BellowsWorldArt {

    /** The original's own binding (TileBellowsRenderer.java:45). */
    public static final ResourceLocation BELLOWS_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "textures/models/bellows.png");

    /** {@code BottomPlank}: texOff (0,0), box (-6,0,-6) 12x2x12, pivot (0,22,0). */
    public static final LegacyBoxArt.Part BOTTOM_PLANK = new LegacyBoxArt.Part(LegacyBoxArt.legacyBox(0, 0, -6, 0, -6, 12, 2, 12, 128, 64),
            new float[] {0, 22, 0});
    /** {@code MiddlePlank}: texOff (0,0), box (-6,-1,-6) 12x2x12, pivot (0,16,0). */
    public static final LegacyBoxArt.Part MIDDLE_PLANK = new LegacyBoxArt.Part(LegacyBoxArt.legacyBox(0, 0, -6, -1, -6, 12, 2, 12, 128, 64),
            new float[] {0, 16, 0});
    /** {@code TopPlank}: texOff (0,0), box (-6,0,-6) 12x2x12, pivot (0,8,0). */
    public static final LegacyBoxArt.Part TOP_PLANK = new LegacyBoxArt.Part(LegacyBoxArt.legacyBox(0, 0, -6, 0, -6, 12, 2, 12, 128, 64),
            new float[] {0, 8, 0});
    /** {@code Bag}: texOff (48,0) on the 64x32 half-sheet, box (-10,-12.0333,-10) 20x24x20. */
    public static final LegacyBoxArt.Part BAG = new LegacyBoxArt.Part(LegacyBoxArt.legacyBox(48, 0, -10, -12.03333F, -10, 20, 24, 20, 64, 32),
            new float[] {0, 16, 0});
    /** The renderer overrides the bag's pivot to (0,0.5,0) (TileBellowsRenderer.java:56). */
    public static final float[] BAG_RENDER_PIVOT = {0, 0.5F, 0};
    /** {@code Nozzle}: texOff (0,36), box (-2,-2,0) 4x4x2, pivot (0,16,6). */
    public static final LegacyBoxArt.Part NOZZLE = new LegacyBoxArt.Part(LegacyBoxArt.legacyBox(0, 36, -2, -2, 0, 4, 4, 2, 128, 64),
            new float[] {0, 16, 6});

    /**
     * The original's {@code translateFromOrientation} (:20-34) keyed by the
     * tile's {@code orientation} — ForgeDirection ordinals, which the port's
     * {@link Direction} ordinals match. Each entry is {@code {tx, ty, tz,
     * axisX, axisY, axisZ, degrees}} applied in that order after the
     * {@code (0.5, -0.5, 0.5)} translate.
     */
    public static double[] orientationTransform(final Direction orientation) {
        return switch (orientation) {
            case DOWN -> new double[] {0, 1, -1, 1, 0, 0, 90};
            case UP -> new double[] {0, 1, 1, 1, 0, 0, 270};
            case NORTH -> new double[] {0, 0, 0, 0, 1, 0, 180};
            case SOUTH -> new double[] {0, 0, 0, 0, 0, 0, 0};
            case WEST -> new double[] {0, 0, 0, 0, 1, 0, 270};
            case EAST -> new double[] {0, 0, 0, 0, 1, 0, 90};
        };
    }

    /** The plank spread: {@code tscale = 0.125 + inflation * 0.875} (:44). */
    public static float plankSpan(final float inflation) {
        return 0.125F + inflation * 0.875F;
    }

    /** The bag's vertical squeeze: {@code (inflation + 0.1) / 2} (:55). */
    public static float bagYScale(final float inflation) {
        return (inflation + 0.1F) / 2.0F;
    }

    private BellowsWorldArt() {
    }
}