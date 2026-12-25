package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintCow;
import net.minecraft.client.model.PigModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * The tainted pig's renderer — Thaumcraft 4.2.3.5 {@code
 * thaumcraft.client.renderers.entity.RenderTaintPig}, transcribed from
 * {@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/entity/
 * RenderTaintPig.java} (TC-M7-03-s batch 1, kanban {@code t_ad1ec513}). The
 * registration site is {@code ClientProxy.java:446}: {@code new
 * RenderTaintPig(new ModelPig(), 0.7F)} — a vanilla pig model, the sheet
 * {@code textures/models/pig.png} ({@code :12}), shadow {@code 0.7F}. Like
 * the cow's renderer the class is only the texture getter ({@code :17-19})
 * plus {@code super}-only pass-throughs ({@code :21-29}); the port's pig is
 * {@code EntityTaintCow.Pig} (an {@code EntityMob}), so the reference's
 * {@code RenderLiving} twin is a bare {@link MobRenderer} over the platform's
 * {@link PigModel} (64x64, undeformed), self-baked the way {@code
 * RenderMindSpider} self-bakes the spider geometry.
 *
 * <p>Textures are referenced by path only (D-004): {@code
 * textures/models/pig.png} is an {@code docs/asset-mapping.csv} row, and the
 * path resolves on a client only when the ARR overlay is installed.</p>
 */
public class RenderTaintPig extends MobRenderer<EntityTaintCow.Pig, PigModel<EntityTaintCow.Pig>> {

    /** {@code :12} — {@code new ResourceLocation("thaumcraft", "textures/models/pig.png")}. */
    public static final ResourceLocation PIG_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/pig.png");

    /** {@code ClientProxy.java:446} — {@code new RenderTaintPig(model, 0.7F)}. */
    public static final float SHADOW_RADIUS = 0.7F;

    public RenderTaintPig(final EntityRendererProvider.Context context) {
        this(context, PigModel.createBodyLayer(CubeDeformation.NONE).bakeRoot());
    }

    public RenderTaintPig(final EntityRendererProvider.Context context, final ModelPart root) {
        super(context, new PigModel<>(root), SHADOW_RADIUS);
    }

    /** {@code :17-19}. */
    @Override
    public ResourceLocation getTextureLocation(final EntityTaintCow.Pig pig) {
        return PIG_TEXTURE;
    }
}
