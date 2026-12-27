package com.jonnyutah12.thaumcraftclassic.fluids;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidType;
import org.junit.jupiter.api.Test;

/**
 * Regression pin for crash-2026-12-28 (bucket of liquid death): on NeoForge
 * 21.1.259 the default {@link IClientFluidTypeExtensions} answers
 * {@code getStillTexture()}/{@code getFlowingTexture()} with a NULL
 * identifier, and {@code FluidSpriteCache.getFluidSprites} feeds that answer
 * straight into the block-atlas lookup ({@code getOrDefault(null, ...)}),
 * which throws inside {@code ImmutableCollections.MapN.probe} — a client
 * crash while building chunk meshes for any fluid block whose type never
 * registered extensions (Sodium's fluid renderer is the usual reach path).
 *
 * <p>A bare {@link FluidType} silently inherits the null-returning default;
 * the fix is the vanilla pattern — override {@code initializeClient} with an
 * extension implementation (see {@link ThaumcraftFluidType}). These tests
 * pin the contract without a game: the captured extension must be present
 * and both texture identifiers must be non-null and exact.
 */
class FluidTypeClientExtensionsTest {

    private static final ResourceLocation DEATH_STILL =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/fluiddeath");
    private static final ResourceLocation PURE_STILL =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/fluidpure");

    private static ThaumcraftFluidType fluidType(final int density, final int temperature,
            final ResourceLocation still) {
        return new ThaumcraftFluidType(FluidType.Properties.create()
                        .descriptionId("fluid.thaumcraft.test")
                        .motionScale(0.5)
                        .fallDistanceModifier(0.0F)
                        .canExtinguish(false)
                        .canSwim(false)
                        .canDrown(false)
                        .density(density)
                        .viscosity(1000)
                        .temperature(temperature),
                still, still);
    }

    @Test
    void deathFluidTypeRegistersNonNullClientTextures() {
        final AtomicReference<IClientFluidTypeExtensions> captured = new AtomicReference<>();
        fluidType(3000, 0, DEATH_STILL).initializeClient(captured::set);

        final IClientFluidTypeExtensions ext = captured.get();
        assertNotNull(ext, "initializeClient must register an extension (the 21.1.259 default returns null ids)");
        assertNotNull(ext.getStillTexture(), "getStillTexture must never be null — FluidSpriteCache passes it to the atlas lookup");
        assertNotNull(ext.getFlowingTexture(), "getFlowingTexture must never be null — same atlas lookup");
        assertEquals(DEATH_STILL, ext.getStillTexture());
        assertEquals(DEATH_STILL, ext.getFlowingTexture(),
                "the original rendered one animated texture per fluid — still and flowing are the same sprite");
    }

    @Test
    void pureFluidTypeRegistersNonNullClientTextures() {
        final AtomicReference<IClientFluidTypeExtensions> captured = new AtomicReference<>();
        fluidType(1000, 20, PURE_STILL).initializeClient(captured::set);

        final IClientFluidTypeExtensions ext = captured.get();
        assertNotNull(ext);
        assertNotNull(ext.getStillTexture());
        assertNotNull(ext.getFlowingTexture());
        assertEquals(PURE_STILL, ext.getStillTexture());
        assertEquals(PURE_STILL, ext.getFlowingTexture());
    }

    @Test
    void initializeClientPassesASingleStableExtensionInstance() {
        final ThaumcraftFluidType type = fluidType(3000, 0, DEATH_STILL);
        final AtomicReference<IClientFluidTypeExtensions> first = new AtomicReference<>();
        final AtomicReference<IClientFluidTypeExtensions> second = new AtomicReference<>();
        type.initializeClient(first::set);
        type.initializeClient(second::set);
        // ClientExtensionsManager registers whatever initializeClient hands
        // it once; repeated invocations must keep answering the same contract
        // (non-null ids) rather than degrading.
        assertNotNull(second.get());
        assertEquals(first.get().getStillTexture(), second.get().getStillTexture());
        assertSame(type.getClass(), ThaumcraftFluidType.class);
    }
}