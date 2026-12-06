package com.jonnyutah12.thaumcraftclassic.render.art;

import net.minecraft.resources.ResourceLocation;

/**
 * The mirror's pane and portal as a data plan (BD-58 slice 4, t_9a611ffb,
 * route D-024 scene 5).
 *
 * <p>1.7.10 drew a mirror in its tile-entity renderer,
 * {@code thaumcraft.client.renderers.tile.TileMirrorRenderer}, keyed on the
 * tile's link fields ({@code TileMirror.linked}/{@code linkX}/{@code linkY}/
 * {@code linkZ}/{@code linkDim}/{@code instability}):</p>
 *
 * <ul>
 *   <li>the dispatch ({@code TileMirrorRenderer.java:575-645}): orientation is
 *   {@code meta % 6}; a linked mirror (link target present, {@code :577,
 *   594-603}) draws the 16-layer ender-portal planes (tunnel + particlefield,
 *   {@code :34-574}) and the {@code mirrorpanetrans.png} pane quad at offset
 *   {@code 0.02F + instability-jitter} ({@code :619-621}); an unlinked mirror
 *   draws the {@code mirrorpane.png} quad at the same offset ({@code :627-629}).
 *   The jitter is {@code random * instability / 10000} ({@code :578-582}) —
 *   live tile data ({@code instability} is a {@code TileMirror} field;
 *   {@code TileMirrorEssentia} has no such field in the reference, so an
 *   essentia mirror never jitters).</li>
 *   <li>the frame icon quad ({@code :634-650}) is already shipped as the
 *   static per-variant blockstate models (SPINE-4, {@code blockmirror_v0..v11}),
 *   so it is not in this plan — D-024 scene 5 splits the frame (static) from
 *   the pane + portal (TER).</li>
 * </ul>
 *
 * <p>The 16 GL-texgen parallax layers cannot survive as-is (fixed-function
 * texgen has no 1.21.1 equivalent); the renderer draws the two real published
 * textures — the original's {@code misc/tunnel} (alpha-blended,
 * {@code blendFunc(770,771)}, {@code :54}) and {@code misc/particlefield}
 * (additive, {@code blendFunc(1,1)}, {@code :60}) — as quads at the same inset
 * ({@code p = 0.1875F}, {@code :41}) with the same fullbright floor, and BD-58
 * records the parallax + blend deltas. Both sheets are published under
 * {@code textures/block/} by the build-time atlas copy (t_bd90fb69), because
 * the block atlas — the only atlas this renderer reads — collects nothing
 * outside {@code textures/block|item/}; the original's {@code misc/} paths
 * stay published for the direct-path consumers. The plan is the tile data:
 * linked, jitter, sprites.</p>
 *
 * <p>Server-safe: the plan takes plain values and returns sprite ids. No
 * client class is touched here, so the plan is unit-testable headless.</p>
 */
public final class MirrorWorldArt {

    /** The unlinked pane, published {@code textures/block/mirrorpane.png}
     * ({@code TileMirrorRenderer.java:629}, plural 1.7.10 path). */
    public static final ResourceLocation PANE_SPRITE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/mirrorpane");

    /** The linked pane, published {@code textures/block/mirrorpanetrans.png}
     * ({@code TileMirrorRenderer.java:621}). */
    public static final ResourceLocation PANE_TRANSPARENT_SPRITE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/mirrorpanetrans");

    /** Portal layer 1 — the block-atlas publication of the original's
     * {@code textures/misc/tunnel.png} ({@code TileMirrorRenderer.java:27}).
     * 1.21.1's block atlas collects only {@code textures/block|item/}, so the
     * overlay copies the sheet to {@code textures/block/tunnel.png} at build
     * time (build.gradle {@code blockAtlasPublications}, t_bd90fb69; the
     * paired {@code docs/asset-mapping.csv} row records the copy). */
    public static final ResourceLocation TUNNEL_SPRITE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/tunnel");

    /** Portal layer 2 — the block-atlas publication of the original's
     * {@code textures/misc/particlefield.png} ({@code TileMirrorRenderer.java:28}),
     * copied to {@code textures/block/particlefield.png} (with its .mcmeta) at
     * build time, like {@link #TUNNEL_SPRITE} (t_bd90fb69). */
    public static final ResourceLocation FIELD_SPRITE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/particlefield");

    /** The pane quad's standoff from the cell face, {@code :620, :628}. */
    public static final float PANE_OFFSET = 0.02F;

    /** The portal quad's inset from the cell edges, {@code p = 0.1875F} ({@code :41}). */
    public static final float PORTAL_INSET = 0.1875F;

    /** The pane swap + the quads a linked mirror draws in front of it.
     *
     * @param paneSprite   {@code mirrorpanetrans} when linked, {@code mirrorpane} otherwise
     * @param tunnelSprite {@code block/tunnel} (the atlas publication of the
     *                     original's {@code misc/tunnel}) when linked, {@code null} otherwise
     * @param fieldSprite  {@code block/particlefield} (the atlas publication of the
     *                     original's {@code misc/particlefield}) when linked, {@code null} otherwise
     * @param paneOffset   the pane standoff, {@code 0.02 + jitter} when linked
     */
    public record Plan(ResourceLocation paneSprite, ResourceLocation tunnelSprite,
                       ResourceLocation fieldSprite, float paneOffset) {
    }

    /**
     * linked: {@code TileMirror.isLinkValidSimple()} (the renderer's own
     * gate, {@code :577, 594}); jitter: {@code random * instability / 10000}
     * ({@code :578-582}) added to the 0.02 standoff.
     */
    public static Plan plan(final boolean linked, final float instabilityJitter) {
        if (linked) {
            return new Plan(PANE_TRANSPARENT_SPRITE, TUNNEL_SPRITE, FIELD_SPRITE,
                    PANE_OFFSET + instabilityJitter);
        }
        return new Plan(PANE_SPRITE, null, null, PANE_OFFSET);
    }

    /**
     * The jitter from live data: {@code instability / 10000F} scaled by a
     * render-time random in {@code [0,1)} (the original draws a fresh
     * {@code nextFloat} per frame, {@code :582}).
     */
    public static float jitter(final int instability, final float randomUnit) {
        if (instability <= 0) {
            return 0.0F;
        }
        return randomUnit * (instability / 10000.0F);
    }

    private MirrorWorldArt() {
    }
}