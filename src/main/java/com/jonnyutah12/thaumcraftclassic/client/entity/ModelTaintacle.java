package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintacle;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The taintacle model — the port of {@code ModelTaintacle}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/models/
 * entities/ModelTaintacle.java}, TC-M7-03-s batch 2). The reference builds a
 * hanging chain: a root tentacle tex(0,0) box(-4,-4,-4,8,8,8) at rotationPoint
 * (0, 12, 0) ({@code :21-25}), then {@code length - 1} segment cubes tex(0,16)
 * box(-4,-4,-4,8,8,8) each at rotationPoint y = -8, each parented to the
 * previous ({@code :28-37}); the last segment carries the orb tex(0,56)
 * box(-2,-2,-2,4,4,4) and the head tex(0,32) box(-6,-6,-6,12,12,12), both at
 * rotationPoint y = -8 ({@code :39-46}). {@code ModelRendererTaintacle.render}
 * draws every child under {@code glScalef(scale)} with {@code scale = 0.88F}
 * ({@code :50, :86}) — the taper: each segment is 0.88× its parent, compounding
 * down the chain. 1.21.1's twin is {@link ModelPart#xScale} (and y/z), set on
 * every segment, orb and head after bake ({@link #applyTaper}).
 *
 * <p><b>The full-bright leaves ride a second tree.</b> {@code ModelRenderer
 * Taintacle.render} forces the lightmap to 15728880 (full bright) for every
 * part with no children ({@code ModelRendererTaintacle.java:39-44, 57-62,
 * 91-96}) — the orb and the head. 1.7.10 flips a GL lightmap state mid-draw;
 * 1.21.1 carries the light per vertex, so the port bakes a second tree whose
 * chain parts own no cubes ({@link #glowLayer}) and draws it in a second pass
 * at {@code LightTexture.FULL_BRIGHT} — {@link RenderTaintacle}'s one layer.
 * The main tree hides the orb and head ({@link #hideGlowParts}); the draw
 * order (chain first, leaves last) matches the reference's recursion order.
 * Filed as BD-169.</p>
 *
 * <p><b>The growth and the sway.</b> {@code func_78088_a} (:73-89) translates
 * by {@code (height == 3.0F ? 0.6F : 1.2F) + grow} where grow runs from the
 * entity height down to 0 over {@code height * 10} ticks (the taintacle
 * emerges over that window), scales by {@code height / 3.0F}, and enables
 * alpha blend — the blend is 1.21.1's own {@code entityTranslucent} render
 * type, so only the translate and scale ride here ({@link #renderToBuffer}).
 * {@code func_78087_a} (:49-71) sways segments 0..length-2 on
 * {@code sin(ageInTicks * 0.1F * fs - k/2)} and {@code sin(ageInTicks * 0.15F
 * - k/2)}; its {@code mod} parameter is the model scale 1.7.10's
 * {@code RenderLiving} passed to {@code setRotationAngles} — the constant
 * 0.0625 — so {@code mod = 0.0625 * 0.2 = 0.0125} is a constant, pinned as
 * {@link #MOD}.</p>
 */
public class ModelTaintacle extends EntityModel<EntityTaintacle> {

    /** The normal taintacle's layer id — {@code length = 10} geometry. */
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "taintacle"), "main");
    /** The tiny taintacle's layer id — {@code length = 6} geometry. */
    public static final ModelLayerLocation TINY_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "taintacle_tiny"), "main");
    /** The giant taintacle's layer id — {@code length = 14} geometry. */
    public static final ModelLayerLocation GIANT_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "taintacle_giant"), "main");

    /** {@code ClientProxy.java:437} — {@code new RenderTaintacle(0.6F, 10)}. */
    public static final int LENGTH = 10;
    /** {@code ClientProxy.java:438} — {@code new RenderTaintacle(0.2F, 6)}. */
    public static final int TINY_LENGTH = 6;
    /** {@code ClientProxy.java:439} — {@code new RenderTaintacle(1.0F, 14)}. */
    public static final int GIANT_LENGTH = 14;

    /** {@code ModelRendererTaintacle.java:50} — {@code glScalef(scale)} per child. */
    public static final float TAPER = 0.88F;
    /** {@code ModelTaintacle.java:25} — the root tentacle's rotationPoint y. */
    public static final float BASE_Y = 12.0F;
    /** {@code :31, :41, :45} — every child's rotationPoint y. */
    public static final float SEGMENT_DROP = -8.0F;
    /** {@code :84} — the normal taintacle's lift, {@code height == 3.0F}. */
    public static final float LIFT_NORMAL = 0.6F;
    /** {@code :84} — every other height's lift. */
    public static final float LIFT_OTHER = 1.2F;
    /** {@code :79} — the growth window, {@code field_70131_O * 10.0F} ticks. */
    public static final float GROWTH_TICKS_FACTOR = 10.0F;
    /** {@code :85} — the model scale divisor, {@code field_70131_O / 3.0F}. */
    public static final float HEIGHT_DIVISOR = 3.0F;
    /** The model scale 1.7.10's {@code RenderLiving} passed to {@code func_78087_a}. */
    public static final float MODEL_SCALE = 0.0625F;
    /** {@code :62} — {@code mod = par6 * 0.2F} — a constant: 0.0125. */
    public static final float MOD = MODEL_SCALE * 0.2F;
    /** {@code :63} — the agitated sway frequency multiplier. */
    public static final float AGITATED_FREQ = 3.0F;
    /** {@code :68} — the x-sway amplitude and frequency, {@code 0.15F * fi * sin(t*0.1F*fs - k/2)}. */
    public static final float SWAY_X_AMP = 0.15F;
    /** {@code :68} — the x-sway tick frequency. */
    public static final float SWAY_X_FREQ = 0.1F;
    /** {@code :69} — the z-sway amplitude divisor, {@code 0.1F / fi}. */
    public static final float SWAY_Z_AMP = 0.1F;
    /** {@code :69} — the z-sway tick frequency. */
    public static final float SWAY_Z_FREQ = 0.15F;

    private final ModelPart root;
    private final ModelPart tentacle;
    private final ModelPart[] segments;
    private final ModelPart orb;
    private final ModelPart head;
    private final int length;
    private float liftY;
    private float modelScale = 1.0F;

    public ModelTaintacle(final ModelPart root, final int length) {
        this.root = root;
        this.length = length;
        this.tentacle = root.getChild("tentacle");
        this.segments = new ModelPart[length - 1];
        // The reference nests each segment under its predecessor
        // (ModelTaintacle.java:28-37 — `this` is the parent inside the chain),
        // so the walk rides DOWN the chain: segment_1 is a child of segment_0,
        // not of the tentacle root.
        ModelPart parent = this.tentacle;
        for (int k = 0; k < length - 1; k++) {
            parent = parent.getChild("segment_" + k);
            this.segments[k] = parent;
        }
        this.orb = this.segments[length - 2].getChild("orb");
        this.head = this.segments[length - 2].getChild("head");
        applyTaper();
    }

    /** {@code ModelRendererTaintacle.java:50} via {@code :86} — the 0.88 taper on every child. */
    private void applyTaper() {
        for (final ModelPart segment : this.segments) {
            segment.xScale = TAPER;
            segment.yScale = TAPER;
            segment.zScale = TAPER;
        }
        this.orb.xScale = TAPER;
        this.orb.yScale = TAPER;
        this.orb.zScale = TAPER;
        this.head.xScale = TAPER;
        this.head.yScale = TAPER;
        this.head.zScale = TAPER;
    }

    /** The main tree hides the full-bright leaves — the glow pass owns them. */
    public void hideGlowParts() {
        this.orb.visible = false;
        this.head.visible = false;
    }

    /** The {@code ModelTaintacle} tree for {@code length} segments, 64x64. */
    public static LayerDefinition layer(final int length) {
        return build(length, false);
    }

    /** The glow tree: the same chain and poses, cubes only on the orb and head. */
    public static LayerDefinition glowLayer(final int length) {
        return build(length, true);
    }

    private static LayerDefinition build(final int length, final boolean glowOnly) {
        final MeshDefinition mesh = new MeshDefinition();
        final PartDefinition root = mesh.getRoot();
        final PartDefinition tentacle = root.addOrReplaceChild("tentacle",
                cubes(glowOnly, 0, 0, -4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, BASE_Y, 0.0F));   // :21-25
        PartDefinition parent = tentacle;
        for (int k = 0; k < length - 1; k++) {
            parent = parent.addOrReplaceChild("segment_" + k,
                    cubes(glowOnly, 0, 16, -4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                    PartPose.offset(0.0F, SEGMENT_DROP, 0.0F));   // :28-37
        }
        parent.addOrReplaceChild("orb",
                cubes(glowOnly, 0, 56, -2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F),
                PartPose.offset(0.0F, SEGMENT_DROP, 0.0F));       // :39-42
        parent.addOrReplaceChild("head",
                cubes(glowOnly, 0, 32, -6.0F, -6.0F, -6.0F, 12.0F, 12.0F, 12.0F),
                PartPose.offset(0.0F, SEGMENT_DROP, 0.0F));       // :43-46
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** The glow tree's chain parts carry no cubes — they only carry the transform. */
    private static CubeListBuilder cubes(final boolean glowOnly, final int u, final int v,
            final float x, final float y, final float z, final float w, final float h, final float d) {
        final CubeListBuilder builder = CubeListBuilder.create();
        if (!glowOnly || v == 56 || v == 32) {
            builder.texOffs(u, v).addBox(x, y, z, w, h, d);
        }
        return builder;
    }

    /**
     * {@code :49-71} — the sway law. {@code par6} in the reference is the
     * model scale 0.0625, so {@code mod} is the constant {@link #MOD}; the
     * agitated branch takes frequency 3.0, the calm branch 1.0 - mod.
     * Returns {@code {rotateAngleX, rotateAngleZ}} for segment {@code k}.
     */
    public static float[] swayAngles(final float flailIntensity, final boolean agitated,
            final int hurtTime, final int attackTime, final float ageInTicks, final int segment) {
        final float mod = MOD;
        final float fs = agitated ? AGITATED_FREQ : 1.0F - mod;
        final float fi = flailIntensity + (hurtTime <= 0 && attackTime <= 0 ? -mod : mod);
        final float rotX = SWAY_X_AMP * fi * Mth.sin(ageInTicks * SWAY_X_FREQ * fs - segment / 2.0F);
        final float rotZ = SWAY_Z_AMP / fi * Mth.sin(ageInTicks * SWAY_Z_FREQ - segment / 2.0F);
        return new float[]{rotX, rotZ};
    }

    /**
     * {@code :78-84} — the growth lift: the entity height falls from
     * {@code height} to 0 over {@code height * 10} ticks and rides on top of
     * the per-height base lift.
     */
    public static float growthLift(final float bbHeight, final int tickCount) {
        final float window = bbHeight * GROWTH_TICKS_FACTOR;
        final float grow = tickCount < window ? (window - tickCount) / window * bbHeight : 0.0F;
        return (bbHeight == HEIGHT_DIVISOR ? LIFT_NORMAL : LIFT_OTHER) + grow;
    }

    @Override
    public void setupAnim(final EntityTaintacle entity, final float limbSwing, final float limbSwingAmount,
            final float ageInTicks, final float netHeadYaw, final float headPitch) {
        this.tentacle.xRot = 0.0F;   // :65
        for (int k = 0; k < this.length - 1; k++) {
            final float[] angles = swayAngles(entity.flailIntensity, entity.getAgitationState(),
                    entity.hurtTime, entity.getAttackTime(), ageInTicks, k);
            this.segments[k].xRot = angles[0];
            this.segments[k].zRot = angles[1];
        }
        this.liftY = growthLift(entity.getBbHeight(), entity.tickCount);
        this.modelScale = entity.getBbHeight() / HEIGHT_DIVISOR;
    }

    /** {@code :75-88} — the growth translate and the height scale around the chain. */
    @Override
    public void renderToBuffer(final PoseStack poseStack, final VertexConsumer vertexConsumer,
            final int packedLight, final int packedOverlay, final int color) {
        poseStack.pushPose();
        poseStack.translate(0.0F, this.liftY, 0.0F);
        poseStack.scale(this.modelScale, this.modelScale, this.modelScale);
        this.root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        poseStack.popPose();
    }
}
