package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSpore;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The taint spore model — the port of {@code ModelTaintSpore}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/models/
 * entities/ModelTaintSpore.java}, TC-M7-03-s batch 2). One part carries both
 * cubes — tex(0,0) box(-6,2,-6,12,12,12) and tex(0,0) box(-8,0,-8,16,16,16)
 * ({@code :16-18}) — lifted to rotationPoint (0, 24, 0) ({@code :19}), and
 * {@code func_78087_a} (:32-40) sways it on {@code intensity * sin(ageInTicks
 * * 0.05F)} and {@code intensity * sin(ageInTicks * 0.1F)} with intensity
 * 0.02, or 0.04 while the hurt flash runs. The model-wide alpha blend
 * ({@code :25-26}) is 1.21.1's own {@code entityTranslucent} render type.
 * The size and pulse scale ride the renderer's {@code scale} hook
 * ({@link RenderTaintSpore}), the twin of {@code RenderTaintSpore
 * .func_77041_b}.</p>
 */
public class ModelTaintSpore extends EntityModel<EntityTaintSpore> {

    /** The spore geometry's layer id — registered by {@code ModEntityRenderers}. */
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "taint_spore"), "main");

    /** {@code ModelTaintSpore.java:33} — the calm sway amplitude. */
    public static final float SWAY_INTENSITY = 0.02F;
    /** {@code :35} — the hurt sway amplitude. */
    public static final float HURT_SWAY_INTENSITY = 0.04F;
    /** {@code :38} — the x-sway tick frequency. */
    public static final float SWAY_X_FREQ = 0.05F;
    /** {@code :39} — the z-sway tick frequency. */
    public static final float SWAY_Z_FREQ = 0.1F;
    /** {@code :19} — the cube's rotationPoint y. */
    public static final float CUBE_Y = 24.0F;

    private final ModelPart root;
    private final ModelPart cube;

    public ModelTaintSpore(final ModelPart root) {
        this.root = root;
        this.cube = root.getChild("cube");
    }

    /** The {@code ModelTaintSpore} tree: 64x64, one part, two cubes. */
    public static LayerDefinition layer() {
        final MeshDefinition mesh = new MeshDefinition();
        final PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("cube", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, 2.0F, -6.0F, 12.0F, 12.0F, 12.0F)   // :17
                        .texOffs(0, 0).addBox(-8.0F, 0.0F, -8.0F, 16.0F, 16.0F, 16.0F),   // :18
                PartPose.offset(0.0F, CUBE_Y, 0.0F));                                     // :19
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** {@code :33-35} — the hurt flash doubles the sway. */
    public static float swayIntensity(final int hurtTime) {
        return hurtTime > 0 ? HURT_SWAY_INTENSITY : SWAY_INTENSITY;
    }

    @Override
    public void setupAnim(final EntityTaintSpore entity, final float limbSwing, final float limbSwingAmount,
            final float ageInTicks, final float netHeadYaw, final float headPitch) {
        final float intensity = swayIntensity(entity.hurtTime);
        this.cube.xRot = intensity * Mth.sin(ageInTicks * SWAY_X_FREQ);   // :38
        this.cube.zRot = intensity * Mth.sin(ageInTicks * SWAY_Z_FREQ);   // :39
    }

    /** {@code :22-30} — the plain draw: blend is the render type's, the cube rides the light. */
    @Override
    public void renderToBuffer(final com.mojang.blaze3d.vertex.PoseStack poseStack,
            final com.mojang.blaze3d.vertex.VertexConsumer vertexConsumer,
            final int packedLight, final int packedOverlay, final int color) {
        this.root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
