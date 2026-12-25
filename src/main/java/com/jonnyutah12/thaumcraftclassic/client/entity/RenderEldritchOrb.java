package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockCustomOreItem;
import com.jonnyutah12.thaumcraftclassic.entities.projectile.EntityEldritchOrb;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import java.util.Random;

/**
 * The eldritch orb renderer — {@code thaumcraft:eldritchorb} (TC-M7-03-s
 * batch 3, kanban {@code t_863fc1a5}). {@code ClientProxy.java:420} pairs
 * {@code EntityEldritchOrb} with {@code new RenderEldritchOrb()} — the
 * coverage gap note's {@code :458} citation was stale ({@code :458} is the
 * bottle-taint line); {@code :420} is the orb's true registration line.
 *
 * <p><b>What the original draws</b> ({@code RenderEldritchOrb.java:22-99}),
 * two passes:</p>
 * <ol>
 *   <li><b>twelve vertex-coloured triangles</b> ({@code :41-61}), each behind
 *       six random rotations ({@code :42-47}) accumulated on one matrix stack
 *       ({@code :39, :63} — the rotations COMPOUND across the loop, as here),
 *       with a {@code java.util.Random} seeded from the entity id ({@code :30})
 *       and a size scaled by {@code 30 / (min(tick, 10) / 10)} ({@code :51-52}
 *       — at tick 0 that divisor is a float infinity and the triangle
 *       collapses to nothing; the port keeps the same float arithmetic). The
 *       triangle's first vertex is white at alpha 255 ({@code :53-54}), the
 *       rest {@code BlockCustomOreItem.colors[5]} at alpha 0 ({@code :55-59});
 *       the reference submits FIVE vertices per {@code GL_TRIANGLES} draw, so
 *       the last two are dropped by GL — the drawn triangle is (origin, A, B)
 *       and the port emits exactly those three. Additive, untextured, depth
 *       writes off ({@code :32-38}). The fixed-function item lighting the
 *       reference enables ({@code :26}) has no shader twin — BD-170.</li>
 *   <li><b>a translucent particle sprite</b> ({@code :73-98}): column {@code
 *       (tick % 13) / 16 .. + 0.0624375} ({@code :78-79}), row {@code 0.1875
 *       .. + 0.0624375} ({@code :80-81}), blend {@code (SRC_ALPHA,
 *       ONE_MINUS_SRC_ALPHA)} ({@code :76}), scale 1 ({@code :88}), white at
 *       full alpha ({@code :85}).</li>
 * </ol>
 *
 * <p>The reference's {@code this.random.setSeed(187L)} ({@code :24}) is dead:
 * the draw uses the id-seeded local {@code Random}, never the field. Pinned
 * as {@link #DEAD_SEED} for the record. The texture getter ({@code :105-107})
 * returns the player skin while the draw binds the particle sheet — the port
 * names the bound sheet (BD-165/BD-166/BD-169 contract, recorded in BD-170).</p>
 *
 * <p>Rendered pixels are not proved here (no client, D-005); every figure is
 * pinned as data by {@code ProjectileRendererRegistrationTest}.</p>
 */
public class RenderEldritchOrb extends EntityRenderer<EntityEldritchOrb> {

    /** {@code :77} — {@code ParticleEngine.particleTexture}, the bound sheet. */
    public static final ResourceLocation PARTICLE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "textures/misc/particles.png");

    /** {@code :19} — {@code field_76989_e = 0.0F}: the orb casts no shadow. */
    public static final float SHADOW_RADIUS = 0.0F;

    /** {@code :24} — the dead field-seed; the draw seeds from the entity id. */
    public static final long DEAD_SEED = 187L;

    /** {@code :41} — twelve triangles. */
    public static final int TRIANGLE_COUNT = 12;
    /** {@code :27} — the spin term {@code tick / 80} added to the last Z rotation. */
    public static final float SPIN_DIVISOR = 80.0F;
    /** {@code :51-52} — the size divisor {@code 30 / (min(tick, 10) / 10)}. */
    public static final float SIZE_DIVISOR = 30.0F;
    /** {@code :51-52} — the age clamp inside the divisor. */
    public static final int SIZE_AGE_CLAMP = 10;
    /** {@code :49} — the triangle length {@code rand * 20 + 5} before the divisor. */
    public static final float FA_SPAN = 20.0F;
    /** {@code :49} — the triangle length base. */
    public static final float FA_BASE = 5.0F;
    /** {@code :50} — the triangle width {@code rand * 2 + 1} before the divisor. */
    public static final float F4_SPAN = 2.0F;
    /** {@code :50} — the triangle width base. */
    public static final float F4_BASE = 1.0F;
    /** {@code :55} — {@code BlockCustomOreItem.colors[5]}, the eldritch tint. */
    public static final int TRIANGLE_COLOR = BlockCustomOreItem.COLORS[5];

    /** {@code :78} — the sprite column cycles over 13 frames of a 16-column sheet. */
    public static final int SPRITE_CYCLE = 13;
    /** {@code :78} — the column index divides by 16. */
    public static final float SPRITE_COLUMNS = 16.0F;
    /** {@code :79, :81} — one sprite cell spans 0.0624375 of the sheet. */
    public static final float SPRITE_CELL = 0.0624375F;
    /** {@code :80} — the sprite row start. */
    public static final float ROW = 0.1875F;
    /** {@code :83-84} — the billboard quad spans one world unit. */
    public static final float QUAD_HALF = 0.5F;

    /** {@code :51-52} — the size divisor; a float infinity at tick 0, as in the reference. */
    public static float sizeDivisor(final int tickCount) {
        return SIZE_DIVISOR / (Math.min(tickCount, SIZE_AGE_CLAMP) / 10.0F);
    }

    /** {@code :78} — the billboard column start: {@code (tick % 13) / 16}. */
    public static float billboardUStart(final int tickCount) {
        return (tickCount % SPRITE_CYCLE) / SPRITE_COLUMNS;
    }

    public RenderEldritchOrb(final EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = SHADOW_RADIUS;
    }

    /** {@code :105-107} returned the player skin; the port names the bound sheet (BD-170). */
    @Override
    public ResourceLocation getTextureLocation(final EntityEldritchOrb entity) {
        return PARTICLE_TEXTURE;
    }

    @Override
    public void render(final EntityEldritchOrb entity, final float entityYaw, final float partialTicks,
            final PoseStack pose, final MultiBufferSource buffers, final int packedLightIn) {
        // :30 — the draw's randomness is seeded from the entity id (java.util.
        // Random, the reference's own class, so the sequence is identical).
        final Random random = new Random(entity.getId());
        // :27 — the spin term.
        final float spin = entity.tickCount / SPIN_DIVISOR;
        // :51-52 — the age-driven size divisor (infinity at tick 0).
        final float divisor = sizeDivisor(entity.tickCount);

        // ---- pass 1: the twelve triangles (:32-63) ----
        pose.pushPose();
        final VertexConsumer triangles = buffers.getBuffer(ProjectileRenderTypes.eldritchTriangles());
        final int tintR = (TRIANGLE_COLOR >> 16) & 0xFF;
        final int tintG = (TRIANGLE_COLOR >> 8) & 0xFF;
        final int tintB = TRIANGLE_COLOR & 0xFF;
        for (int i = 0; i < TRIANGLE_COUNT; i++) {
            // :42-47 — six random rotations, compounding on this stack.
            pose.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360.0F));
            pose.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360.0F));
            pose.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360.0F));
            pose.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360.0F + spin * 360.0F));

            // :49-52 — the triangle's length and width (f2 is the constant 0, :29).
            final float fa = (random.nextFloat() * FA_SPAN + FA_BASE) / divisor;
            final float f4 = (random.nextFloat() * F4_SPAN + F4_BASE) / divisor;

            // :53-59 — five vertices submitted, GL draws the first three and
            // drops the trailing pair; the drawn triangle is (origin, A, B).
            final PoseStack.Pose last = pose.last();
            triangles.addVertex(last, 0.0F, 0.0F, 0.0F).setColor(255, 255, 255, 255);
            triangles.addVertex(last, -0.866F * f4, fa, -0.5F * f4).setColor(tintR, tintG, tintB, 0);
            triangles.addVertex(last, 0.866F * f4, fa, -0.5F * f4).setColor(tintR, tintG, tintB, 0);
        }
        pose.popPose();

        // ---- pass 2: the translucent particle sprite (:73-98) ----
        pose.pushPose();
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        final float u0 = billboardUStart(entity.tickCount);
        final float u1 = u0 + SPRITE_CELL;                   // :79
        final float v1 = ROW;                                // :80
        final float v0 = v1 + SPRITE_CELL;                   // :81
        final VertexConsumer billboard = buffers.getBuffer(
                ProjectileRenderTypes.eldritchBillboard(PARTICLE_TEXTURE));
        final PoseStack.Pose last = pose.last();
        billboard.addVertex(last, -QUAD_HALF, -QUAD_HALF, 0.0F).setColor(255, 255, 255, 255).setUv(u0, v0).setLight(packedLightIn);
        billboard.addVertex(last, QUAD_HALF, -QUAD_HALF, 0.0F).setColor(255, 255, 255, 255).setUv(u1, v0).setLight(packedLightIn);
        billboard.addVertex(last, QUAD_HALF, QUAD_HALF, 0.0F).setColor(255, 255, 255, 255).setUv(u1, v1).setLight(packedLightIn);
        billboard.addVertex(last, -QUAD_HALF, QUAD_HALF, 0.0F).setColor(255, 255, 255, 255).setUv(u0, v1).setLight(packedLightIn);
        pose.popPose();
    }
}
