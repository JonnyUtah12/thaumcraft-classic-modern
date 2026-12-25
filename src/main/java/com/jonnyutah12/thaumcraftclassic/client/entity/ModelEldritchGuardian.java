package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityEldritchGuardian;
import com.jonnyutah12.thaumcraftclassic.entities.monster.boss.EntityEldritchWarden;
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
import net.minecraft.world.entity.monster.Monster;

/**
 * The eldritch guardian / warden body model — Thaumcraft 4.2.3.5
 * {@code thaumcraft.client.renderers.models.entities.ModelEldritchGuardian},
 * transcribed part for part from
 * {@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/models/entities/ModelEldritchGuardian.java}
 * (508 lines). Card TC-M7-03-s (kanban {@code t_92d604b8}).
 *
 * <p><b>Why {@code Monster}.</b> The reference binds this one model to both the
 * guardian and the warden, which in the reference tree are siblings under
 * {@code EntityThaumcraftBoss}-ish bases ({@code EntityEldritchGuardian.java},
 * {@code EntityEldritchWarden.java:54}); the port keeps that sibling shape
 * ({@code EntityEldritchGuardian extends Monster}, {@code EntityEldritchWarden
 * extends EntityThaumcraftBoss extends Monster}), so the model is parameterized
 * on the shared {@code Monster} and reads the two {@code armLift} fields through
 * {@code instanceof}, exactly as {@code func_78087_a:486-495} does.</p>
 *
 * <p><b>The hood eye.</b> {@code HoodEye} is a root-level part that the main
 * draw never renders — {@code func_78088_a} lists every other part and draws
 * {@code HoodEye} only inside the warden glow block ({@code :455-468}, additive
 * blend, pulsing lightmap {@code 195 + sin(ticks/3)*15 + 15}, {@code glScaled
 * 1.01}). The port keeps {@link #hoodEye()} as a part the glow {@code
 * RenderLayer} of {@link RenderEldritchGuardian} draws on its own pass; the
 * pulse figure is {@link #wardenGlowLight(int)}, pinned as data.</p>
 *
 * <p><b>The fade.</b> The reference fades the whole body with {@code
 * glColor4f(1,1,1,base)} around {@code super.doRender} ({@code
 * RenderEldritchGuardian.java:123}). 1.21.1 hands the main draw a fixed opaque
 * colour ({@code LivingEntityRenderer.java:127-128}), so the port uses the
 * model-prepare seam the mind spider established ({@code RenderMindSpider.FadeModel}):
 * the renderer writes {@link #setFadeColor} per frame and {@link #renderToBuffer}
 * consumes it.</p>
 *
 * <p><b>Mirror flags are positional</b> (house rule, {@link ModelGolem}): the
 * guardian's exporter writes {@code field_78809_i = true} AFTER most boxes —
 * those mirror nothing. Only {@code ShoulderL} ({@code :265}), {@code
 * ShoulderplateLtop} ({@code :271}), {@code ShoulderplateL2} ({@code :285}) and
 * {@code ShoulderplateL3} ({@code :293}) set it before their box and mirror.</p>
 *
 * <p>Textures are referenced by path only (D-004).</p>
 */
public class ModelEldritchGuardian extends EntityModel<Monster> {

    /** The guardian layer: {@code thaumcraft:entity/eldritch_guardian}, {@code main}. */
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("thaumcraft", "entity/eldritch_guardian"),
                    "main");

    /** {@code :460} — the glow light base. */
    public static final float GLOW_LIGHT_BASE = 195.0F;
    /** {@code :460} — the glow pulse amplitude. */
    public static final float GLOW_LIGHT_AMP = 15.0F;
    /** {@code :460} — the glow pulse tick divisor. */
    public static final float GLOW_LIGHT_TICKS = 3.0F;
    /** {@code :464} — {@code GL11.glScaled(1.01, 1.01, 1.01)} on the glow pass. */
    public static final float GLOW_SCALE = 1.01F;
    /** {@code :496-497} — the arms' resting pitch. */
    public static final float ARM_REST_PITCH = -1.0F;
    /** {@code :496-497} — the arm bob: tick divisor and amplitude. */
    public static final float ARM_BOB_DIVISOR = 10.0F;
    /** {@code :496-497} — the arm bob amplitude. */
    public static final float ARM_BOB_AMP = 0.08F;
    /** {@code :496} — the left arm's phase lead. */
    public static final float ARM_BOB_PHASE_L = 20.0F;
    /** {@code :498-500} — the centre leg panels: base pitch and per-panel amplitudes. */
    public static final float LEGPANEL_C1_BASE = -0.15F;
    /** {@code :498-500} — the leg-panel wave divisor. */
    public static final float LEGPANEL_DIVISOR = 8.0F;
    /** {@code :498} — panel C1 amplitude. */
    public static final float LEGPANEL_C1_AMP = 0.12F;
    /** {@code :499} — panel C2 amplitude. */
    public static final float LEGPANEL_C2_AMP = 0.13F;
    /** {@code :500} — panel C3 amplitude. */
    public static final float LEGPANEL_C3_AMP = 0.14F;
    /** {@code :501-503} — the cloak: base pitch, divisor, per-panel amplitudes. */
    public static final float CLOAK1_BASE = 0.2F;
    /** {@code :501-503} — the cloak wave divisor. */
    public static final float CLOAK_DIVISOR = 7.0F;
    /** {@code :501} — cloak panel 1 amplitude. */
    public static final float CLOAK1_AMP = 0.08F;
    /** {@code :502} — cloak panel 2 amplitude. */
    public static final float CLOAK2_AMP = 0.1F;
    /** {@code :503} — cloak panel 3 amplitude. */
    public static final float CLOAK3_AMP = 0.12F;
    /** {@code :504-509} — the side panels: base splay (±0.2) and amplitudes. */
    public static final float SIDEPANEL_BASE = 0.2F;
    /** {@code :504-509} — the side-panel wave divisor. */
    public static final float SIDEPANEL_DIVISOR = 8.0F;
    /** {@code :504} — side panel 2 amplitude. */
    public static final float SIDEPANEL2_AMP = 0.12F;
    /** {@code :505} — side panel 3 amplitude. */
    public static final float SIDEPANEL3_AMP = 0.13F;
    /** {@code :506} — side panel 4 amplitude. */
    public static final float SIDEPANEL4_AMP = 0.14F;

    private final ModelPart beltR;
    private final ModelPart mbelt;
    private final ModelPart mbeltL;
    private final ModelPart mbeltR;
    private final ModelPart beltL;
    private final ModelPart chestplate;
    private final ModelPart hoodEye;
    private final ModelPart hood1;
    private final ModelPart backplate;
    private final ModelPart shoulderplateTopR;
    private final ModelPart shoulderplateR1;
    private final ModelPart shoulderplateR2;
    private final ModelPart shoulderplateR3;
    private final ModelPart shoulderR;
    private final ModelPart armL1;
    private final ModelPart armR1;
    private final ModelPart shoulderL;
    private final ModelPart shoulderplateLtop;
    private final ModelPart shoulderplateL1;
    private final ModelPart shoulderplateL2;
    private final ModelPart shoulderplateL3;
    private final ModelPart legpanelR4;
    private final ModelPart legpanelR5;
    private final ModelPart legpanelR6;
    private final ModelPart backpanelR1;
    private final ModelPart backpanelR2;
    private final ModelPart backpanelR3;
    private final ModelPart backpanelL3;
    private final ModelPart legpanelL4;
    private final ModelPart legpanelL5;
    private final ModelPart legpanelL6;
    private final ModelPart backpanelL1;
    private final ModelPart backpanelL2;
    private final ModelPart cloak1;
    private final ModelPart sidepanelR1;
    private final ModelPart sidepanelL1;
    private final ModelPart sidepanelL2;
    private final ModelPart sidepanelR2;
    private final ModelPart legpanelC1;

    /** The body fade, armed per frame by the renderer (see the class javadoc). */
    private int fadeColor = 0xFFFFFFFF;

    public ModelEldritchGuardian(final ModelPart root) {
        this.beltR = root.getChild("BeltR");
        this.mbelt = root.getChild("Mbelt");
        this.mbeltL = root.getChild("MbeltL");
        this.mbeltR = root.getChild("MbeltR");
        this.beltL = root.getChild("BeltL");
        this.chestplate = root.getChild("Chestplate");
        this.hoodEye = root.getChild("HoodEye");
        this.hood1 = root.getChild("Hood1");
        this.backplate = root.getChild("Backplate");
        this.shoulderplateTopR = root.getChild("ShoulderplateTopR");
        this.shoulderplateR1 = root.getChild("ShoulderplateR1");
        this.shoulderplateR2 = root.getChild("ShoulderplateR2");
        this.shoulderplateR3 = root.getChild("ShoulderplateR3");
        this.shoulderR = root.getChild("ShoulderR");
        this.armL1 = root.getChild("ArmL1");
        this.armR1 = root.getChild("ArmR1");
        this.shoulderL = root.getChild("ShoulderL");
        this.shoulderplateLtop = root.getChild("ShoulderplateLtop");
        this.shoulderplateL1 = root.getChild("ShoulderplateL1");
        this.shoulderplateL2 = root.getChild("ShoulderplateL2");
        this.shoulderplateL3 = root.getChild("ShoulderplateL3");
        this.legpanelR4 = root.getChild("LegpanelR4");
        this.legpanelR5 = root.getChild("LegpanelR5");
        this.legpanelR6 = root.getChild("LegpanelR6");
        this.backpanelR1 = root.getChild("BackpanelR1");
        this.backpanelR2 = root.getChild("BackpanelR2");
        this.backpanelR3 = root.getChild("BackpanelR3");
        this.backpanelL3 = root.getChild("BackpanelL3");
        this.legpanelL4 = root.getChild("LegpanelL4");
        this.legpanelL5 = root.getChild("LegpanelL5");
        this.legpanelL6 = root.getChild("LegpanelL6");
        this.backpanelL1 = root.getChild("BackpanelL1");
        this.backpanelL2 = root.getChild("BackpanelL2");
        this.cloak1 = root.getChild("Cloak1");
        this.sidepanelR1 = root.getChild("SidepanelR1");
        this.sidepanelL1 = root.getChild("SidepanelL1");
        this.sidepanelL2 = root.getChild("SidepanelL2");
        this.sidepanelR2 = root.getChild("SidepanelR2");
        this.legpanelC1 = root.getChild("LegpanelC1");
    }

    /**
     * The parts, transcribed from the constructor ({@code :70-380}). The texture
     * is 128x64 ({@code :71-72}); the seven {@code addChild} calls ({@code :140-142},
     * {@code :186-187}, {@code :199-200}, {@code :349-354}, {@code :379-380})
     * become child {@code PartDefinition}s.
     */
    public static LayerDefinition layer() {
        final MeshDefinition mesh = new MeshDefinition();
        final PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("BeltR", CubeListBuilder.create()
                .texOffs(76, 44).addBox(-5.0F, 4.0F, -3.0F, 1, 3, 6, CubeDeformation.NONE),
                PartPose.offset(0.0F, -6.0F, 0.0F)); // :73-79
        root.addOrReplaceChild("Mbelt", CubeListBuilder.create()
                .texOffs(56, 55).addBox(-4.0F, 8.0F, -3.0F, 8, 4, 1, CubeDeformation.NONE),
                PartPose.offset(0.0F, -6.0F, 0.0F)); // :80-85
        root.addOrReplaceChild("MbeltL", CubeListBuilder.create()
                .texOffs(76, 44).addBox(4.0F, 8.0F, -3.0F, 1, 3, 6, CubeDeformation.NONE),
                PartPose.offset(0.0F, -6.0F, 0.0F)); // :86-91
        root.addOrReplaceChild("MbeltR", CubeListBuilder.create()
                .texOffs(76, 44).addBox(-5.0F, 8.0F, -3.0F, 1, 3, 6, CubeDeformation.NONE),
                PartPose.offset(0.0F, -6.0F, 0.0F)); // :92-97
        root.addOrReplaceChild("BeltL", CubeListBuilder.create()
                .texOffs(76, 44).addBox(4.0F, 4.0F, -3.0F, 1, 3, 6, CubeDeformation.NONE),
                PartPose.offset(0.0F, -6.0F, 0.0F)); // :98-103
        root.addOrReplaceChild("Chestplate", CubeListBuilder.create()
                .texOffs(56, 45).addBox(-4.0F, 1.0F, -4.0F, 8, 7, 2, CubeDeformation.NONE),
                PartPose.offset(0.0F, -6.0F, 0.0F)); // :104-109
        root.addOrReplaceChild("HoodEye", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, CubeDeformation.NONE),
                PartPose.offset(0.0F, -6.0F, 0.0F)); // :110-115
        final PartDefinition hood1 = root.addOrReplaceChild("Hood1", CubeListBuilder.create()
                .texOffs(40, 12).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, CubeDeformation.NONE),
                PartPose.offset(0.0F, -6.0F, 0.0F)); // :116-119
        hood1.addOrReplaceChild("Hood2", CubeListBuilder.create()
                .texOffs(36, 28).addBox(-3.5F, -8.7F, 2.0F, 7, 7, 3, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.2268928F, 0.0F, 0.0F)); // :121-125
        hood1.addOrReplaceChild("Hood3", CubeListBuilder.create()
                .texOffs(22, 19).addBox(-3.0F, -9.0F, 2.5F, 6, 6, 3, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.3490659F, 0.0F, 0.0F)); // :126-130
        hood1.addOrReplaceChild("Hood4", CubeListBuilder.create()
                .texOffs(40, 4).addBox(-2.5F, -9.7F, 3.5F, 5, 5, 3, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.5759587F, 0.0F, 0.0F)); // :131-135
        root.addOrReplaceChild("Backplate", CubeListBuilder.create()
                .texOffs(36, 45).addBox(-4.0F, 1.0F, 2.0F, 8, 11, 2, CubeDeformation.NONE),
                PartPose.offset(0.0F, -6.0F, 0.0F)); // :139-144
        root.addOrReplaceChild("ShoulderplateTopR", CubeListBuilder.create()
                .texOffs(110, 37).addBox(-5.5F, -2.5F, -3.5F, 2, 1, 7, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-5.0F, -4.0F, 0.0F, -0.3665191F, 0.3141593F, 0.4363323F)); // :145-151
        root.addOrReplaceChild("ShoulderplateR1", CubeListBuilder.create()
                .texOffs(110, 45).addBox(3.5F, -1.5F, -3.5F, 1, 4, 7, CubeDeformation.NONE),
                PartPose.offsetAndRotation(5.0F, -4.0F, 0.0F, -0.3665191F, -0.3141593F, -0.4363323F)); // :152-158
        root.addOrReplaceChild("ShoulderplateR2", CubeListBuilder.create()
                .texOffs(94, 45).addBox(-3.5F, 1.5F, -3.5F, 1, 3, 7, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-5.0F, -4.0F, 0.0F, -0.3665191F, 0.3141593F, 0.4363323F)); // :159-165
        root.addOrReplaceChild("ShoulderplateR3", CubeListBuilder.create()
                .texOffs(94, 45).addBox(-2.5F, 3.5F, -3.5F, 1, 3, 7, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-5.0F, -4.0F, 0.0F, -0.3665191F, 0.3141593F, 0.4363323F)); // :166-172
        root.addOrReplaceChild("ShoulderR", CubeListBuilder.create()
                .texOffs(56, 35).addBox(-3.5F, -2.5F, -2.5F, 5, 5, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-5.0F, -4.0F, 0.0F, -0.3665191F, 0.122173F, 0.0349066F)); // :173-179
        final PartDefinition armL1 = root.addOrReplaceChild("ArmL1", CubeListBuilder.create()
                .texOffs(72, 8).addBox(-1.0F, 2.5F, -1.5F, 4, 10, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(5.0F, -4.0F, 0.0F, -0.9599311F, -0.1047198F, -0.1919862F)); // :180-186
        armL1.addOrReplaceChild("ArmL2", CubeListBuilder.create()
                .texOffs(76, 28).addBox(-1.0F, 9.5F, 3.5F, 4, 3, 3, CubeDeformation.NONE),
                PartPose.ZERO); // :187-190
        armL1.addOrReplaceChild("ArmL3", CubeListBuilder.create()
                .texOffs(76, 23).addBox(-1.0F, 6.5F, 3.5F, 4, 3, 2, CubeDeformation.NONE),
                PartPose.ZERO); // :191-194
        final PartDefinition armR1 = root.addOrReplaceChild("ArmR1", CubeListBuilder.create()
                .texOffs(72, 8).addBox(-3.0F, 2.5F, -1.5F, 4, 10, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-5.0F, -4.0F, 0.0F, -0.9599311F, 0.1047198F, 0.1919862F)); // :197-203
        armR1.addOrReplaceChild("ArmR2", CubeListBuilder.create()
                .texOffs(76, 28).addBox(-3.0F, 9.5F, 3.5F, 4, 3, 3, CubeDeformation.NONE),
                PartPose.ZERO); // :204-207
        armR1.addOrReplaceChild("ArmR3", CubeListBuilder.create()
                .texOffs(76, 23).addBox(-3.0F, 6.5F, 3.5F, 4, 3, 2, CubeDeformation.NONE),
                PartPose.ZERO); // :208-211
        root.addOrReplaceChild("ShoulderL", CubeListBuilder.create().mirror() // :213 field_78809_i = true
                .texOffs(56, 35).addBox(-1.5F, -2.5F, -2.5F, 5, 5, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(5.0F, -4.0F, 0.0F, -0.3665191F, -0.122173F, -0.0349066F)); // :214-218
        root.addOrReplaceChild("ShoulderplateLtop", CubeListBuilder.create().mirror() // :220
                .texOffs(110, 37).addBox(3.5F, -2.5F, -3.5F, 2, 1, 7, CubeDeformation.NONE),
                PartPose.offsetAndRotation(5.0F, -4.0F, 0.0F, -0.3665191F, -0.3141593F, -0.4363323F)); // :221-225
        root.addOrReplaceChild("ShoulderplateL1", CubeListBuilder.create()
                .texOffs(110, 45).addBox(-4.5F, -1.5F, -3.5F, 1, 4, 7, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-5.0F, -4.0F, 0.0F, -0.3665191F, 0.3141593F, 0.4363323F)); // :227-233
        root.addOrReplaceChild("ShoulderplateL2", CubeListBuilder.create().mirror() // :235
                .texOffs(94, 45).addBox(2.5F, 1.5F, -3.5F, 1, 3, 7, CubeDeformation.NONE),
                PartPose.offsetAndRotation(5.0F, -4.0F, 0.0F, -0.3665191F, -0.3141593F, -0.4363323F)); // :236-240
        root.addOrReplaceChild("ShoulderplateL3", CubeListBuilder.create().mirror() // :242
                .texOffs(94, 45).addBox(1.5F, 3.5F, -3.5F, 1, 3, 7, CubeDeformation.NONE),
                PartPose.offsetAndRotation(5.0F, -4.0F, 0.0F, -0.3665191F, -0.3141593F, -0.4363323F)); // :243-247
        root.addOrReplaceChild("LegpanelR4", CubeListBuilder.create()
                .texOffs(0, 43).addBox(-3.0F, 0.5F, -3.5F, 2, 3, 1, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, -0.4363323F, 0.0F, 0.0F)); // :248-254
        root.addOrReplaceChild("LegpanelR5", CubeListBuilder.create()
                .texOffs(0, 47).addBox(-3.0F, 2.5F, -2.5F, 2, 3, 1, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, -0.4363323F, 0.0F, 0.0F)); // :255-261
        root.addOrReplaceChild("LegpanelR6", CubeListBuilder.create()
                .texOffs(6, 43).addBox(-3.0F, 4.5F, -1.5F, 2, 3, 1, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, -0.4363323F, 0.0F, 0.0F)); // :262-268
        root.addOrReplaceChild("BackpanelR1", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-3.0F, 0.5F, 2.5F, 5, 3, 1, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, 0.4363323F, 0.0F, 0.0F)); // :269-275
        root.addOrReplaceChild("BackpanelR2", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-3.0F, 2.5F, 1.5F, 5, 3, 1, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, 0.4363323F, 0.0F, 0.0F)); // :276-282
        root.addOrReplaceChild("BackpanelR3", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-3.0F, 4.5F, 0.5F, 5, 3, 1, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, 0.4363323F, 0.0F, 0.0F)); // :283-289
        root.addOrReplaceChild("BackpanelL3", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-2.0F, 4.5F, 0.5F, 5, 3, 1, CubeDeformation.NONE),
                PartPose.offsetAndRotation(2.0F, 6.0F, 0.0F, 0.4363323F, 0.0F, 0.0F)); // :290-296
        root.addOrReplaceChild("LegpanelL4", CubeListBuilder.create()
                .texOffs(0, 43).addBox(1.0F, 0.5F, -3.5F, 2, 3, 1, CubeDeformation.NONE),
                PartPose.offsetAndRotation(2.0F, 6.0F, 0.0F, -0.4363323F, 0.0F, 0.0F)); // :297-303
        root.addOrReplaceChild("LegpanelL5", CubeListBuilder.create()
                .texOffs(0, 47).addBox(1.0F, 2.5F, -2.5F, 2, 3, 1, CubeDeformation.NONE),
                PartPose.offsetAndRotation(2.0F, 6.0F, 0.0F, -0.4363323F, 0.0F, 0.0F)); // :304-310
        root.addOrReplaceChild("LegpanelL6", CubeListBuilder.create()
                .texOffs(6, 43).addBox(1.0F, 4.5F, -1.5F, 2, 3, 1, CubeDeformation.NONE),
                PartPose.offsetAndRotation(2.0F, 6.0F, 0.0F, -0.4363323F, 0.0F, 0.0F)); // :311-317
        root.addOrReplaceChild("BackpanelL1", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-2.0F, 0.5F, 2.5F, 5, 3, 1, CubeDeformation.NONE),
                PartPose.offsetAndRotation(2.0F, 6.0F, 0.0F, 0.4363323F, 0.0F, 0.0F)); // :318-324
        root.addOrReplaceChild("BackpanelL2", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-2.0F, 2.5F, 1.5F, 5, 3, 1, CubeDeformation.NONE),
                PartPose.offsetAndRotation(2.0F, 6.0F, 0.0F, 0.4363323F, 0.0F, 0.0F)); // :325-331
        root.addOrReplaceChild("SidepanelL1", CubeListBuilder.create()
                .texOffs(0, 22).addBox(1.5F, 0.5F, -2.5F, 1, 4, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(2.0F, 6.0F, 0.0F, 0.0F, 0.0F, -0.4363323F)); // :332-338
        root.addOrReplaceChild("SidepanelR1", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-2.5F, 0.5F, -2.5F, 1, 4, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, 0.0F, 0.0F, 0.4363323F)); // :339-345
        final PartDefinition sidepanelR2 = root.addOrReplaceChild("SidepanelR2", CubeListBuilder.create()
                .texOffs(0, 54).addBox(0.0F, 0.0F, -0.5F, 1, 5, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-4.5F, 9.5F, -2.0F, 0.0F, 0.0F, 0.122173F)); // :346-352
        final PartDefinition sidepanelR3 = sidepanelR2.addOrReplaceChild("SidepanelR3", CubeListBuilder.create()
                .texOffs(0, 35).addBox(0.0F, 0.0F, -0.5F, 1, 3, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.296706F)); // :353-359
        sidepanelR3.addOrReplaceChild("SidepanelR4", CubeListBuilder.create()
                .texOffs(24, 35).addBox(0.0F, 0.0F, -0.5F, 1, 3, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, (float) (Math.PI / 6))); // :360-366
        final PartDefinition sidepanelL2 = root.addOrReplaceChild("SidepanelL2", CubeListBuilder.create()
                .texOffs(0, 54).addBox(0.0F, 0.0F, -0.5F, 1, 5, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(4.5F, 9.5F, -2.0F, 0.0F, 0.0F, -0.122173F)); // :367-373
        final PartDefinition sidepanelL3 = sidepanelL2.addOrReplaceChild("SidepanelL3", CubeListBuilder.create()
                .texOffs(0, 35).addBox(0.0F, 0.0F, -0.5F, 1, 3, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, -0.296706F)); // :374-380
        sidepanelL3.addOrReplaceChild("SidepanelL4", CubeListBuilder.create()
                .texOffs(24, 35).addBox(0.0F, 0.0F, -0.5F, 1, 3, 5, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, (float) (-Math.PI / 6))); // :381-387
        final PartDefinition legpanelC1 = root.addOrReplaceChild("LegpanelC1", CubeListBuilder.create()
                .texOffs(16, 45).addBox(-3.0F, 0.0F, -0.5F, 6, 8, 1, CubeDeformation.NONE),
                PartPose.offset(0.0F, 5.5F, -3.0F)); // :388-394
        final PartDefinition legpanelC2 = legpanelC1.addOrReplaceChild("LegpanelC2", CubeListBuilder.create()
                .texOffs(16, 54).addBox(-3.0F, 0.0F, -0.5F, 6, 4, 1, CubeDeformation.NONE),
                PartPose.offset(0.0F, 8.0F, 0.0F)); // :395-400
        legpanelC2.addOrReplaceChild("LegpanelC3", CubeListBuilder.create()
                .texOffs(32, 59).addBox(-3.0F, 0.0F, -0.5F, 6, 4, 1, CubeDeformation.NONE),
                PartPose.offset(0.0F, 4.0F, 0.0F)); // :401-406
        final PartDefinition cloak1 = root.addOrReplaceChild("Cloak1", CubeListBuilder.create()
                .texOffs(106, 0).addBox(0.0F, 0.0F, -0.5F, 10, 18, 1, CubeDeformation.NONE),
                PartPose.offset(-5.0F, -6.0F, 4.0F)); // :407-413
        final PartDefinition cloak2 = cloak1.addOrReplaceChild("Cloak2", CubeListBuilder.create()
                .texOffs(106, 19).addBox(0.0F, 0.0F, -0.5F, 10, 4, 1, CubeDeformation.NONE),
                PartPose.offset(0.0F, 18.0F, 0.0F)); // :414-419
        cloak2.addOrReplaceChild("Cloak3", CubeListBuilder.create()
                .texOffs(106, 24).addBox(0.0F, 0.0F, -0.5F, 10, 4, 1, CubeDeformation.NONE),
                PartPose.offset(0.0F, 4.0F, 0.0F)); // :420-425
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** The glow pass's part — drawn only by {@link RenderEldritchGuardian}'s glow layer. */
    public ModelPart hoodEye() {
        return this.hoodEye;
    }

    /**
     * {@code :460} — the warden glow's pulsing lightmap: {@code 195 +
     * sin(ticks/3)*15 + 15}, i.e. 195..225 of 1.7.10's 0..240 range. The int the
     * reference hands {@code OpenGlHelper} is the raw block-light coordinate,
     * which is exactly the low 16 bits of 1.21.1's packed light.
     */
    public static int wardenGlowLight(final int tickCount) {
        return (int) (GLOW_LIGHT_BASE + Mth.sin(tickCount / GLOW_LIGHT_TICKS) * GLOW_LIGHT_AMP + GLOW_LIGHT_AMP);
    }

    /** Arms the body fade for the frame (see the class javadoc). */
    public void setFadeColor(final int argb) {
        this.fadeColor = argb;
    }

    /**
     * {@code func_78087_a:479-509}. The reference's {@code (ticksExisted +
     * partialTicks)} terms are 1.21.1's {@code ageInTicks} (the value {@code
     * LivingEntityRenderer} computes as {@code getBob(entity, partialTick)});
     * the arm-lift fields are read through {@code instanceof}, as {@code
     * :486-495} does.
     */
    @Override
    public void setupAnim(final Monster mob, final float limbSwing, final float limbSwingAmount,
            final float ageInTicks, final float netHeadYaw, final float headPitch) {
        // :480-483 — the hood follows the look; the eye copy follows the hood.
        hood1.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        hood1.xRot = headPitch * Mth.DEG_TO_RAD;
        hoodEye.xRot = hood1.xRot;
        hoodEye.yRot = hood1.yRot;
        // :484-495 — the arm-lift state, guardian and warden each carry their own.
        float alr = 0.0F;
        float all = 0.0F;
        if (mob instanceof EntityEldritchGuardian guardian) {
            alr = guardian.armLiftR;
            all = guardian.armLiftL;
        }
        if (mob instanceof EntityEldritchWarden warden) {
            alr = warden.armLiftR;
            all = warden.armLiftL;
        }
        // :496-497 — the arms at rest with a slow bob (the left one phase-led).
        armL1.xRot = ARM_REST_PITCH - all + Mth.sin((ageInTicks + ARM_BOB_PHASE_L) / ARM_BOB_DIVISOR) * ARM_BOB_AMP;
        armR1.xRot = ARM_REST_PITCH - alr + Mth.sin(ageInTicks / ARM_BOB_DIVISOR) * ARM_BOB_AMP;
        // :498-500 — the centre leg-panel wave.
        legpanelC1.xRot = LEGPANEL_C1_BASE + Mth.sin(ageInTicks / LEGPANEL_DIVISOR) * LEGPANEL_C1_AMP;
        legpanelC1.getChild("LegpanelC2").xRot =
                Mth.sin((ageInTicks - 5.0F) / LEGPANEL_DIVISOR) * LEGPANEL_C2_AMP;
        legpanelC1.getChild("LegpanelC2").getChild("LegpanelC3").xRot =
                Mth.sin((ageInTicks - 10.0F) / LEGPANEL_DIVISOR) * LEGPANEL_C3_AMP;
        // :501-503 — the cloak wave.
        cloak1.xRot = CLOAK1_BASE + Mth.sin(ageInTicks / CLOAK_DIVISOR) * CLOAK1_AMP;
        cloak1.getChild("Cloak2").xRot = Mth.sin((ageInTicks - 5.0F) / CLOAK_DIVISOR) * CLOAK2_AMP;
        cloak1.getChild("Cloak2").getChild("Cloak3").xRot =
                Mth.sin((ageInTicks - 10.0F) / CLOAK_DIVISOR) * CLOAK3_AMP;
        // :504-509 — the side-panel waves (left leads, right trails).
        sidepanelL2.zRot = -SIDEPANEL_BASE + Mth.sin((ageInTicks + 10.0F) / SIDEPANEL_DIVISOR) * SIDEPANEL2_AMP;
        sidepanelL2.getChild("SidepanelL3").zRot =
                Mth.sin((ageInTicks + 5.0F) / SIDEPANEL_DIVISOR) * SIDEPANEL3_AMP;
        sidepanelL2.getChild("SidepanelL3").getChild("SidepanelL4").zRot =
                Mth.sin(ageInTicks / SIDEPANEL_DIVISOR) * SIDEPANEL4_AMP;
        sidepanelR2.zRot = SIDEPANEL_BASE + Mth.sin((ageInTicks - 5.0F) / SIDEPANEL_DIVISOR) * SIDEPANEL2_AMP;
        sidepanelR2.getChild("SidepanelR3").zRot =
                Mth.sin((ageInTicks - 10.0F) / SIDEPANEL_DIVISOR) * SIDEPANEL3_AMP;
        sidepanelR2.getChild("SidepanelR3").getChild("SidepanelR4").zRot =
                Mth.sin((ageInTicks - 15.0F) / SIDEPANEL_DIVISOR) * SIDEPANEL4_AMP;
    }

    @Override
    public void renderToBuffer(final PoseStack poseStack, final VertexConsumer buffer, final int packedLight,
            final int packedOverlay, final int color) {
        // func_78088_a:433-454 — the reference's own part order; HoodEye is NOT
        // in this list (it belongs to the warden glow pass). The body fade rides
        // in place of the reference's glColor4f(1,1,1,base).
        beltR.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        mbelt.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        mbeltL.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        mbeltR.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        beltL.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        chestplate.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        hood1.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        backplate.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        shoulderplateTopR.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        shoulderplateR1.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        shoulderplateR2.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        shoulderplateR3.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        shoulderR.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        armL1.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        armR1.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        shoulderL.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        shoulderplateLtop.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        shoulderplateL1.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        shoulderplateL2.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        shoulderplateL3.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        legpanelR4.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        legpanelR5.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        legpanelR6.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        backpanelR1.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        backpanelR2.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        backpanelR3.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        backpanelL3.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        legpanelL4.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        legpanelL5.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        legpanelL6.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        backpanelL1.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        backpanelL2.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        cloak1.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        sidepanelR1.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        sidepanelL1.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        sidepanelL2.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        sidepanelR2.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
        legpanelC1.render(poseStack, buffer, packedLight, packedOverlay, fadeColor);
    }
}
