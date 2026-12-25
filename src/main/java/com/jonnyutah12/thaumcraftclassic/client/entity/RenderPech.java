package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityPech;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * The pech renderer — Thaumcraft 4.2.3.5
 * {@code thaumcraft.client.renderers.entity.RenderPech}, which the reference
 * registers as {@code new RenderPech(new ModelPech(), 0.25F)}
 * ({@code ClientProxy.java:429}). Card TC-M7-03-s (kanban {@code t_92d604b8}).
 *
 * <p><b>The three skins.</b> {@code :28-32} declares forage / thaumaturge /
 * stalker sheets and {@code :40-42} picks one by {@code getPechType()}; the port
 * clamps the index so a half-synced entity cannot run off the array.</p>
 *
 * <p><b>The swing sink.</b> {@code :49-54} copies vanilla {@code RenderLiving}'s
 * beta-era line — while the pech swings, the model drops an eighth of a block
 * ({@code d3 -= 0.125}). 1.21.1 has no such artifact, so the port re-adds exactly
 * the swing half as a pose translate; the {@code y - yOffset} part of {@code :49}
 * is the vanilla artifact that stays unported (deviation row).</p>
 *
 * <p><b>The held item.</b> {@code :64-132} is {@code RenderBiped
 * .renderEquippedItems} copied with a {@code RightArm.render(0.0625F)} trick and
 * per-item transforms (bow {@code :84-90}, generic held {@code :91-105}, block
 * {@code :114-121}). 1.21.1's twin of the whole pass is {@code ItemInHandLayer}
 * reaching the arm through {@code ArmedModel} — which {@link ModelPech}
 * implements — so the arm rides its own transform and the per-item transforms are
 * the platform's humanoid ones (deviation row).</p>
 *
 * <p>Textures are referenced by path only (D-004).</p>
 */
public class RenderPech extends MobRenderer<EntityPech, ModelPech> {

    /** {@code :29} — {@code skin[0]}, {@code textures/models/pech_forage.png}. */
    public static final ResourceLocation PECH_FORAGE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/pech_forage.png");
    /** {@code :30} — {@code skin[1]}, {@code textures/models/pech_thaum.png}. */
    public static final ResourceLocation PECH_THAUM_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/pech_thaum.png");
    /** {@code :31} — {@code skin[2]}, {@code textures/models/pech_stalker.png}. */
    public static final ResourceLocation PECH_STALKER_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/pech_stalker.png");

    /** The three skins in {@code :28-32} order, indexed by {@code getPechType()}. */
    public static final ResourceLocation[] SKIN_TEXTURES = {
        PECH_FORAGE_TEXTURE, PECH_THAUM_TEXTURE, PECH_STALKER_TEXTURE
    };

    /** {@code ClientProxy.java:429} — {@code new RenderPech(new ModelPech(), 0.25F)}. */
    public static final float SHADOW_RADIUS = 0.25F;
    /** {@code :50-51} — the model sinks this far while the arm swings. */
    public static final float SWING_SINK = 0.125F;

    public RenderPech(final EntityRendererProvider.Context context) {
        // ClientProxy.java:429 hands the model in; the port self-bakes the same mesh.
        this(context, new ModelPech(ModelPech.layer().bakeRoot()));
    }

    public RenderPech(final EntityRendererProvider.Context context, final ModelPech model) {
        super(context, model, SHADOW_RADIUS);
        // :64-132 — the held-item pass on the right arm.
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    /** {@code :40-42} — the sheet follows the pech's type, clamped to the three skins. */
    @Override
    public ResourceLocation getTextureLocation(final EntityPech pech) {
        return SKIN_TEXTURES[Math.clamp(pech.getPechType(), 0, SKIN_TEXTURES.length - 1)];
    }

    /** {@code :49-54} — the swing sink around the model draw. */
    @Override
    public void render(final EntityPech pech, final float entityYaw, final float partialTick,
            final PoseStack poseStack, final MultiBufferSource bufferSource, final int packedLight) {
        if (pech.swinging) { // :50 — func_70093_af() = 1.21.1's `swinging`
            poseStack.pushPose();
            poseStack.translate(0.0, -SWING_SINK, 0.0); // :51
            super.render(pech, entityYaw, partialTick, poseStack, bufferSource, packedLight);
            poseStack.popPose();
        } else {
            super.render(pech, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        }
    }
}
