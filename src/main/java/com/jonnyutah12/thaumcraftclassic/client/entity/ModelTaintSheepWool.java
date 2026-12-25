package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSheep;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The tainted sheep's wool model — the port of {@code ModelTaintSheep1}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/models/
 * entities/ModelTaintSheep1.java}), the second model the reference hands to
 * {@code RenderTaintSheep} at {@code ClientProxy.java:447} and draws over the
 * body when the fleece pass fires. Its tree ({@code :13-31}): head tex(0,0)
 * box(-3,-4,-4,6,6,6) grown 0.6 at (0,6,-8); body tex(28,8) box(-4,-10,-7,
 * 8,16,6) grown 1.75 at (0,5,2); four legs tex(0,16) box(-2,0,-2,4,6,4) grown
 * 0.5 at (∓3,12,±7); 64x32. The animation law is the body model's — the same
 * quadruped swing and the same (dormant) eating overrides of {@code :33-42},
 * shared through {@link ModelTaintSheep#headGrowth} / {@link
 * ModelTaintSheep#headTilt} since the reference's two models carry the two
 * identical copies.
 */
public class ModelTaintSheepWool extends EntityModel<EntityTaintSheep> {

    /** The wool geometry's layer id — registered by {@code ModEntityRenderers}. */
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "taint_sheep_wool"), "main");

    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public ModelTaintSheepWool(final ModelPart root) {
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    /** The {@code ModelTaintSheep1} tree: 64x32, the grown fleece cubes. */
    public static LayerDefinition layer() {
        final MeshDefinition mesh = new MeshDefinition();
        final PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -4.0F, -4.0F, 6.0F, 6.0F, 6.0F,
                        new CubeDeformation(0.6F)),
                PartPose.offset(0.0F, 6.0F, -8.0F));   // :14-16
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(28, 8).addBox(-4.0F, -10.0F, -7.0F, 8.0F, 16.0F, 6.0F,
                        new CubeDeformation(1.75F)),
                PartPose.offset(0.0F, 5.0F, 2.0F));    // :17-19
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F,
                        new CubeDeformation(0.5F)),
                PartPose.offset(-3.0F, 12.0F, 7.0F));  // :20-23
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F,
                        new CubeDeformation(0.5F)),
                PartPose.offset(3.0F, 12.0F, 7.0F));   // :24-27
        root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F,
                        new CubeDeformation(0.5F)),
                PartPose.offset(-3.0F, 12.0F, -5.0F)); // :28-31 (field_78147_e)
        root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F,
                        new CubeDeformation(0.5F)),
                PartPose.offset(3.0F, 12.0F, -5.0F));  // :32-35 (field_78144_f)
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(final EntityTaintSheep sheep, final float limbSwing,
            final float limbSwingAmount, final float ageInTicks, final float netHeadYaw,
            final float headPitch) {
        this.head.xRot = headPitch * (float) (Math.PI / 180.0);
        this.head.yRot = netHeadYaw * (float) (Math.PI / 180.0);
        this.rightHindLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
        this.leftHindLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount;
        this.rightFrontLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount;
        this.leftFrontLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
        // ModelTaintSheep1.java:35-36, 41 — the same dormant overrides as the
        // body model (the client's sheepTimer is always 0; see ModelTaintSheep).
        this.head.y = ModelTaintSheep.HEAD_BASE_Y
                + ModelTaintSheep.headGrowth(0, 0.0F) * ModelTaintSheep.HEAD_GROWTH_LIFT;
        this.head.xRot = ModelTaintSheep.headTilt(0, 0.0F, headPitch * (float) (Math.PI / 180.0));
    }

    @Override
    public void renderToBuffer(final com.mojang.blaze3d.vertex.PoseStack poseStack,
            final com.mojang.blaze3d.vertex.VertexConsumer buffer, final int packedLight,
            final int packedOverlay, final int color) {
        // The ModelTaintSheep1 tree — the same six roots as the body model.
        this.head.render(poseStack, buffer, packedLight, packedOverlay, color);
        this.body.render(poseStack, buffer, packedLight, packedOverlay, color);
        this.rightFrontLeg.render(poseStack, buffer, packedLight, packedOverlay, color);
        this.leftFrontLeg.render(poseStack, buffer, packedLight, packedOverlay, color);
        this.rightHindLeg.render(poseStack, buffer, packedLight, packedOverlay, color);
        this.leftHindLeg.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
