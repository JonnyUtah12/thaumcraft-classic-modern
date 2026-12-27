package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.EldritchWorldArt;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/**
 * The eldritch trio's custom render types (TC-M7-01-r7b / t_990609a0). The
 * originals drew two layers the stock entity types cannot express: the
 * particlefield pass blended {@code glBlendFunc(1, 1)} — additive — and the
 * portal plane drew with {@code glDepthMask(false)}. The wisp lane's
 * {@code WispRenderTypes.billboard} is the in-repo precedent for building an
 * additive direct-path type through {@code RenderType.create}; the portal's
 * no-depth-write plane rides {@link RenderType#beaconBeam} exactly as
 * {@code RenderCultistPortal} does for the cultist boss's billboard.
 */
public final class EldritchRenderTypes {

    private static RenderType particleFieldAdditive;

    private EldritchRenderTypes() {
    }

    /**
     * The particlefield pass: {@code textures/misc/particlefield.png},
     * additively blended ({@code ADDITIVE_TRANSPARENCY} is 1.21.1's
     * {@code SRC_ALPHA, ONE}; the original's {@code ONE, ONE} ignores the
     * source alpha — the recorded delta), culled like the original, depth
     * write kept on as in the original's default mask.
     */
    public static RenderType particleFieldAdditive() {
        if (particleFieldAdditive == null) {
            particleFieldAdditive = RenderType.create(
                    "thaumcraft_eldritch_particlefield",
                    DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                            .setTextureState(new RenderStateShard.TextureStateShard(
                                    EldritchWorldArt.PARTICLE_FIELD_TEXTURE, false, false))
                            .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                            .setLightmapState(RenderStateShard.LIGHTMAP)
                            .createCompositeState(false));
        }
        return particleFieldAdditive;
    }

    /**
     * The portal plane: alpha-blended, no depth write — the original's
     * {@code glDepthMask(false) + glBlendFunc(770, 771)} pair, the same
     * combination {@code RenderCultistPortal}'s billboard rides.
     */
    public static RenderType portalPlane() {
        return RenderType.beaconBeam(EldritchWorldArt.PORTAL_TEXTURE, true);
    }
}
