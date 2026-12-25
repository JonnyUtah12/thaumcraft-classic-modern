package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityEldritchCrab;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * The eldritch crab renderer — Thaumcraft 4.2.3.5
 * {@code thaumcraft.client.renderers.entity.RenderEldritchCrab}, bound by the
 * reference at {@code ClientProxy.java:459}. Card TC-M7-03-s (kanban
 * {@code t_92d604b8}).
 *
 * <p><b>The two passes.</b> The reference is a {@code RenderLiving} that hands
 * itself a second {@code ModelEldritchCrab} ({@code :22},
 * {@code func_77042_a} = {@code addLayer}) and whose {@code renderLayers}
 * override ({@code :33-52}) draws that model a second time with
 * {@code craboverlay.png}: {@code GL_BLEND} with {@code (SRC_ALPHA,
 * ONE_MINUS_SRC_ALPHA)} ({@code :38-39}) at lightmap coords {@code (200, 0)}
 * ({@code :46-49}) in opaque white ({@code :50}). 1.21.1's twin of that exact
 * blend state is {@link RenderType#entityTranslucent} — <b>not</b>
 * {@code RenderType.eyes}, which is additive and belongs to the mind spider's
 * {@code (ONE, ONE)} eye pass — so the overlay is one {@link RenderLayer} over
 * the parent model at {@code LightTexture.pack(200, 0)}.</p>
 *
 * <p><b>Depth.</b> {@code :40-44} keeps the depth mask on for a visible crab and
 * off for an invisible one. 1.21.1's translucent entity types never write depth;
 * the overlay rides the body's depth test either way (deviation row).</p>
 *
 * <p>Textures are referenced by path only (D-004).</p>
 */
public class RenderEldritchCrab extends MobRenderer<EntityEldritchCrab, ModelEldritchCrab> {

    /** {@code :17} — {@code skin[0]}, {@code textures/models/crab.png}. */
    public static final ResourceLocation CRAB_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/crab.png");

    /** {@code :17} — {@code skin[1]}, {@code textures/models/craboverlay.png}. */
    public static final ResourceLocation CRAB_OVERLAY_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/craboverlay.png");

    /** {@code :21} — {@code super(new ModelEldritchCrab(), 1.0F)}: the shadow radius. */
    public static final float SHADOW_RADIUS = 1.0F;

    /** {@code :46-49} — {@code char c0 = 200} split as {@code (200 % 65536, 200 / 65536)}. */
    public static final int OVERLAY_LIGHT = LightTexture.pack(200, 0);

    public RenderEldritchCrab(final EntityRendererProvider.Context context) {
        // ClientProxy.java:459 hands the renderer no model; the crab geometry self-bakes.
        this(context, new ModelEldritchCrab(ModelEldritchCrab.layer().bakeRoot()));
    }

    public RenderEldritchCrab(final EntityRendererProvider.Context context, final ModelEldritchCrab model) {
        super(context, model, SHADOW_RADIUS);
        // :22 — the second model instance is 1.21.1's second pass over the same mesh.
        this.addLayer(new CrabOverlayLayer(this));
    }

    /** {@code :25-27} — the body sheet. */
    @Override
    public ResourceLocation getTextureLocation(final EntityEldritchCrab crab) {
        return CRAB_TEXTURE;
    }

    /** The overlay pass of {@code :33-52}: the parent model again, on the overlay sheet. */
    static final class CrabOverlayLayer extends RenderLayer<EntityEldritchCrab, ModelEldritchCrab> {

        /** {@code :38-39} — {@code GL_BLEND} with {@code (SRC_ALPHA, ONE_MINUS_SRC_ALPHA)}. */
        static final RenderType OVERLAY = RenderType.entityTranslucent(CRAB_OVERLAY_TEXTURE);

        CrabOverlayLayer(final RenderLayerParent<EntityEldritchCrab, ModelEldritchCrab> parent) {
            super(parent);
        }

        /** The render type the pass draws through — pinned by the registration test. */
        RenderType renderType() {
            return OVERLAY;
        }

        @Override
        public void render(final PoseStack poseStack, final MultiBufferSource bufferSource, final int packedLight,
                final EntityEldritchCrab crab, final float limbSwing, final float limbSwingAmount,
                final float partialTick, final float ageInTicks, final float netHeadYaw, final float headPitch) {
            // :50 glColor4f(1,1,1,1) + :46-49 the fixed lightmap coords.
            this.getParentModel().renderToBuffer(poseStack, bufferSource.getBuffer(this.renderType()),
                    OVERLAY_LIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        }
    }
}
