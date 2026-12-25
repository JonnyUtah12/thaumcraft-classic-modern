package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.projectile.EntityPechBlast;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * The pech-blast renderer — {@code thaumcraft:pechblast} (TC-M7-03-s batch 3,
 * kanban {@code t_863fc1a5}). {@code ClientProxy.java:425} pairs {@code
 * EntityPechBlast} with {@code new RenderPechBlast()} — and {@code
 * RenderPechBlast.java:14-15} is an EMPTY {@code renderEntityAt}: the blast
 * itself draws nothing (its visible body is the FX lane's particles), the
 * renderer exists only to suppress the shadow beyond its 0.1F radius. The
 * 1.21.1 twin is a plain {@link EntityRenderer} with an empty {@link #render}
 * — the {@code RenderTaintSwarm} precedent ({@code ClientProxy.java:442}).
 *
 * <p>The reference's texture getter ({@code RenderPechBlast.java:21-23})
 * returns {@code AbstractClientPlayer.field_110314_b} — {@code
 * locationStevePng}, the 1.7.10 default skin — which the empty draw never
 * binds. The path is pinned as data only (D-004); 1.21.1 moved the default
 * skins to {@code textures/entity/player/}, and neither path is ever bound
 * here.</p>
 */
public class RenderPechBlast extends EntityRenderer<EntityPechBlast> {

    /**
     * {@code RenderPechBlast.java:22} — {@code AbstractClientPlayer
     * .field_110314_b} ({@code textures/entity/steve.png}): data only, never
     * bound (the draw is empty).
     */
    public static final ResourceLocation TEXTURE_NEVER_BOUND =
            ResourceLocation.withDefaultNamespace("textures/entity/steve.png");

    /** {@code RenderPechBlast.java:11} — {@code field_76989_e = 0.1F}. */
    public static final float SHADOW_RADIUS = 0.1F;

    public RenderPechBlast(final EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = SHADOW_RADIUS;
    }

    /** {@code :14-15} — the empty draw; the blast is particles, not geometry. */
    @Override
    public void render(final EntityPechBlast entity, final float entityYaw, final float partialTicks,
            final PoseStack poseStack, final MultiBufferSource buffer, final int packedLight) {
    }

    /** {@code :21-23} — the never-bound getter, pinned as data. */
    @Override
    public ResourceLocation getTextureLocation(final EntityPechBlast entity) {
        return TEXTURE_NEVER_BOUND;
    }
}
