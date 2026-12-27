package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.boss.EntityCultistPortal;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import com.jonnyutah12.thaumcraftclassic.client.render.BeaconQuadVertex;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The crimson portal renderer — Thaumcraft 4.2.3.5
 * {@code thaumcraft.client.renderers.entity.RenderCultistPortal}, bound at
 * {@code ClientProxy.java:453}. Card TC-M7-03-s (kanban {@code t_92d604b8}).
 *
 * <p><b>The draw.</b> The reference is a plain {@code Render} (no model): one
 * camera-facing quad of {@code cultist_portal.png} ({@code :22}), a 16-frame
 * strip played backwards at 20 fps ({@code :81-83} — {@code frame = 15 -
 * (nanoTime/50000000) % 16}), centred half the entity height up ({@code :51}) and
 * scaled by a growth term that eases in over 50 ticks ({@code :37}, {@code :50}),
 * a hurt wobble at 72°/tick ({@code :38-42}), a pulse wobble at 36°/tick
 * ({@code :44-48}), and a health-driven bob that dims the sheet as the portal
 * takes damage ({@code :52-57}). All of it is pure arithmetic and lives in
 * {@link #figures} so the registration test can pin every figure as data.</p>
 *
 * <p><b>The 1.21.1 twin.</b> The billboard axes of {@code :65-69}
 * ({@code ActiveRenderInfo} modelview/rot components) are the camera rotation —
 * {@code camera.rotation()} rotates the camera-space corner
 * {@code (±scale, ±scaley, 0)} into world space, which is exactly what those four
 * {@code Vec3} combinations encode. The blend state of {@code :60-62}
 * ({@code GL_BLEND}, {@code (SRC_ALPHA, ONE_MINUS_SRC_ALPHA)}, colour alpha) is
 * {@link RenderType#beaconBeam} — the platform's textured, alpha-blended,
 * per-vertex-colour world quad — drawn full-bright like the reference's
 * tessellator ({@code :74-91}). The {@code glDisable(GL_TEXTURE_2D)} of {@code :94}
 * has no per-draw twin in 1.21.1 and is dropped.</p>
 *
 * <p><b>Not ported.</b> The {@code BossStatus} line of {@code :30-32} is deferred
 * with every other boss bar in this lane (deviation row). The shadow fields of
 * {@code :25-26} are dead in the reference — {@code renderPortal} never calls
 * {@code super.doRender}, so no shadow is drawn — and stay dead here. The viewer
 * gate of {@code :63} (draw only when the render view is a player) is kept.</p>
 *
 * <p>Textures are referenced by path only (D-004).</p>
 */
public class RenderCultistPortal extends EntityRenderer<EntityCultistPortal> {

    /** {@code :22} — {@code textures/misc/cultist_portal.png}, a 16-frame strip. */
    public static final ResourceLocation PORTAL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/cultist_portal.png");

    /** {@code :25} — {@code field_76989_e = 0.1F}; dead (no shadow pass exists). */
    public static final float SHADOW_SIZE = 0.1F;
    /** {@code :26} — {@code field_76987_f = 0.5F}; dead with it. */
    public static final float SHADOW_STRENGTH = 0.5F;
    /** {@code :34-35} — {@code nanoTime / 50000000}: 20 fps. */
    public static final long TIME_DIVISOR = 50000000L;
    /** {@code :36} — the base vertical scale. */
    public static final float BASE_SCALE_Y = 1.5F;
    /** {@code :37} — the growth term caps at 50 ticks. */
    public static final int AGE_CAP = 50;
    /** {@code :50} — {@code e / 50.0F * 1.3F}. */
    public static final float GROW_SCALE = 1.3F;
    /** {@code :39} — the hurt wobble advances 72° per hurt tick. */
    public static final float HURT_ANGLE_DEG = 72.0F;
    /** {@code :40-41} — the hurt wobble: height −d/4, growth +6d. */
    public static final double HURT_WOBBLE_SCALE_DIV = 4.0;
    public static final double HURT_AGE_BONUS = 6.0;
    /** {@code :45} — the pulse wobble advances 36° per pulse tick. */
    public static final float PULSE_ANGLE_DEG = 36.0F;
    /** {@code :46-47} — the pulse wobble: height +d/4, growth +12d. */
    public static final double PULSE_WOBBLE_SCALE_DIV = 4.0;
    public static final double PULSE_AGE_BONUS = 12.0;
    /** {@code :52} — the health weight {@code m = (1 - health/max) / 3}. */
    public static final float HEALTH_WEIGHT_DIVISOR = 3.0F;
    /** {@code :53} — bob: {@code sin(ticks / (5 - 12m)) * m + m}. */
    public static final float BOB_A_DIVISOR = 5.0F;
    public static final float BOB_A_WEIGHT = 12.0F;
    /** {@code :54} — bob2: {@code sin(ticks / (6 - 15m)) * m + m}. */
    public static final float BOB_B_DIVISOR = 6.0F;
    public static final float BOB_B_WEIGHT = 15.0F;
    /** {@code :56-57} — the bobs shave the height by {@code bob/4} and the scale by {@code bob2/3}. */
    public static final float BOB_SCALEY_DIV = 4.0F;
    public static final float BOB_SCALE_DIV = 3.0F;
    /** {@code :81-83} — 16 frames, each 1/16 of the sheet, played backwards. */
    public static final int FRAME_COUNT = 16;
    public static final float FRAME_U = 0.0625F;

    public RenderCultistPortal(final EntityRendererProvider.Context context) {
        super(context);
    }

    /** The frame's figures: quad half-extents, alpha and the strip's left u. */
    public record PortalFigures(float scale, float scaleY, float alpha, float frameU) {
    }

    /**
     * {@code :34-57} and {@code :81-83} as pure arithmetic. {@code ticks} is the
     * entity's {@code tickCount} (1.7.10 {@code field_70173_aa}); {@code hurtTime}
     * the living-entity hurt flash counter (1.7.10 {@code field_70737_aN});
     * {@code pulse} the portal's own pulse countdown.
     */
    public static PortalFigures figures(final int ticks, final int hurtTime, final int pulse,
            final float health, final float maxHealth, final float partialTick, final long nanoTime) {
        final long time = nanoTime / TIME_DIVISOR; // :34-35
        float scaley = BASE_SCALE_Y;              // :36
        int e = (int) Math.min((float) AGE_CAP, ticks + partialTick); // :37
        if (hurtTime > 0) {                       // :38-42
            final double d = Math.sin(hurtTime * HURT_ANGLE_DEG * Math.PI / 180.0);
            scaley -= (float) (d / HURT_WOBBLE_SCALE_DIV);
            e = (int) (e + HURT_AGE_BONUS * d);
        }
        if (pulse > 0) {                          // :44-48
            final double d = Math.sin(pulse * PULSE_ANGLE_DEG * Math.PI / 180.0);
            scaley += (float) (d / PULSE_WOBBLE_SCALE_DIV);
            e = (int) (e + PULSE_AGE_BONUS * d);
        }
        final float scale = e / (float) AGE_CAP * GROW_SCALE; // :50
        final float m = (1.0F - health / maxHealth) / HEALTH_WEIGHT_DIVISOR; // :52
        final float bob = Mth.sin(ticks / (BOB_A_DIVISOR - BOB_A_WEIGHT * m)) * m + m;   // :53
        final float bob2 = Mth.sin(ticks / (BOB_B_DIVISOR - BOB_B_WEIGHT * m)) * m + m;  // :54
        final float alpha = 1.0F - bob;           // :55
        final float scaleY = scaley - bob / BOB_SCALEY_DIV; // :56
        final float scaleX = scale - bob2 / BOB_SCALE_DIV;  // :57
        final int frame = FRAME_COUNT - 1 - (int) (time % FRAME_COUNT); // :81
        return new PortalFigures(scaleX, scaleY, alpha, frame / (float) FRAME_COUNT); // :82-83
    }

    /** {@code :22} — the sheet. (The reference's {@code :103-105} returns the player
     * skin, a base-class leftover its draw never binds; the port names the real sheet.) */
    @Override
    public ResourceLocation getTextureLocation(final EntityCultistPortal portal) {
        return PORTAL_TEXTURE;
    }

    @Override
    public void render(final EntityCultistPortal portal, final float entityYaw, final float partialTick,
            final PoseStack poseStack, final MultiBufferSource bufferSource, final int packedLight) {
        // :30-32 — the boss bar: deferred with every other boss bar in this lane.
        // :63 — the reference draws only when the render view is a player.
        if (!(Minecraft.getInstance().getCameraEntity() instanceof Player)) {
            super.render(portal, entityYaw, partialTick, poseStack, bufferSource, packedLight);
            return;
        }
        final PortalFigures f = figures(portal.tickCount, portal.hurtTime, portal.getPulse(),
                portal.getHealth(), portal.getMaxHealth(), partialTick, System.nanoTime());
        final float centreY = portal.getBbHeight() / 2.0F; // :51
        final Quaternionf camera = this.entityRenderDispatcher.camera.rotation(); // :65-69
        poseStack.pushPose();
        final Matrix4f matrix = poseStack.last().pose();
        final VertexConsumer buffer = bufferSource.getBuffer(RenderType.beaconBeam(PORTAL_TEXTURE, true));
        final int alpha = (int) (255.0F * f.alpha()); // :62, :76
        // :87-90 — the four corners v1..v4; camera-space (±scale, ±scaley, 0) rotated
        // into the world, which is what the ActiveRenderInfo combinations encode.
        corner(buffer, matrix, camera, -1.0F, -1.0F, f, centreY, f.frameU() + FRAME_U, 0.0F, alpha);
        corner(buffer, matrix, camera, -1.0F, 1.0F, f, centreY, f.frameU() + FRAME_U, 1.0F, alpha);
        corner(buffer, matrix, camera, 1.0F, 1.0F, f, centreY, f.frameU(), 1.0F, alpha);
        corner(buffer, matrix, camera, 1.0F, -1.0F, f, centreY, f.frameU(), 0.0F, alpha);
        poseStack.popPose();
        super.render(portal, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    private static void corner(final VertexConsumer buffer, final Matrix4f matrix, final Quaternionf camera,
            final float sx, final float sy, final PortalFigures f, final float centreY,
            final float u, final float v, final int alpha) {
        final Vector3f off = camera.transform(new Vector3f(sx * f.scale(), sy * f.scaleY(), 0.0F));
        // The shared beacon-beam chain — including the Normal the BLOCK format
        // requires (crash-2026-12-28_10.14.31); see BeaconQuadVertex.
        BeaconQuadVertex.write(buffer, matrix, off.x(), off.y() + centreY, off.z(), u, v, alpha);
    }
}
