package com.jonnyutah12.thaumcraftclassic.render.art;

import java.util.Random;
import net.minecraft.resources.ResourceLocation;

/**
 * The tube family's tile-driven art plan (TC-M7-01-r7a / t_91d6536d — the
 * connection-driven run extension, the valve wheel, the buffer choke marker,
 * the directional tube's aimed rod and the vent mote that TC-M7-01-r1's static
 * models could not express, BD-62).
 *
 * <p>Every number here is transcribed from the original renderer, cited per
 * constant: {@code TileTubeValveRenderer} / {@code TileTubeBufferRenderer} /
 * {@code TileTubeOnewayRenderer} (client/renderers/tile/) and
 * {@code BlockTubeRenderer.renderWorldBlock} (client/renderers/block/). The
 * plan is pure data + pure functions so the game-test server — which has no
 * client — can pin it (the {@code CrystalizerWorldArt} precedent).</p>
 */
public final class TubeFamilyWorldArt {

    private TubeFamilyWorldArt() {
    }

    // ---- shared box vocabulary (BlockRenderer W-constants) ----------------

    /** Original {@code BlockRenderer.W6} = 6/16 — the overhang reach. */
    public static final float W6 = 6.0F / 16.0F;
    /** Original {@code BlockRenderer.W7} = 7/16 — the run box's low edge. */
    public static final float W7 = 7.0F / 16.0F;
    /** Original {@code BlockRenderer.W9} = 9/16 — the run box's high edge. */
    public static final float W9 = 9.0F / 16.0F;

    // ---- the valve wheel (ModelTubeValve + TileTubeValveRenderer) ---------

    /** The original binds {@code textures/models/valve.png} (TileTubeValveRenderer.java:20). */
    public static final ResourceLocation VALVE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/valve.png");

    /**
     * The wheel's flat plate sprite — the original read
     * {@code BlockTube.iconValve} ({@code thaumcraft:pipe_valve}) from the
     * block atlas (TileTubeValveRenderer.java:46).
     */
    public static final ResourceLocation VALVE_PLATE_SPRITE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/pipe_valve");

    /**
     * {@code ModelTubeValve.ValveRod}: texOff(0,10) then
     * addBox(-1,2,-1, 2,2,2) on a 64x32 sheet (ModelTubeValve.java:13-14).
     * {@code ValveRing} is declared but never built or drawn — the model has
     * exactly this one box.
     */
    public static final LegacyBoxArt.PartBox VALVE_ROD =
            LegacyBoxArt.legacyBox(0, 10, -1, 2, -1, 2, 2, 2, 64, 32);

    /**
     * The facing transform of all three tube renderers
     * (TileTubeValveRenderer.java:23-30, TileTubeBufferRenderer.java:25-32,
     * TileTubeOnewayRenderer.java:30-37): if the direction's Y step is 0, one
     * {@code rotY(90)}; otherwise {@code rotX(-90)} (the original spells it
     * {@code glRotatef(90,-1,0,0)}) then {@code rotX(90 * offsetY)}; then
     * {@code rotAxis(90, dir)} about the direction itself. Returned in GL
     * application order as {@code {ax, ay, az, degrees}} rows.
     *
     * <p>The buffer renderer passes {@code dir.getOpposite()} where the valve
     * passes {@code facing} — the caller picks, the transform is the same.</p>
     */
    public static float[][] facingStack(final net.minecraft.core.Direction facing) {
        final int ox = facing.getStepX();
        final int oy = facing.getStepY();
        final int oz = facing.getStepZ();
        if (oy == 0) {
            return new float[][] {{0.0F, 1.0F, 0.0F, 90.0F}, {ox, oy, oz, 90.0F}};
        }
        return new float[][] {{-1.0F, 0.0F, 0.0F, 90.0F}, {oy, 0.0F, 0.0F, 90.0F}, {ox, oy, oz, 90.0F}};
    }

    /** {@code glRotated(-rotation * 1.5, 0,1,0)} (TileTubeValveRenderer.java:31). */
    public static float wheelSpinDegrees(final float rotation) {
        return -rotation * 1.5F;
    }

    /** {@code translate(0, -(rotation/360) * 0.12, 0)} (TileTubeValveRenderer.java:32). */
    public static float wheelSink(final float rotation) {
        return -(rotation / 360.0F) * 0.12F;
    }

    /** The plate stack: {@code rotX(90)} (TileTubeValveRenderer.java:42). */
    public static final float[] PLATE_ROT_X_DEG = {1.0F, 0.0F, 0.0F, 90.0F};
    /** The plate stack: {@code translate(-0.25,-0.25,-0.25)} then {@code scale(0.5)} (:43-44). */
    public static final float PLATE_TRANSLATE = -0.25F;
    public static final float PLATE_SCALE = 0.5F;

    // ---- the valve wheel's client lerp (TileTubeValve.java:55-61) ---------

    /** The original's per-client-tick wheel step. */
    public static final float WHEEL_STEP = 20.0F;
    /** The closed wheel's target angle. */
    public static final float WHEEL_CLOSED = 360.0F;

    // ---- the vent mote (TileTube.java:112-130) ----------------------------

    /** The fizz event's client vent countdown, from {@code func_145842_c} i==1 (TileTube.java:359). */
    public static final int CLIENT_VENT_TICKS = 50;
    /** The fallback vent colour when the event carries no aspect index (TileTube.java:363: {@code 11184810}). */
    public static final int VENT_COLOR_NONE = 11184810;

    /**
     * The original seeds a fresh {@link Random} from {@code hashCode() * 4}
     * every client tick (TileTube.java:113), so the burst direction is stable
     * per tile instance. Returns the velocity triple {@code (fx/5, fy/5, fx/5)}
     * — the original passes {@code fx} for the Z velocity too
     * (TileTube.java:125-127: {@code fx/5, fy/5, fx/5}); {@code fz} is computed
     * and never used. That quirk is reproduced, not corrected.
     */
    public static double[] ventVelocity(final int seedHash) {
        final Random r = new Random(seedHash);
        final float rp = r.nextFloat() * 360.0F;
        final float ry = r.nextFloat() * 360.0F;
        final double fx = -Math.sin(Math.toRadians(ry)) * Math.cos(Math.toRadians(rp));
        final double fy = -Math.sin(Math.toRadians(rp));
        return new double[] {fx / 5.0, fy / 5.0, fx / 5.0};
    }

    // ---- the buffer choke marker (TileTubeBufferRenderer.java:18-45) ------

    /** {@code glScaled(1.2, 1.0, 1.2)} (TileTubeBufferRenderer.java:40). */
    public static final float[] MARKER_SCALE = {1.2F, 1.0F, 1.2F};
    /** {@code glTranslated(0, -0.5, 0)} (TileTubeBufferRenderer.java:41). */
    public static final float MARKER_DROP_Y = -0.5F;
    /** {@code glColor3f(1, 0.3, 0.3)} for {@code chokedSides == 2} (:35). */
    public static final float[] MARKER_COLOR_CLOSED = {1.0F, 0.3F, 0.3F};
    /** {@code glColor3f(0.3, 0.3, 1)} for any other nonzero choke (:37). */
    public static final float[] MARKER_COLOR_CHOKED = {0.3F, 0.3F, 1.0F};

    // ---- the directional tube's aimed rod (TileTubeOnewayRenderer.java) ---

    /** {@code glColor3f(0.45, 0.5, 1.0)} (TileTubeOnewayRenderer.java:39). */
    public static final float[] ONEWAY_COLOR = {0.45F, 0.5F, 1.0F};
    /** {@code glScaled(1.1, 0.5, 1.1)} (:40). */
    public static final float[] ONEWAY_SCALE = {1.1F, 0.5F, 1.1F};
    /** First {@code translate(0, -0.5, 0)} then two {@code translate(0, -0.25, 0)} steps — three rods (:41-46). */
    public static final float ONEWAY_FIRST_DROP_Y = -0.5F;
    public static final float ONEWAY_ROD_STEP_Y = -0.25F;
    public static final int ONEWAY_ROD_COUNT = 3;

    // ---- the run-extension overhang (BlockTubeRenderer.renderWorldBlock) --

    /**
     * The overhang stub boxes: when a connectable neighbour answers
     * {@code renderExtendedTube()} true, the run box reaches past the block
     * edge by {@code W6} ({@code AY_miny = -W6} / {@code AY_maxy = 1+W6} etc.,
     * BlockTubeRenderer.java:133-169). The static r1 model already draws the
     * in-block run (0..16); these are the pieces outside the block, keyed by
     * the face they reach through, as {@code {fx, fy, fz, tx, ty, tz}} in block
     * units.
     */
    public static float[] overhangBox(final net.minecraft.core.Direction side) {
        final float a = W7;
        final float b = W9;
        return switch (side) {
            case DOWN -> new float[] {a, -W6, a, b, 0.0F, b};
            case UP -> new float[] {a, 1.0F, a, b, 1.0F + W6, b};
            case NORTH -> new float[] {a, a, -W6, b, b, 0.0F};
            case SOUTH -> new float[] {a, a, 1.0F, b, b, 1.0F + W6};
            case WEST -> new float[] {-W6, a, a, 0.0F, b, b};
            case EAST -> new float[] {1.0F, a, a, 1.0F + W6, b, b};
        };
    }

    /**
     * The run box's sprite: the original's block default icon
     * ({@code BlockTube.getIcon}: {@code md == 4 ? icon[5] : md == 5 ? icon[6]
     * : icon[0]}, BlockTube.java:79) — buffer draws pipe_buffer, restrict draws
     * pipe_restrict, everything else pipe_1.
     */
    public static ResourceLocation runSprite(final int variant) {
        if (variant == 4) {
            return ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/pipe_buffer");
        }
        if (variant == 5) {
            return ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/pipe_restrict");
        }
        return ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/pipe_1");
    }

    // ---- the filter's tinted core (BlockTubeRenderer.java:199-217) --------

    /**
     * The filter core sprite — the original's {@code icon[4]}
     * ({@code pipe_filter_core}), drawn over the static shell with the
     * {@code TileTubeFilter.aspectFilter} colour (white when no filter is
     * set). The r1 static model drops this element so the BER can tint it.
     */
    public static final ResourceLocation FILTER_CORE_SPRITE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/pipe_filter_core");

    /**
     * The filter core box extents: {@code W6-0.03125 .. W10+0.03125} on every
     * axis (BlockTubeRenderer.java:215) — 5.5/16 .. 10.5/16, as
     * {@code {fx, fy, fz, tx, ty, tz}} in block units.
     */
    public static final float[] FILTER_CORE = {
        5.5F / 16.0F, 5.5F / 16.0F, 5.5F / 16.0F, 10.5F / 16.0F, 10.5F / 16.0F, 10.5F / 16.0F};

    /**
     * The vanilla auto-UV rect (16-space, {@code {u0, v0, u1, v1}} with v=0 at
     * the top) implied by a box's extents — the same rect the r1 block models
     * bake for their run boxes (compare {@code blocktube_tube.json}: the X-run
     * [0,7,7]-[16,9,9] gets [0,7,16,9] on every side face). The overhang stubs
     * and the filter core reuse it so their texture lines up with the static
     * run across the block edge.
     */
    public static float[] autoUv16(final float[] from, final float[] to,
            final net.minecraft.core.Direction face) {
        final float a0 = from[0] * 16.0F;
        final float b0 = to[0] * 16.0F;
        final float a1 = from[1] * 16.0F;
        final float b1 = to[1] * 16.0F;
        final float a2 = from[2] * 16.0F;
        final float b2 = to[2] * 16.0F;
        return switch (face) {
            case DOWN -> new float[] {a0, 16.0F - b2, b0, 16.0F - a2};
            case UP -> new float[] {a0, a2, b0, b2};
            case NORTH -> new float[] {16.0F - b0, 16.0F - b1, 16.0F - a0, 16.0F - a1};
            case SOUTH -> new float[] {a0, 16.0F - b1, b0, 16.0F - a1};
            case WEST -> new float[] {a2, 16.0F - b1, b2, 16.0F - a1};
            case EAST -> new float[] {16.0F - b2, 16.0F - b1, 16.0F - a2, 16.0F - a1};
        };
    }
}
