package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.ReservoirWorldArt;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;

/**
 * The reservoir liquid's custom render type (TC-M7-01-r7c / t_2868091e). The
 * original {@code renderLiquid} ({@code TileEssentiaReservoirRenderer.java:49-73})
 * set up three states the stock entity types cannot express together:
 * {@code glBlendFunc(770, 771)} — {@code SRC_ALPHA, ONE}, additive —
 * {@code glDisable(GL_DEPTH_TEST)} (the liquid shows through the shell and
 * any wall in front), and the <b>block atlas</b> bound
 * ({@code TextureMap.field_110575_b}, :64) so the jar's animated
 * {@code animatedglow} icon rides the atlas animation ticker exactly as the
 * in-world jar liquid does. The {@code EldritchRenderTypes.particleFieldAdditive}
 * is the in-repo precedent for the additive lightmapped type; the depth-test
 * drop is this card's addition.
 */
public final class ReservoirRenderTypes {

    private static RenderType liquid;

    private ReservoirRenderTypes() {
    }

    /**
     * The fill liquid: additive over the block atlas, no depth test (the
     * original's {@code glDisable(2896)}), depth write kept as in the
     * original's untouched mask, culling kept on (the original culled — the
     * box's inner faces never showed).
     */
    public static RenderType liquid() {
        if (liquid == null) {
            liquid = RenderType.create(
                    "thaumcraft_reservoir_liquid",
                    DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                            .setTextureState(new RenderStateShard.TextureStateShard(
                                    TextureAtlas.LOCATION_BLOCKS, false, false))
                            .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                            .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                            .setLightmapState(RenderStateShard.LIGHTMAP)
                            .createCompositeState(false));
        }
        return liquid;
    }
}
