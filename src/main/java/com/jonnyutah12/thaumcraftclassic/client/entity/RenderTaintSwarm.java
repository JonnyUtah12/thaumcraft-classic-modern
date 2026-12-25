package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSwarm;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * The taint swarm renderer — {@code thaumcraft:taintswarm} (TC-M7-03-s batch
 * 2). {@code ClientProxy.java:442} pairs {@code EntityTaintSwarm} with {@code
 * new RenderTaintSwarm()} — and {@code RenderTaintSwarm.java:13-21} is
 * {@code RenderLiving(null, 0.0F)} with both {@code doRender} overloads
 * EMPTY: the swarm is a particle cloud, the entity itself draws nothing.
 * 1.7.10's null-model {@code RenderLiving} twins to a plain {@link
 * EntityRenderer} with an empty {@link #render} — no model, no layer, no
 * shadow (the reference's shadow radius is 0.0F, {@code :14}).
 *
 * <p>The reference's texture getter ({@code :23-25}) returns {@code
 * AbstractClientPlayer.field_110314_b} — {@code locationStevePng}, the 1.7.10
 * default skin — which the empty draw never binds. The path is pinned as data
 * only (D-004); 1.21.1 moved the default skins to {@code
 * textures/entity/player/}, and neither path is ever bound here.</p>
 */
public class RenderTaintSwarm extends EntityRenderer<EntityTaintSwarm> {

    /**
     * {@code RenderTaintSwarm.java:24} — {@code AbstractClientPlayer
     * .locationStevePng}, {@code textures/entity/steve.png}: data only,
     * never bound (the draw is empty).
     */
    public static final ResourceLocation TEXTURE_NEVER_BOUND =
            ResourceLocation.withDefaultNamespace("textures/entity/steve.png");

    /** {@code RenderTaintSwarm.java:14} — {@code super(null, 0.0F)}. */
    public static final float SHADOW_RADIUS = 0.0F;

    public RenderTaintSwarm(final EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = SHADOW_RADIUS;
    }

    /** {@code :17-21} — both {@code doRender} overloads are empty; the swarm is particles. */
    @Override
    public void render(final EntityTaintSwarm entity, final float entityYaw, final float partialTicks,
            final PoseStack poseStack, final MultiBufferSource buffer, final int packedLight) {
    }

    /** {@code :23-25} — the never-bound getter, pinned as data. */
    @Override
    public ResourceLocation getTextureLocation(final EntityTaintSwarm entity) {
        return TEXTURE_NEVER_BOUND;
    }
}
