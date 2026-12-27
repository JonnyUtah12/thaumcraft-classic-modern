package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.EtherealBloomWorldArt;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/**
 * The ethereal bloom's custom render types (TC-M7-01-r7d, t_8e43612a). The
 * original {@code TileEtherealBloomRenderer} ran three GL states in one pass
 * ({@code :59-122}): an additive, depth-test-off start for the wisp strip
 * ({@code glBlendFunc(770, 1)} + {@code glDisable(2884)}), the same additive
 * blend kept for the crystal capacitor with depth restored, and
 * {@code SRC_ALPHA, ONE_MINUS_SRC_ALPHA} for the leaf/stalk quads
 * ({@code blend 771} in {@code UtilsFX.renderQuadCenteredFromIcon}) with
 * culling enabled inside that helper. The {@code ReservoirRenderTypes.liquid()}
 * is the in-repo precedent for the additive lightmapped type.
 *
 * <p>The original's {@code glAlphaFunc(GREATER, 1/255)} is not reproduced as a
 * discard state: with source-alpha blending a pixel of alpha 0 contributes
 * nothing, so the 1/255 threshold is a no-op for these quads.</p>
 */
public final class EtherealBloomRenderTypes {

    /** The wisp strip sheet — the original's {@code TileNodeRenderer.nodetex}. */
    public static final ResourceLocation NODES_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/nodes.png");

    /** The capacitor sheet — the original's {@code tx2}. */
    public static final ResourceLocation CAPACITOR_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/crystalcapacitor.png");

    /** The bloom's atlas sprites (published rows 364/366). */
    public static final ResourceLocation LEAVES_SPRITE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/purifier_leaves");
    public static final ResourceLocation STALK_SPRITE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/purifier_stalk");

    /** The strip colour split for the vertex consumer: 0xAAAAFF. */
    public static final int STRIP_R = (EtherealBloomWorldArt.STRIP_COLOR >> 16) & 0xFF;
    public static final int STRIP_G = (EtherealBloomWorldArt.STRIP_COLOR >> 8) & 0xFF;
    public static final int STRIP_B = EtherealBloomWorldArt.STRIP_COLOR & 0xFF;

    private static RenderType nodeStrip;
    private static RenderType crystalCapacitor;
    private static RenderType foliage;

    private EtherealBloomRenderTypes() {
    }

    /**
     * The camera-facing wisp strip: additive over the direct {@code nodes.png}
     * sheet, no depth test (the original's {@code glDisable(2884)} around the
     * strip only), no culling (culling was off in the TER at that point).
     */
    public static RenderType nodeStrip() {
        if (nodeStrip == null) {
            nodeStrip = RenderType.create(
                    "thaumcraft_bloom_node_strip",
                    DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                            .setTextureState(new RenderStateShard.TextureStateShard(NODES_TEXTURE, false, false))
                            .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                            .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                            .setCullState(RenderStateShard.NO_CULL)
                            .setLightmapState(RenderStateShard.LIGHTMAP)
                            .createCompositeState(false));
        }
        return nodeStrip;
    }

    /**
     * The crystal capacitor: additive (inherited from the strip's blend, the
     * original never reset it), depth test restored, no culling (the legacy
     * {@code ModelRenderer} drew with culling off), on the direct
     * {@code crystalcapacitor.png} sheet in the entity format so the
     * {@code MachineBoxTessellation} box tessellation can drive it.
     */
    public static RenderType crystalCapacitor() {
        if (crystalCapacitor == null) {
            crystalCapacitor = RenderType.create(
                    "thaumcraft_bloom_crystal_capacitor",
                    DefaultVertexFormat.NEW_ENTITY,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(RenderStateShard.RENDERTYPE_ENTITY_SOLID_SHADER)
                            .setTextureState(new RenderStateShard.TextureStateShard(CAPACITOR_TEXTURE, false, false))
                            .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                            .setCullState(RenderStateShard.NO_CULL)
                            .setLightmapState(RenderStateShard.LIGHTMAP)
                            .setOverlayState(RenderStateShard.OVERLAY)
                            .createCompositeState(false));
        }
        return crystalCapacitor;
    }

    /**
     * The leaf/stalk quads: plain {@code SRC_ALPHA, ONE_MINUS_SRC_ALPHA} over
     * the block atlas (the original bound {@code TextureMap.locationBlocksTexture}
     * in {@code renderQuadCenteredFromIcon}), culling ON (that helper enables
     * {@code GL_CULL_FACE} around each quad), depth test on.
     */
    public static RenderType foliage() {
        if (foliage == null) {
            foliage = RenderType.create(
                    "thaumcraft_bloom_foliage",
                    DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                            .setTextureState(new RenderStateShard.TextureStateShard(
                                    TextureAtlas.LOCATION_BLOCKS, false, false))
                            .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                            .setCullState(RenderStateShard.CULL)
                            .setLightmapState(RenderStateShard.LIGHTMAP)
                            .createCompositeState(false));
        }
        return foliage;
    }
}
