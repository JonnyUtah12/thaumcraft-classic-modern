package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSheep;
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
 * The tainted sheep's body model — the port of {@code ModelTaintSheep2}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/models/
 * entities/ModelTaintSheep2.java}, TC-M7-03-s batch 1). The reference model
 * is a {@code ModelQuadruped(12, 0)} whose head and body are replaced: head
 * tex(0,0) box(-3,-4,-6,6,6,8) at (0,6,-8) ({@code :14-16}), body tex(28,8)
 * box(-4,-10,-7,8,16,6) at (0,5,2) ({@code :17-19}), legs the inherited
 * tex(0,16) box(-2,0,-2,4,6,4) at (∓3,12,±7) — the same points the wool
 * model restates at {@code ModelTaintSheep1.java:20-31}. The sheet is 64x32
 * (the {@code ModelQuadruped} texture size), and the walk law is the
 * platform's own quadruped swing ({@code QuadrupedModel.setupAnim}: head
 * follows the look, legs swing on {@code limbSwing} with the diagonal
 * pairing) — the reference's inherited {@code ModelQuadruped
 * .setLivingAnimations} is the same law with the half-cycle phase label
 * swapped, which is the same gait.
 *
 * <p><b>The eating animation is dead in the original, and the port keeps it
 * dead.</b> {@code ModelTaintSheep2.func_78086_a} (:22-26) sets the head's
 * posY to {@code 6 + func_44003_c(pt) * 9} and its xRot to {@code
 * func_44002_d(pt)} ({@code :28-31}), reading the sheep's {@code sheepTimer}
 * — but {@code EntityTaintSheep.func_70619_bc} (:67-70) overwrites {@code
 * sheepTimer} with the convert-grass goal's counter EVERY tick on BOTH sides,
 * and a goal only ever runs on the server, so the client's counter is always
 * 0 and the byte-10 start event's 40 is zeroed on the next tick. The
 * observable original is a sheep whose head never dips, and the port
 * reproduces exactly that: {@link #headGrowth} and {@link #headTilt} are the
 * reference's laws of {@code EntityTaintSheep.java:112-128} ported whole and
 * pinned by test, and the runtime call site passes the timer the client can
 * actually have — 0 — so growth is 0 and the tilt is the plain head pitch.
 * Wiring a live timer would be a deviation from the original, not toward it.</p>
 */
public class ModelTaintSheep extends EntityModel<EntityTaintSheep> {

    /** The body geometry's layer id — registered by {@code ModEntityRenderers}. */
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "taint_sheep"), "main");

    /** {@code ModelTaintSheep2.java:15} — the head's base rotation-point y. */
    public static final float HEAD_BASE_Y = 6.0F;
    /** {@code ModelTaintSheep2.java:24} — {@code 6.0F + growth * 9.0F}. */
    public static final float HEAD_GROWTH_LIFT = 9.0F;

    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public ModelTaintSheep(final ModelPart root) {
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    /** The {@code ModelTaintSheep2} tree: 64x32, head/body/legs, no arms. */
    public static LayerDefinition layer() {
        final MeshDefinition mesh = new MeshDefinition();
        final PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -4.0F, -6.0F, 6.0F, 6.0F, 8.0F),
                PartPose.offset(0.0F, 6.0F, -8.0F));   // :14-16
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(28, 8).addBox(-4.0F, -10.0F, -7.0F, 8.0F, 16.0F, 6.0F),
                PartPose.offset(0.0F, 5.0F, 2.0F));    // :17-19
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F),
                PartPose.offset(-3.0F, 12.0F, 7.0F));  // ModelQuadruped(12,0) legs
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F),
                PartPose.offset(3.0F, 12.0F, 7.0F));
        root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F),
                PartPose.offset(-3.0F, 12.0F, -5.0F));
        root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F),
                PartPose.offset(3.0F, 12.0F, -5.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(final EntityTaintSheep sheep, final float limbSwing,
            final float limbSwingAmount, final float ageInTicks, final float netHeadYaw,
            final float headPitch) {
        // The platform quadruped law (QuadrupedModel.setupAnim) — the same
        // diagonal gait the reference's inherited ModelQuadruped swings.
        this.head.xRot = headPitch * (float) (Math.PI / 180.0);
        this.head.yRot = netHeadYaw * (float) (Math.PI / 180.0);
        this.rightHindLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
        this.leftHindLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount;
        this.rightFrontLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount;
        this.leftFrontLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
        // ModelTaintSheep2.java:24-25, 30 — the eating overrides, with the
        // timer the client actually has (see the class doc: always 0).
        this.head.y = HEAD_BASE_Y + headGrowth(0, 0.0F) * HEAD_GROWTH_LIFT;
        this.head.xRot = headTilt(0, 0.0F, headPitch * (float) (Math.PI / 180.0));
    }

    @Override
    public void renderToBuffer(final com.mojang.blaze3d.vertex.PoseStack poseStack,
            final com.mojang.blaze3d.vertex.VertexConsumer buffer, final int packedLight,
            final int packedOverlay, final int color) {
        // The ModelTaintSheep2 tree: head, body and the four legs, all
        // root-level (the reference's ModelQuadruped renders the same set).
        this.head.render(poseStack, buffer, packedLight, packedOverlay, color);
        this.body.render(poseStack, buffer, packedLight, packedOverlay, color);
        this.rightFrontLeg.render(poseStack, buffer, packedLight, packedOverlay, color);
        this.leftFrontLeg.render(poseStack, buffer, packedLight, packedOverlay, color);
        this.rightHindLeg.render(poseStack, buffer, packedLight, packedOverlay, color);
        this.leftHindLeg.render(poseStack, buffer, packedLight, packedOverlay, color);
    }

    /**
     * {@code EntityTaintSheep.func_44003_c} (lines 112-121): the head-dip
     * growth — 0 while idle, 1 through the bite (ticks 4..36), a quarter-tick
     * ramp in ({@code (timer - pt) / 4}) and out ({@code -(timer - 40 - pt) /
     * 4}). Ported as data; the live call site passes timer 0 (class doc).
     */
    public static float headGrowth(final int sheepTimer, final float partialTick) {
        if (sheepTimer <= 0) {
            return 0.0F;
        }
        if (sheepTimer >= 4 && sheepTimer <= 36) {
            return 1.0F;
        }
        if (sheepTimer < 4) {
            return (sheepTimer - partialTick) / 4.0F;
        }
        return -(sheepTimer - 40 - partialTick) / 4.0F;
    }

    /**
     * {@code EntityTaintSheep.func_44002_d} (lines 123-132): the head tilt —
     * {@code PI/5 + 0.2199115 * sin(var2 * 28.7)} with {@code var2 =
     * (timer - 4 - pt) / 32} through the bite, a flat {@code PI/5} for the
     * ramp ticks, and the entity's head pitch otherwise.
     */
    public static float headTilt(final int sheepTimer, final float partialTick,
            final float headPitchRadians) {
        if (sheepTimer > 4 && sheepTimer <= 36) {
            final float var2 = (sheepTimer - 4 - partialTick) / 32.0F;
            return (float) (Math.PI / 5) + 0.2199115F * Mth.sin(var2 * 28.7F);
        }
        if (sheepTimer > 0) {
            return (float) (Math.PI / 5);
        }
        return headPitchRadians;
    }
}
