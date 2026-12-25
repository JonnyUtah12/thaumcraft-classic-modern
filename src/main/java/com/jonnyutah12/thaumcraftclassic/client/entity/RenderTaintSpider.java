package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSpider;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * The taint spider's renderer — Thaumcraft 4.2.3.5 {@code
 * thaumcraft.client.renderers.entity.RenderTaintSpider}, transcribed from
 * {@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/entity/
 * RenderTaintSpider.java} (TC-M7-03-s batch 1). The registration site is
 * {@code ClientProxy.java:436}: {@code new RenderTaintSpider()}, whose ctor
 * ({@code :20-23}) is {@code super(new ModelSpider(), 0.5F)} plus a second
 * {@code ModelSpider} for the eye pass. Like the mind spider this is a copy
 * of the {@code RenderLiving} shape (NOT of 1.7.10 {@code RenderSpider}), so
 * 1.21.1's twin is a {@link MobRenderer} over the platform's {@link
 * SpiderModel}, self-baked the way {@code RenderMindSpider} self-bakes it
 * (the geometry's layer id is vanilla's own). Three hooks:
 *
 * <ul>
 *   <li>{@code scaleSpider} ({@code :57-60}) — {@code glScalef(f1, f1*1.25,
 *       f1)} with {@code f1 = spiderScaleAmount() = 0.4F} (reference {@code
 *       EntityTaintSpider.java:36-39}, a client-side constant; the ported mob
 *       carries no such method, so the figure is pinned here as data). The
 *       twin is {@link #scale} — the same pose hook the mind spider uses.</li>
 *   <li>{@code setSpiderDeathMaxRotation} ({@code :25-27}) — the 180° death
 *       flip, twin at {@link #getFlipDegrees} (1.21.1's default is 90).</li>
 *   <li>{@code setSpiderEyeBrightness} ({@code :33-55}) — the eye pass: bind
 *       {@code textures/models/taint_spider_eyes.png} ({@code :37}), additive
 *       blend ({@code :39-41}), full bright {@code '\uf0f0'} ({@code :47-50},
 *       clamped to {@link LightTexture#FULL_BRIGHT}), opaque white ({@code
 *       :51-52}), and the depth-mask arm on the spider's hidden flag ({@code
 *       :42-46}). The twin is {@link TaintSpiderEyesLayer} over {@code
 *       RenderType.eyes} — the same eye shader, additive blend and full-bright
 *       the mind spider's layer documents ({@code RenderMindSpider}'s BD-87
 *       carries the identical depth-mask delta: the eye state never writes
 *       depth, so a hidden spider's eyes no longer show through walls).</li>
 * </ul>
 *
 * <p>Textures are referenced by path only (D-004): both sheets are {@code
 * docs/asset-mapping.csv} rows (the eyes sheet is the same path the mind
 * spider binds) and resolve only under the ARR overlay.</p>
 */
public class RenderTaintSpider extends MobRenderer<EntityTaintSpider, SpiderModel<EntityTaintSpider>> {

    /** {@code :18} — {@code new ResourceLocation("thaumcraft", "textures/models/taint_spider.png")}. */
    public static final ResourceLocation SPIDER_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/taint_spider.png");
    /** {@code :37} — {@code UtilsFX.bindTexture("textures/models/taint_spider_eyes.png")}. */
    public static final ResourceLocation SPIDER_EYES_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/taint_spider_eyes.png");

    /** {@code :21} — {@code super(new ModelSpider(), 0.5F)}. */
    public static final float SHADOW_RADIUS = 0.5F;
    /** {@code :58} via reference {@code EntityTaintSpider.java:36-39} — {@code 0.4F}. */
    public static final float SPIDER_SCALE = 0.4F;
    /** {@code :59} — the y factor of {@code glScalef(f1, f1 * 1.25F, f1)}. */
    public static final float SPIDER_SCALE_Y_FACTOR = 1.25F;
    /** {@code :25-27} — the spider lies flat, not on its side. */
    public static final float DEATH_FLIP_DEGREES = 180.0F;
    /** {@code :47-50} — {@code char c0 = '\uf0f0'}, clamped to full bright. */
    public static final int EYES_LIGHT = LightTexture.FULL_BRIGHT;
    /** {@code :51-52} — the eye pass draws in opaque white. */
    public static final int EYES_COLOR = 0xFFFFFFFF;

    public RenderTaintSpider(final EntityRendererProvider.Context context) {
        this(context, SpiderModel.createSpiderBodyLayer().bakeRoot());
    }

    public RenderTaintSpider(final EntityRendererProvider.Context context, final ModelPart root) {
        super(context, new SpiderModel<>(root), SHADOW_RADIUS);
        // :22 — the second ModelSpider is the eye pass's model; 1.21.1's twin
        // is a layer over the same geometry (the mind spider's precedent).
        this.addLayer(new TaintSpiderEyesLayer(this));
    }

    /** {@code :57-60} — the 0.4 scale, 1.25x taller. */
    @Override
    protected void scale(final EntityTaintSpider spider, final PoseStack poseStack,
            final float partialTick) {
        poseStack.scale(SPIDER_SCALE, SPIDER_SCALE * SPIDER_SCALE_Y_FACTOR, SPIDER_SCALE);
    }

    /** {@code :25-27} — a dead taint spider is flipped end over end. */
    @Override
    protected float getFlipDegrees(final EntityTaintSpider spider) {
        return DEATH_FLIP_DEGREES;
    }

    /** {@code :29-31}. */
    @Override
    public ResourceLocation getTextureLocation(final EntityTaintSpider spider) {
        return SPIDER_TEXTURE;
    }

    /**
     * The eye pass of {@code :33-55} — the mind spider's {@code
     * MindSpiderEyesLayer} shape with this file's figures: {@code
     * RenderType.eyes} is the additive, depth-blind eye shader (the {@code
     * :39-46} arms), drawn at {@link #EYES_LIGHT} in {@link #EYES_COLOR}.
     */
    static final class TaintSpiderEyesLayer
            extends EyesLayer<EntityTaintSpider, SpiderModel<EntityTaintSpider>> {

        private static final RenderType EYES = RenderType.eyes(SPIDER_EYES_TEXTURE);

        TaintSpiderEyesLayer(
                final RenderLayerParent<EntityTaintSpider, SpiderModel<EntityTaintSpider>> parent) {
            super(parent);
        }

        @Override
        public RenderType renderType() {
            return EYES;
        }

        @Override
        public void render(final PoseStack poseStack, final MultiBufferSource buffer,
                final int packedLight, final EntityTaintSpider spider, final float limbSwing,
                final float limbSwingAmount, final float partialTicks, final float ageInTicks,
                final float netHeadYaw, final float headPitch) {
            this.getParentModel().renderToBuffer(poseStack, buffer.getBuffer(EYES), EYES_LIGHT,
                    OverlayTexture.NO_OVERLAY, EYES_COLOR);
        }
    }
}
