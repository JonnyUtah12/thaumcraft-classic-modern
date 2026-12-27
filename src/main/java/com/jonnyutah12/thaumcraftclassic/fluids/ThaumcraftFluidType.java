package com.jonnyutah12.thaumcraftclassic.fluids;

import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * The port's {@link FluidType} shape: a fluid type that registers its client
 * texture extensions through {@link FluidType#initializeClient}.
 *
 * <p><b>Why this exists (crash-2026-12-28, bucket of liquid death).</b> On
 * NeoForge 21.1.259 the default {@link IClientFluidTypeExtensions} answers
 * {@code getStillTexture()}/{@code getFlowingTexture()} with a NULL
 * {@link ResourceLocation}. {@code FluidSpriteCache.getFluidSprites} feeds
 * those answers straight into the block atlas lookup
 * ({@code textures.getOrDefault(key, missingSprite)}), and a null key makes
 * {@code ImmutableCollections.MapN.probe} throw — a client crash while
 * building chunk meshes for ANY fluid block whose type never registered
 * extensions (reached through Sodium's {@code FluidRendererImpl} on the
 * render thread). Vanilla fluid types never hit it because they override
 * {@code initializeClient} with real textures; a mod fluid type that stays a
 * bare {@code FluidType} silently inherits the null-returning default.
 *
 * <p>The fix is the vanilla pattern: override {@code initializeClient} and
 * hand {@code ClientExtensionsManager} an extension implementation whose
 * still/flowing identifiers resolve to the port's fluid textures. Both ids
 * point at the original's single animated texture per fluid
 * (asset-mapping.csv: {@code textures/blocks/fluiddeath.png} →
 * {@code textures/block/fluiddeath.png}, D-004 overlay-only), which is what
 * 4.2.3.5's {@code BlockFluidDeath} rendered — one texture for every level,
 * so still and flowing are deliberately the same sprite. Per the overlay
 * policy the PNGs stay All Rights Reserved and are not shipped in the
 * code-only jar: there the identifiers resolve to the missing-texture
 * placeholder instead of crashing, exactly like every other original-art
 * reference.
 */
public class ThaumcraftFluidType extends FluidType {

    private final ResourceLocation stillTexture;
    private final ResourceLocation flowingTexture;

    public ThaumcraftFluidType(final Properties properties,
            final ResourceLocation stillTexture, final ResourceLocation flowingTexture) {
        super(properties);
        this.stillTexture = stillTexture;
        this.flowingTexture = flowingTexture;
    }

    @Override
    public void initializeClient(final Consumer<IClientFluidTypeExtensions> consumer) {
        consumer.accept(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return stillTexture;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return flowingTexture;
            }
        });
    }
}