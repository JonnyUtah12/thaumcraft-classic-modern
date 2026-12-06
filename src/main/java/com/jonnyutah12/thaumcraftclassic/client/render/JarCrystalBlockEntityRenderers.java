package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDecorativeBlocks;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEssentiaStorage;
import com.jonnyutah12.thaumcraftclassic.tiles.TileCrystal;
import com.jonnyutah12.thaumcraftclassic.tiles.TileJarFillable;
import com.jonnyutah12.thaumcraftclassic.tiles.TileJarFillableVoid;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.api.distmarker.Dist;

/**
 * The slice-4 block-entity renderer registrations: the jar (fillable + void)
 * and the crystal, on the hook D-024 measured — the nested
 * {@link EntityRenderersEvent.RegisterRenderers#registerBlockEntityRenderer}
 * of {@code net.neoforged.neoforge.client.event.EntityRenderersEvent}, on the
 * MOD bus with {@code Dist.CLIENT}.
 *
 * <p><b>The bus is the trap.</b> FML's default bus for
 * {@code @EventBusSubscriber} is the GAME bus, where {@code RegisterRenderers}
 * never fires — the defect that left {@code OreBlockColors} silently dead
 * (D-023 rule 6). The annotation below pins {@code bus = MOD}; the test
 * {@code JarCrystalBlockEntityRenderersTest} extends the source-text probe to
 * every {@code RegisterRenderers} subscriber in {@code src/main/java}, because
 * a game-bus registration here is silently dead.</p>
 *
 * <p><b>Scene coverage.</b> The table's cloth is a published model with no TER
 * and the spa draws no renderer (D-024 scenes 3-6 — placed fluid blocks,
 * platform fluid rendering); the armourer's stand is declined (phantom
 * citations). This file owns exactly the two scenes D-024 routes to a TER for
 * the jar and the crystal. The mirror scene belongs to the sibling card
 * {@code t_9a611ffb}; the file names here are scene-scoped on purpose so the
 * two branches merge without collision.</p>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class JarCrystalBlockEntityRenderers {

    @SubscribeEvent
    public static void onRegisterBlockEntityRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        register(event, CatalogEssentiaStorage.TILE_JAR.get(), CatalogEssentiaStorage.TILE_JAR_VOID.get(),
                CatalogDecorativeBlocks.TILE_CRYSTAL.get());
    }

    /**
     * The registration seam — the production path passes the live catalog
     * holders; the test passes throwaway vanilla-backed types because the unit
     * harness has frozen registries (the {@code GolemRendererRegistrationTest}
     * pattern).
     */
    static void register(final EntityRenderersEvent.RegisterRenderers event,
            final BlockEntityType<TileJarFillable> jar,
            final BlockEntityType<TileJarFillableVoid> jarVoid,
            final BlockEntityType<TileCrystal> crystal) {
        // The original served every TileJarFillable through one renderer
        // (TileJarRenderer.java:47-86), so both jar tile types share JarTer.
        event.registerBlockEntityRenderer(jar, JarCrystalWorldRenderers.JarTer::new);
        event.registerBlockEntityRenderer(jarVoid,
                context -> new JarCrystalWorldRenderers.JarTer<TileJarFillableVoid>(context));
        event.registerBlockEntityRenderer(crystal, JarCrystalWorldRenderers.CrystalTer::new);
    }

    private JarCrystalBlockEntityRenderers() {
    }
}