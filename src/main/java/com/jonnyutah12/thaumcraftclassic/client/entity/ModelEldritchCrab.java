package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityEldritchCrab;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
 * The eldritch crab body model — Thaumcraft 4.2.3.5
 * {@code thaumcraft.client.renderers.models.entities.ModelEldritchCrab},
 * transcribed part for part from
 * {@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/models/entities/ModelEldritchCrab.java}
 * (179 lines). Card TC-M7-03-s (kanban {@code t_92d604b8}).
 *
 * <p><b>MCP names (stable_11).</b> {@code func_78789_a} = {@code addBox} →
 * {@code CubeListBuilder.addBox}; {@code func_78793_a} = {@code setRotationPoint}
 * → {@link PartPose#offset}; {@code setRotation(x,y,z)} → {@link PartPose#rotation};
 * {@code field_78809_i = true} before a box = {@code mirror} →
 * {@code CubeListBuilder.mirror()} (the house rule of {@link ModelGolem}: the flag
 * is read at box time, so only {@code LClaw1} (:65) and {@code LClaw0} (:69) are
 * mirrored here); {@code field_78090_t}/{@code field_78091_u} = the 128x64
 * texture size (:33-34) → the one {@link LayerDefinition#create} call.</p>
 *
 * <p><b>The shell swap.</b> {@code func_78088_a:112-116} draws {@code TailHelm}
 * when {@code hasHelm()} and {@code TailBare} otherwise — the two tail boxes
 * share a pivot and only one is ever drawn. The port keeps both parts and drives
 * their {@code visible} flags from {@link EntityEldritchCrab#hasShell()} (the
 * port's name for the reference's helm flag, {@code EntityEldritchCrab.java:182})
 * in {@link #setupAnim}, which is 1.21.1's per-frame seam.</p>
 *
 * <p><b>Animation.</b> {@code func_78087_a:145-177} is transcribed verbatim: the
 * eight leg bases, the {@code f9}/{@code f10} cosine swing added to both y and z
 * of each leg pair, the tail sway, and the claw idle that reads
 * {@code entity.ticksExisted} ({@code field_70173_aa}) — in 1.21.1 that raw tick
 * count is {@code entity.tickCount}, read the same way the reference reads it
 * (no partial tick on the claw terms).</p>
 *
 * <p>Textures are referenced by path only (D-004); the sheets live in the
 * local-build overlay ({@code docs/asset-mapping.csv}).</p>
 */
public class ModelEldritchCrab extends EntityModel<EntityEldritchCrab> {

    /** The crab layer: {@code thaumcraft:entity/eldritch_crab}, {@code main}. */
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("thaumcraft", "entity/eldritch_crab"),
                    "main");

    /** {@code :146-153} — the eight leg base y/z rotations, ±0.2094395 and ±0.4363323. */
    public static final float LEG_YAW = 0.2094395F;
    /** {@code :146-153} — the same base's roll. */
    public static final float LEG_ROLL = 0.4363323F;
    /** {@code :154-155} — the swing cosine's frequency factor and amplitude. */
    public static final float SWING_FREQ = 0.6662F;
    /** {@code :154-155} — the swing amplitude. */
    public static final float SWING_AMP = 0.4F;
    /** {@code :172-173} — the tail sway amplitude factors. */
    public static final float TAIL_SWING_Y = 0.125F;
    /** {@code :174-177} — the claw idle: base pitch, tick divisors, amplitudes. */
    public static final float CLAW_BASE_PITCH = 0.3141593F;
    /** {@code :174} — the right claw's tick divisor. */
    public static final float CLAW_TICKS_R = 4.0F;
    /** {@code :175} — the left claw's tick divisor (the reference's own asymmetry). */
    public static final float CLAW_TICKS_L = 4.1F;
    /** {@code :174-175} — the claw pitch swing amplitude. */
    public static final float CLAW_PITCH_AMP = 0.25F;
    /** {@code :176-177} — the claw1 pitch amplitude. */
    public static final float CLAW1_PITCH_AMP = 0.125F;

    private final ModelPart tailHelm;
    private final ModelPart tailBare;
    private final ModelPart rfLeg1;
    private final ModelPart rClaw1;
    private final ModelPart head1;
    private final ModelPart rClaw0;
    private final ModelPart rClaw2;
    private final ModelPart lClaw2;
    private final ModelPart lClaw1;
    private final ModelPart rArm;
    private final ModelPart torso;
    private final ModelPart rrLeg1;
    private final ModelPart head0;
    private final ModelPart lrLeg1;
    private final ModelPart lfLeg1;
    private final ModelPart rrLeg0;
    private final ModelPart rfLeg0;
    private final ModelPart lfLeg0;
    private final ModelPart lrLeg0;
    private final ModelPart lClaw0;
    private final ModelPart lArm;

    public ModelEldritchCrab(final ModelPart root) {
        this.tailHelm = root.getChild("TailHelm");
        this.tailBare = root.getChild("TailBare");
        this.rfLeg1 = root.getChild("RFLeg1");
        this.rClaw1 = root.getChild("RClaw1");
        this.head1 = root.getChild("Head1");
        this.rClaw0 = root.getChild("RClaw0");
        this.rClaw2 = root.getChild("RClaw2");
        this.lClaw2 = root.getChild("LClaw2");
        this.lClaw1 = root.getChild("LClaw1");
        this.rArm = root.getChild("RArm");
        this.torso = root.getChild("Torso");
        this.rrLeg1 = root.getChild("RRLeg1");
        this.head0 = root.getChild("Head0");
        this.lrLeg1 = root.getChild("LRLeg1");
        this.lfLeg1 = root.getChild("LFLeg1");
        this.rrLeg0 = root.getChild("RRLeg0");
        this.rfLeg0 = root.getChild("RFLeg0");
        this.lfLeg0 = root.getChild("LFLeg0");
        this.lrLeg0 = root.getChild("LRLeg0");
        this.lClaw0 = root.getChild("LClaw0");
        this.lArm = root.getChild("LArm");
    }

    /**
     * The twenty-one parts, transcribed from the constructor ({@code :32-107}).
     * The texture is 128x64 ({@code :33-34}); every box uses zero deformation
     * (the reference passes no scale argument to any {@code addBox}).
     */
    public static LayerDefinition layer() {
        final MeshDefinition mesh = new MeshDefinition();
        final PartDefinition root = mesh.getRoot();
        // :33-34 — textureSize(128, 64) is stated once, at LayerDefinition.create.
        root.addOrReplaceChild("TailHelm", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -4.5F, -0.4F, 9, 9, 9, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 18.0F, 0.0F, 0.1047198F, 0.0F, 0.0F)); // :35-38
        root.addOrReplaceChild("TailBare", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-4.0F, -4.0F, -0.4F, 8, 8, 8, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 18.0F, 0.0F, 0.1047198F, 0.0F, 0.0F)); // :39-42
        root.addOrReplaceChild("RClaw1", CubeListBuilder.create()
                .texOffs(0, 47).addBox(-2.0F, -1.0F, -5.066667F, 4, 3, 5, CubeDeformation.NONE),
                PartPose.offset(-6.0F, 15.5F, -10.0F)); // :43-44
        root.addOrReplaceChild("Head1", CubeListBuilder.create()
                .texOffs(0, 38).addBox(-2.0F, -1.5F, -9.066667F, 4, 4, 1, CubeDeformation.NONE),
                PartPose.offset(0.0F, 18.0F, 0.0F)); // :46-48
        root.addOrReplaceChild("RClaw0", CubeListBuilder.create()
                .texOffs(0, 55).addBox(-2.0F, -2.5F, -3.066667F, 4, 5, 3, CubeDeformation.NONE),
                PartPose.offset(-6.0F, 17.0F, -7.0F)); // :49-51
        root.addOrReplaceChild("RClaw2", CubeListBuilder.create()
                .texOffs(14, 54).addBox(-1.5F, -1.0F, -4.066667F, 3, 2, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-6.0F, 18.5F, -10.0F, 0.3141593F, 0.0F, 0.0F)); // :52-55
        root.addOrReplaceChild("RArm", CubeListBuilder.create()
                .texOffs(44, 4).addBox(-1.0F, -1.0F, -5.066667F, 2, 2, 6, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-3.0F, 17.0F, -4.0F, 0.0F, 0.7504916F, 0.0F)); // :56-59
        root.addOrReplaceChild("LClaw2", CubeListBuilder.create()
                .texOffs(14, 54).addBox(-1.5F, -1.0F, -4.066667F, 3, 2, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(6.0F, 18.5F, -10.0F, 0.3141593F, 0.0F, 0.0F)); // :60-63
        root.addOrReplaceChild("LClaw1", CubeListBuilder.create().mirror() // :65 field_78809_i = true
                .texOffs(0, 47).addBox(-2.0F, -1.0F, -5.066667F, 4, 3, 5, CubeDeformation.NONE),
                PartPose.offset(6.0F, 15.5F, -10.0F)); // :66-67
        root.addOrReplaceChild("LClaw0", CubeListBuilder.create().mirror() // :69 field_78809_i = true
                .texOffs(0, 55).addBox(-2.0F, -2.5F, -3.066667F, 4, 5, 3, CubeDeformation.NONE),
                PartPose.offset(6.0F, 17.0F, -7.0F)); // :70-71
        root.addOrReplaceChild("LArm", CubeListBuilder.create()
                .texOffs(44, 4).addBox(-1.0F, -1.0F, -4.066667F, 2, 2, 6, CubeDeformation.NONE),
                PartPose.offsetAndRotation(4.0F, 17.0F, -5.0F, 0.0F, -0.7504916F, 0.0F)); // :72-75
        root.addOrReplaceChild("Torso", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-3.5F, -3.5F, -6.066667F, 7, 7, 6, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 18.0F, 0.0F, 0.0523599F, 0.0F, 0.0F)); // :76-79
        root.addOrReplaceChild("Head0", CubeListBuilder.create()
                .texOffs(0, 31).addBox(-2.5F, -2.0F, -8.066667F, 5, 5, 2, CubeDeformation.NONE),
                PartPose.offset(0.0F, 18.0F, 0.0F)); // :80-82
        root.addOrReplaceChild("RRLeg1", CubeListBuilder.create()
                .texOffs(36, 4).addBox(-4.5F, 1.0F, -0.9F, 2, 5, 2, CubeDeformation.NONE),
                PartPose.offset(-4.0F, 20.0F, -1.5F)); // :83-85
        root.addOrReplaceChild("RFLeg1", CubeListBuilder.create()
                .texOffs(36, 4).addBox(-5.0F, 1.0F, -1.066667F, 2, 5, 2, CubeDeformation.NONE),
                PartPose.offset(-4.0F, 20.0F, -3.5F)); // :86-88
        root.addOrReplaceChild("LRLeg1", CubeListBuilder.create()
                .texOffs(36, 4).addBox(2.5F, 1.0F, -0.9F, 2, 5, 2, CubeDeformation.NONE),
                PartPose.offset(4.0F, 20.0F, -1.5F)); // :89-91
        root.addOrReplaceChild("LFLeg1", CubeListBuilder.create()
                .texOffs(36, 4).addBox(3.0F, 1.0F, -1.066667F, 2, 5, 2, CubeDeformation.NONE),
                PartPose.offset(4.0F, 20.0F, -3.5F)); // :92-94
        root.addOrReplaceChild("RRLeg0", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-4.5F, -1.0F, -0.9F, 6, 2, 2, CubeDeformation.NONE),
                PartPose.offset(-4.0F, 20.0F, -1.5F)); // :95-97
        root.addOrReplaceChild("RFLeg0", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-5.0F, -1.0F, -1.066667F, 6, 2, 2, CubeDeformation.NONE),
                PartPose.offset(-4.0F, 20.0F, -3.5F)); // :98-100
        root.addOrReplaceChild("LFLeg0", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-1.0F, -1.0F, -1.066667F, 6, 2, 2, CubeDeformation.NONE),
                PartPose.offset(4.0F, 20.0F, -3.5F)); // :101-103
        root.addOrReplaceChild("LRLeg0", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-1.5F, -1.0F, -0.9F, 6, 2, 2, CubeDeformation.NONE),
                PartPose.offset(4.0F, 20.0F, -1.5F)); // :104-106
        return LayerDefinition.create(mesh, 128, 64);
    }

    /**
     * {@code func_78087_a:145-177}. The reference's {@code par1}/{@code par2} are
     * the limb swing and its amount — 1.21.1's {@code limbSwing}/{@code
     * limbSwingAmount}; the claw terms read the raw tick count ({@code
     * entity.field_70173_aa:174-177}), which is {@code entity.tickCount}.
     */
    @Override
    public void setupAnim(final EntityEldritchCrab crab, final float limbSwing, final float limbSwingAmount,
            final float ageInTicks, final float netHeadYaw, final float headPitch) {
        // :146-153 — the eight leg bases.
        rrLeg1.xRot = 0.0F; rrLeg1.yRot = LEG_YAW; rrLeg1.zRot = LEG_ROLL;
        rfLeg1.xRot = 0.0F; rfLeg1.yRot = -LEG_YAW; rfLeg1.zRot = LEG_ROLL;
        lrLeg1.xRot = 0.0F; lrLeg1.yRot = -LEG_YAW; lrLeg1.zRot = -LEG_ROLL;
        lfLeg1.xRot = 0.0F; lfLeg1.yRot = LEG_YAW; lfLeg1.zRot = -LEG_ROLL;
        rrLeg0.xRot = 0.0F; rrLeg0.yRot = LEG_YAW; rrLeg0.zRot = LEG_ROLL;
        rfLeg0.xRot = 0.0F; rfLeg0.yRot = -LEG_YAW; rfLeg0.zRot = LEG_ROLL;
        lfLeg0.xRot = 0.0F; lfLeg0.yRot = LEG_YAW; lfLeg0.zRot = -LEG_ROLL;
        lrLeg0.xRot = 0.0F; lrLeg0.yRot = -LEG_YAW; lrLeg0.zRot = -LEG_ROLL;
        // :154-155 — the two swing phases (the second offset by PI).
        final float f9 = -Mth.cos(limbSwing * SWING_FREQ * 2.0F) * SWING_AMP * limbSwingAmount;
        final float f10 = -Mth.cos(limbSwing * SWING_FREQ * 2.0F + Mth.PI) * SWING_AMP * limbSwingAmount;
        // :156-171 — the same term added to y and to z of each leg pair.
        rrLeg1.yRot += f9; rrLeg0.yRot += f9;
        lrLeg1.yRot += -f9; lrLeg0.yRot += -f9;
        rfLeg1.yRot += f10; rfLeg0.yRot += f10;
        lfLeg1.yRot += -f10; lfLeg0.yRot += -f10;
        rrLeg1.zRot += f9; rrLeg0.zRot += f9;
        lrLeg1.zRot += -f9; lrLeg0.zRot += -f9;
        rfLeg1.zRot += f10; rfLeg0.zRot += f10;
        lfLeg1.zRot += -f10; lfLeg0.zRot += -f10;
        // :172-173 — the tail sway (both tail copies share it).
        final float tail = Mth.cos(limbSwing * SWING_FREQ) * 2.0F * limbSwingAmount * TAIL_SWING_Y;
        tailBare.yRot = tailHelm.yRot = tail;
        final float tailZ = Mth.cos(limbSwing * SWING_FREQ) * limbSwingAmount * TAIL_SWING_Y;
        tailBare.zRot = tailHelm.zRot = tailZ;
        // :174-177 — the claw idle, read off the raw tick count.
        final int ticks = crab.tickCount;
        rClaw2.xRot = CLAW_BASE_PITCH - Mth.sin(ticks / CLAW_TICKS_R) * CLAW_PITCH_AMP;
        lClaw2.xRot = CLAW_BASE_PITCH + Mth.sin(ticks / CLAW_TICKS_L) * CLAW_PITCH_AMP;
        rClaw1.xRot = Mth.sin(ticks / CLAW_TICKS_R) * CLAW1_PITCH_AMP;
        lClaw1.xRot = -Mth.sin(ticks / CLAW_TICKS_L) * CLAW1_PITCH_AMP;
        // :112-116 — the shell swap: exactly one tail copy draws.
        final boolean shell = crab.hasShell();
        tailHelm.visible = shell;
        tailBare.visible = !shell;
    }

    @Override
    public void renderToBuffer(final PoseStack poseStack, final VertexConsumer buffer, final int packedLight,
            final int packedOverlay, final int color) {
        // The reference's func_78088_a draws the twenty-one parts in its own
        // order (:118-136); the baked root walks them in registration order,
        // which is the same set — box order is not a depth signal in 1.21.1.
        tailHelm.render(poseStack, buffer, packedLight, packedOverlay, color);
        tailBare.render(poseStack, buffer, packedLight, packedOverlay, color);
        rfLeg1.render(poseStack, buffer, packedLight, packedOverlay, color);
        rClaw1.render(poseStack, buffer, packedLight, packedOverlay, color);
        head1.render(poseStack, buffer, packedLight, packedOverlay, color);
        rClaw0.render(poseStack, buffer, packedLight, packedOverlay, color);
        rClaw2.render(poseStack, buffer, packedLight, packedOverlay, color);
        lClaw2.render(poseStack, buffer, packedLight, packedOverlay, color);
        lClaw1.render(poseStack, buffer, packedLight, packedOverlay, color);
        rArm.render(poseStack, buffer, packedLight, packedOverlay, color);
        torso.render(poseStack, buffer, packedLight, packedOverlay, color);
        rrLeg1.render(poseStack, buffer, packedLight, packedOverlay, color);
        head0.render(poseStack, buffer, packedLight, packedOverlay, color);
        lrLeg1.render(poseStack, buffer, packedLight, packedOverlay, color);
        lfLeg1.render(poseStack, buffer, packedLight, packedOverlay, color);
        rrLeg0.render(poseStack, buffer, packedLight, packedOverlay, color);
        rfLeg0.render(poseStack, buffer, packedLight, packedOverlay, color);
        lfLeg0.render(poseStack, buffer, packedLight, packedOverlay, color);
        lrLeg0.render(poseStack, buffer, packedLight, packedOverlay, color);
        lClaw0.render(poseStack, buffer, packedLight, packedOverlay, color);
        lArm.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
