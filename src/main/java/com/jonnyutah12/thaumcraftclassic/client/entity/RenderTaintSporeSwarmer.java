package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSporeSwarmer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * The taint spore swarmer renderer — {@code thaumcraft:taintswarmer}
 * (TC-M7-03-s batch 2). {@code ClientProxy.java:441} pairs {@code
 * EntityTaintSporeSwarmer} with {@code new RenderTaintSporeSwarmer()} —
 * {@code RenderTaintSporeSwarmer.java:15-17} is {@code RenderLiving(new
 * ModelTaintSporeSwarmer(), 0.25F)}, so the twin is {@link MobRenderer} over
 * {@link ModelTaintSporeSwarmer} with shadow 0.25. The class has exactly two
 * hooks: {@code :19-21} returns 0 from {@code getDeathMaxRotation} — the
 * swarmer never tips over dead, the twin is {@link #getFlipDegrees} — and the
 * texture getter ({@code :23-25}) names the spore sheet. The size, pulse and
 * full-bright shell all live in the model, as in the reference
 * ({@code ModelTaintSporeSwarmer.java:27-55}).
 *
 * <p>Textures are referenced by path only (D-004); rendered pixels are not
 * provable on the dedicated-server harness (D-005).</p>
 */
public class RenderTaintSporeSwarmer extends MobRenderer<EntityTaintSporeSwarmer, ModelTaintSporeSwarmer> {

    /** {@code RenderTaintSporeSwarmer.java:13} — {@code rl}, the spore sheet. */
    public static final ResourceLocation SWARMER_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/taint_spore.png");

    /** {@code ClientProxy.java:441} via {@code RenderTaintSporeSwarmer.java:16} — {@code 0.25F}. */
    public static final float SHADOW_RADIUS = 0.25F;

    public RenderTaintSporeSwarmer(final EntityRendererProvider.Context context) {
        // The lane's self-baked pattern (RenderFireBat).
        super(context, new ModelTaintSporeSwarmer(ModelTaintSporeSwarmer.layer().bakeRoot()), SHADOW_RADIUS);
    }

    /** {@code :19-21} — {@code getDeathMaxRotation} returns 0: no death tip. */
    @Override
    protected float getFlipDegrees(final EntityTaintSporeSwarmer entity) {
        return 0.0F;
    }

    /** {@code :23-25} — the getter names the spore sheet. */
    @Override
    public ResourceLocation getTextureLocation(final EntityTaintSporeSwarmer entity) {
        return SWARMER_TEXTURE;
    }
}
