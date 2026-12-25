package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSheep;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * The tainted sheep's renderer — Thaumcraft 4.2.3.5 {@code
 * thaumcraft.client.renderers.entity.RenderTaintSheep}, transcribed from
 * {@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/entity/
 * RenderTaintSheep.java} (TC-M7-03-s batch 1). The registration site is
 * {@code ClientProxy.java:447}: {@code new RenderTaintSheep(new
 * ModelTaintSheep2(), new ModelTaintSheep1(), 0.7F)} — a body model, a wool
 * model added as the second model ({@code :17-21}), the sheet {@code
 * textures/models/sheep.png} ({@code :13}) and shadow {@code 0.7F}.
 *
 * <p><b>The fleece pass.</b> {@code setWoolColorAndRender} ({@code :25-33})
 * fires only on the main pass ({@code par2 == 0}) and only while the sheep
 * carries its fleece ({@code !getSheared()}): it binds {@code
 * textures/models/sheep_fur.png} ({@code :26}) and draws the second model in
 * the same alpha-tested entity pipeline as the body, in plain white. 1.21.1's
 * twin is a {@link RenderLayer}: layers run on the main pass only, and {@link
 * RenderType#entityCutout} is the alpha-tested opaque twin of that pipeline
 * (the discard threshold is the same 0.1 the 1.7.10 entity shader uses). The
 * port's sheep never shears — the ported mob keeps the original's dormant
 * {@code getSheared} (no ItemShears path exists for an {@code EntityMob},
 * see {@code EntityTaintSheep}'s class doc) — and the gate is ported anyway,
 * exactly as the original carries it.</p>
 *
 * <p>The eating head animation lives on the models and is dormant exactly as
 * in the original — see {@link ModelTaintSheep}'s class doc.</p>
 *
 * <p>Textures are referenced by path only (D-004): both sheets are {@code
 * docs/asset-mapping.csv} rows and resolve only under the ARR overlay.</p>
 */
public class RenderTaintSheep extends MobRenderer<EntityTaintSheep, ModelTaintSheep> {

    /** {@code :13} — {@code new ResourceLocation("thaumcraft", "textures/models/sheep.png")}. */
    public static final ResourceLocation SHEEP_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/sheep.png");
    /** {@code :26} — {@code UtilsFX.bindTexture("textures/models/sheep_fur.png")}. */
    public static final ResourceLocation WOOL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/sheep_fur.png");

    /** {@code ClientProxy.java:447} — {@code new RenderTaintSheep(body, wool, 0.7F)}. */
    public static final float SHADOW_RADIUS = 0.7F;

    public RenderTaintSheep(final EntityRendererProvider.Context context) {
        // The firebat's precedent: self-bake the registered geometry so a
        // provider needs no client dispatch to build a renderer.
        this(context, new ModelTaintSheep(ModelTaintSheep.layer().bakeRoot()),
                new ModelTaintSheepWool(ModelTaintSheepWool.layer().bakeRoot()));
    }

    public RenderTaintSheep(final EntityRendererProvider.Context context,
            final ModelTaintSheep body, final ModelTaintSheepWool wool) {
        super(context, body, SHADOW_RADIUS);
        // :17-21 via :25-33 — the fleece pass is this renderer's only layer.
        this.addLayer(new TaintSheepWoolLayer(this, wool));
    }

    /** {@code :23-25}. */
    @Override
    public ResourceLocation getTextureLocation(final EntityTaintSheep sheep) {
        return SHEEP_TEXTURE;
    }

    /**
     * The fleece pass of {@code :25-33}: the second model, the fur sheet,
     * drawn in opaque white ({@code :27-28}) over the body whenever the
     * sheep is not shorn.
     */
    static final class TaintSheepWoolLayer
            extends RenderLayer<EntityTaintSheep, ModelTaintSheep> {

        /** The alpha-tested opaque twin of the reference's entity pipeline. */
        private static final RenderType WOOL_RENDER_TYPE = RenderType.entityCutout(WOOL_TEXTURE);

        private final ModelTaintSheepWool woolModel;

        TaintSheepWoolLayer(final RenderLayerParent<EntityTaintSheep, ModelTaintSheep> parent,
                final ModelTaintSheepWool woolModel) {
            super(parent);
            this.woolModel = woolModel;
        }

        @Override
        public void render(final PoseStack poseStack, final MultiBufferSource buffer,
                final int packedLight, final EntityTaintSheep sheep, final float limbSwing,
                final float limbSwingAmount, final float partialTick, final float ageInTicks,
                final float netHeadYaw, final float headPitch) {
            if (sheep.isSheared()) {
                return; // :26 — the pass only fires while the fleece is on
            }
            this.woolModel.setupAnim(sheep, limbSwing, limbSwingAmount, ageInTicks,
                    netHeadYaw, headPitch);
            final VertexConsumer consumer = buffer.getBuffer(WOOL_RENDER_TYPE);
            // Opaque white — the :27-28 figure; the int-colour overload is the
            // one this tree's renderToBuffer implements.
            this.woolModel.renderToBuffer(poseStack, consumer, packedLight,
                    OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        }
    }
}
