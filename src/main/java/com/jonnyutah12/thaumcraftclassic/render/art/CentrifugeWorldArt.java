package com.jonnyutah12.thaumcraftclassic.render.art;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import net.minecraft.resources.ResourceLocation;

/**
 * The centrifuge's world-art plan (TC-M7-01-r7 — the original
 * {@code TileCentrifugeRenderer} + {@code ModelCentrifuge}, the spinning-top
 * draw the machine card deferred here).
 *
 * <p>The original drew six boxes over {@code textures/models/centrifuge.png}
 * (64x32) at the block centre: the static housing ({@code Top}, {@code
 * Bottom}) and the spinny bit ({@code Crossbar}, {@code Dingus1}, {@code
 * Dingus2}, {@code Core}) rotated by the tile's {@code rotation} about Y
 * (TileCentrifugeRenderer.java:16-24 — no partial-tick interpolation, and the
 * port replays that verbatim). The box geometry is the {@code ModelCentrifuge}
 * constructor transcribed (ModelCentrifuge.java:12-56); the UV rects follow
 * the 1.7.10 {@code ModelBox} unwrap (see {@link LegacyBoxArt}). No client
 * classes, by design (the {@code JarWorldArt} contract): the unit arms pin
 * the geometry without a client.</p>
 */
public final class CentrifugeWorldArt {


    /** The original's own binding (TileCentrifugeRenderer.java:17). */
    public static final ResourceLocation CENTRIFUGE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "textures/models/centrifuge.png");

    /** {@code Top}: texOff (20,16), box (-4,-8,-4) 8x4x8. */
    public static final LegacyBoxArt.PartBox TOP = LegacyBoxArt.legacyBox(20, 16, -4, -8, -4, 8, 4, 8, 64, 32);
    /** {@code Bottom}: texOff (20,16), box (-4,4,-4) 8x4x8. */
    public static final LegacyBoxArt.PartBox BOTTOM = LegacyBoxArt.legacyBox(20, 16, -4, 4, -4, 8, 4, 8, 64, 32);
    /** {@code Crossbar}: texOff (16,0), box (-4,-1,-1) 8x2x2. */
    public static final LegacyBoxArt.PartBox CROSSBAR = LegacyBoxArt.legacyBox(16, 0, -4, -1, -1, 8, 2, 2, 64, 32);
    /** {@code Dingus1}: texOff (0,16), box (4,-3,-2) 4x6x4. */
    public static final LegacyBoxArt.PartBox DINGUS1 = LegacyBoxArt.legacyBox(0, 16, 4, -3, -2, 4, 6, 4, 64, 32);
    /** {@code Dingus2}: texOff (0,16), box (-8,-3,-2) 4x6x4. */
    public static final LegacyBoxArt.PartBox DINGUS2 = LegacyBoxArt.legacyBox(0, 16, -8, -3, -2, 4, 6, 4, 64, 32);
    /** {@code Core}: texOff (0,0), box (-1.5,-4,-1.5) 3x8x3. */
    public static final LegacyBoxArt.PartBox CORE = LegacyBoxArt.legacyBox(0, 0, -1.5F, -4, -1.5F, 3, 8, 3, 64, 32);

    /** Drawn before the Y rotation (the original's {@code renderBoxes}). */
    public static final LegacyBoxArt.PartBox[] STATIC_BOXES = {TOP, BOTTOM};

    /** Drawn under {@code glRotated(cf.rotation, 0,1,0)} ({@code renderSpinnyBit}). */
    public static final LegacyBoxArt.PartBox[] SPIN_BOXES = {CROSSBAR, DINGUS1, DINGUS2, CORE};

    private CentrifugeWorldArt() {
    }
}