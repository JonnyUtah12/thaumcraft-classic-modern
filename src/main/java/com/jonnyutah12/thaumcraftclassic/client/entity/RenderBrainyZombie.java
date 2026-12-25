package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityBrainyZombie;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityGiantBrainyZombie;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * The brainy zombie renderer — Thaumcraft 4.2.3.5
 * {@code thaumcraft.client.renderers.entity.RenderBrainyZombie}, the one renderer
 * the reference binds to two types ({@code ClientProxy.java:426} the brainy zombie,
 * {@code :428} the giant). Card TC-M7-03-s (kanban {@code t_92d604b8}).
 *
 * <p><b>The shape.</b> The reference extends {@code RenderZombie} ({@code :15}),
 * whose 1.21.1 twin is a {@code MobRenderer} over the platform's {@code ZombieModel}
 * at the {@code RenderZombie} shadow radius 0.5. The port does <b>not</b> extend
 * vanilla's {@code ZombieRenderer}: its parent {@code AbstractZombieRenderer} adds a
 * {@code HumanoidArmorLayer} built from {@code context.getModelManager()}
 * ({@code AbstractZombieRenderer.java:16}), and a renderer that needs a model
 * manager cannot be built from a bare provider context — the same constraint that
 * made {@link RenderCultist} carry its armor as a deviation row. The armor pass is
 * deferred to the armor-render lane; the held-item pass
 * ({@code RenderBiped.renderEquippedItems}, which the reference inherits) is ported
 * as {@code ItemInHandLayer}.</p>
 *
 * <p><b>The giant.</b> {@code :26-34} scales a giant by its live anger
 * ({@code glScalef(z.getAnger(), …)} in {@code preRenderScale}); 1.21.1's twin is
 * the {@link #scale} hook, applied only when the entity is the giant subclass —
 * exactly the reference's {@code instanceof} gate of {@code :31}.</p>
 *
 * <p><b>The villager branch is dead here.</b> {@code :22-24} picks
 * {@code bzombievil.png} when {@code isZombieVillager()}, and {@code :36-52} swaps
 * in {@code ModelZombieVillager}. 1.21.1 models a zombie villager as its own entity
 * type ({@code Zombie.java:423-429} converts a villager to {@code ZOMBIE_VILLAGER},
 * never to a brainy subtype), and nothing in this port ever makes a brainy zombie a
 * villager, so the branch cannot fire; both sheet paths stay pinned as data
 * ({@link #textureFor}) so the figure survives even though the shipped world only
 * ever draws {@link #BZOMBIE_TEXTURE} (deviation row).</p>
 *
 * <p>Textures are referenced by path only (D-004).</p>
 */
public class RenderBrainyZombie extends MobRenderer<EntityBrainyZombie, ZombieModel<EntityBrainyZombie>> {

    /** {@code :16} — {@code textures/models/bzombie.png}. */
    public static final ResourceLocation BZOMBIE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/bzombie.png");

    /** {@code :17} — {@code textures/models/bzombievil.png}; the dead villager arm's sheet. */
    public static final ResourceLocation BZOMBIE_VILLAGER_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/bzombievil.png");

    /** The brainy-zombie layer: {@code thaumcraft:entity/brainy_zombie}, {@code main}. */
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("thaumcraft", "entity/brainy_zombie"), "main");

    /** {@code RenderZombie.java} — {@code super(new ModelZombie(), 0.5F)}: the shadow radius. */
    public static final float SHADOW_RADIUS = 0.5F;

    public RenderBrainyZombie(final EntityRendererProvider.Context context) {
        // The 1.7.10 proxy hands the renderer no model (ClientProxy.java:426), so the
        // geometry self-bakes — the vanilla zombie mesh (LayerDefinitions' own
        // ZombieModel.createMesh at 64x64), the same self-bake RenderCultist uses.
        this(context, new ZombieModel<>(layer().bakeRoot()));
    }

    public RenderBrainyZombie(final EntityRendererProvider.Context context,
            final ZombieModel<EntityBrainyZombie> model) {
        super(context, model, SHADOW_RADIUS);
        // RenderBiped.renderEquippedItems — the picked-up sword/axe pass.
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    /** The layer geometry — the vanilla zombie mesh, registered under the mod's id. */
    public static LayerDefinition layer() {
        return LayerDefinition.create(ZombieModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64);
    }

    /** {@code :22-24} — the villager arm is dead in 1.21.1 (see class javadoc). */
    public static ResourceLocation textureFor(final boolean zombieVillager) {
        return zombieVillager ? BZOMBIE_VILLAGER_TEXTURE : BZOMBIE_TEXTURE;
    }

    @Override
    public ResourceLocation getTextureLocation(final EntityBrainyZombie zombie) {
        return textureFor(false); // :23 — a brainy zombie is never a zombie villager in 1.21.1
    }

    /** {@code :26-34} — the giant rides its anger; the plain brainy is untouched. */
    @Override
    protected void scale(final EntityBrainyZombie zombie, final PoseStack poseStack, final float partialTick) {
        if (zombie instanceof EntityGiantBrainyZombie giant) {
            final float anger = giant.getAnger();
            poseStack.scale(anger, anger, anger);
        }
    }
}
