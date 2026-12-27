package com.jonnyutah12.thaumcraftclassic.render.art;

import com.jonnyutah12.thaumcraftclassic.nodes.NodeModifier;
import com.jonnyutah12.thaumcraftclassic.nodes.NodeType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The vis node's world-art plan (TC-M5-02-fu): every number the reveal-gated
 * node renderer replays, transcribed from the original
 * {@code client/renderers/tile/TileNodeRenderer.java} (reference tree) and
 * pinned here so the unit arm can re-check the arithmetic without a client
 * (the {@code EldritchWorldArt} pattern).
 *
 * <p>The sheet is {@code textures/misc/nodes.png} — a 2048x2048 grid of 32x32
 * frames of 64-pixel cells (paired {@code blur:true} mcmeta), a direct
 * resource path like the eldritch sheets, not a block-atlas material
 * (D-004 overlay rows 803/804 of {@code docs/asset-mapping.csv}).</p>
 *
 * <p><b>Recorded reductions</b> (BD ledger): the drain floaty-line
 * ({@code TileNodeRenderer} L232-258, wispy.png from drainer to node) is not
 * ported — the port taps once per click, so there is no sustained drain to
 * draw; the thaumometer's {@code UtilsFX.isVisibleTo(0.44F)} view-cone gate is
 * dropped (nodes reveal at any angle while the thaumometer is held); the
 * {@code TileJarNode} 0.7-size branch belongs to the jar lane, not this card.</p>
 */
public final class NodeWorldArt {

    // ------------------------------------------------------------- textures

    /** {@code TileNodeRenderer.nodetex} — the animated strip sheet. */
    public static final ResourceLocation NODES_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/nodes.png");

    // ------------------------------------------------------------- constants

    /** {@code frames} (L45). */
    public static final int FRAMES = 32;
    /** Frame advance: {@code nt / 40000000L} (L79, L164). */
    public static final long FRAME_NANOS = 40_000_000L;
    /** Slow clock: {@code nt / 5000000L} (L72). */
    public static final long TIME_NANOS = 5_000_000L;
    /** Default view distance (L166); the thaumometer branch tightens it to 48. */
    public static final double VIEW_DISTANCE = 64.0;
    /** {@code viewDistance = 48.0} in the thaumometer branch (L194). */
    public static final double THAUMOMETER_VIEW_DISTANCE = 48.0;

    /** The invisible-node fallback: strip 1, scale 0.5, alpha 0.1, magenta. */
    public static final int FAINT_STRIP = 1;
    public static final float FAINT_SCALE = 0.5F;
    public static final float FAINT_ALPHA = 0.1F;
    /** {@code glColor4f(1,0,1,0.1)} over white — magenta (L165). */
    public static final int FAINT_COLOR = 0xFF00FF;
    /** The type strip's tint: {@code glColor4f(1,0,1,alpha)} (L143). */
    public static final int TYPE_COLOR = 0xFF00FF;

    /** {@code bscale} (L73). */
    public static final float BSCALE = 0.25F;
    /** The original's GL_ONE blend marker on aspects (L84). */
    public static final int BLEND_ONE = 771;
    /** {@code alpha *= 1.5} for GL_ONE-blend aspects (L84-86). */
    public static final float BLEND_ONE_ALPHA_BOOST = 1.5F;

    private NodeWorldArt() {
    }

    // ------------------------------------------------------------- frames/uv

    /** {@code (int)((nt / 40000000L + x) % frames)} (L79). */
    public static int frame(final long nanoTime, final int x) {
        return (int) ((nanoTime / FRAME_NANOS + x) % FRAMES);
    }

    /** {@code f2 = frame / frames} (UtilsFX L467). */
    public static float frameU0(final int frame) {
        return (float) frame / FRAMES;
    }

    /** {@code f3 = (frame + 1) / frames} (UtilsFX L468). */
    public static float frameU1(final int frame) {
        return (float) (frame + 1) / FRAMES;
    }

    /** {@code f4 = strip / frames} (UtilsFX L469). */
    public static float stripV0(final int strip) {
        return (float) strip / FRAMES;
    }

    /** {@code f5 = (strip + 1) / frames} (UtilsFX L470). */
    public static float stripV1(final int strip) {
        return (float) (strip + 1) / FRAMES;
    }

    // ------------------------------------------------------------- strips

    /**
     * The type strip row (L124-141): NORMAL keeps the initialised 1,
     * UNSTABLE 6, DARK 2, TAINTED 5, PURE 4, HUNGRY 3.
     */
    public static int typeStrip(final NodeType type) {
        return switch (type) {
            case NORMAL -> 1;
            case UNSTABLE -> 6;
            case DARK -> 2;
            case TAINTED -> 5;
            case PURE -> 4;
            case HUNGRY -> 3;
        };
    }

    /** HUNGRY shrinks its type strip 0.75 (L139). */
    public static float typeScaleMultiplier(final NodeType type) {
        return type == NodeType.HUNGRY ? 0.75F : 1.0F;
    }

    // ------------------------------------------------------------- alphas

    /** {@code (viewDistance - distance) / viewDistance} (L54). */
    public static float distanceAlpha(final double viewDistance, final double distance) {
        return (float) ((viewDistance - distance) / viewDistance);
    }

    /**
     * The modifier alpha (L56-65): BRIGHT x1.5, PALE x0.66, FADING
     * {@code sin(ticks/3)*0.25 + 0.33}; null modifier passes through.
     */
    public static float modifierAlpha(final float alpha, final NodeModifier modifier,
            final int viewerTicks) {
        if (modifier == null) {
            return alpha;
        }
        return switch (modifier) {
            case BRIGHT -> alpha * 1.5F;
            case PALE -> alpha * 0.66F;
            case FADING -> alpha * (Mth.sin(viewerTicks / 3.0F) * 0.25F + 0.33F);
        };
    }

    // ------------------------------------------------------------- per-aspect strips

    /**
     * {@code scale = sin(ticks/(14-count))*bscale + bscale*2; scale = 0.2 +
     * scale*(amount/50); scale *= size} (L89-92).
     */
    public static float aspectScale(final float viewerTicks, final int count,
            final int amount, final float size) {
        float scale = Mth.sin(viewerTicks / (14.0F - count)) * BSCALE + BSCALE * 2.0F;
        scale = 0.2F + scale * (amount / 50.0F);
        return scale * size;
    }

    /**
     * {@code angle = (time % (5000 + 500*count)) / (5000 + 500*count) * 2PI}
     * with {@code time = nt / 5000000L} (L72, L93).
     */
    public static float aspectAngle(final long timeMillis, final int count) {
        final double period = 5000.0 + 500.0 * count;
        return (float) ((timeMillis % period) / period * Math.PI * 2.0);
    }

    /** {@code alpha / max(1, aspects.size()/2)} (L101). */
    public static float aspectAlpha(final float alpha, final int aspectCount) {
        return alpha / Math.max(1.0F, aspectCount / 2.0F);
    }

    // ------------------------------------------------------------- type strip

    /** {@code scale = 0.1 + average/150; scale *= size} (L120-121). */
    public static float typeScale(final float averageVis, final float size) {
        return (0.1F + averageVis / 150.0F) * size;
    }

    /** {@code average = sum/sizes} over the container (L119). */
    public static float averageVis(final java.util.Collection<Integer> amounts) {
        if (amounts.isEmpty()) {
            return 0.0F;
        }
        long sum = 0;
        for (final int amount : amounts) {
            sum += amount;
        }
        return (float) sum / amounts.size();
    }
}
