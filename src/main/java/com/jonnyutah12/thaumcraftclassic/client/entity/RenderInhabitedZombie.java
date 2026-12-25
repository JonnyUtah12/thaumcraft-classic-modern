package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityInhabitedZombie;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * The inhabited zombie renderer — Thaumcraft 4.2.3.5
 * {@code thaumcraft.client.renderers.entity.RenderInhabitedZombie}, bound by the
 * reference at {@code ClientProxy.java:427}. Card TC-M7-03-s (kanban
 * {@code t_92d604b8}).
 *
 * <p>The reference is {@code RenderBrainyZombie}'s quiet sibling (42 lines,
 * {@code extends RenderZombie} at {@code :12}): one sheet — {@code czombie.png}
 * ({@code :13}, {@code :18-20}) — and the same dead {@code ModelZombieVillager}
 * swap of {@code :22-40} that 1.21.1 cannot reach (a zombie villager is its own
 * entity type there; see {@link RenderBrainyZombie}'s deviation row). The port
 * takes the same shape: a {@code MobRenderer} over the self-baked zombie mesh at
 * the {@code RenderZombie} shadow 0.5, {@code ItemInHandLayer} for the inherited
 * {@code RenderBiped.renderEquippedItems} pass (the inhabited zombie carries its
 * sword), and the armor pass deferred to the armor-render lane with the same
 * bare-context reason.</p>
 *
 * <p>Textures are referenced by path only (D-004).</p>
 */
public class RenderInhabitedZombie extends MobRenderer<EntityInhabitedZombie,
        ZombieModel<EntityInhabitedZombie>> {

    /** {@code :13} — {@code textures/models/czombie.png}. */
    public static final ResourceLocation CZOMBIE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/czombie.png");

    /** The inhabited-zombie layer: {@code thaumcraft:entity/inhabited_zombie}, {@code main}. */
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("thaumcraft", "entity/inhabited_zombie"), "main");

    /** {@code RenderZombie.java} — {@code super(new ModelZombie(), 0.5F)}: the shadow radius. */
    public static final float SHADOW_RADIUS = 0.5F;

    public RenderInhabitedZombie(final EntityRendererProvider.Context context) {
        // ClientProxy.java:427 hands the renderer no model; the mesh self-bakes.
        this(context, new ZombieModel<>(layer().bakeRoot()));
    }

    public RenderInhabitedZombie(final EntityRendererProvider.Context context,
            final ZombieModel<EntityInhabitedZombie> model) {
        super(context, model, SHADOW_RADIUS);
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    /** The layer geometry — the vanilla zombie mesh, registered under the mod's id. */
    public static LayerDefinition layer() {
        return LayerDefinition.create(ZombieModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64);
    }

    /** {@code :18-20} — one sheet, no variants. */
    @Override
    public ResourceLocation getTextureLocation(final EntityInhabitedZombie zombie) {
        return CZOMBIE_TEXTURE;
    }
}
