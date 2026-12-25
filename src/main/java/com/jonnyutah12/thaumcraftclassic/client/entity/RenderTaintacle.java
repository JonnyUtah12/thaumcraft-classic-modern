package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintacle;
import com.jonnyutah12.thaumcraftclassic.entities.monster.boss.EntityTaintacleGiant;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * The taintacle renderer — {@code thaumcraft:taintacle}, {@code
 * thaumcraft:taintacletiny} and {@code thaumcraft:taintaclegiant} (TC-M7-03-s
 * batch 2). The reference pairs all three types with one class at three
 * constructions: {@code ClientProxy.java:437} {@code new
 * RenderTaintacle(0.6F, 10)}, {@code :438} {@code new RenderTaintacle(0.2F,
 * 6)} and {@code :439} {@code new RenderTaintacle(1.0F, 14)} — so the port
 * carries one class and three provider lambdas, each passing the reference's
 * own {@code (shadow, length)} pair to {@link RenderTaintacle#RenderTaintacle}.
 * {@code RenderTaintacle.java:18-20} is {@code RenderLiving}'s twin
 * {@link MobRenderer} over {@link ModelTaintacle} (the reference's own
 * {@code new ModelTaintacle(length)} at {@code :19}).
 *
 * <p><b>The giant's two hooks.</b> {@code RenderTaintacle.java:26-33}
 * ({@code preRenderCallback}) writes {@code BossStatus} for a giant and scales
 * the model by 1.33. The boss bar has no renderer half in 1.21.1: the port's
 * {@code EntityTaintacleGiant} owns a {@code ServerBossEvent} (its c5-4 card,
 * {@code boss/EntityTaintacleGiant.java:125}), so only the 1.33 scale rides
 * {@link #scale} — filed as BD-169. The 180° death flip is 1.21.1's default
 * ({@code getFlipDegrees}), as in the reference, which does not override
 * {@code getDeathMaxRotation}.</p>
 *
 * <p><b>The full-bright leaves.</b> The reference forces the lightmap to full
 * bright for the childless parts — the orb and the head — mid-draw
 * ({@code ModelRendererTaintacle.java:39-44}); the port draws them from a
 * second, cube-less-chain tree at {@link LightTexture#FULL_BRIGHT} in the one
 * layer this renderer carries. The reference's model-wide alpha blend
 * ({@code ModelTaintacle.java:76-77}) is 1.21.1's own {@code entityTranslucent}
 * render type, used for both passes. Filed as BD-169.</p>
 *
 * <p>Textures are referenced by path only (D-004); rendered pixels are not
 * provable on the dedicated-server harness (D-005).</p>
 */
public class RenderTaintacle extends MobRenderer<EntityTaintacle, ModelTaintacle> {

    /** {@code RenderTaintacle.java:16} — {@code rl}, the taintacle sheet. */
    public static final ResourceLocation TAINTACLE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/taintacle.png");

    /** {@code :29} — the giant's model scale, {@code glScalef(1.33F, ...)}. */
    public static final float GIANT_SCALE = 1.33F;
    /** {@code ModelRendererTaintacle.java:40} — the leaf lightmap, {@code 15728880}. */
    public static final int LEAVES_LIGHT = LightTexture.FULL_BRIGHT;
    /** The leaves draw uncoloured — the reference sets no colour on them. */
    public static final int LEAVES_COLOR = 0xFFFFFFFF;

    /** The glow tree — the orb and head, drawn full-bright. */
    private final ModelTaintacle glowModel;

    public RenderTaintacle(final EntityRendererProvider.Context context, final float shadow, final int length) {
        // The lane's self-baked pattern (RenderFireBat): the ctor bakes both
        // trees itself, so no client ModelSet is needed to build the renderer;
        // the same definitions ride ModEntityRenderers.registerLayers.
        super(context, new ModelTaintacle(ModelTaintacle.layer(length).bakeRoot(), length), shadow);
        this.getModel().hideGlowParts();
        this.glowModel = new ModelTaintacle(ModelTaintacle.glowLayer(length).bakeRoot(), length);
        this.addLayer(new TaintacleGlowLayer(this, this.glowModel));
    }

    /** {@code :26-33} — the giant rides 1.33; the bar itself is the entity's event. */
    @Override
    protected void scale(final EntityTaintacle entity, final PoseStack poseStack, final float partialTickTime) {
        if (entity instanceof EntityTaintacleGiant) {
            poseStack.scale(GIANT_SCALE, GIANT_SCALE, GIANT_SCALE);
        }
        super.scale(entity, poseStack, partialTickTime);
    }

    /** {@code :22-24} — every taintacle takes {@code rl}. */
    @Override
    public ResourceLocation getTextureLocation(final EntityTaintacle entity) {
        return TAINTACLE_TEXTURE;
    }

    /** The orb and head at full bright — the reference's childless-part lightmap arm. */
    private static final class TaintacleGlowLayer
            extends RenderLayer<EntityTaintacle, ModelTaintacle> {

        private final ModelTaintacle glowModel;

        TaintacleGlowLayer(final RenderLayerParent<EntityTaintacle, ModelTaintacle> parent,
                final ModelTaintacle glowModel) {
            super(parent);
            this.glowModel = glowModel;
        }

        @Override
        public void render(final PoseStack poseStack, final MultiBufferSource buffer, final int packedLight,
                final EntityTaintacle entity, final float limbSwing, final float limbSwingAmount,
                final float partialTick, final float ageInTicks, final float netHeadYaw, final float headPitch) {
            this.glowModel.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            final VertexConsumer vertexconsumer =
                    buffer.getBuffer(RenderType.entityTranslucent(TAINTACLE_TEXTURE));
            this.glowModel.renderToBuffer(poseStack, vertexconsumer, LEAVES_LIGHT,
                    LivingEntityRenderer.getOverlayCoords(entity, 0.0F), LEAVES_COLOR);
        }
    }
}
