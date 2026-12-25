package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSporeSwarmer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The taint spore swarmer model — the port of {@code ModelTaintSporeSwarmer}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/models/
 * entities/ModelTaintSporeSwarmer.java}, TC-M7-03-s batch 2). Two cubes share
 * the spore sheet: the outer shell tex(0,0) box(-8,0,-8,16,16,16) at
 * rotationPoint (0,0,0) ({@code :19-21}) and the inner core tex(0,32)
 * box(-8,-8,-8,16,16,16) at rotationPoint (0,16,0) ({@code :22-24}).
 * {@code func_78088_a} (:27-55) draws the shell inside a size-and-pulse
 * transform — translate 1.6 up, scale {@code -0.07F * displaySize} modulated
 * by the same 0.025-pulse as the plain spore, then half the y-scale back
 * down — at the full-bright lightmap ({@code :40-43}), and the core at the
 * entity's own brightness ({@code :46-51}). The shell sways on the spore's
 * law ({@code :57-65}); the core never moves. 1.21.1 carries the light per
 * vertex, so the two parts ride one pass with two light values
 * ({@link #renderToBuffer}); the alpha blend of {@code :31-32} is the
 * renderer's own {@code entityTranslucent}.</p>
 */
public class ModelTaintSporeSwarmer extends EntityModel<EntityTaintSporeSwarmer> {

    /** The swarmer geometry's layer id — registered by {@code ModEntityRenderers}. */
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "taint_spore_swarmer"), "main");

    /** {@code ModelTaintSporeSwarmer.java:35} — the shell size factor, {@code f3 = -0.07F}. */
    public static final float SIZE_FACTOR = -0.07F;
    /** {@code :36} — the pulse amplitude, shared with the plain spore. */
    public static final float PULSE_AMP = 0.025F;
    /** {@code :36} — the pulse tick frequency. */
    public static final float PULSE_FREQ = 0.075F;
    /** {@code :37} — the shell lift, {@code glTranslatef(0.0F, 1.6F, 0.0F)}. */
    public static final float SHELL_LIFT = 1.6F;
    /** {@code :33} — the sway amplitude while calm. */
    public static final float SWAY_INTENSITY = 0.02F;
    /** {@code :35 of the spore law} — the sway amplitude while hurt. */
    public static final float HURT_SWAY_INTENSITY = 0.04F;
    /** {@code :63} — the x-sway tick frequency. */
    public static final float SWAY_X_FREQ = 0.05F;
    /** {@code :64} — the z-sway tick frequency. */
    public static final float SWAY_Z_FREQ = 0.1F;
    /** {@code :40-43} — the shell lightmap, {@code 15728880}. */
    public static final int SHELL_LIGHT = LightTexture.FULL_BRIGHT;
    /** The shell draws uncoloured — the reference sets no colour on it. */
    public static final int SHELL_COLOR = 0xFFFFFFFF;

    private final ModelPart root;
    private final ModelPart cube;
    private final ModelPart cube2;
    private float shellScaleX;
    private float shellScaleY;
    private float shellScaleZ;

    public ModelTaintSporeSwarmer(final ModelPart root) {
        this.root = root;
        this.cube = root.getChild("cube");
        this.cube2 = root.getChild("cube2");
    }

    /** The {@code ModelTaintSporeSwarmer} tree: 64x64, shell and core. */
    public static LayerDefinition layer() {
        final MeshDefinition mesh = new MeshDefinition();
        final PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("cube", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-8.0F, 0.0F, -8.0F, 16.0F, 16.0F, 16.0F),   // :19-21
                PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("cube2", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-8.0F, -8.0F, -8.0F, 16.0F, 16.0F, 16.0F), // :22-24
                PartPose.offset(0.0F, 16.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /**
     * {@code :34-38} — the shell scale law: {@code -0.07F * displaySize} on
     * every axis, minus the pulse on x and z, plus it on y. Returns
     * {@code {x, y, z}}.
     */
    public static float[] shellScale(final float displaySize, final int tickCount) {
        final float pulse = PULSE_AMP * Mth.sin(tickCount * PULSE_FREQ);
        final float base = SIZE_FACTOR * displaySize;
        return new float[]{base - pulse, base + pulse, base - pulse};
    }

    @Override
    public void setupAnim(final EntityTaintSporeSwarmer entity, final float limbSwing,
            final float limbSwingAmount, final float ageInTicks, final float netHeadYaw, final float headPitch) {
        final float intensity = entity.hurtTime > 0 ? HURT_SWAY_INTENSITY : SWAY_INTENSITY;
        this.cube.xRot = intensity * Mth.sin(ageInTicks * SWAY_X_FREQ);   // :63
        this.cube.zRot = intensity * Mth.sin(ageInTicks * SWAY_Z_FREQ);   // :64
        final float[] scale = shellScale(entity.displaySize, entity.tickCount);
        this.shellScaleX = scale[0];
        this.shellScaleY = scale[1];
        this.shellScaleZ = scale[2];
    }

    /** {@code :33-52} — the shell at full bright under its transform, the core at world light. */
    @Override
    public void renderToBuffer(final PoseStack poseStack, final VertexConsumer vertexConsumer,
            final int packedLight, final int packedOverlay, final int color) {
        poseStack.pushPose();
        poseStack.translate(0.0F, SHELL_LIFT, 0.0F);
        poseStack.scale(this.shellScaleX, this.shellScaleY, this.shellScaleZ);
        poseStack.translate(0.0F, -this.shellScaleY / 2.0F, 0.0F);
        this.cube.render(poseStack, vertexConsumer, SHELL_LIGHT, packedOverlay, SHELL_COLOR);
        poseStack.popPose();
        this.cube2.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
