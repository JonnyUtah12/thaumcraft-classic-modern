package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.NodeWorldArt;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/**
 * The vis node strip render types (TC-M5-02-fu). The original drew every node
 * strip with {@code glBlendFunc(770, 1)} or {@code (770, 771)} — both
 * additive ({@code SRC_ALPHA, ONE}) — and always with {@code glDepthMask(false)}
 * (TileNodeRenderer L69-71, L160-163). The reveal branch additionally ran with
 * the depth test disabled ({@code depthIgnore}, L71-73) — nodes glow through
 * walls, the "even off the screen" effect the reveal items sell; the
 * unrevealed faint fallback kept the depth test on (L150).
 *
 * <p>{@code ADDITIVE_TRANSPARENCY} is 1.21.1's {@code SRC_ALPHA, ONE}; the
 * {@code COLOR_WRITE} mask state is the no-depth-write pair; the sheet binds
 * blurred, matching the paired {@code blur:true} mcmeta. The
 * {@code EldritchRenderTypes} / {@code ReservoirRenderTypes} precedent.</p>
 */
public final class NodeRenderTypes {

    private static RenderType nodeStripReveal;
    private static RenderType nodeStripFaint;

    private NodeRenderTypes() {
    }

    /** Revealed strips: additive, no depth write, no depth test. */
    public static RenderType nodeStripReveal() {
        if (nodeStripReveal == null) {
            nodeStripReveal = RenderType.create(
                    "thaumcraft_node_strip_reveal",
                    DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                    VertexFormat.Mode.QUADS,
                    2048,
                    false,
                    true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                            .setTextureState(new RenderStateShard.TextureStateShard(
                                    NodeWorldArt.NODES_TEXTURE, true, false))
                            .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                            .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                            .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                            .setCullState(RenderStateShard.NO_CULL)
                            .setLightmapState(RenderStateShard.LIGHTMAP)
                            .createCompositeState(false));
        }
        return nodeStripReveal;
    }

    /** The unrevealed faint fallback: additive, no depth write, depth test on. */
    public static RenderType nodeStripFaint() {
        if (nodeStripFaint == null) {
            nodeStripFaint = RenderType.create(
                    "thaumcraft_node_strip_faint",
                    DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                            .setTextureState(new RenderStateShard.TextureStateShard(
                                    NodeWorldArt.NODES_TEXTURE, true, false))
                            .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                            .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                            .setCullState(RenderStateShard.NO_CULL)
                            .setLightmapState(RenderStateShard.LIGHTMAP)
                            .createCompositeState(false));
        }
        return nodeStripFaint;
    }
}
