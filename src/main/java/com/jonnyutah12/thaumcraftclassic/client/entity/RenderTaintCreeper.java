package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintCreeper;
import com.jonnyutah12.thaumcraftclassic.entities.monster.TaintCreeperAiLogic;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.CreeperModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * The tainted creeper's renderer — Thaumcraft 4.2.3.5 {@code
 * thaumcraft.client.renderers.entity.RenderTaintCreeper}, transcribed from
 * {@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/entity/
 * RenderTaintCreeper.java} (TC-M7-03-s batch 1). The registration site is
 * {@code ClientProxy.java:445}: {@code new RenderTaintCreeper()}, whose ctor
 * ({@code :20-22}) is {@code super(new ModelCreeper(), 0.5F)} — the vanilla
 * creeper model, the sheet {@code textures/models/creeper.png} ({@code :15})
 * and shadow {@code 0.5F}. The class has three hooks:
 *
 * <ul>
 *   <li>{@code updateCreeperScale} ({@code :26-42}) — the swell wobble,
 *       reached through {@code :65-67}. 1.21.1's twin is {@link #scale}, the
 *       same pose hook the mind spider uses; the law rides {@link
 *       TaintCreeperAiLogic#swellScale} (pinned by test).</li>
 *   <li>{@code updateCreeperColorMultiplier} ({@code :44-63}) — the white
 *       flash with its blink gate, reached through {@code :69-71}. 1.7.10
 *       modulates the model draw with the ARGB value; 1.21.1's twin is {@link
 *       #getWhiteOverlayProgress} — the white-overlay pass ({@code
 *       CreeperRenderer.java:33} is the platform's own use of the same hook).
 *       The alpha law rides {@link TaintCreeperAiLogic#whiteOverlay}; the
 *       mechanism delta is the batch-1 BD row.</li>
 *   <li>{@code func_27007_b} ({@code :73-75}) returns {@code -1} for every
 *       pass — the reference DISABLES the armour/overlay pass, so the {@code
 *       creeper_armor.png} of {@code :16} and the {@code new
 *       ModelCreeper(2.0F)} field of {@code :13} are dead in the original.
 *       The port adds no flash layer and no armour model; the ported mob
 *       never powers up (the DATA_POWERED slot round-trips NBT only), so
 *       nothing is lost. Pinned by the zero-layer test.</li>
 * </ul>
 *
 * <p>The flash input — {@code getCreeperFlashIntensity} — needs the fuse on
 * the client, and the original has it: {@code func_70071_h_} advances the
 * fuse on both sides (only the blast is {@code !isRemote}). The ported entity
 * matches (see {@code EntityTaintCreeper#tick}).</p>
 *
 * <p>Textures are referenced by path only (D-004): {@code
 * textures/models/creeper.png} is an {@code docs/asset-mapping.csv} row and
 * resolves only under the ARR overlay.</p>
 */
public class RenderTaintCreeper extends MobRenderer<EntityTaintCreeper, CreeperModel<EntityTaintCreeper>> {

    /** {@code :15} — {@code new ResourceLocation("thaumcraft", "textures/models/creeper.png")}. */
    public static final ResourceLocation CREEPER_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/creeper.png");

    /**
     * {@code :16} — the armour sheet the reference names but never draws
     * ({@code func_27007_b} returns {@code -1}, {@code :73-75}). Kept as
     * data so the dead pass is auditable; no ResourceLocation is built for a
     * path nothing binds.
     */
    public static final String DEAD_ARMOR_TEXTURE_PATH =
            "thaumcraft:textures/entity/creeper/creeper_armor.png";

    /** {@code ClientProxy.java:445} via {@code :20-22} — {@code super(model, 0.5F)}. */
    public static final float SHADOW_RADIUS = 0.5F;

    public RenderTaintCreeper(final EntityRendererProvider.Context context) {
        this(context, CreeperModel.createBodyLayer(CubeDeformation.NONE).bakeRoot());
    }

    public RenderTaintCreeper(final EntityRendererProvider.Context context, final ModelPart root) {
        super(context, new CreeperModel<>(root), SHADOW_RADIUS);
        // :73-75 — the armour pass is off in the original, so no layer is
        // added here (the platform's CreeperRenderer would add a flash layer;
        // this renderer is the twin of the reference, not of that class).
    }

    /** {@code :26-42} — the swell wobble on the model pose. */
    @Override
    protected void scale(final EntityTaintCreeper creeper, final PoseStack poseStack,
            final float partialTick) {
        final float[] s = TaintCreeperAiLogic.swellScale(creeper.getCreeperFlashIntensity(partialTick));
        poseStack.scale(s[0], s[1], s[0]);
    }

    /** {@code :44-63} — the white flash, blink gate included. */
    @Override
    protected float getWhiteOverlayProgress(final EntityTaintCreeper creeper,
            final float partialTick) {
        return TaintCreeperAiLogic.whiteOverlay(creeper.getCreeperFlashIntensity(partialTick));
    }

    /** {@code :24-26}. */
    @Override
    public ResourceLocation getTextureLocation(final EntityTaintCreeper creeper) {
        return CREEPER_TEXTURE;
    }
}
