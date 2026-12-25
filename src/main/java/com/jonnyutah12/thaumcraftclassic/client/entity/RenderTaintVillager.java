package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintVillager;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * The tainted villager's renderer — Thaumcraft 4.2.3.5 {@code
 * thaumcraft.client.renderers.entity.RenderTaintVillager}, transcribed from
 * {@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/entity/
 * RenderTaintVillager.java} (TC-M7-03-s batch 1). The registration site is
 * {@code ClientProxy.java:448}: {@code new RenderTaintVillager()}, whose ctor
 * ({@code :16-18}) is {@code super(new ModelVillager(0.0F), 0.5F)} — the
 * sheet {@code textures/models/villager.png} ({@code :14}), shadow
 * {@code 0.5F}. The class's live hooks are two:
 *
 * <ul>
 *   <li>{@code func_40292_b} ({@code :39-43}) — {@code glScalef(0.9375F)}
 *       (the {@code :41} re-set of the shadow size to {@code 0.5F} is a
 *       no-op against the ctor's own {@code 0.5F}). The twin is {@link
 *       #scale}.</li>
 *   <li>{@code func_40293_a} ({@code :24-26}) returns {@code -1} — the
 *       armour/overlay pass is off, and {@code func_40290_a} ({@code
 *       :32-34}, the equipped-item hook) is empty — so the renderer carries
 *       NO layers at all: no armour layer, no held-item layer. Pinned by the
 *       zero-layer test.</li>
 * </ul>
 *
 * <p>The model is {@link ModelTaintVillager} — the platform's villager
 * geometry with the 1.21.1 arms part hidden (that file's doc). The geometry
 * is the platform twin, not the 1.7.10 skeleton part for part (BD row).</p>
 *
 * <p>Textures are referenced by path only (D-004): {@code
 * textures/models/villager.png} is an {@code docs/asset-mapping.csv} row and
 * resolves only under the ARR overlay.</p>
 */
public class RenderTaintVillager extends MobRenderer<EntityTaintVillager, VillagerModel<EntityTaintVillager>> {

    /** {@code :14} — {@code new ResourceLocation("thaumcraft", "textures/models/villager.png")}. */
    public static final ResourceLocation VILLAGER_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/villager.png");

    /** {@code ClientProxy.java:448} via {@code :16-18} — {@code super(model, 0.5F)}. */
    public static final float SHADOW_RADIUS = 0.5F;
    /** {@code :40} — the {@code var3 = 0.9375F} model scale. */
    public static final float VILLAGER_SCALE = 0.9375F;

    public RenderTaintVillager(final EntityRendererProvider.Context context) {
        this(context, VillagerModel.createBodyModel());
    }

    /**
     * The self-bake takes the platform's {@code MeshDefinition} directly —
     * {@code VillagerModel} publishes no {@code createBodyLayer()}, and the
     * vanilla layer id is not ours to register (the mind spider's hole).
     */
    public RenderTaintVillager(final EntityRendererProvider.Context context,
            final net.minecraft.client.model.geom.builders.MeshDefinition mesh) {
        this(context, net.minecraft.client.model.geom.builders.LayerDefinition
                .create(mesh, 64, 64).bakeRoot());
    }

    public RenderTaintVillager(final EntityRendererProvider.Context context, final ModelPart root) {
        // :16-18 — no layers: the armour pass is off (:24-26) and the
        // equipped-item hook is empty (:32-34).
        super(context, new ModelTaintVillager(root), SHADOW_RADIUS);
    }

    /** {@code :39-43} — the 0.9375 model scale. */
    @Override
    protected void scale(final EntityTaintVillager villager, final PoseStack poseStack,
            final float partialTick) {
        poseStack.scale(VILLAGER_SCALE, VILLAGER_SCALE, VILLAGER_SCALE);
    }

    /** {@code :20-22}. */
    @Override
    public ResourceLocation getTextureLocation(final EntityTaintVillager villager) {
        return VILLAGER_TEXTURE;
    }
}
