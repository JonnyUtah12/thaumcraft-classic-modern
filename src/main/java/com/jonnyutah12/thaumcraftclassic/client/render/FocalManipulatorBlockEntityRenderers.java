package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogFurniture;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The focal manipulator's {@code BlockEntityRenderer} registration (TC-M7-04-m3-d
 * FX card, t_672932c2).
 *
 * <p><b>Bus.</b> {@code EntityRenderersEvent.RegisterRenderers} fires on the
 * <b>mod</b> bus — the attribute is explicit because FML's default is the game
 * bus, the seat where {@code OreBlockColors} sat silently dead (D-023 rule 6);
 * a subscriber missing {@code bus = Bus.MOD} never runs. <b>Dist.</b> CLIENT —
 * the renderer is a client class; loading it on a dedicated server or the
 * game-test server is the classloading hazard {@code ModClientScreens} records
 * (D-024 bus rule 3). The port precedent is
 * {@code MirrorBlockEntityRenderers.java:41-46}.</p>
 *
 * <p>The registration carries two seams the original's tile had: the culling
 * box stretch (the renderer's {@code getRenderBoundingBox} override, the
 * original's TileFocalManipulator.java:52-57) and the per-tick device particle
 * stream (the renderer's per-frame hook driving the tile's
 * {@code clientTick()}, the original's :107-129 client branch). BD-156/BD-159
 * record the translation.</p>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FocalManipulatorBlockEntityRenderers {

    @SubscribeEvent
    public static void onRegisterRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CatalogFurniture.TILE_FOCAL_MANIPULATOR.get(),
                FocalManipulatorBlockEntityRenderer::new);
    }

    private FocalManipulatorBlockEntityRenderers() {
    }
}