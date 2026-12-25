package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * The pass render types of the projectile/orb renderer family (TC-M7-03-s
 * batch 3, kanban {@code t_863fc1a5}). Each type maps one reference GL-state
 * block onto 1.21.1 render-state shards; the wisp lane's {@link
 * WispRenderTypes} is the shape precedent.
 *
 * <ul>
 *   <li>{@link #electricOrb}: {@code RenderElectricOrb.java:26-27} — {@code
 *       glEnable(GL_BLEND)} + {@code glBlendFunc(GL_SRC_ALPHA, GL_ONE)} =
 *       {@code ADDITIVE_TRANSPARENCY}; the reference never calls {@code
 *       glDepthMask(false)} in this pass, so the default colour+depth write
 *       mask stays (unlike the wisp's {@code COLOR_WRITE} passes); {@code
 *       func_78380_c(220)} = a fixed lightmap coordinate.</li>
 *   <li>{@link #eldritchBillboard}: {@code RenderEldritchOrb.java:75-76} —
 *       {@code glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)} = the
 *       standard {@code TRANSLUCENCY}; the pass sets no brightness, so the
 *       port rides the entity's dispatcher light.</li>
 *   <li>{@link #eldritchTriangles}: {@code RenderEldritchOrb.java:32-38} —
 *       {@code glDisable(GL_TEXTURE_2D)} = {@code NO_TEXTURE}, {@code
 *       glBlendFunc(GL_SRC_ALPHA, GL_ONE)} = additive, {@code
 *       glDepthMask(false)} = {@code COLOR_WRITE}; vertex-coloured smooth
 *       triangles, so {@code POSITION_COLOR} in {@code TRIANGLES} mode. The
 *       reference's fixed-function {@code RenderHelper.enableStandardItem
 *       Lighting} ({@code :26}) has no shader twin — recorded in BD-170.</li>
 * </ul>
 */
final class ProjectileRenderTypes {

    private ProjectileRenderTypes() {
    }

    /**
     * The electric orb's additive sprite billboard: textured, coloured,
     * fixed-lightmap quads over the particle sheet.
     */
    static RenderType electricOrb(final ResourceLocation texture) {
        return RenderType.create(
                "thaumcraft_electric_orb",
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                VertexFormat.Mode.QUADS,
                256,
                false,
                true,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
                        .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setLightmapState(RenderStateShard.LIGHTMAP)
                        .createCompositeState(false));
    }

    /**
     * The eldritch orb's second pass: the plain-translucent particle sprite
     * ({@code glBlendFunc(770, 771)} at {@code RenderEldritchOrb.java:76}).
     * The reference sets no brightness on this pass, so the port rides the
     * entity's own dispatcher light (the closest 1.21.1 twin of the
     * unlit-fixed-function draw).
     */
    static RenderType eldritchBillboard(final ResourceLocation texture) {
        return RenderType.create(
                "thaumcraft_eldritch_orb_billboard",
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                VertexFormat.Mode.QUADS,
                256,
                false,
                true,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setLightmapState(RenderStateShard.LIGHTMAP)
                        .createCompositeState(false));
    }

    /**
     * The eldritch orb's first pass: the twelve vertex-coloured triangles
     * drawn untextured, additively, with depth writes off.
     */
    static RenderType eldritchTriangles() {
        return RenderType.create(
                "thaumcraft_eldritch_orb_triangles",
                DefaultVertexFormat.POSITION_COLOR,
                VertexFormat.Mode.TRIANGLES,
                4096,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                        .setTextureState(RenderStateShard.NO_TEXTURE)
                        .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }
}
