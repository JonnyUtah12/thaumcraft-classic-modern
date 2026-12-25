package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.entities.projectile.EntityGolemOrb;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The golem-orb renderer — {@code thaumcraft:golemorb} (TC-M7-03-s batch 3,
 * kanban {@code t_863fc1a5}). {@code ClientProxy.java:421} pairs {@code
 * EntityGolemOrb} with {@code new RenderElectricOrb()}; the same reference
 * class also serves {@code EntityShockOrb} ({@code :423}), but only the golem
 * orb is on this port's roster.
 *
 * <p><b>What the original draws</b> ({@code RenderElectricOrb.java:22-56}):
 * one additively blended, camera-facing quad of the TC particle sheet —
 * column {@code (1 + tick % 6) / 8 .. + 0.125} ({@code :29-30}), row {@code
 * 0.875 .. + 0.125}, or {@code 0.75 .. + 0.125} when the orb's {@code red}
 * flag is set ({@code :32-34}) — at alpha 0.8 ({@code :40}), scaled by {@code
 * 1 + sin(tick / 5) * 0.2 + 0.2} ({@code :43-44}), at light 220 ({@code :46}),
 * no shadow ({@code :19}).</p>
 *
 * <p><b>The texture getter names the sheet the draw binds.</b> The reference's
 * {@code func_110775_a} returns the default player skin ({@code :62-64}) —
 * a value its draw never binds; the bound sheet is {@code ParticleEngine
 * .particleTexture} ({@code :28}). The port returns the particle sheet, the
 * BD-165/BD-166/BD-169 contract: name what the draw binds, not the dead
 * base-class value. Recorded as BD-170.</p>
 *
 * <p>Rendered pixels are not proved here (no client, D-005); every figure
 * above is pinned as data by {@code ProjectileRendererRegistrationTest}.</p>
 */
public class RenderElectricOrb extends EntityRenderer<EntityGolemOrb> {

    /** {@code :28} — {@code ParticleEngine.particleTexture}, the bound sheet. */
    public static final ResourceLocation PARTICLE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "textures/misc/particles.png");

    /** {@code :19} — {@code field_76989_e = 0.0F}: the orb casts no shadow. */
    public static final float SHADOW_RADIUS = 0.0F;

    /** {@code :29} — the sprite column cycles over 6 frames. */
    public static final int SPRITE_CYCLE = 6;
    /** {@code :29} — the column index divides by 8 (the sheet's 8 columns). */
    public static final float SPRITE_COLUMNS = 8.0F;
    /** {@code :30, :36} — one sprite cell spans 0.125 of the sheet. */
    public static final float SPRITE_CELL = 0.125F;
    /** {@code :33} — the plain orb's sprite row start. */
    public static final float ROW_PLAIN = 0.875F;
    /** {@code :34} — the red (doubled-damage) orb's sprite row start. */
    public static final float ROW_RED = 0.75F;

    /** {@code :40} — {@code glColor4f(1, 1, 1, 0.8F)}. */
    public static final float ALPHA = 0.8F;
    /** {@code :38-39} — the quad spans one world unit about the orb. */
    public static final float QUAD_HALF = 0.5F;

    /** {@code :43} — the bob's period divisor. */
    public static final float BOB_PERIOD = 5.0F;
    /** {@code :43} — the bob's amplitude. */
    public static final float BOB_AMPLITUDE = 0.2F;
    /** {@code :43} — the bob's base offset. */
    public static final float BOB_BASE = 0.2F;

    /** {@code :46} — {@code func_78380_c(220)}: raw 220 = block 12, sky 13. */
    public static final int LIGHT_RAW = 220;

    /** The 1.21.1 packing of the reference's raw 220 (block 12, sky 13). */
    public static int packedLight() {
        return LightTexture.pack(12, 13);
    }

    /** {@code :29} — the sprite column start: {@code (1 + tick % 6) / 8}. */
    public static float columnStart(final int tickCount) {
        return (1 + tickCount % SPRITE_CYCLE) / SPRITE_COLUMNS;
    }

    /** {@code :32-34} — the sprite row start, branched on the {@code red} flag. */
    public static float rowStart(final boolean red) {
        return red ? ROW_RED : ROW_PLAIN;
    }

    /** {@code :43} — {@code sin(tick / 5) * 0.2 + 0.2}; the scale is {@code 1 + bob}. */
    public static float bob(final int tickCount) {
        return Mth.sin(tickCount / BOB_PERIOD) * BOB_AMPLITUDE + BOB_BASE;
    }

    public RenderElectricOrb(final EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = SHADOW_RADIUS;
    }

    /** {@code :62-64} returned the player skin; the port names the bound sheet (BD-170). */
    @Override
    public ResourceLocation getTextureLocation(final EntityGolemOrb entity) {
        return PARTICLE_TEXTURE;
    }

    @Override
    public void render(final EntityGolemOrb entity, final float entityYaw, final float partialTicks,
            final PoseStack pose, final MultiBufferSource buffers, final int packedLightIn) {
        // :41-42 — the camera-facing rotation (180 - camYaw about Y, -camPitch
        // about X) is exactly the dispatcher's cameraOrientation in 1.21.1
        // (the RenderWisp precedent).
        pose.pushPose();
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        // :43-44 — glScalef(1 + bob, 1 + bob, 1 + bob).
        final float scale = 1.0F + bob(entity.tickCount);
        pose.scale(scale, scale, scale);

        final float u0 = columnStart(entity.tickCount);
        final float u1 = u0 + SPRITE_CELL;                    // :30
        final float v1 = rowStart(entity.isRed());           // :31-34
        final float v0 = v1 + SPRITE_CELL;                   // :36

        // :45-52 — the tessellator quad, colour (1,1,1,0.8) at light 220.
        final VertexConsumer buffer = buffers.getBuffer(
                ProjectileRenderTypes.electricOrb(PARTICLE_TEXTURE));
        final PoseStack.Pose last = pose.last();
        final int alpha = Math.round(ALPHA * 255.0F);
        final int light = packedLight();
        buffer.addVertex(last, -QUAD_HALF, -QUAD_HALF, 0.0F).setColor(255, 255, 255, alpha).setUv(u0, v0).setLight(light);
        buffer.addVertex(last, QUAD_HALF, -QUAD_HALF, 0.0F).setColor(255, 255, 255, alpha).setUv(u1, v0).setLight(light);
        buffer.addVertex(last, QUAD_HALF, QUAD_HALF, 0.0F).setColor(255, 255, 255, alpha).setUv(u1, v1).setLight(light);
        buffer.addVertex(last, -QUAD_HALF, QUAD_HALF, 0.0F).setColor(255, 255, 255, alpha).setUv(u0, v1).setLight(light);

        pose.popPose();
    }
}
