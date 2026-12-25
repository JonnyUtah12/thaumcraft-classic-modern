package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityThaumicSlime;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The thaumic slime renderer — {@code thaumcraft:thaumslime} (TC-M7-03-s
 * batch 2). {@code ClientProxy.java:435} pairs {@code EntityThaumicSlime}
 * with {@code new RenderThaumicSlime(new ModelSlime(16), new ModelSlime(0),
 * 0.25F)} — the vanilla slime renderer's shape with the thaumic sheet and a
 * size law of its own. The 1.7.10 {@code ModelSlime(16)} / {@code
 * ModelSlime(0)} pair is the platform's own {@code SlimeModel} geometry:
 * {@code SlimeModel.createInnerBodyLayer()} is the 1.7.10 main model (inner
 * cube tex(0,16) 6x6x6 + eyes tex(32,0)/(32,4) + mouth tex(32,8)) and {@code
 * createOuterBodyLayer()} is the pass model (outer cube tex(0,0) 8x8x8),
 * both 64x32 — Mojang's port kept the geometry, so the port rides the
 * platform model twins (the taint-farm precedent) and self-bakes them, no
 * mod layer registration (the mind spider's rule: never register vanilla's
 * layer ids).
 *
 * <p><b>The two hooks.</b> {@code RenderThaumicSlime.java:46-51}
 * ({@code scaleSlime}) scales by {@code sqrt(size)} with the slime squash
 * law — the twin is {@link #scale}, reading the entity's own squish pair
 * ({@code getSquishFactor}/{@code getPrevSquishFactor}, the ported
 * {@code field_70811_b}/{@code field_70812_c}). {@code :27-44}
 * ({@code shouldSlimeRenderPass}) draws the outer cube in a second,
 * alpha-blended pass and skips it while the slime is invisible — the twin is
 * one {@link RenderLayer} over the outer tree with the same invisibility
 * gate, on {@code entityTranslucent} (the platform's own slime outer pass,
 * and the same 770/771 blend the reference enabled).</p>
 *
 * <p>Textures are referenced by path only (D-004); rendered pixels are not
 * provable on the dedicated-server harness (D-005).</p>
 */
public class RenderThaumicSlime extends MobRenderer<EntityThaumicSlime, SlimeModel<EntityThaumicSlime>> {

    /** {@code RenderThaumicSlime.java:16} — {@code field_110897_a}, the thaumic slime sheet. */
    public static final ResourceLocation SLIME_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/tslime.png");

    /** {@code ClientProxy.java:435} via {@code RenderThaumicSlime.java:18} — {@code 0.25F}. */
    public static final float SHADOW_RADIUS = 0.25F;
    /** {@code :48} — the squash divisor's factor, {@code f1 * 0.25F + 1.0F}. */
    public static final float SQUISH_FACTOR_DIVISOR = 0.25F;
    /** {@code :50} — the scale floor, {@code + 0.1F} on every axis. */
    public static final float SCALE_FLOOR = 0.1F;

    public RenderThaumicSlime(final EntityRendererProvider.Context context) {
        // The platform twins, self-baked (RenderMindSpider's rule): the layer
        // ids belong to vanilla, so nothing joins registerLayers.
        super(context, new SlimeModel<>(SlimeModel.createInnerBodyLayer().bakeRoot()), SHADOW_RADIUS);
        this.addLayer(new ThaumicSlimeOuterLayer(this));
    }

    /**
     * {@code :46-51} — the thaumic slime scale law. Returns {@code {x, y,
     * z}}: {@code f3 * f1 + 0.1F} on x and z, {@code 1/f3 * f1 + 0.1F} on y,
     * where {@code f1 = sqrt(size)} and {@code f2} lerps the squish pair over
     * {@code f1 * 0.25F + 1.0F}.
     */
    public static float[] slimeScale(final int size, final float prevSquishFactor,
            final float squishFactor, final float partialTick) {
        final float f1 = Mth.sqrt((float) size);
        final float f2 = Mth.lerp(partialTick, prevSquishFactor, squishFactor)
                / (f1 * SQUISH_FACTOR_DIVISOR + 1.0F);
        final float f3 = 1.0F / (f2 + 1.0F);
        return new float[]{f3 * f1 + SCALE_FLOOR, 1.0F / f3 * f1 + SCALE_FLOOR, f3 * f1 + SCALE_FLOOR};
    }

    /** {@code :53-55} — the preRenderCallback twin. */
    @Override
    protected void scale(final EntityThaumicSlime slime, final PoseStack poseStack, final float partialTick) {
        final float[] scale = slimeScale(slime.getSlimeSize(), slime.getPrevSquishFactor(),
                slime.getSquishFactor(), partialTick);
        poseStack.scale(scale[0], scale[1], scale[2]);
    }

    /** {@code :23-25} — the getter names the thaumic slime sheet. */
    @Override
    public ResourceLocation getTextureLocation(final EntityThaumicSlime entity) {
        return SLIME_TEXTURE;
    }

    /** The outer cube pass — {@code shouldSlimeRenderPass}'s twin, gate included. */
    private static final class ThaumicSlimeOuterLayer
            extends RenderLayer<EntityThaumicSlime, SlimeModel<EntityThaumicSlime>> {

        private final SlimeModel<EntityThaumicSlime> outerModel;

        ThaumicSlimeOuterLayer(final RenderLayerParent<EntityThaumicSlime,
                SlimeModel<EntityThaumicSlime>> parent) {
            super(parent);
            this.outerModel = new SlimeModel<>(SlimeModel.createOuterBodyLayer().bakeRoot());
        }

        @Override
        public void render(final PoseStack poseStack, final MultiBufferSource buffer, final int packedLight,
                final EntityThaumicSlime entity, final float limbSwing, final float limbSwingAmount,
                final float partialTick, final float ageInTicks, final float netHeadYaw, final float headPitch) {
            if (entity.isInvisible()) {
                return;   // :28-29 — func_82150_aj skips the pass
            }
            final VertexConsumer vertexconsumer =
                    buffer.getBuffer(RenderType.entityTranslucent(SLIME_TEXTURE));
            this.outerModel.renderToBuffer(poseStack, vertexconsumer, packedLight,
                    LivingEntityRenderer.getOverlayCoords(entity, 0.0F), 0xFFFFFFFF);
        }
    }
}
