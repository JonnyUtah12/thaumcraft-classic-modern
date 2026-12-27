package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.ResearchTableWorldArt;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/**
 * The research table's inkwell render type (TC-M7-01-r7e). The original drew
 * the inkwell with {@code glBlendFunc(GL_SRC_ALPHA, GL_ONE)} over the direct
 * {@code restable.png} sheet ({@code ModelResearchTable.renderInkwell} —
 * {@code glEnable(3042); glBlendFunc(770, 771)}), the same additive state the
 * bloom capacitor precedent ({@link EtherealBloomRenderTypes#crystalCapacitor()})
 * reproduces: entity format so {@code MachineBoxTessellation} can drive it,
 * no culling (the legacy ModelRenderer drew with culling off).
 *
 * <p>The quill needs no custom type — it draws through
 * {@code RenderType.entityCutoutNoCull} on the block atlas, the valve-plate
 * precedent ({@code TubeFamilyBlockEntityRenderer.renderWheel}).</p>
 */
public final class ResearchTableRenderTypes {

    private static RenderType inkwell;

    private ResearchTableRenderTypes() {
    }

    public static RenderType inkwellAdditive() {
        if (inkwell == null) {
            inkwell = RenderType.create(
                    "thaumcraft_restable_inkwell",
                    DefaultVertexFormat.NEW_ENTITY,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(RenderStateShard.RENDERTYPE_ENTITY_SOLID_SHADER)
                            .setTextureState(new RenderStateShard.TextureStateShard(
                                    ResearchTableWorldArt.RESTABLE_TEXTURE, false, false))
                            .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                            .setCullState(RenderStateShard.NO_CULL)
                            .setLightmapState(RenderStateShard.LIGHTMAP)
                            .setOverlayState(RenderStateShard.OVERLAY)
                            .createCompositeState(false));
        }
        return inkwell;
    }
}
