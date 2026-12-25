package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintChicken;
import com.jonnyutah12.thaumcraftclassic.entities.monster.TaintedAnimalAiLogic;
import net.minecraft.client.model.ChickenModel;
import net.minecraft.client.model.geom.ModelPart;


/**
 * The tainted chicken's model — the platform's {@link ChickenModel} with the
 * reference's wing law wired in (TC-M7-03-s batch 1). The reference hands no
 * custom model to the renderer at all: {@code ClientProxy.java:443} pairs
 * {@code new RenderTaintChicken(new ModelChicken(), 0.3F)} — a plain vanilla
 * chicken model — and reaches the wings through the renderer instead: {@code
 * RenderTaintChicken.java:34-36} overrides {@code func_77044_a} so the
 * model's {@code ageInTicks} slot receives {@code getWingRotation} instead
 * of raw ticks, and 1.7.10's {@code ModelChicken} draws the wings from that
 * slot ({@code rightWing.zRot = value; leftWing.zRot = -value}). 1.21.1's
 * {@code ChickenModel.setupAnim} fills the same slot the same way ({@code
 * ChickenModel.java:91-92}), so the port keeps the vanilla geometry and the
 * vanilla slot and only recomputes what rides it: {@link #prepareMobModel}
 * (the only per-frame hook that carries the partial tick) evaluates the
 * reference's law of {@code RenderTaintChicken.java:27-31} through {@link
 * TaintedAnimalAiLogic#wingRotation}, and {@link #setupAnim} overwrites the
 * two wing angles with it. The head and legs stay the platform's (the
 * reference's inherited {@code ModelChicken.setLivingAnimations} is the same
 * head-follows-look / legs-swing-with-limbSwing law).
 *
 * <p>The geometry is the platform's own {@code ChickenModel.createBodyLayer()}
 * (64x32 — the same sheet layout the reference's {@code textures/models/
 * chicken.png} is cut for), self-baked by the renderer the way {@code
 * RenderMindSpider} self-bakes the spider geometry: the layer id is vanilla's
 * own, and a mod registering it would collide with the vanilla registration.</p>
 */
public class ModelTaintChicken extends ChickenModel<EntityTaintChicken> {

    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private float wingRotation;

    public ModelTaintChicken(final ModelPart root) {
        super(root);
        // 1.21.1 keeps ChickenModel's wing fields private; the parts come off
        // the baked tree by their createBodyModel names.
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
    }

    /** {@code RenderTaintChicken.java:27-31} — the frame's wing rotation. */
    @Override
    public void prepareMobModel(final EntityTaintChicken chicken, final float limbSwing,
            final float limbSwingAmount, final float partialTick) {
        super.prepareMobModel(chicken, limbSwing, limbSwingAmount, partialTick);
        this.wingRotation = TaintedAnimalAiLogic.wingRotation(chicken.flapState(), partialTick);
    }

    /**
     * The vanilla head/leg law, then the wings: the {@code ageInTicks} slot
     * the reference filled with the wing rotation ({@code func_77044_a},
     * {@code :34-36}) is overwritten here with the same sign convention the
     * platform uses ({@code ChickenModel.java:91-92}).
     */
    @Override
    public void setupAnim(final EntityTaintChicken chicken, final float limbSwing,
            final float limbSwingAmount, final float ageInTicks, final float netHeadYaw,
            final float headPitch) {
        super.setupAnim(chicken, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        this.rightWing.zRot = this.wingRotation;
        this.leftWing.zRot = -this.wingRotation;
    }
}
