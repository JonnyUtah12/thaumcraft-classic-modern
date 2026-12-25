package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintChicken;
import net.minecraft.client.model.ChickenModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * The tainted chicken's renderer — Thaumcraft 4.2.3.5 {@code
 * thaumcraft.client.renderers.entity.RenderTaintChicken}, transcribed from
 * {@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/entity/
 * RenderTaintChicken.java} (TC-M7-03-s batch 1, kanban {@code t_ad1ec513}).
 * The registration site is {@code ClientProxy.java:443}: {@code
 * registerEntityRenderingHandler(EntityTaintChicken.class, new
 * RenderTaintChicken(new ModelChicken(), 0.3F))} — a vanilla chicken model,
 * the sheet {@code textures/models/chicken.png} ({@code :12}), and a shadow
 * radius of {@code 0.3F}. Everything else the class does is the wing rotation
 * of {@code :27-36}, which rides the model — see {@link ModelTaintChicken} —
 * and the {@code renderChicken} pass-throughs of {@code :22-25, 38-44}, which
 * are {@code super}-only and port as the absence of a hook. 1.21.1's twin of
 * the reference's {@code RenderLiving} is {@link MobRenderer}, and the port
 * self-bakes the platform's chicken geometry the way {@code RenderMindSpider}
 * self-bakes the spider's ({@code ChickenModel.LAYER} is vanilla's own id).
 *
 * <p>Textures are referenced by path only (D-004): {@code
 * textures/models/chicken.png} is an {@code docs/asset-mapping.csv} row, and
 * the path resolves on a client only when the ARR overlay is installed.</p>
 */
public class RenderTaintChicken extends MobRenderer<EntityTaintChicken, ModelTaintChicken> {

    /** {@code :12} — {@code new ResourceLocation("thaumcraft", "textures/models/chicken.png")}. */
    public static final ResourceLocation CHICKEN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/chicken.png");

    /** {@code ClientProxy.java:443} — {@code new RenderTaintChicken(model, 0.3F)}. */
    public static final float SHADOW_RADIUS = 0.3F;

    public RenderTaintChicken(final EntityRendererProvider.Context context) {
        this(context, ChickenModel.createBodyLayer().bakeRoot());
    }

    public RenderTaintChicken(final EntityRendererProvider.Context context, final ModelPart root) {
        super(context, new ModelTaintChicken(root), SHADOW_RADIUS);
    }

    /** {@code :18-20}. */
    @Override
    public ResourceLocation getTextureLocation(final EntityTaintChicken chicken) {
        return CHICKEN_TEXTURE;
    }
}
