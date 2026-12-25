package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.projectile.EntityDart;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * The golem-dart renderer — {@code thaumcraft:dart} (TC-M7-03-s batch 3,
 * kanban {@code t_863fc1a5}). {@code ClientProxy.java:432} pairs {@code
 * EntityDart} with {@code new RenderDart()}.
 *
 * <p><b>Why the platform twin.</b> The reference {@code RenderDart.java} is a
 * verbatim copy of 1.7.10's vanilla {@code RenderArrow}: the same texture
 * ({@code :15} {@code textures/entity/arrow.png}), the same UVs ({@code :26-32}
 * — 0, 5/32, 10/32 over 32), the same {@code 0.025625F} scale ({@code :33}),
 * the same {@code glColor3f(0.5, 0.5, 0.6)} tint ({@code :41}) and the same
 * shake wobble ({@code :35-39}). It adds nothing TC-specific. 1.21.1's twin of
 * that renderer is the platform's own {@link ArrowRenderer} (which the
 * reference copied), so the port binds it over the port's {@code EntityDart
 * extends AbstractArrow} rather than re-porting the stale copy — the arrow
 * sheet moved to {@code textures/entity/projectiles/arrow.png} and the
 * platform's geometry/scale/tint/shadow are its own (BD-170). The dart's flight
 * figures (damage 10.0, box 0.5 x 0.5) are the entity card's pins
 * ({@code EntityDart.java}), not the renderer's.</p>
 */
public class RenderDart extends ArrowRenderer<EntityDart> {

    /**
     * The platform arrow sheet — 1.21.1's home of the reference's {@code
     * RenderDart.java:15} {@code textures/entity/arrow.png} (the vanilla
     * {@code TippableArrowRenderer.NORMAL_ARROW_LOCATION} path).
     */
    public static final ResourceLocation ARROW_TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/entity/projectiles/arrow.png");

    public RenderDart(final EntityRendererProvider.Context context) {
        super(context);
    }

    /** {@code :79-81} — the reference's single texture; the port's is its moved twin. */
    @Override
    public ResourceLocation getTextureLocation(final EntityDart entity) {
        return ARROW_TEXTURE;
    }
}
