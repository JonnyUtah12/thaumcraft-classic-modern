package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSpore;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The taint spore renderer — {@code thaumcraft:taintspore} (TC-M7-03-s batch
 * 2). {@code ClientProxy.java:440} pairs {@code EntityTaintSpore} with {@code
 * new RenderTaintSpore()} — {@code RenderTaintSpore.java:18-20} is {@code
 * RenderLiving(new ModelTaintSpore(), 0.25F)}, so the twin is {@link
 * MobRenderer} over {@link ModelTaintSpore} with shadow 0.25.
 *
 * <p><b>The two hooks.</b> {@code RenderTaintSpore.java:26-39}
 * ({@code preRenderCallback}) scales the spore by {@code -0.12F * size}
 * modulated by a sine pulse — the negative scale mirrors the model, exactly
 * as the reference's {@code glScalef} did; 1.21.1's {@code PoseStack.scale}
 * takes negatives unchanged. The size rides the client ramp: while
 * {@code displaySize} trails {@code getSporeSize()} it gains {@code 0.02F *
 * partialTick} ({@code :32-34}). The twin is {@link #scale}. {@code :41-43}
 * returns 0 from {@code getDeathMaxRotation} — the spore never tips over dead
 * — the twin is {@link #getFlipDegrees}.</p>
 *
 * <p>Textures are referenced by path only (D-004); rendered pixels are not
 * provable on the dedicated-server harness (D-005).</p>
 */
public class RenderTaintSpore extends MobRenderer<EntityTaintSpore, ModelTaintSpore> {

    /** {@code RenderTaintSpore.java:16} — {@code rl}, the spore sheet. */
    public static final ResourceLocation SPORE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/taint_spore.png");

    /** {@code ClientProxy.java:440} via {@code RenderTaintSpore.java:19} — {@code 0.25F}. */
    public static final float SHADOW_RADIUS = 0.25F;
    /** {@code :36} — the size factor, {@code f3 = -0.12F}. */
    public static final float SIZE_FACTOR = -0.12F;
    /** {@code :33} — the display ramp step, {@code 0.02F * partialTick}. */
    public static final float RAMP_STEP = 0.02F;
    /** {@code :37} — the pulse amplitude, {@code 0.025F}. */
    public static final float PULSE_AMP = 0.025F;
    /** {@code :37} — the pulse tick frequency, {@code field_70173_aa * 0.075F}. */
    public static final float PULSE_FREQ = 0.075F;

    public RenderTaintSpore(final EntityRendererProvider.Context context) {
        // The lane's self-baked pattern (RenderFireBat).
        super(context, new ModelTaintSpore(ModelTaintSpore.layer().bakeRoot()), SHADOW_RADIUS);
    }

    /**
     * {@code :30-39} — the spore scale law. Returns {@code {x, y, z}}:
     * {@code -0.12F * f1} on every axis, minus the pulse on x and z, plus it
     * on y, where {@code f1} is the display size plus the in-flight ramp.
     */
    public static float[] sporeScale(final float displaySize, final int sporeSize,
            final float partialTick, final int tickCount) {
        float f1 = displaySize;
        if (displaySize < sporeSize) {
            f1 += RAMP_STEP * partialTick;
        }
        final float pulse = PULSE_AMP * Mth.sin(tickCount * PULSE_FREQ);
        final float base = SIZE_FACTOR * f1;
        return new float[]{base - pulse, base + pulse, base - pulse};
    }

    /** {@code :26-28} — the preRenderCallback twin. */
    @Override
    protected void scale(final EntityTaintSpore spore, final PoseStack poseStack, final float partialTick) {
        final float[] scale = sporeScale(spore.displaySize, spore.getSporeSize(),
                partialTick, spore.tickCount);
        poseStack.scale(scale[0], scale[1], scale[2]);
    }

    /** {@code :41-43} — {@code getDeathMaxRotation} returns 0: no death tip. */
    @Override
    protected float getFlipDegrees(final EntityTaintSpore entity) {
        return 0.0F;
    }

    /** {@code :22-24} — the getter names the spore sheet. */
    @Override
    public ResourceLocation getTextureLocation(final EntityTaintSpore entity) {
        return SPORE_TEXTURE;
    }
}
