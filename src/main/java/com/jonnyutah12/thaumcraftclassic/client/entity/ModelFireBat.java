package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityFireBat;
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
 * The firebat body model — Thaumcraft 4.2.3.5
 * {@code thaumcraft.client.renderers.models.entities.ModelFireBat}, transcribed
 * part for part from
 * {@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/models/entities/ModelFireBat.java}
 * (90 lines, read whole). TC-M7-03-s sibling slice (kanban {@code t_155b7018}).
 *
 * <p><b>It is NOT the platform's bat.</b> 1.21.1's {@code BatModel} is a
 * 32x32-texture model with different boxes and an animation system
 * ({@code BatAnimation}); the reference's {@code ModelFireBat} is the 1.7.10
 * {@code ModelBat} geometry on a 64x64 sheet ({@code :19-20}) plus one extra
 * child the vanilla model lacks — the {@code tex(0, 34)} chest strip
 * ({@code :33}). So the geometry is self-baked here under the mod's own layer
 * id, exactly as {@link ModelPech} and {@link ModelEldritchCrab} self-bake.</p>
 *
 * <p><b>Mirror flags are positional</b> (the house rule, see {@link ModelPech}):
 * {@code field_78809_i = true} is read at {@code addBox} time, so the mirrored
 * parts are exactly the left ear ({@code :26-28}), the left wing
 * ({@code :40-42}) and the left outer wing ({@code :44-47}) — each sets the
 * flag before its box.</p>
 *
 * <p><b>The animation feed.</b> The reference's {@code render} receives
 * {@code timeInTicks = ticksExisted + partialTicks} from 1.7.10's
 * {@code RenderLivingEntity}, which is exactly what 1.21.1's {@code
 * setupAnim} gets as {@code ageInTicks}; {@code netHeadYaw}/{@code headPitch}
 * arrive in degrees on both platforms and are converted with the reference's
 * own divisor expression, verbatim.</p>
 *
 * <p>Textures are referenced by path only (D-004).</p>
 */
public class ModelFireBat extends EntityModel<EntityFireBat> {

    /** The firebat layer: {@code thaumcraft:entity/firebat}, {@code main}. */
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("thaumcraft", "entity/firebat"), "main");

    /** {@code :49-51} — {@code getBatSize()} is the constant 36. */
    public static final int BAT_SIZE = 36;

    /** The reference's degree-to-radian divisor, {@code / (180.0F / PI)}. */
    public static final float DEG_TO_RAD_DIVISOR = 180.0F / (float) Math.PI;

    // ------------------------------------------------- flying-pose figures

    /** {@code :79} — the body's base tilt, {@code PI / 4}. */
    public static final float FLY_BODY_TILT_BASE = (float) (Math.PI / 4);
    /** {@code :79} — the tilt bob's tick factor, {@code sin(par4 * 0.1F)}. */
    public static final float FLY_BODY_TILT_FREQ = 0.1F;
    /** {@code :79} — the tilt bob's amplitude, {@code * 0.15F}. */
    public static final float FLY_BODY_TILT_AMP = 0.15F;
    /** {@code :81} — the wing flap's tick factor, {@code sin(par4 * 1.3F)}. */
    public static final float FLY_WING_FLAP_FREQ = 1.3F;
    /** {@code :81} — the wing flap's amplitude, {@code * PI * 0.25F}. */
    public static final float FLY_WING_FLAP_AMP = (float) (Math.PI * 0.25);
    /** {@code :83-84} — the outer wings follow at half the inner wing's angle. */
    public static final float FLY_OUTER_WING_FACTOR = 0.5F;

    // -------------------------------------------------- hanging-pose figures

    /** {@code :60} — the hanging body lies flat: {@code rotX = PI}. */
    public static final float HANG_BODY_TILT = (float) Math.PI;
    /** {@code :62} — the hanging right wing's tilt, {@code -PI / 20}. */
    public static final float HANG_WING_TILT = (float) (-Math.PI / 20);
    /** {@code :62} — the hanging right wing's sweep, {@code -PI * 2 / 5}. */
    public static final float HANG_WING_SWEEP = (float) (-Math.PI * 2.0 / 5.0);
    /** {@code :63} — the hanging outer right wing's literal angle. */
    public static final float HANG_OUTER_WING_SWEEP = -1.7278761F;

    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightWing;
    private final ModelPart outerRightWing;
    private final ModelPart leftWing;
    private final ModelPart outerLeftWing;

    public ModelFireBat(final ModelPart root) {
        this.head = root.getChild("Head");
        this.body = root.getChild("Body");
        this.rightWing = this.body.getChild("RightWing");
        this.outerRightWing = this.rightWing.getChild("OuterRightWing");
        this.leftWing = this.body.getChild("LeftWing");
        this.outerLeftWing = this.leftWing.getChild("OuterLeftWing");
    }

    /**
     * The six parts and their hierarchy, transcribed from the constructor
     * ({@code :21-48}). The texture is 64x64 ({@code :19-20}). The wings hang
     * off the body and the outer wings off the wings ({@code :49-52}); the
     * outer wings' rotation points ({@code :37, :45}) are their part offsets.
     */
    public static LayerDefinition layer() {
        final MeshDefinition mesh = new MeshDefinition();
        final PartDefinition root = mesh.getRoot();
        // batHead (:21-28): tex(0,0) box(-3,-3,-3,6,6,6); ears tex(24,0),
        // the left one mirrored (:26-28).
        final PartDefinition head = root.addOrReplaceChild("Head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        head.addOrReplaceChild("RightEar", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-4.0F, -6.0F, -2.0F, 3.0F, 4.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        head.addOrReplaceChild("LeftEar", CubeListBuilder.create().mirror()
                .texOffs(24, 0).addBox(1.0F, -6.0F, -2.0F, 3.0F, 4.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        // batBody (:29-33): tex(0,16) box(-3,4,-3,6,12,6) plus the chest
        // strip child tex(0,34) box(-5,16,0,10,6,1) (:33).
        final PartDefinition body = root.addOrReplaceChild("Body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-3.0F, 4.0F, -3.0F, 6.0F, 12.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("Chest", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-5.0F, 16.0F, 0.0F, 10.0F, 6.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        // batRightWing (:34-35) + outer (:36-38, rotation point -12,1,1.5).
        final PartDefinition rightWing = body.addOrReplaceChild("RightWing", CubeListBuilder.create()
                .texOffs(42, 0).addBox(-12.0F, 1.0F, 1.5F, 10.0F, 16.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        rightWing.addOrReplaceChild("OuterRightWing", CubeListBuilder.create()
                .texOffs(24, 16).addBox(-8.0F, 1.0F, 0.0F, 8.0F, 12.0F, 1.0F), PartPose.offset(-12.0F, 1.0F, 1.5F));
        // batLeftWing (:39-42, mirrored) + outer (:43-47, mirrored, rp 12,1,1.5).
        final PartDefinition leftWing = body.addOrReplaceChild("LeftWing", CubeListBuilder.create().mirror()
                .texOffs(42, 0).addBox(2.0F, 1.0F, 1.5F, 10.0F, 16.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        leftWing.addOrReplaceChild("OuterLeftWing", CubeListBuilder.create().mirror()
                .texOffs(24, 16).addBox(0.0F, 1.0F, 0.0F, 8.0F, 12.0F, 1.0F), PartPose.offset(12.0F, 1.0F, 1.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** {@code :79} — the flying body's tilt: {@code PI/4 + sin(age*0.1)*0.15}. */
    public static float bodyTilt(final float ageInTicks) {
        return FLY_BODY_TILT_BASE + Mth.sin(ageInTicks * FLY_BODY_TILT_FREQ) * FLY_BODY_TILT_AMP;
    }

    /** {@code :81} — the flying right wing's flap: {@code sin(age*1.3)*PI*0.25}. */
    public static float wingFlap(final float ageInTicks) {
        return Mth.sin(ageInTicks * FLY_WING_FLAP_FREQ) * FLY_WING_FLAP_AMP;
    }

    /**
     * {@code :54-78} — the two pose branches, transcribed verbatim. The
     * hanging branch flips the whole body ({@code body.rotX = PI}, head
     * {@code zRot = PI}), sweeps the wings up against the ceiling and keeps
     * the head yaw tracking inverted ({@code PI - netHeadYaw}); the flying
     * branch tilts the body 45 degrees with a slow bob and flaps the wings.
     * The reference renders only {@code batHead} and {@code batBody}
     * ({@code :86-87}) — both are root children here, so the standard
     * {@code renderToBuffer} draws exactly those two trees.
     */
    @Override
    public void setupAnim(final EntityFireBat bat, final float limbSwing, final float limbSwingAmount,
            final float ageInTicks, final float netHeadYaw, final float headPitch) {
        if (bat.getIsBatHanging()) {
            // :55-64
            this.head.xRot = headPitch / DEG_TO_RAD_DIVISOR;
            this.head.yRot = (float) Math.PI - netHeadYaw / DEG_TO_RAD_DIVISOR;
            this.head.zRot = (float) Math.PI;
            this.head.setPos(0.0F, -2.0F, 0.0F);
            this.rightWing.setPos(-3.0F, 0.0F, 3.0F);
            this.leftWing.setPos(3.0F, 0.0F, 3.0F);
            this.body.xRot = HANG_BODY_TILT;
            this.rightWing.xRot = HANG_WING_TILT;
            this.rightWing.yRot = HANG_WING_SWEEP;
            this.outerRightWing.yRot = HANG_OUTER_WING_SWEEP;
            this.leftWing.xRot = this.rightWing.xRot;
            this.leftWing.yRot = -this.rightWing.yRot;
            this.outerLeftWing.yRot = -this.outerRightWing.yRot;
        } else {
            // :65-78
            this.head.xRot = headPitch / DEG_TO_RAD_DIVISOR;
            this.head.yRot = netHeadYaw / DEG_TO_RAD_DIVISOR;
            this.head.zRot = 0.0F;
            this.head.setPos(0.0F, 0.0F, 0.0F);
            this.rightWing.setPos(0.0F, 0.0F, 0.0F);
            this.leftWing.setPos(0.0F, 0.0F, 0.0F);
            this.body.xRot = bodyTilt(ageInTicks);
            this.body.yRot = 0.0F;
            this.rightWing.yRot = wingFlap(ageInTicks);
            this.leftWing.yRot = -this.rightWing.yRot;
            this.outerRightWing.yRot = this.rightWing.yRot * FLY_OUTER_WING_FACTOR;
            this.outerLeftWing.yRot = -this.rightWing.yRot * FLY_OUTER_WING_FACTOR;
        }
    }

    @Override
    public void renderToBuffer(final com.mojang.blaze3d.vertex.PoseStack poseStack,
            final com.mojang.blaze3d.vertex.VertexConsumer buffer, final int packedLight,
            final int packedOverlay, final int color) {
        // :86-87 — the reference renders exactly two roots; the wings ride the
        // body and the outer wings ride the wings (1.21.1 renders children).
        this.head.render(poseStack, buffer, packedLight, packedOverlay, color);
        this.body.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
