package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityPech;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.ArmedModel;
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
import net.minecraft.world.entity.HumanoidArm;

/**
 * The pech body model — Thaumcraft 4.2.3.5
 * {@code thaumcraft.client.renderers.models.entities.ModelPech}, transcribed
 * part for part from
 * {@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/models/entities/ModelPech.java}
 * (161 lines). Card TC-M7-03-s (kanban {@code t_92d604b8}).
 *
 * <p><b>Mirror flags are positional.</b> The house rule (see {@link ModelGolem}):
 * {@code field_78809_i = true} is read at {@code addBox} time, so only the parts
 * that set it BEFORE their box mirror — here {@code RightLeg} ({@code :30}) and
 * {@code RightArm} ({@code :68}). The flags set after a box ({@code Body :27},
 * {@code LeftLeg :41}, {@code Head :47}, {@code Jowls :54}, {@code LowerPack
 * :59}, {@code UpperPack :65}, {@code LeftArm :79}) mirror nothing.</p>
 *
 * <p><b>The swing feed.</b> The reference's attack-pose block ({@code :135-149})
 * reads {@code ModelBase.swingProgress} ({@code field_78095_p}), which 1.7.10's
 * {@code RenderLivingEntity} refills every frame from {@code
 * entity.getSwingProgress(partialTicks)}. 1.21.1's twin feed is {@code
 * prepareMobModel}, which is the only per-frame hook that still sees the partial
 * tick; the {@code > -9990.0F} guard of {@code :135} is kept verbatim (it is
 * always true under both feeds, exactly as in the reference).</p>
 *
 * <p><b>ArmedModel.</b> The reference draws the held item on the right arm
 * ({@code RenderPech.java:78} — {@code RightArm.render(0.0625F)}), and 1.21.1's
 * {@code ItemInHandLayer} reaches the arm through {@link ArmedModel#
 * translateToHand}; {@link #translateToHand} maps LEFT/RIGHT to the two arm
 * parts. The per-item GL transforms of {@code RenderPech.java:84-121} are the
 * 1.7.10 item transforms; 1.21.1 draws the held item through the item model's
 * own hand display context (deviation row).</p>
 *
 * <p>Textures are referenced by path only (D-004).</p>
 */
public class ModelPech extends EntityModel<EntityPech> implements ArmedModel {

    /** The pech layer: {@code thaumcraft:entity/pech}, {@code main}. */
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("thaumcraft", "entity/pech"), "main");

    /** {@code :112} — the jaw's base opening, PI/12. */
    public static final float JAW_BASE = (float) (Math.PI / 12.0);
    /** {@code :113} — the mumble term's amplitude (30 degrees). */
    public static final float JAW_MUMBLE_AMP = 0.34906587F;
    /** {@code :118-119} — the leg swing amplitude. */
    public static final float LEG_SWING_AMP = 1.4F;
    /** {@code :114-115} — the arm swing amplitude factor. */
    public static final float ARM_SWING_AMP = 0.5F;
    /** {@code :122-123} — the pack sway amplitude factor. */
    public static final float PACK_SWING_AMP = 0.125F;
    /** {@code :125-130} — the child pose: arm lift, leg tuck, leg splay. */
    public static final float CHILD_ARM_LIFT = (float) (-Math.PI / 5.0);
    /** {@code :127-128} — the child leg tuck. */
    public static final float CHILD_LEG_TUCK = (float) (-Math.PI * 2.0 / 5.0);
    /** {@code :129-130} — the child leg splay (right positive, left negative). */
    public static final float CHILD_LEG_SPLAY = (float) (Math.PI / 10.0);
    /** {@code :151-154} — the sneaking arm lift. */
    public static final float SNEAK_ARM_LIFT = 0.4F;
    /** {@code :156-159} — the idle arm sway: frequency factors and amplitudes. */
    public static final float IDLE_SWAY_FREQ = 0.09F;
    /** {@code :158-159} — the idle forward sway frequency. */
    public static final float IDLE_ROCK_FREQ = 0.067F;
    /** {@code :135} — the swing-progress guard floor, verbatim. */
    public static final float SWING_GUARD = -9990.0F;

    private final ModelPart body;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart head;
    private final ModelPart jowls;
    private final ModelPart lowerPack;
    private final ModelPart upperPack;
    private final ModelPart rightArm;
    private final ModelPart leftArm;

    /**
     * {@code ModelBase.swingProgress} ({@code field_78095_p}), fed per frame by
     * {@link #prepareMobModel} the way 1.7.10's {@code RenderLivingEntity} fed it.
     */
    private float swingProgress;

    public ModelPech(final ModelPart root) {
        this.body = root.getChild("Body");
        this.rightLeg = root.getChild("RightLeg");
        this.leftLeg = root.getChild("LeftLeg");
        this.head = root.getChild("Head");
        this.jowls = root.getChild("Jowls");
        this.lowerPack = root.getChild("LowerPack");
        this.upperPack = root.getChild("UpperPack");
        this.rightArm = root.getChild("RightArm");
        this.leftArm = root.getChild("LeftArm");
    }

    /**
     * The nine parts, transcribed from the constructor ({@code :20-81}). The
     * texture is 128x64 ({@code :21-22}; every per-part {@code func_78787_b(128,
     * 64)} restates the same size and is stated once here).
     */
    public static LayerDefinition layer() {
        final MeshDefinition mesh = new MeshDefinition();
        final PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("Body", CubeListBuilder.create()
                .texOffs(34, 12).addBox(-3.0F, 0.0F, 0.0F, 6, 10, 6, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 9.0F, -3.0F, 0.3129957F, 0.0F, 0.0F)); // :23-28
        root.addOrReplaceChild("RightLeg", CubeListBuilder.create().mirror() // :30 field_78809_i = true
                .texOffs(35, 1).addBox(-2.9F, 0.0F, 0.0F, 3, 6, 3, CubeDeformation.NONE),
                PartPose.offset(0.0F, 18.0F, 0.0F)); // :29-35
        root.addOrReplaceChild("LeftLeg", CubeListBuilder.create()
                .texOffs(35, 1).addBox(-0.1F, 0.0F, 0.0F, 3, 6, 3, CubeDeformation.NONE),
                PartPose.offset(0.0F, 18.0F, 0.0F)); // :36-42
        root.addOrReplaceChild("Head", CubeListBuilder.create()
                .texOffs(2, 11).addBox(-3.5F, -5.0F, -5.0F, 7, 5, 5, CubeDeformation.NONE),
                PartPose.offset(0.0F, 8.0F, 0.0F)); // :43-48
        root.addOrReplaceChild("Jowls", CubeListBuilder.create()
                .texOffs(1, 21).addBox(-4.0F, -1.0F, -6.0F, 8, 3, 5, CubeDeformation.NONE),
                PartPose.offset(0.0F, 8.0F, 0.0F)); // :49-54
        root.addOrReplaceChild("LowerPack", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, 0.0F, 0.0F, 10, 5, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 10.0F, 3.5F, 0.3013602F, 0.0F, 0.0F)); // :55-60
        root.addOrReplaceChild("UpperPack", CubeListBuilder.create()
                .texOffs(64, 1).addBox(-7.5F, -14.0F, 0.0F, 15, 14, 11, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 10.0F, 3.0F, 0.4537856F, 0.0F, 0.0F)); // :61-66
        root.addOrReplaceChild("RightArm", CubeListBuilder.create().mirror() // :68 field_78809_i = true
                .texOffs(52, 2).addBox(-2.0F, 0.0F, -1.0F, 2, 6, 2, CubeDeformation.NONE),
                PartPose.offset(-3.0F, 10.0F, -1.0F)); // :67-74
        root.addOrReplaceChild("LeftArm", CubeListBuilder.create()
                .texOffs(52, 2).addBox(0.0F, 0.0F, -1.0F, 2, 6, 2, CubeDeformation.NONE),
                PartPose.offset(3.0F, 10.0F, -1.0F)); // :75-80
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** {@code RenderLivingEntity}'s per-frame swing feed, in 1.21.1's hook. */
    @Override
    public void prepareMobModel(final EntityPech pech, final float limbSwing, final float limbSwingAmount,
            final float partialTick) {
        super.prepareMobModel(pech, limbSwing, limbSwingAmount, partialTick);
        this.swingProgress = pech.getSwingProgress(partialTick);
    }

    /** {@code func_78087_a:102-159}, transcribed term for term. */
    @Override
    public void setupAnim(final EntityPech pech, final float limbSwing, final float limbSwingAmount,
            final float ageInTicks, final float netHeadYaw, final float headPitch) {
        // :103-104 — the head follows the look (degrees to radians, as the reference divides).
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        // :105-108 — the mumble level, read through the port's getter (EntityPech.java:391).
        final float mumble = pech.getMumble();
        // :110-113 — the jaw: head pose + walk bob + the mumble opening.
        jowls.yRot = head.yRot;
        jowls.xRot = head.xRot
                + (JAW_BASE + Mth.cos(limbSwing * 0.6662F) * limbSwingAmount * 0.25F)
                + JAW_MUMBLE_AMP * Math.abs(Mth.sin(mumble));
        // :114-117 — the arms swing in antiphase.
        rightArm.xRot = Mth.cos(limbSwing * 0.6662F + Mth.PI) * 2.0F * limbSwingAmount * ARM_SWING_AMP;
        leftArm.xRot = Mth.cos(limbSwing * 0.6662F) * 2.0F * limbSwingAmount * ARM_SWING_AMP;
        rightArm.zRot = 0.0F;
        leftArm.zRot = 0.0F;
        // :118-121 — the legs swing in antiphase.
        rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * LEG_SWING_AMP * limbSwingAmount;
        leftLeg.xRot = Mth.cos(limbSwing * 0.6662F + Mth.PI) * LEG_SWING_AMP * limbSwingAmount;
        rightLeg.yRot = 0.0F;
        leftLeg.yRot = 0.0F;
        // :122-123 — the lower pack sways with the walk.
        lowerPack.yRot = Mth.cos(limbSwing * 0.6662F) * 2.0F * limbSwingAmount * PACK_SWING_AMP;
        lowerPack.zRot = Mth.cos(limbSwing * 0.6662F) * 2.0F * limbSwingAmount * PACK_SWING_AMP;
        // :124-131 — the child pose (ModelBase.isChild, field_78093_q).
        if (pech.isBaby()) {
            rightArm.xRot += CHILD_ARM_LIFT;
            leftArm.xRot += CHILD_ARM_LIFT;
            rightLeg.xRot = CHILD_LEG_TUCK;
            leftLeg.xRot = CHILD_LEG_TUCK;
            rightLeg.yRot = CHILD_LEG_SPLAY;
            leftLeg.yRot = -CHILD_LEG_SPLAY;
        }
        // :133-134.
        rightArm.yRot = 0.0F;
        leftArm.yRot = 0.0F;
        // :135-149 — the attack swing, fed by prepareMobModel.
        if (this.swingProgress > SWING_GUARD) {
            float f6 = this.swingProgress;
            rightArm.yRot += body.yRot;   // :137
            leftArm.yRot += body.yRot;    // :138
            leftArm.xRot += body.yRot;    // :139 — the reference adds the BODY yaw here
            f6 = 1.0F - f6;
            f6 *= f6;
            f6 *= f6;
            f6 = 1.0F - f6;
            final float f7 = Mth.sin(f6 * Mth.PI);
            final float f8 = Mth.sin(this.swingProgress * Mth.PI) * -(head.xRot - 0.7F) * 0.75F;
            rightArm.xRot -= f7 * 1.2F + f8;      // :146
            rightArm.yRot += body.yRot * 2.0F;    // :147
            rightArm.zRot = Mth.sin(this.swingProgress * Mth.PI) * -0.4F; // :148
        }
        // :151-154 — the sneaking arm lift (func_70093_af = isSneaking = isCrouching).
        if (pech.isCrouching()) {
            rightArm.xRot += SNEAK_ARM_LIFT;
            leftArm.xRot += SNEAK_ARM_LIFT;
        }
        // :156-159 — the idle sway.
        rightArm.zRot += Mth.cos(ageInTicks * IDLE_SWAY_FREQ) * 0.05F + 0.05F;
        leftArm.zRot -= Mth.cos(ageInTicks * IDLE_SWAY_FREQ) * 0.05F + 0.05F;
        rightArm.xRot += Mth.sin(ageInTicks * IDLE_ROCK_FREQ) * 0.05F;
        leftArm.xRot -= Mth.sin(ageInTicks * IDLE_ROCK_FREQ) * 0.05F;
    }

    /**
     * The held-item seam: {@code RenderPech.java:78} hangs the item off the
     * right arm; 1.21.1's {@code ItemInHandLayer} asks this model for the arm.
     */
    @Override
    public void translateToHand(final HumanoidArm side, final PoseStack poseStack) {
        if (side == HumanoidArm.RIGHT) {
            this.rightArm.translateAndRotate(poseStack);
        } else {
            this.leftArm.translateAndRotate(poseStack);
        }
    }

    @Override
    public void renderToBuffer(final PoseStack poseStack, final VertexConsumer buffer, final int packedLight,
            final int packedOverlay, final int color) {
        // :84-93 — the reference's own part order.
        body.render(poseStack, buffer, packedLight, packedOverlay, color);
        rightLeg.render(poseStack, buffer, packedLight, packedOverlay, color);
        leftLeg.render(poseStack, buffer, packedLight, packedOverlay, color);
        head.render(poseStack, buffer, packedLight, packedOverlay, color);
        jowls.render(poseStack, buffer, packedLight, packedOverlay, color);
        lowerPack.render(poseStack, buffer, packedLight, packedOverlay, color);
        upperPack.render(poseStack, buffer, packedLight, packedOverlay, color);
        rightArm.render(poseStack, buffer, packedLight, packedOverlay, color);
        leftArm.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
