package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintCow;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * The tainted cow's renderer — Thaumcraft 4.2.3.5 {@code
 * thaumcraft.client.renderers.entity.RenderTaintCow}, transcribed from
 * {@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/entity/
 * RenderTaintCow.java} (TC-M7-03-s batch 1, kanban {@code t_ad1ec513}). The
 * registration site is {@code ClientProxy.java:444}: {@code new
 * RenderTaintCow(new ModelCow(), 0.7F)} — a vanilla cow model, the sheet
 * {@code textures/models/cow.png} ({@code :12}), shadow {@code 0.7F}. The
 * class itself is nothing but the texture getter ({@code :18-20}) and the
 * {@code super}-only {@code renderCow} pass-throughs ({@code :22-33}): no
 * scale, no layer, no second pass — 1.21.1's twin is a bare {@link
 * MobRenderer} over the platform's {@link CowModel} (64x32, the same sheet
 * layout the reference's sheet is cut for), self-baked the way {@code
 * RenderMindSpider} self-bakes the spider geometry, and the ported mob is an
 * {@code EntityMob} — exactly the {@code RenderLiving} shape the reference
 * needed.
 *
 * <p>Textures are referenced by path only (D-004): {@code
 * textures/models/cow.png} is an {@code docs/asset-mapping.csv} row, and the
 * path resolves on a client only when the ARR overlay is installed.</p>
 */
public class RenderTaintCow extends MobRenderer<EntityTaintCow, CowModel<EntityTaintCow>> {

    /** {@code :12} — {@code new ResourceLocation("thaumcraft", "textures/models/cow.png")}. */
    public static final ResourceLocation COW_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/cow.png");

    /** {@code ClientProxy.java:444} — {@code new RenderTaintCow(model, 0.7F)}. */
    public static final float SHADOW_RADIUS = 0.7F;

    public RenderTaintCow(final EntityRendererProvider.Context context) {
        this(context, CowModel.createBodyLayer().bakeRoot());
    }

    public RenderTaintCow(final EntityRendererProvider.Context context, final ModelPart root) {
        super(context, new CowModel<>(root), SHADOW_RADIUS);
    }

    /** {@code :18-20}. */
    @Override
    public ResourceLocation getTextureLocation(final EntityTaintCow cow) {
        return COW_TEXTURE;
    }
}
